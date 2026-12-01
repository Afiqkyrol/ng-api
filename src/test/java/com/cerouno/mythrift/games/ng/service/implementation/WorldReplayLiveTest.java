package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MemoryUpdate;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.world.ChangeForm;
import com.cerouno.mythrift.games.ng.world.ChangeLines;
import com.cerouno.mythrift.games.ng.world.Compare;
import com.cerouno.mythrift.games.ng.world.World;
import com.cerouno.mythrift.games.ng.world.WorldRules;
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
 * Cultivation Life v2's phase 2 gate, on captured turns: each story capture is replayed through the whole v2 path (the
 * narrator with change lines, the memory step's smaller form on the new reply, the compare, the yes-or-no questions, the
 * rules), RUNS times, and a report of each run goes to STORY_REPLAY_DIR/v2 for judging against what should have happened.
 * A story capture is paired with the memory capture after it. Spends real calls: run by hand only (STORY_REPLAY=1).
 */
@EnabledIfEnvironmentVariable(named = "STORY_REPLAY", matches = "1")
class WorldReplayLiveTest {

    @Test
    void replayV2() throws Exception {
        Path dir = Path.of(System.getenv("STORY_REPLAY_DIR"));
        int runs = Integer.parseInt(System.getenv().getOrDefault("STORY_REPLAY_RUNS", "1"));
        Path out = Files.createDirectories(dir.resolve("v2"));
        ObjectMapper mapper = new ObjectMapper();
        GeminiClient gemini = new GeminiClient(Mockito.mock(AiUsageTracker.class), System.getenv("GEMINI_KEY"), "gemini-3-flash-preview", -1);
        List<Path> files;
        try (var f = Files.list(dir.resolve("in"))) {
            files = f.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        for (int i = 0; i < files.size(); i++) {
            Path story = files.get(i);
            if (!story.getFileName().toString().endsWith("-story.json")) continue;
            Path memory = null;
            for (int j = i + 1; j < files.size(); j++) {
                if (files.get(j).getFileName().toString().endsWith("-story-memory.json")) {
                    memory = files.get(j);
                    break;
                }
            }
            if (memory == null) continue;
            JsonNode s = mapper.readTree(Files.readString(story, StandardCharsets.UTF_8));
            JsonNode m = mapper.readTree(Files.readString(memory, StandardCharsets.UTF_8));
            String model = s.get("model").asText();
            List<GeminiClient.Turn> conversation = new ArrayList<>();
            for (JsonNode t : s.get("conversation")) conversation.add(new GeminiClient.Turn(t.get("role").asText(), t.get("text").asText()));
            String memSystem = m.get("system").asText();
            boolean swapped = memSystem.contains(StoryPrompts.KEEPER_CULTIVATION);
            memSystem = swapped ? memSystem.replace(StoryPrompts.KEEPER_CULTIVATION, StoryPrompts.KEEPER_CULTIVATION_V2 + ChangeForm.INSTRUCTION)
                    : memSystem + StoryPrompts.KEEPER_CULTIVATION_V2 + ChangeForm.INSTRUCTION;
            String memUser = m.get("conversation").get(0).get("text").asText();
            String hero = heroOf(memUser);
            String base = story.getFileName().toString().replace(".json", "");
            for (int run = 1; run <= runs; run++) {
                StringBuilder r = new StringBuilder("# " + base + " run " + run + " (" + model + ", hero " + hero + ", keeper prompt swapped: " + swapped + ")\n");
                long t0 = System.nanoTime();
                String written = gemini.text(model, "story", s.get("system").asText() + ChangeLines.INSTRUCTION, conversation, 8192);
                ChangeLines.Split split = ChangeLines.split(written);
                r.append("\n## Reply\n").append(split.visible()).append("\n\n## Narrator lines (block written: " + split.marked() + ")\n");
                split.raw().forEach(l -> r.append("- ").append(l).append('\n'));
                int cut = memUser.lastIndexOf("\n\nNarrator:\n");
                String user = (cut < 0 ? memUser : memUser.substring(0, cut + "\n\nNarrator:\n".length())) + split.visible();
                MemoryUpdate mu = gemini.json(model, "story-memory", memSystem, user, StoryServiceImpl.MEMORY_SCHEMA_V2, MemoryUpdate.class, 12000);
                List<com.cerouno.mythrift.games.ng.world.Change> mem = ChangeForm.toChanges(mu.changes());
                r.append("\n## Memory changes\n");
                if (mu.changes() != null) mu.changes().forEach(c -> r.append("- ").append(GameDefs.write(c)).append('\n'));
                r.append("\n## Memory cultivation\n").append(GameDefs.write(mu.cultivation())).append('\n');
                r.append("\n## Memory people\n").append(mu.people() == null ? "[]" : GameDefs.write(mu.people())).append('\n');
                r.append("\n## Role\n").append(mu.role()).append('\n');
                World w = World.start(hero);
                Compare.Result cmp = Compare.compare(w, split.changes(), mem);
                r.append("\n## Both\n");
                cmp.both().forEach(c -> r.append("- ").append(c.op()).append(": ").append(Compare.ask(w, c)).append('\n'));
                List<com.cerouno.mythrift.games.ng.world.Change> apply = new ArrayList<>(cmp.both());
                // R11, as production asks it: a group his role names that the world doesn't have him in
                World tried = WorldRules.applyAll(w, cmp.both(), WorldRules.Ctx.at(0, 0, "check")).world();
                List<Compare.Doubt> doubts = new ArrayList<>(cmp.doubts());
                for (var q : com.cerouno.mythrift.games.ng.world.WorldCheck.roleQuestions(tried, mu.role())) {
                    doubts.add(new Compare.Doubt(q.ifYes(), "check", "His role in the story is \"" + mu.role() + "\". " + q.ask()));
                }
                cmp = new Compare.Result(cmp.both(), doubts);
                if (!cmp.doubts().isEmpty()) {
                    Compare.Answers a = gemini.json(model, "story-ask", Compare.ASK_SYSTEM, Compare.askText(split.visible(), cmp.doubts(), whoIsWho(mu)),
                            Compare.answerSchema(), Compare.Answers.class, 1024);
                    r.append("\n## Doubts\n");
                    List<com.cerouno.mythrift.games.ng.world.Change> yes = Compare.confirmed(cmp.doubts(), a);
                    for (Compare.Doubt d : cmp.doubts()) {
                        r.append("- [").append(d.by()).append("] ").append(d.ask()).append(" → ").append(yes.contains(d.change()) ? "YES" : "no").append('\n');
                    }
                    apply.addAll(yes);
                    r.append("\n## Answers\n");
                    if (a != null && a.answers() != null) a.answers().forEach(x -> r.append("- ").append(x).append('\n'));
                }
                WorldRules.Batch b = WorldRules.applyAll(w, apply, WorldRules.Ctx.at(1, 600, "memory"));
                r.append("\n## Applied\n");
                b.lines().forEach(l -> r.append("- ").append(l).append('\n'));
                r.append("\n## Refused\n");
                b.refused().forEach(x -> r.append("- ").append(x.why()).append('\n'));
                r.append("\n## Hero moves\n").append(b.heroMoves()).append('\n');
                r.append("\n(").append((System.nanoTime() - t0) / 1_000_000).append(" ms)\n");
                Files.writeString(out.resolve(base + "__" + run + ".md"), r.toString(), StandardCharsets.UTF_8);
                System.out.println("v2 replayed " + base + " #" + run);
            }
        }
    }

    private static List<String> whoIsWho(MemoryUpdate mu) {
        List<String> out = new ArrayList<>();
        if (mu.people() == null) return out;
        for (var p : mu.people()) {
            if (p == null) continue;
            List<String> ways = new ArrayList<>();
            if (p.label() != null) ways.add(p.label());
            if (p.name() != null && !p.name().equals(p.label())) ways.add(p.name());
            if (p.looks() != null) ways.add("looks: " + p.looks());
            if (!ways.isEmpty()) out.add(String.join(", ", ways));
        }
        return out;
    }

    private static String heroOf(String memUser) {
        int i = memUser.indexOf("# The player's character\n");
        if (i < 0) return "the hero";
        String rest = memUser.substring(i + "# The player's character\n".length());
        return rest.split("\\R", 2)[0].trim();
    }

    @SuppressWarnings("unused")
    private static Map<String, Object> unused() {
        return Map.of();
    }
}
