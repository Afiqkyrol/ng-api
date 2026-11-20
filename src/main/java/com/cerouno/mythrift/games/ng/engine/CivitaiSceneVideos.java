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
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Clips from Civitai's Orchestration API: Wan 2.2 image to video on Civitai's own servers (the "comfy" provider, which
 * civitai.red lets show mature content), as its site sends it (src/server/services/orchestrator/form-graph/wan.handler.ts
 * in github.com/civitai/civitai). The picture starts the clip: its Civitai url when it has one, else it is uploaded. A
 * safe clip pays in blue or green Buzz with mature output withheld; an explicit one pays in yellow.
 */
@Component
@ConditionalOnProperty(name = "app.story.videos.provider", havingValue = "civitai")
public class CivitaiSceneVideos implements SceneVideos {

    private static final Logger log = LoggerFactory.getLogger(CivitaiSceneVideos.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String BASE = "https://orchestration.civitai.com/v2/consumer";
    private static final Set<String> DONE = Set.of("succeeded", "failed", "expired", "canceled");
    /** A five-second clip usually takes a few minutes; this runs in the background, so it can wait. */
    private static final Duration DEADLINE = Duration.ofMinutes(12);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final HttpClient noRedirects = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final String token;
    private final int size;
    private final int seconds;
    private final int steps;
    private final double cfgScale;
    private final double shift;
    private final boolean smooth;

    public CivitaiSceneVideos(@Value("${app.story.images.civitai.token:}") String token,
                              @Value("${app.story.videos.civitai.size:480}") int size,
                              @Value("${app.story.videos.civitai.seconds:5}") int seconds,
                              @Value("${app.story.videos.civitai.steps:20}") int steps,
                              @Value("${app.story.videos.civitai.cfg-scale:3.5}") double cfgScale,
                              @Value("${app.story.videos.civitai.shift:8}") double shift,
                              @Value("${app.story.videos.civitai.smooth:false}") boolean smooth) {
        this.token = token;
        this.size = size == 720 ? 720 : 480;
        this.seconds = seconds == 3 ? 3 : 5;
        this.steps = steps;
        this.cfgScale = cfgScale;
        this.shift = shift;
        this.smooth = smooth;
        if (token.isBlank()) log.warn("Civitai clips: the token is missing, so clips will fail");
    }

    @Override
    public String name() {
        return "civitai wan v2.2 " + size + "p " + seconds + "s" + (smooth ? " smoothed" : "");
    }

    @Override
    public Clip animate(Still still, String prompt, String negative, boolean mature, int seconds) {
        if (token.isBlank()) throw unavailable("Clips aren't set up yet.");
        String source = still.sourceUrl() != null && !still.sourceUrl().isBlank() ? still.sourceUrl() : upload(still);
        Instant deadline = Instant.now().plus(DEADLINE);
        JsonNode workflow = send(HttpRequest.newBuilder(URI.create(BASE + "/workflows?wait=30"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body(source, prompt, negative, mature, seconds)))));
        while (!DONE.contains(workflow.path("status").asString()) && Instant.now().isBefore(deadline)) {
            workflow = send(HttpRequest.newBuilder(URI.create(BASE + "/workflows/" + workflow.path("id").asString() + "?wait=60"))
                    .timeout(Duration.ofSeconds(90)).GET());
        }
        String status = workflow.path("status").asString();
        if (!"succeeded".equals(status)) {
            log.warn("Civitai clip {} ended {}", workflow.path("id").asString(), status);
            throw unavailable(DONE.contains(status) ? "The clip couldn't be made. Try again." : "The clip is taking too long. Try again.");
        }
        JsonNode steps = workflow.path("steps");
        JsonNode video = steps.path(steps.size() - 1).path("output").path("video");
        if (video.isMissingNode() || video.path("url").asString().isBlank()) video = steps.path(0).path("output").path("video");
        String url = video.path("url").asString();
        if (url.isBlank()) {
            log.warn("Civitai clip {} has no video: {}", workflow.path("id").asString(), cut(steps.toString()));
            throw unavailable(video.path("blockedReason").asString().isBlank()
                    ? "The clip couldn't be made. Try again." : "That clip came out too revealing for this scene. Try again.");
        }
        return download(url);
    }

    /** The workflow for one clip: Wan 2.2 from the picture, and a smoothing step to 24fps if asked. */
    Map<String, Object> body(String source, String prompt, String negative, boolean mature) {
        return body(source, prompt, negative, mature, seconds);
    }

    /** seconds: 3 or 5, as the player picked (about 125 or 175 Buzz on 2026-11-20); anything else gets the set length. */
    Map<String, Object> body(String source, String prompt, String negative, boolean mature, int seconds) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("engine", "wan");
        input.put("version", "v2.2");
        input.put("provider", "comfy");
        input.put("prompt", prompt);
        input.put("negativePrompt", negative);
        input.put("images", List.of(source));
        input.put("width", size);
        input.put("height", size);
        input.put("duration", seconds == 3 || seconds == 5 ? seconds : this.seconds);
        input.put("fps", 12);
        input.put("steps", steps);
        input.put("cfgScale", cfgScale);
        input.put("shift", shift);
        input.put("quantity", 1);
        input.put("loras", List.of());

        List<Map<String, Object>> stepList = new ArrayList<>();
        stepList.add(Map.of("$type", "videoGen", "input", input));
        if (smooth) {
            stepList.add(Map.of("$type", "videoInterpolation", "input", Map.of(
                    "video", Map.of("$ref", "$0", "path", "output.video.url"),
                    "interpolationFactor", 2, "model", "VFIMamba")));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("steps", stepList);
        body.put("allowMatureContent", mature);
        body.put("currencies", mature ? List.of("yellow") : List.of("blue", "green"));
        body.put("upgradeMode", mature ? "automatic" : "manual");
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

    /** The clip's bytes; a clip rated above what was allowed redirects to a blurred copy, which is refused. */
    private Clip download(String url) {
        try {
            HttpResponse<Void> hop = noRedirects.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build(),
                    HttpResponse.BodyHandlers.discarding());
            if (CivitaiSceneImages.isBlurred(hop.headers().firstValue("location").orElse(""))) {
                throw unavailable("That clip came out too revealing for this scene. Try again.");
            }
            HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(120)).GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) throw unavailable("The clip couldn't be fetched. Try again.");
            String type = response.headers().firstValue("Content-Type").orElse("video/mp4").split(";")[0].trim();
            if (!type.startsWith("video/")) type = "video/mp4";
            return new Clip(type, response.body());
        } catch (IOException e) {
            log.warn("Civitai clip download failed: {}", e.toString());
            throw unavailable("The clip couldn't be fetched. Try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("The clip was interrupted.");
        }
    }

    private static BusinessException unavailable(String message) {
        return new BusinessException(HttpStatus.BAD_GATEWAY, message);
    }

    private static String cut(String s) {
        return s == null ? "" : s.length() <= 600 ? s : s.substring(0, 600);
    }
}
