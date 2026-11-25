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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Clips from Civitai's Orchestration API, in the setup the player picked after a day of paid tests (2026-11-20, the clip
 * "pov-720-48fps"): Wan 2.1 image to video at 720x720 on Civitai's own workers, 25 steps, cfg 5, with motion LoRAs on
 * explicit clips, then a second job that smooths 16fps to 48. Wan 2.2 with LoRAs sat unstarted in the queue for 40
 * minutes and more, and fal refused every LoRA. A safe clip pays in blue or green Buzz with mature output withheld; an
 * explicit one pays in yellow. About 305 Buzz for an explicit 3s clip and 365 for 5s, with the smoothing.
 */
@Component
@ConditionalOnProperty(name = "app.story.videos.provider", havingValue = "civitai")
public class CivitaiSceneVideos implements SceneVideos {

    private static final Logger log = LoggerFactory.getLogger(CivitaiSceneVideos.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String BASE = "https://orchestration.civitai.com/v2/consumer";
    private static final Set<String> DONE = Set.of("succeeded", "failed", "expired", "canceled");
    /** A 720p clip took about 7 minutes; this background wait is long so a slow one isn't paid for and then dropped. */
    private static final Duration DEADLINE = Duration.ofMinutes(40);
    /** Queue priority: high costs a little more and skips the low queue. */
    static final String PRIORITY = "high";

    /** Wan 2.1 image to video, 720p, as Civitai names it; the LoRAs below are for its 480p twin and work on it. */
    static final String I2V_720P = "urn:air:wanvideo14b_i2v_720p:checkpoint:civitai:1329096@1501344";
    /** "Wan 2.2/2.1 POV Missionary", Wan 2.1 I2V v1.1: the motion the player liked. It forces that pose, so only for it. */
    static final String POV_MISSIONARY = "urn:air:wanvideo14b_i2v_480p:lora:civitai:1331682@1623136";
    /** "WAN General NSFW model", Wan 2.1 v.014; its trigger word is "nsfwsks". */
    static final String GENERAL_NSFW = "urn:air:wanvideo14b_i2v_480p:lora:civitai:1307155@1475095";
    static final String GENERAL_TRIGGER = "nsfwsks";
    /** Wan makes 16 frames a second; the enhancement step (its own job; chained in one workflow it failed) makes it 48. */
    static final int SMOOTH_MULTIPLIER = 3;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final HttpClient noRedirects = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final String token;
    private final int size;
    private final int steps;
    private final double cfgScale;
    private final boolean smooth;

    public CivitaiSceneVideos(@Value("${app.story.images.civitai.token:}") String token,
                              @Value("${app.story.videos.civitai.size:720}") int size,
                              @Value("${app.story.videos.civitai.steps:25}") int steps,
                              @Value("${app.story.videos.civitai.cfg-scale:5}") double cfgScale,
                              @Value("${app.story.videos.civitai.smooth:true}") boolean smooth) {
        this.token = token;
        this.size = size == 480 ? 480 : 720;
        this.steps = steps;
        this.cfgScale = cfgScale;
        this.smooth = smooth;
        if (token.isBlank()) log.warn("Civitai clips: the token is missing, so clips will fail");
    }

    @Override
    public String name() {
        return "civitai wan v2.1 " + size + "p, " + steps + " steps, cfg " + cfgScale + ", pov missionary + general nsfw loras, priority "
                + PRIORITY + (smooth ? ", smoothed to " + 16 * SMOOTH_MULTIPLIER + "fps" : "");
    }

    @Override
    public Clip animate(Still still, String prompt, String negative, boolean mature, int seconds, Act act) {
        if (token.isBlank()) throw unavailable("Clips aren't set up yet.");
        String source = still.sourceUrl() != null && !still.sourceUrl().isBlank() ? still.sourceUrl() : upload(still);
        Instant deadline = Instant.now().plus(DEADLINE);
        JsonNode made = finish(submit(body(source, prompt, negative, mature, seconds, act)), deadline);
        JsonNode first = made.path("steps").path(0);
        String clipUrl = first.path("output").path("video").path("url").asString();
        if (!"succeeded".equals(made.path("status").asString()) || clipUrl.isBlank()) {
            log.warn("Civitai clip {} ended {}: {}", made.path("id").asString(), made.path("status").asString(),
                    cut(first.path("output").path("message").asString()));
            if (!first.path("output").path("video").path("blockedReason").asString().isBlank()) {
                throw unavailable("That clip came out too revealing for this scene. Try again.");
            }
            throw unavailable(DONE.contains(made.path("status").asString())
                    ? "The clip couldn't be made. Try again." : "The clip is taking too long. Try again.");
        }
        String url = clipUrl;
        if (smooth) {
            // The clip is paid for already; if only the smoothing fails, the 16fps clip is kept rather than thrown away.
            try {
                JsonNode smoothed = finish(submit(smoothing(clipUrl, mature)), deadline);
                String smoothUrl = smoothed.path("steps").path(0).path("output").path("video").path("url").asString();
                if ("succeeded".equals(smoothed.path("status").asString()) && !smoothUrl.isBlank()) url = smoothUrl;
                else log.warn("Civitai clip {}: smoothing {}, keeping the 16fps clip", made.path("id").asString(), smoothed.path("status").asString());
            } catch (BusinessException e) {
                log.warn("Civitai clip {}: smoothing failed ({}), keeping the 16fps clip", made.path("id").asString(), e.getMessage());
            }
        }
        return download(url);
    }

    private JsonNode submit(Map<String, Object> body) {
        return send(HttpRequest.newBuilder(URI.create(BASE + "/workflows?wait=30"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))));
    }

