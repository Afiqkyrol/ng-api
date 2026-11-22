package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DirectorReply;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MemoryUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The registry's prompts on the real model with a copy of story 26 (docs/games/story/01-npc-registry.md, step 7). Off
 * unless STORY_CAST_LIVE=1; STORY_CAST_DIR holds premise.txt, messages.json, rels192.json, arc192.json and model.txt,
 * GEMINI_KEY the key. Prints what each call returned; nothing is saved anywhere.
 */
@EnabledIfEnvironmentVariable(named = "STORY_CAST_LIVE", matches = "1")
class StoryCastLiveTest {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> schema(String field) throws Exception {
        Field f = StoryServiceImpl.class.getDeclaredField(field);
        f.setAccessible(true);
        return (Map<String, Object>) f.get(null);
    }

    @Test
    void schemas() throws Exception {
        String model = Files.readString(Path.of(System.getenv("STORY_CAST_DIR")).resolve("model.txt"), StandardCharsets.UTF_8).trim();
        GeminiClient gemini = new GeminiClient(Mockito.mock(AiUsageTracker.class), System.getenv("GEMINI_KEY"), model, -1);
        for (String name : List.of("SUGGESTIONS_SCHEMA", "MEMORY_SCHEMA", "SEED_SCHEMA", "ARC_SCHEMA")) {
            try {
                gemini.json(model, "probe", "Return a small valid example.", "Anything.", schema(name), Map.class, 800);
                System.out.println("SCHEMA " + name + ": OK");
            } catch (RuntimeException e) {
                System.out.println("SCHEMA " + name + ": FAILED " + e.getMessage());
            }
        }
    }

