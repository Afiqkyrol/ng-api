package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.core.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scene pictures from Civitai's Orchestration API, with the checkpoint the player picked on Civitai. A safe picture is
 * paid in blue or green Buzz and has any mature output withheld; an explicit one (adults only, decided by
 * StoryPictureServiceImpl) allows mature content, which only yellow Buzz can pay for.
 */
@Component
@ConditionalOnProperty(name = "app.story.images.provider", havingValue = "civitai")
public class CivitaiSceneImages implements SceneImages {

    private static final Logger log = LoggerFactory.getLogger(CivitaiSceneImages.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String BASE = "https://orchestration.civitai.com/v2/consumer/workflows";
    private static final Set<String> DONE = Set.of("succeeded", "failed", "expired", "canceled");
    /** The whole request has to finish inside Cloudflare's 100 seconds, with the tag writer's few seconds before it. */
    private static final Duration DEADLINE = Duration.ofSeconds(75);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final HttpClient noRedirects = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final String token;
    private final String engine;
    private final String ecosystem;
    private final String checkpoint;
    private final String lora;
    private final double loraStrength;
    private final int steps;
    private final double cfgScale;
    private final String sampleMethod;
    private final String schedule;
    private final int clipSkip;
    private final int size;

    public CivitaiSceneImages(@Value("${app.story.images.civitai.token:}") String token,
                              @Value("${app.story.images.civitai.engine:sdcpp}") String engine,
                              @Value("${app.story.images.civitai.ecosystem:sdxl}") String ecosystem,
                              @Value("${app.story.images.civitai.checkpoint:}") String checkpoint,
                              @Value("${app.story.images.civitai.lora:}") String lora,
                              @Value("${app.story.images.civitai.lora-strength:1.2}") double loraStrength,
                              @Value("${app.story.images.civitai.steps:30}") int steps,
                              @Value("${app.story.images.civitai.cfg-scale:7}") double cfgScale,
                              @Value("${app.story.images.civitai.sample-method:euler_a}") String sampleMethod,
                              @Value("${app.story.images.civitai.schedule:simple}") String schedule,
                              @Value("${app.story.images.civitai.clip-skip:2}") int clipSkip,
                              @Value("${app.story.images.civitai.size:1024}") int size) {
        this.token = token;
        this.engine = engine;
        this.ecosystem = ecosystem;
        this.checkpoint = checkpoint;
        this.lora = lora;
        this.loraStrength = loraStrength;
        this.steps = steps;
        this.cfgScale = cfgScale;
        this.sampleMethod = sampleMethod;
        this.schedule = schedule;
        this.clipSkip = clipSkip;
        this.size = size;
        if (token.isBlank() || checkpoint.isBlank()) log.warn("Civitai pictures: the token or checkpoint is missing, so pictures will fail");
    }

    @Override
    public String name() {
        return "civitai " + checkpoint + (lora.isBlank() ? "" : " + " + lora + " @" + loraStrength);
    }

    @Override
    public Picture draw(String positive, String negative, boolean mature) {
        return draw(positive, negative, mature, Map.of());
    }

    @Override
    public Picture draw(String positive, String negative, boolean mature, Map<String, Double> loras) {
        if (token.isBlank() || checkpoint.isBlank()) throw unavailable("Pictures aren't set up yet.");
        Instant deadline = Instant.now().plus(DEADLINE);
        JsonNode workflow = send(HttpRequest.newBuilder(URI.create(BASE + "?wait=60"))
                .timeout(Duration.ofSeconds(70))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body(positive, negative, mature, loras)))));
        while (!DONE.contains(workflow.path("status").asString()) && Instant.now().isBefore(deadline)) {
            long left = Math.max(1, Duration.between(Instant.now(), deadline).toSeconds());
            workflow = send(HttpRequest.newBuilder(URI.create(BASE + "/" + workflow.path("id").asString() + "?wait=" + Math.min(30, left)))
                    .timeout(Duration.ofSeconds(Math.min(30, left) + 10)).GET());
        }
        String status = workflow.path("status").asString();
        if (!"succeeded".equals(status)) {
            log.warn("Civitai picture {} ended {}", workflow.path("id").asString(), status);
            throw unavailable(DONE.contains(status) ? "The picture couldn't be drawn. Try again." : "The picture is taking too long. Try again.");
        }
        JsonNode image = workflow.path("steps").path(0).path("output").path("images").path(0);
        String url = image.path("url").asString();
        // A safe request whose picture came out mature gets it withheld, with no url
        if (url.isBlank()) throw unavailable("That picture came out too explicit for this scene. Try again.");
        return download(url);
    }

    /** The workflow for one picture. */
    protected Map<String, Object> body(String positive, String negative, boolean mature) {
        return body(positive, negative, mature, Map.of());
    }

    /** loras: the story's own, added to the configured one. */
    protected Map<String, Object> body(String positive, String negative, boolean mature, Map<String, Double> loras) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("engine", engine);
        input.put("ecosystem", ecosystem);
        input.put("operation", "createImage");
        input.put("model", checkpoint);
        input.put("prompt", positive);
        input.put("negativePrompt", negative);
        input.put("width", size);
        input.put("height", size);
        input.put("steps", steps);
        input.put("cfgScale", cfgScale);
        input.put("sampleMethod", sampleMethod);
        input.put("schedule", schedule);
        // Anime checkpoints are trained for CLIP skip 2; civitai.red's generator uses it, and without it the style drifts
        if (clipSkip > 0) input.put("clipSkip", clipSkip);
        input.put("quantity", 1);
        Map<String, Double> all = new LinkedHashMap<>();
        if (!lora.isBlank()) all.put(lora, loraStrength);
        if (loras != null) all.putAll(loras);
        if (!all.isEmpty()) input.put("loras", all);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("steps", List.of(Map.of("$type", "imageGen", "input", input)));
        body.put("allowMatureContent", mature);
        // Safe pictures spend the free Blue Buzz (or Green) first, then Yellow when those run out (the player, 2026-11-25:
        // Yellow is for safe and explicit pictures alike)
        body.put("currencies", mature ? List.of("yellow") : List.of("blue", "green", "yellow"));
        // A safe picture that comes out mature is withheld instead of charged in yellow
        body.put("upgradeMode", mature ? "automatic" : "manual");
        body.put("tags", List.of("mythrift-story"));
        return body;
    }

    /**
     * What to tell the player when Civitai refuses. "budgetExceeded" (402, 2026-11-26) is the API key's own spending limit,
     * not the account's Buzz: the account had 1.7k. "insufficientBuzz" comes with a 400 (2026-11-20) as well as 402/403.
     */
    static String refusal(int status, String body, String doThis, String service) {
        String b = body == null ? "" : body;
        if (b.contains("budgetExceeded")) {
            return "The Civitai API key's spending limit is reached, so it can't " + doThis + ". Raise or reset the key's "
                    + "budget in Civitai's API key settings.";
        }
        if (status == 402 || status == 403 || b.contains("insufficientBuzz")) {
            return "Not enough Buzz on the Civitai account to " + doThis + ".";
        }
        return "The " + service + " service refused the request. Try again.";
    }

    private JsonNode send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = http.send(request.header("Authorization", "Bearer " + token).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.warn("Civitai answered {}: {}", response.statusCode(), cut(response.body()));
                throw unavailable(refusal(response.statusCode(), response.body(), "draw this picture", "picture"));
            }
            return JSON.readTree(response.body());
        } catch (IOException e) {
            log.warn("Civitai request failed: {}", e.toString());
            throw unavailable("Can't reach the picture service. Try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("The picture was interrupted.");
        }
    }

    /**
     * The picture's bytes. Its url is signed and redirects to the file; a picture rated above what the request allowed
     * redirects to a blurred copy instead, which is refused here rather than saved.
     */
    private Picture download(String url) {
        // The picture is made and paid for by now: a slow file host (Campus Days, 2026-11-27: three of six downloads timed
        // out at 30 s, then took 2 s) gets more time and two more tries instead of losing it
        for (int attempt = 1; ; attempt++) {
            try {
                return downloadOnce(url);
            } catch (IOException e) {
                log.warn("Civitai picture download failed (try {} of {}): {}", attempt, DOWNLOAD_TRIES, e.toString());
                if (attempt >= DOWNLOAD_TRIES) throw unavailable("The picture couldn't be fetched. Try again.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw unavailable("The picture was interrupted.");
            }
        }
    }

    private static final int DOWNLOAD_TRIES = 3;
    private static final Duration DOWNLOAD_WAIT = Duration.ofSeconds(60);

    private Picture downloadOnce(String url) throws IOException, InterruptedException {
        {
            HttpResponse<Void> hop = noRedirects.send(HttpRequest.newBuilder(URI.create(url)).timeout(DOWNLOAD_WAIT).GET().build(),
                    HttpResponse.BodyHandlers.discarding());
            String location = hop.headers().firstValue("location").orElse("");
            if (isBlurred(location)) {
                log.info("Civitai blurred a picture rated {}", hop.headers().firstValue("x-nsfw-level").orElse("?"));
                throw unavailable("That picture came out too revealing for this scene. Try again.");
            }
            HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(DOWNLOAD_WAIT).GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                response = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(DOWNLOAD_WAIT)
                        .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            }
            if (response.statusCode() >= 400) throw unavailable("The picture couldn't be fetched. Try again.");
            String type = response.headers().firstValue("Content-Type").orElse("image/jpeg");
            if (!type.startsWith("image/")) type = "image/jpeg";
            return new Picture(type.split(";")[0].trim(), response.body(), url);
        }
    }

    /**
     * Whether a blob redirect points at a blurred copy. Its path ends in a signed token whose first part is base64 JSON,
     * e.g. {"BlobId":"…","ShouldBlur":true,…}.
     */
    public static boolean isBlurred(String location) {
        String path = location.split("[?]")[0];
        String last = java.net.URLDecoder.decode(path.substring(path.lastIndexOf('/') + 1), StandardCharsets.UTF_8);
        int dot = last.indexOf('.');
        if (dot <= 0) return false;
        try {
            String claims = new String(Base64.getUrlDecoder().decode(last.substring(0, dot).replace('+', '-').replace('/', '_')),
                    StandardCharsets.UTF_8);
            return JSON.readTree(claims).path("ShouldBlur").asBoolean(false);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static BusinessException unavailable(String message) {
        return new BusinessException(HttpStatus.BAD_GATEWAY, message);
    }

    private static String cut(String s) {
        return s == null ? "" : s.length() <= 500 ? s : s.substring(0, 500);
    }
}
