package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.Mockito;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Replays captured story calls (the server's /opt/mythrift-api/captures) on other models, to tell a weak model from a
 * weak design (the model comparison, 1 Dec). STORY_REPLAY_DIR/in holds the captures; each model's answer, RUNS times,
 * goes to STORY_REPLAY_DIR/out. Spends real calls: run by hand only.
 */
@EnabledIfEnvironmentVariable(named = "STORY_REPLAY", matches = "1")
class StoryReplayLiveTest {

    @Test
    void replay() throws Exception {
        Path dir = Path.of(System.getenv("STORY_REPLAY_DIR"));
        List<String> models = List.of(System.getenv("STORY_REPLAY_MODELS").split(","));
        int runs = Integer.parseInt(System.getenv().getOrDefault("STORY_REPLAY_RUNS", "1"));
        Path out = Files.createDirectories(dir.resolve("out"));
        GeminiClient gemini = new GeminiClient(Mockito.mock(AiUsageTracker.class), System.getenv("GEMINI_KEY"), models.get(0), -1);
        ObjectMapper mapper = new ObjectMapper();
        List<Path> captures;
        try (var files = Files.list(dir.resolve("in"))) {
            captures = files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        for (Path p : captures) {
            JsonNode c = mapper.readTree(Files.readString(p, StandardCharsets.UTF_8));
            String role = c.get("role").asText();
            String system = c.get("system").asText();
            List<GeminiClient.Turn> conversation = new ArrayList<>();
            for (JsonNode t : c.get("conversation")) conversation.add(new GeminiClient.Turn(t.get("role").asText(), t.get("text").asText()));
            @SuppressWarnings("unchecked")
            Map<String, Object> schema = c.hasNonNull("schema") ? mapper.convertValue(c.get("schema"), Map.class) : null;
            String base = p.getFileName().toString().replace(".json", "");
            for (String model : models) {
                for (int run = 1; run <= runs; run++) {
                    String answer;
                    long started = System.nanoTime();
                    try {
                        answer = schema == null
                                ? gemini.text(model.trim(), role, system, conversation, 8192)
                                : GameDefs.write(gemini.json(model.trim(), role, system, conversation.get(0).text(), schema, Map.class, 8192));
                    } catch (RuntimeException e) {
                        answer = "FAILED: " + e.getMessage();
                    }
                    long ms = (System.nanoTime() - started) / 1_000_000;
                    Files.writeString(out.resolve(base + "__" + model.trim() + "__" + run + ".txt"), answer, StandardCharsets.UTF_8);
                    System.out.println("replayed " + base + " on " + model.trim() + " #" + run + " in " + ms + " ms");
                }
            }
        }
    }
}