    private JsonNode finish(JsonNode workflow, Instant deadline) {
        while (!DONE.contains(workflow.path("status").asString()) && Instant.now().isBefore(deadline)) {
            workflow = send(HttpRequest.newBuilder(URI.create(BASE + "/workflows/" + workflow.path("id").asString() + "?wait=60"))
                    .timeout(Duration.ofSeconds(90)).GET());
        }
        return workflow;
    }

    /** The motion LoRAs for what the picture shows: none on a safe clip. */
    static List<Map<String, Object>> loras(boolean mature, Act act) {
        if (!mature) return List.of();
        if (act == Act.POV_MISSIONARY) {
            return List.of(Map.of("air", POV_MISSIONARY, "strength", 1.0), Map.of("air", GENERAL_NSFW, "strength", 0.6));
        }
        return List.of(Map.of("air", GENERAL_NSFW, "strength", act == Act.OTHER_SEX ? 0.8 : 0.6));
    }

    /** seconds: 3 or 5, as the player picked; anything else gets 5. */
    Map<String, Object> body(String source, String prompt, String negative, boolean mature, int seconds, Act act) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("engine", "wan");
        input.put("version", "v2.1");
        input.put("provider", "civitai");
        if (size == 720) input.put("diffusionModel", I2V_720P);
        input.put("prompt", mature ? GENERAL_TRIGGER + ". " + prompt : prompt);
        input.put("negativePrompt", negative);
        input.put("images", List.of(source));
        input.put("width", size);
        input.put("height", size);
        input.put("duration", seconds == 3 ? 3 : 5);
        input.put("fps", 16);
        input.put("steps", steps);
        input.put("cfgScale", cfgScale);
        input.put("loras", loras(mature, act));
        return workflow(Map.of("$type", "videoGen", "priority", PRIORITY, "input", input), mature);
    }

    /** The second job: the finished clip, smoothed from 16 to 48 frames a second (about 100 Buzz). */
    Map<String, Object> smoothing(String clipUrl, boolean mature) {
        return workflow(Map.of("$type", "videoEnhancement", "priority", PRIORITY, "input",
                Map.of("sourceUrl", clipUrl, "interpolation", Map.of("multiplier", SMOOTH_MULTIPLIER))), mature);
    }

    private static Map<String, Object> workflow(Map<String, Object> step, boolean mature) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("steps", List.of(step));
        body.put("allowMatureContent", mature);
        body.put("currencies", mature ? List.of("yellow") : List.of("blue", "green", "yellow"));
        body.put("upgradeMode", "manual");
        body.put("tags", List.of("mythrift-story"));
        return body;
    }

    /** A picture with no Civitai url (a test card, or made before urls were kept) is uploaded to get one. */
    private String upload(Still still) {
        String type = still.contentType() == null || !still.contentType().startsWith("image/") || still.contentType().contains("svg")
                ? null : still.contentType();
        if (type == null) throw unavailable("Only a real scene picture can be animated. Picture this scene again first.");
        JsonNode blob = send(HttpRequest.newBuilder(URI.create(BASE + "/blobs")).timeout(Duration.ofSeconds(60))
                .header("Content-Type", type).POST(HttpRequest.BodyPublishers.ofByteArray(still.data())));
        String url = blob.path("url").asString();
        if (url.isBlank()) {
            log.warn("Civitai upload returned no url: {}", cut(blob.toString()));
            throw unavailable("The picture couldn't be sent to make the clip. Try again.");
        }
        return url;
    }

    private JsonNode send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = http.send(request.header("Authorization", "Bearer " + token).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.warn("Civitai answered {}: {}", response.statusCode(), cut(response.body()));
                // Civitai says so with a 400 and "insufficientBuzz" in the body (2026-11-20), not only 402/403
                throw unavailable(response.statusCode() == 402 || response.statusCode() == 403
                        || (response.body() != null && response.body().contains("insufficientBuzz"))
                        ? "Not enough Buzz on the Civitai account to make this clip."
                        : "The clip service refused the request. Try again.");
            }
            return JSON.readTree(response.body());
        } catch (IOException e) {
            log.warn("Civitai clip request failed: {}", e.toString());
            throw unavailable("Can't reach the clip service. Try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("The clip was interrupted.");
        }
    }

    /**
     * The clip's bytes; a clip rated above what was allowed redirects to a blurred copy, which is refused. Civitai's file
     * server dropped downloads halfway on 2026-11-20 (an mp4 with no index, unplayable), so a cut-off file is fetched again.
     */
    private Clip download(String url) {
        try {
            HttpResponse<Void> hop = noRedirects.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build(),
                    HttpResponse.BodyHandlers.discarding());
            if (CivitaiSceneImages.isBlurred(hop.headers().firstValue("location").orElse(""))) {
                throw unavailable("That clip came out too revealing for this scene. Try again.");
            }
            for (int attempt = 1; attempt <= 4; attempt++) {
                try {
                    HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(240)).GET().build(),
                            HttpResponse.BodyHandlers.ofByteArray());
                    if (response.statusCode() >= 400) throw unavailable("The clip couldn't be fetched. Try again.");
                    if (complete(response.body())) {
                        String type = response.headers().firstValue("Content-Type").orElse("video/mp4").split(";")[0].trim();
                        return new Clip(type.startsWith("video/") ? type : "video/mp4", response.body());
                    }
                    log.warn("Civitai clip download {} was cut off at {} bytes", attempt, response.body().length);
                } catch (IOException e) {
                    log.warn("Civitai clip download {} failed: {}", attempt, e.toString());
                }
                Thread.sleep(5000L * attempt);
            }
            throw unavailable("The clip couldn't be fetched. Try again.");
        } catch (IOException e) {
            log.warn("Civitai clip download failed: {}", e.toString());
            throw unavailable("The clip couldn't be fetched. Try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("The clip was interrupted.");
        }
    }

    /** An mp4 that came down whole: it has its index ("moov" box), which a cut-off download lacks. */
    static boolean complete(byte[] mp4) {
        if (mp4 == null || mp4.length < 1000) return false;
        String head = new String(mp4, 0, Math.min(mp4.length, 64), StandardCharsets.ISO_8859_1);
        if (!head.contains("ftyp")) return true;
        return new String(mp4, StandardCharsets.ISO_8859_1).contains("moov");
    }

    private static BusinessException unavailable(String message) {
        return new BusinessException(HttpStatus.BAD_GATEWAY, message);
    }

    private static String cut(String s) {
        return s == null ? "" : s.length() <= 600 ? s : s.substring(0, 600);
    }
}
