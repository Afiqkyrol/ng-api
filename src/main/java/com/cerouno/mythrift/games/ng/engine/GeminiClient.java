package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.google.genai.Client;
import com.google.genai.ResponseStream;
import com.google.genai.types.Content;
import com.google.genai.types.FinishReason;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.GenerateContentResponseUsageMetadata;
import com.google.genai.types.Part;
import com.google.genai.types.ThinkingConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Calls Gemini for story mode. Every call is recorded in the AI usage log with its token counts. A failed call throws a 503
 * BusinessException, so nothing is saved.
 * <p>
 * Each story picks one of {@link #MODELS}. When a model's quota (or prepaid credit) runs out on one API key, the call moves on
 * in this order: the story's model on key 1, the same model on key 2, then the other model on key 1 and on key 2 (the player
 * set this, 2026-11-23). A route is blocked for about a minute after the per-minute limit, until the daily reset (midnight
 * Pacific) after the daily limit, or for a while after the prepaid credit ran out.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    /** One message of the conversation: role is "user" (the player) or "model" (the narrator). */
    public record Turn(String role, String text) {
    }

    /** The models a story can run on, in fallback order, with the name the player sees. */
    public static final Map<String, String> MODELS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite");
        m.put("gemini-3.1-flash-lite", "Gemini 3.1 Flash-Lite");
        // Pricier models a story may choose (the model comparison, 2026-11-24); never a fallback for another model
        m.put("gemini-3-flash-preview", "Gemini 3 Flash");
        m.put("gemini-3.5-flash", "Gemini 3.5 Flash");
        m.put("gemini-3.6-flash", "Gemini 3.6 Flash");
        MODELS = Collections.unmodifiableMap(m);
    }

    /** The models a busy or used-up model falls back to, in order: the cheap ones only. */
    static final List<String> FALLBACKS = List.of("gemini-3.5-flash-lite", "gemini-3.1-flash-lite");

    /** Handed to onDelta, followed by a message, when a reply moves to the other model. */
    public static final String NOTICE = "\u0000notice:";

    /** Our own calls to a model in the last minute at or above this mean a quota error was the per-minute limit. */
    private static final int BUSY_MINUTE = 10;
    private static final ZoneId PACIFIC = ZoneId.of("America/Los_Angeles");

    private final AiUsageTracker usageTracker;
    private final List<String> apiKeys;
    private final String defaultModel;
    private final Integer thinkingBudget;
    private final Map<Integer, Client> clients = new ConcurrentHashMap<>();
    /** A route (model on a key) whose quota ran out, and when it can be tried again. */
    private final Map<Route, Blocked> blocked = new ConcurrentHashMap<>();
    /** When each route was last called, to tell the per-minute limit from the daily one. */
    private final Map<Route, Deque<Long>> recent = new ConcurrentHashMap<>();

    /** A model on one of the API keys (0 is app.gemini.api-key, 1 is app.gemini.api-key2). */
    record Route(String model, int key) {
        @Override
        public String toString() {
            return model + " (key " + (key + 1) + ")";
        }
    }

    private record Blocked(Instant until, boolean daily) {
    }

    public GeminiClient(AiUsageTracker usageTracker, String apiKey, String model, Integer thinkingBudget) {
        this(usageTracker, apiKey, null, model, thinkingBudget);
    }

    @Autowired
    public GeminiClient(AiUsageTracker usageTracker, @Value("${app.gemini.api-key:}") String apiKey,
                        @Value("${app.gemini.api-key2:}") String apiKey2,
                        @Value("${app.gemini.model.story:gemini-3.5-flash-lite}") String model,
                        @Value("${app.gemini.thinking-budget:0}") Integer thinkingBudget) {
        this.usageTracker = usageTracker;
        List<String> keys = new ArrayList<>();
        if (apiKey != null && !apiKey.isBlank()) keys.add(apiKey.trim());
        if (apiKey2 != null && !apiKey2.isBlank() && !apiKey2.trim().equals(apiKey == null ? "" : apiKey.trim())) keys.add(apiKey2.trim());
        this.apiKeys = List.copyOf(keys);
        this.defaultModel = MODELS.containsKey(model) ? model : MODELS.keySet().iterator().next();
        this.thinkingBudget = thinkingBudget;
        log.info("Gemini story model {}: {} API key(s), fallback order {}", defaultModel, apiKeys.size(), routes(defaultModel));
    }

    public String defaultModel() {
        return defaultModel;
    }

    /** A known model id, or the default for anything else (including null). */
    public String normalModel(String model) {
        return model != null && MODELS.containsKey(model) ? model : defaultModel;
    }

    /** Free text, such as a narrator reply. */
    public String text(String preferred, String role, String system, List<Turn> conversation, int maxOutputTokens) {
        GenerateContentConfig config = base(preferred, system, maxOutputTokens).build();
        String out = call(preferred, role, conversation, config, false).text();
        if (out == null || out.isBlank()) throw unavailable("The narrator returned nothing. Try again.");
        capture(role, normalModel(preferred), system, conversation, null, out);
        return out.trim();
    }

    /**
     * The exact input and output of a story call, kept as a file for replays (the model comparison, 1 Dec: past turns'
     * inputs weren't kept, so no turn could be replayed on another model). On only when the folder exists; the oldest go
     * past MAX_CAPTURES. Never fails a call.
     */
    private static final java.nio.file.Path CAPTURES = java.nio.file.Path.of(System.getProperty("ai.captures", "/opt/mythrift-api/captures"));
    private static final int MAX_CAPTURES = 4000;
    private static final java.time.format.DateTimeFormatter STAMP = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private void capture(String role, String model, String system, List<Turn> conversation, Map<String, Object> schema, String output) {
        if (role == null || !role.startsWith("story") || !java.nio.file.Files.isDirectory(CAPTURES)) return;
        try {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("role", role);
            c.put("model", model);
            c.put("thread", Thread.currentThread().getName());
            c.put("at", java.time.Instant.now().toString());
            c.put("system", system);
            c.put("conversation", conversation);
            if (schema != null) c.put("schema", schema);
            c.put("output", output);
            String name = java.time.LocalDateTime.now().format(STAMP) + "-" + role + ".json";
            java.nio.file.Files.writeString(CAPTURES.resolve(name), GameDefs.write(c));
            try (var files = java.nio.file.Files.list(CAPTURES)) {
                List<java.nio.file.Path> all = files.sorted().toList();
                for (int i = 0; i < all.size() - MAX_CAPTURES; i++) java.nio.file.Files.deleteIfExists(all.get(i));
            }
        } catch (Exception e) {
            log.debug("Capture of {} not kept: {}", role, e.getMessage());
        }
    }

    /** Handed to onDelta when a reply is restarted after an interruption: the words shown so far should be cleared. */
    public static final String RESET = "\u0000reset";

    /** A streamed reply: the full text, and whether it stopped at the length cap (so it can be continued). */
    public record Streamed(String text, boolean cutOff, String model) {
    }

    /** Free text, handed to onDelta piece by piece as Gemini writes it. */
    public Streamed stream(String preferred, String role, String system, List<Turn> conversation, int maxOutputTokens,
                           Consumer<String> onDelta) {
        GenerateContentConfig config = base(preferred, system, maxOutputTokens).build();
        List<Content> contents = contents(conversation);
        long started = System.nanoTime();
        StringBuilder text = new StringBuilder();
        boolean cutOff = false;
        GenerateContentResponseUsageMetadata usage = null;
        long firstPieceMs = -1;
        String wanted = normalModel(preferred);
        Route route = pick(wanted);
        if (!route.model().equals(wanted)) onDelta.accept(NOTICE + switchedMessage(wanted, route.model()));
        final String firstWanted = wanted;
        java.util.Set<Route> triedBusy = new java.util.HashSet<>();
        for (int attempt = 1; ; attempt++) {
            sent(route);
            try (ResponseStream<GenerateContentResponse> stream = client(route.key()).models.generateContentStream(route.model(), contents, config)) {
                for (GenerateContentResponse chunk : stream) {
                    String piece = chunk.text();
                    if (piece != null && !piece.isEmpty()) {
                        if (firstPieceMs < 0) firstPieceMs = (System.nanoTime() - started) / 1_000_000;
                        text.append(piece);
                        onDelta.accept(piece);
                    }
                    if (chunk.usageMetadata().isPresent()) usage = chunk.usageMetadata().get();
                    FinishReason reason = chunk.candidates().filter(c -> !c.isEmpty()).flatMap(c -> c.get(0).finishReason()).orElse(null);
                    if (reason != null && reason.knownEnum() == FinishReason.Known.MAX_TOKENS) cutOff = true;
                }
                break;
            } catch (BusinessException e) {
                throw e;
            } catch (RuntimeException e) {
                // Out of quota: the other model starts the reply again, if it has quota left.
                if (isQuota(e)) {
                    Route next = onQuota(route, wanted, e);
                    if (!text.isEmpty()) onDelta.accept(RESET);
                    // The same model on the other key reads the same, so the player is only told of a change of model
                    if (!next.model().equals(route.model())) onDelta.accept(NOTICE + switchedMessage(route.model(), next.model()));
                    text.setLength(0);
                    cutOff = false;
                    usage = null;
                    firstPieceMs = -1;
                    route = next;
                    attempt = 0;
                    continue;
                }
                // Busy, even mid-reply: start the reply again. If words were already shown, RESET tells the page to clear them first.
                if (attempt < RETRIES && isTransient(e)) {
                    log.info("Gemini {} busy (attempt {}, {} chars shown), retrying: {}", role, attempt, text.length(), e.getMessage());
                    if (!text.isEmpty()) onDelta.accept(RESET);
                    text.setLength(0);
                    cutOff = false;
                    usage = null;
                    firstPieceMs = -1;
                    pause(attempt);
                    continue;
                }
                // Still busy after the tries: the next route not tried yet writes it, every key and model once (2026-11-23/24:
                // in Gemini's high demand one key's 3.5 answered while the other's was busy, and the turn failed after
                // trying only the other model)
                if (isTransient(e)) {
                    triedBusy.add(route);
                    String busy = route.model();
                    Route other = routes(firstWanted).stream().filter(r -> !triedBusy.contains(r) && available(r)).findFirst().orElse(null);
                    if (other != null) {
                        log.info("Gemini {} still busy on {} after {} tries, moving to {}", role, route, attempt, other);
                        if (!text.isEmpty()) onDelta.accept(RESET);
                        if (!other.model().equals(busy)) {
                            onDelta.accept(NOTICE + MODELS.get(busy) + " is busy right now, so " + MODELS.get(other.model()) + " is writing instead.");
                        }
                        text.setLength(0);
                        cutOff = false;
                        usage = null;
                        firstPieceMs = -1;
                        route = other;
                        wanted = other.model();
                        attempt = 0;
                        continue;
                    }
                }
                log.warn("Gemini {} stream failed: {}", role, e.getMessage());
                throw failure(e);
            }
        }
        long totalMs = (System.nanoTime() - started) / 1_000_000;
        log.info("Gemini {} stream ({}): first words after {} ms, finished after {} ms", role, route, firstPieceMs, totalMs);
        if (usage != null) record(role, route.model(), usage, totalMs);
        if (text.toString().isBlank()) throw unavailable("The narrator returned nothing. Try again.");
        capture(role, route.model(), system, conversation, null, text.toString());
        return new Streamed(text.toString().trim(), cutOff, route.model());
    }

    /** A JSON object matching schema (a JSON Schema as nested maps), read into type. */
    public <T> T json(String preferred, String role, String system, String user, Map<String, Object> schema, Class<T> type,
                      int maxOutputTokens) {
        GenerateContentConfig config = base(preferred, system, maxOutputTokens)
                .responseMimeType("application/json")
                .responseJsonSchema(schema)
                .build();
        // A JSON helper (tags, records, suggestions) reads the same on either model, so a busy one is swapped at once
        String out = call(preferred, role, List.of(new Turn("user", user)), config, true).text();
        capture(role, normalModel(preferred), system, List.of(new Turn("user", user)), schema, out);
        try {
            return GameDefs.read(out, type);
        } catch (RuntimeException e) {
            log.warn("Gemini {} returned JSON that didn't parse: {}", role, e.getMessage());
            throw unavailable("The AI's reply was unreadable. Try again.");
        }
    }

    private GenerateContentConfig.Builder base(String preferred, String system, int maxOutputTokens) {
        GenerateContentConfig.Builder builder = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(system)))
                .maxOutputTokens(maxOutputTokens);
        if (thinksByDefault(normalModel(preferred))) {
            // The Flash models think first by default, billed as output and counted against the cap: in the model comparison
            // (2026-11-24) the cast setup ran out of room mid-JSON every turn. Minimal thinking is accepted by every model.
            builder.thinkingConfig(ThinkingConfig.builder().thinkingLevel(com.google.genai.types.ThinkingLevel.Known.MINIMAL));
        } else if (thinkingBudget != null && thinkingBudget >= 0) {
            builder.thinkingConfig(ThinkingConfig.builder().thinkingBudget(thinkingBudget));
        }
        return builder;
    }

    /** The Flash models (not Flash-Lite) think before they answer unless told not to. */
    static boolean thinksByDefault(String model) {
        return model != null && model.contains("flash") && !model.contains("flash-lite");
    }

    private static List<Content> contents(List<Turn> conversation) {
        return conversation.stream()
                .map(t -> Content.builder().role(t.role()).parts(Part.fromText(t.text())).build())
                .toList();
    }

    /**
     * switchWhenBusy: on a busy (503) model, try the other model next instead of the same one again. A busy Gemini model
     * can take a minute or more to answer each time (a scene picture's tags took 179s and 232s on 2026-11-19).
     */
    private GenerateContentResponse call(String preferred, String role, List<Turn> conversation, GenerateContentConfig config,
                                         boolean switchWhenBusy) {
        List<Content> contents = contents(conversation);
        long started = System.nanoTime();
        GenerateContentResponse response;
        String wanted = normalModel(preferred);
        final String firstWanted = wanted;
        java.util.Set<Route> triedBusy = new java.util.HashSet<>();
        Route route = pick(wanted);
        for (int attempt = 1; ; attempt++) {
            sent(route);
            try {
                response = client(route.key()).models.generateContent(route.model(), contents, config);
                break;
            } catch (BusinessException e) {
                throw e;
            } catch (RuntimeException e) {
                if (isQuota(e)) {
                    route = onQuota(route, wanted, e);
                    attempt = 0;
                    continue;
                }
                if (attempt < RETRIES && isTransient(e)) {
                    // A busy model is busy on every key: the other model
                    String model = route.model();
                    Route other = switchWhenBusy ? routes(wanted).stream().filter(r -> !r.model().equals(model) && available(r))
                            .findFirst().orElse(null) : null;
                    if (other != null) {
                        log.info("Gemini {} busy on {} (attempt {}), trying {}: {}", role, route, attempt, other, e.getMessage());
                        route = other;
                        continue;
                    }
                    log.info("Gemini {} busy (attempt {}), retrying: {}", role, attempt, e.getMessage());
                    pause(attempt);
                    continue;
                }
                // Still busy after the tries: every key and model once more before giving up (story 36, 2026-11-24: the
                // cast setup failed in Gemini's high demand)
                if (isTransient(e)) {
                    triedBusy.add(route);
                    Route next = routes(firstWanted).stream().filter(r -> !triedBusy.contains(r) && available(r)).findFirst().orElse(null);
                    if (next != null) {
                        log.info("Gemini {} still busy on {}, trying {}: {}", role, route, next, e.getMessage());
                        route = next;
                        attempt = 0;
                        pause(1);
                        continue;
                    }
                }
                log.warn("Gemini {} call failed: {}", role, e.getMessage());
                throw failure(e);
            }
        }
        long durationMs = (System.nanoTime() - started) / 1_000_000;
        String used = route.model();
        response.usageMetadata().ifPresent(u -> record(role, used, u, durationMs));
        return response;
    }

    // ----- Choosing a model when quota runs out -----

    /** Every route for a story on this model, in the order they are tried: this model on each key, then the other models. */
    List<Route> routes(String wanted) {
        List<String> models = new ArrayList<>();
        models.add(wanted);
        for (String m : FALLBACKS) if (!m.equals(wanted)) models.add(m);
        List<Route> out = new ArrayList<>();
        int keys = Math.max(1, apiKeys.size());
        for (String m : models) for (int k = 0; k < keys; k++) out.add(new Route(m, k));
        return out;
    }

    /** The first route for this model whose quota isn't known to be used up. Throws if none has any. */
    Route pick(String wanted) {
        for (Route r : routes(wanted)) if (available(r)) return r;
        throw outOfQuota();
    }

    /** Marks the route as out of quota and returns the next one to try, or throws if none is left. */
    Route onQuota(Route route, String wanted, RuntimeException e) {
        Instant until;
        boolean daily;
        boolean credit = isCredit(e);
        if (credit) {
            // Prepaid credit ran out (402): it comes back when someone tops it up, so it is tried again now and then
            daily = true;
            until = Instant.now().plusSeconds(CREDIT_RETRY_SECONDS);
        } else {
            // Google's message doesn't say which limit it hit. If we've been calling this route fast, it's the per-minute one.
            daily = callsLastMinute(route) < BUSY_MINUTE;
            until = daily ? nextDailyReset() : Instant.now().plusSeconds(65);
        }
        blocked.put(route, new Blocked(until, daily));
        log.warn("Gemini {} out of {} until {}: {}", route, credit ? "prepaid credit" : daily ? "daily quota" : "per-minute quota",
                until, e.getMessage());
        for (Route next : routes(wanted)) {
            if (available(next)) {
                log.info("Gemini: moving from {} to {}", route, next);
                return next;
            }
        }
        throw outOfQuota();
    }

    /** How long a key whose prepaid credit ran out waits before it is tried again. */
    private static final long CREDIT_RETRY_SECONDS = 15 * 60;

    private boolean available(Route route) {
        Blocked b = blocked.get(route);
        if (b == null) return true;
        if (Instant.now().isAfter(b.until())) {
            blocked.remove(route, b);
            return true;
        }
        return false;
    }

    void sent(Route route) {
        Deque<Long> q = recent.computeIfAbsent(route, k -> new ArrayDeque<>());
        synchronized (q) {
            q.addLast(System.currentTimeMillis());
            while (q.size() > 50) q.removeFirst();
        }
    }

    private int callsLastMinute(Route route) {
        Deque<Long> q = recent.get(route);
        if (q == null) return 0;
        long since = System.currentTimeMillis() - 60_000;
        synchronized (q) {
            return (int) q.stream().filter(t -> t >= since).count();
        }
    }

    /** The free tier's daily quota resets at midnight Pacific time (4 pm in Malaysia). */
    private static Instant nextDailyReset() {
        return LocalDate.now(PACIFIC).plusDays(1).atStartOfDay(PACIFIC).toInstant();
    }

    /** Every route is out: for the day if all are out for the day, else a minute's wait will do. */
    private BusinessException outOfQuota() {
        boolean allDaily = routes(defaultModel).stream().allMatch(r -> {
            Blocked b = blocked.get(r);
            return b != null && b.daily();
        });
        if (allDaily) {
            return new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "The Gemini quota for today is used up on both models and every "
                    + "API key. It resets at midnight Pacific time (4 pm in Malaysia), or top up the AI credit.");
        }
        return new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests in the last minute. Wait a minute and try again.");
    }

    private String switchedMessage(String from, String to) {
        boolean daily = blocked.entrySet().stream().anyMatch(en -> en.getKey().model().equals(from) && en.getValue().daily());
        String why = daily ? "is out of quota for now" : "has hit its per-minute limit";
        return MODELS.get(from) + " " + why + ", so " + MODELS.get(to) + " is writing instead.";
    }

    /** Gemini's prompt count includes the cached part; thinking is billed as output. */
    private void record(String role, String model, GenerateContentResponseUsageMetadata u, long durationMs) {
        long prompt = u.promptTokenCount().orElse(0);
        long cached = u.cachedContentTokenCount().orElse(0);
        long output = u.candidatesTokenCount().orElse(0) + u.thoughtsTokenCount().orElse(0);
        usageTracker.record(role, model, Math.max(0, prompt - cached), output, cached, 0, durationMs);
    }

    private Client client(int key) {
        if (apiKeys.isEmpty()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Story mode needs a Gemini API key: set app.gemini.api-key.");
        }
        // The beta API serves preview models too (2026-11-24: "models/gemini-3-flash-preview is not found for API version
        // v1"), and every released one
        return clients.computeIfAbsent(Math.min(key, apiKeys.size() - 1), k -> Client.builder().apiKey(apiKeys.get(k))
                .httpOptions(com.google.genai.types.HttpOptions.builder().apiVersion("v1beta").build()).build());
    }

    /** Up to 3 tries in all for a busy or rate-limited model. */
    private static final int RETRIES = 3;

    /** A model's free quota (per minute or per day) is used up: retrying the same model at once won't help. */
    private static boolean isQuota(RuntimeException e) {
        return String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT).contains("quota") || isCredit(e);
    }

    /** The key's prepaid credit is used up (402 "Your prepayment credits are depleted"): another key or model may still have some. */
    private static boolean isCredit(RuntimeException e) {
        String m = String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
        return m.contains("prepayment") || m.contains("credits are depleted") || m.matches("(?s).*\\b402\\b.*");
    }

    /** What the player sees when a call fails for good. */
    private static BusinessException failure(RuntimeException e) {
        return unavailable("The narrator is unavailable right now. Try again in a moment.");
    }

    /** Google's "high demand", rate-limit and server errors pass with a short wait; a bad request or a used-up quota never does. */
    private static boolean isTransient(RuntimeException e) {
        if (isQuota(e)) return false;
        String m = String.valueOf(e.getMessage());
        return m.contains("503") || m.contains("UNAVAILABLE") || m.contains("429") || m.contains("RESOURCE_EXHAUSTED")
                || m.contains("500") || m.contains("INTERNAL") || e instanceof com.google.genai.errors.ServerException
                // A dropped connection
                || m.contains("Failed to execute HTTP request");
    }

    private static void pause(int attempt) {
        try {
            Thread.sleep(1500L * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static BusinessException unavailable(String message) {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
