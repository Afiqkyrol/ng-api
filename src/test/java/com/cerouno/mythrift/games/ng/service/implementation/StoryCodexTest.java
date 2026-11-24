package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The world codex (docs/games/story/04-world-codex.md), on the shape of the Echoes world. */
class StoryCodexTest {

    private static final String WORLD = """
            This is a dark, epic cultivation xianxia story. You are a soul from the modern world.

            ━━━━━━━━━━━━━━━━━━━━

            WORLD

            The Azure Continent is a vast, unforgiving land.

            At the foot of the mountain lies Mistfoot, a crowded market town.

            ━━━━━━━━━━━━━━━━━━━━

            THE SYSTEM

            Power in this world is measured through realms of cultivation.
            Mortal | 100 | 2 | 4

            THE DAILY SPIN

            In place of missions, the System gives one lucky spin a day.

            ROGUE CULTIVATORS

            A rogue cultivator is free and alone.
            """;

    @Test
    void theWorldSplitsByItsHeadings() {
        List<StoryCodex.Section> s = StoryCodex.split(WORLD);
        assertEquals(List.of("OPENING", "WORLD", "THE SYSTEM", "THE DAILY SPIN", "ROGUE CULTIVATORS"), s.stream().map(StoryCodex.Section::title).toList());
        assertTrue(s.get(2).body().contains("Mortal | 100 | 2 | 4"), "a table row is not a heading");
        assertFalse(s.get(1).body().contains("━"), "the bars are dropped");
    }

    @Test
    void aWorldWithNoHeadingsIsCutAtParagraphs() {
        String plain = ("A long paragraph about the land. ".repeat(40) + "\n\n").repeat(5);
        List<StoryCodex.Section> s = StoryCodex.split(plain);
        assertTrue(s.size() >= 2, "cut into pieces: " + s.size());
        assertTrue(s.stream().allMatch(x -> x.body().length() <= 2 * 2500), "each about a piece's size");
    }

    private static StoryCodex.Piece section(String title, boolean core, List<String> tags, int position) {
        return new StoryCodex.Piece(title, "section", tags, title + " text.", core, position, 0);
    }

    @Test
    void theNarratorGetsTheCoreAndWhatTheSceneTouches() {
        List<StoryCodex.Piece> pieces = List.of(
                section("OPENING", true, List.of(), 0),
                section("THE SYSTEM", true, List.of("realm", "breakthrough"), 1),
                section("THE DAILY SPIN", false, List.of("spin", "prize"), 2),
                section("ROGUE CULTIVATORS", false, List.of("rogue", "lone cultivator"), 3),
                section("HIDDEN PLACES", false, List.of("ruin", "secret realm", "cave"), 4));
        String quiet = StoryCodex.select(pieces, new StoryCodex.Moment("*I sit and train.*", null, "Outer disciple", null));
        assertTrue(quiet.contains("OPENING text.") && quiet.contains("THE SYSTEM text."), quiet);
        assertFalse(quiet.contains("THE DAILY SPIN") || quiet.contains("ROGUE") || quiet.contains("HIDDEN"), quiet);
        String spin = StoryCodex.select(pieces, new StoryCodex.Moment("/spin", null, "Outer disciple", null));
        assertTrue(spin.contains("THE DAILY SPIN text."), spin);
        String rogue = StoryCodex.select(pieces, new StoryCodex.Moment("*I look for a cave in the forest.*", null,
                "Rogue cultivator; no sect, no pay", null));
        assertTrue(rogue.contains("ROGUE CULTIVATORS text.") && rogue.contains("HIDDEN PLACES text."), rogue);
        // Sections stay in the creator's order
        assertTrue(rogue.indexOf("THE SYSTEM") < rogue.indexOf("ROGUE CULTIVATORS"), rogue);
        // The core comes first and is the same whatever the scene, so Gemini can cache it
        assertTrue(spin.startsWith(quiet) && rogue.startsWith(quiet), "same start:\n" + quiet + "\n---\n" + spin);
        assertTrue(rogue.contains("MORE OF THE WORLD, FOR THIS SCENE"), rogue);
        assertFalse(rogue.contains("OPENING\n"), "the opening has no heading of its own");
    }

    @Test
    void addedEntriesGrowAndAreFoundByTheirNames() {
        List<StoryCodex.Piece> pieces = List.of(
                section("THE SYSTEM", true, List.of(), 1),
                new StoryCodex.Piece("Side Courtyard", "place", List.of("side courtyard", "double root"),
                        "Two to a room, beside the herb terraces.", false, 1000, 12),
                new StoryCodex.Piece("side courtyard", "place", List.of("Elder Fang"),
                        "Elder Fang inspects the rooms on the first of each month.", false, 1000, 30));
        assertEquals(List.of("Side Courtyard"), StoryCodex.entryNames(pieces));
        String there = StoryCodex.select(pieces, new StoryCodex.Moment("*I walk back to the side courtyard.*", null, null, null));
        assertTrue(there.contains("Side Courtyard\nTwo to a room, beside the herb terraces.\nElder Fang inspects"), there);
        String elsewhere = StoryCodex.select(pieces, new StoryCodex.Moment("*I go down to the market.*", null, null, null));
        assertFalse(elsewhere.contains("Side Courtyard"), elsewhere);
    }

    /** Story 48: the shop rules sat in the third paragraph of TRIBULATIONS, past what the labeller used to see. */
    @Test
    void theLabellerSeesEveryParagraphStart() {
        String body = "Entering Golden Core calls a heavenly tribulation. " + "x".repeat(600)
                + "\n\n━━━━━━\n\nThe System panel always looks the same.\n\nThe System shop stocks four to six items.";
        String gist = StoryCodex.gist(body);
        assertTrue(gist.contains("The System shop stocks"), gist);
        assertFalse(gist.contains("━"), gist);
        assertTrue(gist.length() < 700, gist);
    }
}