    @Test
    void story26() throws Exception {
        Path dir = Path.of(System.getenv("STORY_CAST_DIR"));
        String model = Files.readString(dir.resolve("model.txt"), StandardCharsets.UTF_8).trim();
        String premise = Files.readString(dir.resolve("premise.txt"), StandardCharsets.UTF_8).replace("\\n", "\n");
        Map<Integer, String> msg = new LinkedHashMap<>();
        List<Map<String, Object>> rows = GameDefs.read(Files.readString(dir.resolve("messages.json"), StandardCharsets.UTF_8), List.class);
        for (Map<String, Object> m : rows) {
            msg.put(((Number) m.get("seq")).intValue(), ("player".equals(m.get("role")) ? "Su Qing: " : "Narrator:\n") + m.get("content"));
        }
        GeminiClient gemini = new GeminiClient(Mockito.mock(AiUsageTracker.class), System.getenv("GEMINI_KEY"), model, -1);

        // 1. Seeding from the world
        StoryCast.SeedReply seed = gemini.json(model, "story-cast", StoryPrompts.CAST_SEED,
                "# The world\n" + premise + "\n\n# The player's character (leave out)\nSu Qing", schema("SEED_SCHEMA"),
                StoryCast.SeedReply.class, 8000);
        List<StoryCast.Card> cards = new ArrayList<>();
        long id = 1;
        for (StoryCast.SeedPerson p : seed.people()) {
            if (p == null || p.name() == null || p.name().equalsIgnoreCase("Su Qing")) continue;
            StoryCast.Card c = StoryCast.fromSeed(p, "Day 3, Month 3, Year 1");
            c.id = id++;
            cards.add(c);
        }
        System.out.println("\n===== SEEDED " + cards.size() + " CARDS");
        for (StoryCast.Card c : cards) {
            System.out.println("[" + c.id + "] " + c.name + " | " + c.role + " | " + c.level + " | months/layer " + c.monthsPerLayer
                    + " | " + c.looks + " | bonds " + c.bonds.size());
        }

        // Story 26's relationship lines before the cistern, as cards
        List<Map<String, String>> rels = GameDefs.read(Files.readString(dir.resolve("rels192.json"), StandardCharsets.UTF_8), List.class);
        for (Map<String, String> r : rels) StoryCast.fromRelationship(cards, r.get("name"), r.get("line"), 189);
        for (StoryCast.Card c : cards) if (c.id == null) c.id = id++;
        System.out.println("\n===== AFTER THE OLD RELATIONSHIP LINES");
        for (StoryCast.Card c : cards) if (c.met()) System.out.println(StoryCast.keeperLine(c));

        // 2. The memory step on the cistern exchange where he tells her his speed (seq 190/191)
        MemoryUpdate cistern = keeper(gemini, model, cards, msg.get(190) + "\n\n" + msg.get(191));
        System.out.println("\n===== MEMORY STEP, CISTERN (seq 190-191)");
        printPeople(cistern.people());
        StoryCast.applyPeople(26L, cards, cistern.people(), 191);
        for (StoryCast.Card c : cards) if (c.id == null) c.id = id++;

        // 3. The director, called for the new person
        String arc = Files.readString(dir.resolve("arc192.json"), StandardCharsets.UTF_8);
        StringBuilder people = new StringBuilder("## People (cards, by id; only you see secrets, purposes and unmet names)");
        for (StoryCast.Card c : cards) people.append("\n").append(StoryCast.directorLine(c, cards));
        StringBuilder scenes = new StringBuilder();
        for (int s = 183; s <= 191; s++) if (msg.containsKey(s)) scenes.append(msg.get(s)).append("\n\n");
        String user = "# The world (creator's prompt)\n" + premise + "\n\n# The player's character\nSu Qing\n\n# Memories\n" + people
                + "\n\n# Latest scenes\n" + scenes + "\n\n# Current secret arc\n" + arc
                + "\n\nDecide: keep, advance or replace it, and return the whole arc.\n\nYou are called now because of a new person.\n\n" + StoryCast.toDecide(cards);
        DirectorReply dir2 = gemini.json(model, "story-director", StoryPrompts.DIRECTOR + StoryPrompts.DIRECTOR_PEOPLE, user,
                schema("ARC_SCHEMA"), DirectorReply.class, 4500);
        System.out.println("\n===== DIRECTOR: strangers");
        if (dir2.strangers() != null) dir2.strangers().forEach(s -> System.out.println("  " + s));
        System.out.println("===== DIRECTOR: spread");
        if (dir2.spread() != null) dir2.spread().forEach(s -> System.out.println("  " + s));
        System.out.println("===== DIRECTOR: people");
        if (dir2.people() != null) dir2.people().forEach(s -> System.out.println("  " + s));
        List<StoryCast.Card> gone = StoryCast.applyDirector(26L, cards, dir2.strangers(), dir2.spread(), dir2.people());
        System.out.println("merged away: " + gone.stream().map(StoryCast::display).toList());

        // 4. The pavilion (seq 198-199): Bai Wanqing appears
        MemoryUpdate pavilion = keeper(gemini, model, cards, msg.get(198) + "\n\n" + msg.get(199));
        System.out.println("\n===== MEMORY STEP, PAVILION (seq 198-199)");
        System.out.println("RAW people: " + GameDefs.write(pavilion.people()));
        printPeople(pavilion.people());
        StoryCast.applyPeople(26L, cards, pavilion.people(), 199);

        // 5. What the narrator would get beside the next message (seq 200)
        System.out.println("\n===== NARRATOR, PEOPLE HERE AT seq 200");
        for (StoryCast.Card c : StoryCast.present(cards, 199, "")) System.out.println(StoryCast.hereCard(c, cards, "Su Qing"));
    }

    private static MemoryUpdate keeper(GeminiClient gemini, String model, List<StoryCast.Card> cards, String newest) throws Exception {
        StringBuilder user = new StringBuilder("# Memories\n## People (cards, by id)");
        for (StoryCast.Card c : cards) user.append("\n").append(StoryCast.keeperLine(c));
        user.append("\n\n## Status\nRank: 3rd layer of Qi Condensation\n\n# The player's character\nSu Qing\n\n# Today\nDay 25, Month 3, Year 1\n\n# Newest exchange\n").append(newest);
        return gemini.json(model, "story-memory", StoryPrompts.MEMORY_KEEPER + StoryPrompts.KEEPER_PEOPLE, user.toString(),
                schema("MEMORY_SCHEMA"), MemoryUpdate.class, 1500);
    }

    private static void printPeople(List<StoryCastPerson> people) {
        if (people == null) {
            System.out.println("  (no people)");
            return;
        }
        for (StoryCastPerson p : people) {
            System.out.println("  card=" + p.card() + " label=" + p.label() + " name=" + p.name() + " heard=" + p.nameHeard()
                    + "\n    feeling=" + p.feeling() + "\n    learned=" + (p.learned() == null ? "[]" : p.learned()));
        }
    }
}
