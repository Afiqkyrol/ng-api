package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MemoryUpdate;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The cultivation memory step on the real model, the rules prompt (KEEPER_CULTIVATION) against the steps prompt
 * (KEEPER_CULTIVATION_STEPS), on the same exchanges. Off unless KEEPER_LIVE=1; KEEPER_DIR holds cases.json and gets
 * results.json; GEMINI_KEY the key; KEEPER_MODEL the model. Nothing is saved to any story.
 */
@EnabledIfEnvironmentVariable(named = "KEEPER_LIVE", matches = "1")
class CultivationKeeperLiveTest {

    @SuppressWarnings("unchecked")
    private static <T> T field(String name) throws Exception {
        Field f = StoryServiceImpl.class.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(null);
    }

    @Test
    void compare() throws Exception {
        Path dir = Path.of(System.getenv("KEEPER_DIR"));
        String model = System.getenv("KEEPER_MODEL");
        ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        GeminiClient gemini = new GeminiClient(Mockito.mock(AiUsageTracker.class), System.getenv("GEMINI_KEY"), model, -1);
        Map<String, Object> schema = field("MEMORY_SCHEMA_CULT");
        int tokens = this.<Integer>field("KEEPER_TOKENS") + this.<Integer>field("CULT_TOKENS");
        String common = StoryPrompts.memoryKeeper(true) + StoryPrompts.keeperPeople(true) + StoryPrompts.KEEPER_AI_ONLY + StoryPrompts.KEEPER_CHAPTERS;
        Map<String, String> variants = new LinkedHashMap<>();
        variants.put("rules", common + StoryPrompts.KEEPER_CULTIVATION);
        variants.put("steps", common + StoryPrompts.KEEPER_CULTIVATION_STEPS);
        Map<String, Object> results = new LinkedHashMap<>();
        for (JsonNode k : json.readTree(dir.resolve("cases.json").toFile())) {
            CultState c = json.treeToValue(k.get("cultivation"), CultState.class);
            String name = k.get("name").asText();
            StringBuilder people = new StringBuilder("# People (cards)");
            for (JsonNode p : k.get("cards")) people.append("\n- ").append(p.get("name").asText()).append(": ").append(p.get("role").asText())
                    .append(". ").append(p.get("feeling").asText());
            String user = people + "\n\n# The player's character\n" + name + "\n\n# Today\n" + k.get("today").asText()
                    + Cultivation.forKeeper(c, name) + "\n\n# Newest exchange\n" + name + ": " + k.get("player").asText()
                    + "\n\nNarrator:\n" + k.get("narrator").asText();
            Map<String, Object> one = new LinkedHashMap<>();
            for (var v : variants.entrySet()) {
                try {
                    MemoryUpdate u = gemini.json(model, "keeper-trial", v.getValue(), user, schema, MemoryUpdate.class, tokens);
                    one.put(v.getKey(), u == null ? null : u.cultivation());
                } catch (RuntimeException e) {
                    one.put(v.getKey(), Map.of("error", String.valueOf(e.getMessage())));
                }
                System.out.println("KEEPER " + k.get("id").asText() + " " + v.getKey() + " done");
            }
            results.put(k.get("id").asText(), one);
        }
        json.writerWithDefaultPrettyPrinter().writeValue(dir.resolve("results.json").toFile(), results);
        System.out.println("KEEPER results: " + List.copyOf(results.keySet()));
    }
}
