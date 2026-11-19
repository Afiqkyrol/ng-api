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
 * Each story picks one of {@link #MODELS}. When that model's free quota runs out, the call moves to the other one: for about a
 * minute after the per-minute limit, or until the daily reset (midnight Pacific) after the daily limit.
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
        MODELS = Collections.unmodifiableMap(m);
    }

    /** Handed to onDelta, followed by a message, when a reply moves to the other model. */
    public static final String NOTICE = "\u0000notice:";

    /** Our own calls to a model in the last minute at or above this mean a quota error was the per-minute limit. */
    private static final int BUSY_MINUTE = 10;
    private static final ZoneId PACIFIC = ZoneId.of("America/Los_Angeles");

    private final AiUsageTracker usageTracker;
    private final String apiKey;
    private final String defaultModel;
    private final Integer thinkingBudget;
    private volatile Client client;
    /** A model whose quota ran out, and when it can be tried again. */
    private final Map<String, Blocked> blocked = new ConcurrentHashMap<>();
    /** When each model was last called, to tell the per-minute limit from the daily one. */
    private final Map<String, Deque<Long>> recent = new ConcurrentHashMap<>();

    private record Blocked(Instant until, boolean daily) {
    }

    public GeminiClient(AiUsageTracker usageTracker, @Value("${app.gemini.api-key:}") String apiKey,
                        @Value("${app.gemini.model.story:gemini-3.5-flash-lite}") String model,
                        @Value("${app.gemini.thinking-budget:0}") Integer thinkingBudget) {
        this.usageTracker = usageTracker;
        this.apiKey = apiKey;
        this.defaultModel = MODELS.containsKey(model) ? model : MODELS.keySet().iterator().next();
        this.thinkingBudget = thinkingBudget;
        log.info("Gemini story model {} (fallback {}): API key {}", defaultModel, others(defaultModel),
                apiKey == null || apiKey.isBlank() ? "missing" : "configured");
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
        GenerateContentConfig config = base(system, maxOutputTokens).build();
        String out = call(preferred, role, conversation, config, false).text();
        if (out == null || out.isBlank()) throw unavailable("The narrator returned nothing. Try again.");
        return out.trim();
    }

    /** Handed to onDelta when a reply is restarted after an interruption: the words shown so far should be cleared. */
    public static final String RESET = "\u0000reset";

    /** A streamed reply: the full text, and whether it stopped at the length cap (so it can be continued). */
    public record Streamed(String text, boolean cutOff, String model) {
    }

    /** Free text, handed to onDelta piece by piece as Gemini writes it. */
    public Streamed stream(String preferred, String role, String system, List<Turn> conversation, int maxOutputTokens,
                           Consumer<String> onDelta) {
        GenerateContentConfig config = base(system, maxOutputTokens).build();
        List<Content> contents = contents(conversation);
        long started = System.nanoTime();
        StringBuilder text = new StringBuilder();
        boolean cutOff = false;
        GenerateContentResponseUsageMetadata usage = null;
        long firstPieceMs = -1;
        String wanted = normalModel(preferred);
        String model = pick(wanted);
        if (!model.equals(wanted)) onDelta.accept(NOTICE + switchedMessage(wanted, model));
        for (int attempt = 1; ; attempt++) {
            sent(model);
            try (ResponseStream<GenerateContentResponse> stream = client().models.generateContentStream(model, contents, config)) {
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
                    String next = onQuota(model, e);
                    if (!text.isEmpty()) onDelta.accept(RESET);
                    onDelta.accept(NOTICE + switchedMessage(model, next));
                    text.setLength(0);
                    cutOff = false;
                    usage = null;
                    firstPieceMs = -1;
                    model = next;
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
                log.warn("Gemini {} stream failed: {}", role, e.getMessage());
                throw failure(e);
            }
        }
        long totalMs = (System.nanoTime() - started) / 1_000_000;
        log.info("Gemini {} stream ({}): first words after {} ms, finished after {} ms", role, model, firstPieceMs, totalMs);
        if (usage != null) record(role, model, usage, totalMs);
        if (text.toString().isBlank()) throw unavailable("The narrator returned nothing. Try again.");
        return new Streamed(text.toString().trim(), cutOff, model);
    }

    /** A JSON object matching schema (a JSON Schema as nested maps), read into type. */
    public <T> T json(String preferred, String role, String system, String user, Map<String, Object> schema, Class<T> type,
                      int maxOutputTokens) {
        GenerateContentConfig config = base(system, maxOutputTokens)
                .responseMimeType("application/json")
                .responseJsonSchema(schema)
                .build();
        // A JSON helper (tags, records, suggestions) reads the same on either model, so a busy one is swapped at once
        String out = call(preferred, role, List.of(new Turn("user", user)), config, true).text();
        try {
            return GameDefs.read(out, type);
        } catch (RuntimeException e) {
            log.warn("Gemini {} returned JSON that didn't parse: {}", role, e.getMessage());
            throw unavailable("The AI's reply was unreadable. Try again.");
        }
    }

    private GenerateContentConfig.Builder base(String system, int maxOutputTokens) {
        GenerateContentConfig.Builder builder = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(system)))
                .maxOutputTokens(maxOutputTokens);
        if (thinkingBudget != null && thinkingBudget >= 0) builder.thinkingConfig(ThinkingConfig.builder().thinkingBudget(thinkingBudget));
        return builder;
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
        String model = pick(normalModel(preferred));
        for (int attempt = 1; ; attempt++) {
            sent(model);
            try {
                response = client().models.generateContent(model, contents, config);
                break;
            } catch (BusinessException e) {
                throw e;
            } catch (RuntimeException e) {
                if (isQuota(e)) {
                    model = onQuota(model, e);
                    attempt = 0;
                    continue;
                }
                if (attempt < RETRIES && isTransient(e)) {
                    String other = switchWhenBusy ? others(model).stream().filter(this::available).findFirst().orElse(null) : null;
                    if (other != null) {
                        log.info("Gemini {} busy on {} (attempt {}), trying {}: {}", role, model, attempt, other, e.getMessage());
                        model = other;
                        continue;
                    }
                    log.info("Gemini {} busy (attempt {}), retrying: {}", role, attempt, e.getMessage());
                    pause(attempt);
                    continue;
                }
                log.warn("Gemini {} call failed: {}", role, e.getMessage());
                throw failure(e);
            }
        }
        long durationMs = (System.nanoTime() - started) / 1_000_000;
        String used = model;
        response.usageMetadata().ifPresent(u -> record(role, used, u, durationMs));
        return response;
    }

    // ----- Choosing a model when quota runs out -----

    /** The wanted model if its quota isn't known to be used up, else another that has some. Throws if none has. */
    private String pick(String wanted) {
        if (available(wanted)) return wanted;
        for (String other : others(wanted)) if (available(other)) return other;
        throw outOfQuota();
    }

    /** Marks model as out of quota and returns the next model to try, or throws if none is left. */
    private String onQuota(String model, RuntimeException e) {
        // Google's message doesn't say which limit it hit. If we've been calling this model fast, it's the per-minute one.
        boolean daily = callsLastMinute(model) < BUSY_MINUTE;
        Instant until = daily ? nextDailyReset() : Instant.now().plusSeconds(65);
        blocked.put(model, new Blocked(until, daily));
        log.warn("Gemini {} out of {} quota until {}: {}", model, daily ? "daily" : "per-minute", until, e.getMessage());
        for (String other : others(model)) {
            if (available(other)) {
                log.info("Gemini: moving from {} to {}", model, other);
                return other;
            }
        }
        throw outOfQuota();
    }

    private boolean available(String model) {
        Blocked b = blocked.get(model);
        if (b == null) return true;
        if (Instant.now().isAfter(b.until())) {
            blocked.remove(model, b);
            return true;
        }
        return false;
    }

    private static List<String> others(String model) {
        List<String> out = new ArrayList<>(MODELS.keySet());
        out.remove(model);
        return out;
    }

    private void sent(String model) {
        Deque<Long> q = recent.computeIfAbsent(model, k -> new ArrayDeque<>());
        synchronized (q) {
            q.addLast(System.currentTimeMillis());
            while (q.size() > 50) q.removeFirst();
        }
    }

    private int callsLastMinute(String model) {
        Deque<Long> q = recent.get(model);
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

    /** Every model is out: for the day if all are out for the day, else a minute's wait will do. */
    private BusinessException outOfQuota() {
        boolean allDaily = MODELS.keySet().stream().allMatch(m -> {
            Blocked b = blocked.get(m);
            return b != null && b.daily();
        });
        if (allDaily) {
            return new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "The free Gemini quota for today is used up on both models. "
                    + "It resets at midnight Pacific time (4 pm in Malaysia), or use a paid API key.");
        }
        return new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests in the last minute. Wait a minute and try again.");
    }

    private String switchedMessage(String from, String to) {
        Blocked b = blocked.get(from);
        String why = b != null && b.daily() ? "is out of free quota for today" : "has hit its per-minute limit";
        return MODELS.get(from) + " " + why + ", so " + MODELS.get(to) + " is writing instead.";
    }

    /** Gemini's prompt count includes the cached part; thinking is billed as output. */
    private void record(String role, String model, GenerateContentResponseUsageMetadata u, long durationMs) {
        long prompt = u.promptTokenCount().orElse(0);
        long cached = u.cachedContentTokenCount().orElse(0);
        long output = u.candidatesTokenCount().orElse(0) + u.thoughtsTokenCount().orElse(0);
        usageTracker.record(role, model, Math.max(0, prompt - cached), output, cached, 0, durationMs);
    }

    private Client client() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Story mode needs a Gemini API key: set app.gemini.api-key.");
        }
        Client c = client;
        if (c == null) {
            synchronized (this) {
                if (client == null) client = Client.builder().apiKey(apiKey).build();
                c = client;
            }
        }
        return c;
    }

    /** Up to 3 tries in all for a busy or rate-limited model. */
    private static final int RETRIES = 3;

    /** A model's free quota (per minute or per day) is used up: retrying the same model at once won't help. */
    private static boolean isQuota(RuntimeException e) {
        return String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT).contains("quota");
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
