package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.StoryPresets.Preset;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoryPresetsTest {

    @Test
    void everyPresetIsComplete() {
        Set<String> keys = new HashSet<>();
        for (Preset p : StoryPresets.all()) {
            assertTrue(keys.add(p.key()), "duplicate key " + p.key());
            assertFalse(p.title().isBlank());
            assertFalse(p.creatorPrompt().isBlank());
            assertFalse(p.prologue().isBlank());
            assertFalse(p.secrets() == null || p.secrets().isBlank(), p.key() + " needs secrets for the plot to build on");
            assertFalse(p.motives() == null || p.motives().isBlank(), p.key() + " needs motives for the narrator");
            assertFalse(p.rankLabel() == null || p.rankLabel().isBlank());
            assertTrue(StoryPresets.find(p.key().toUpperCase()).isPresent());
        }
    }

    @Test
    void xianxiaIsAPureNovel() {
        Preset p = StoryPresets.find(XianxiaPreset.KEY).orElseThrow();
        assertFalse(p.guildBoard());
        assertEquals("Realm", p.rankLabel());
        // The prologue introduces the world before the hook, and never names the player's character.
        assertTrue(p.prologue().indexOf("Qi Condensation") < p.prologue().indexOf("can you hear me"));
        // The truths stay out of everything the narrator reads every turn; only the director has them.
        for (String truth : List.of("granddaughter", "Gu Hanshan", "Golden Core cultivator", "Yin body", "framed", "pact")) {
            assertFalse(p.description().contains(truth), truth);
            assertFalse(p.creatorPrompt().contains(truth), truth);
            assertFalse(p.motives().contains(truth), truth);
            assertTrue(p.secrets().contains(truth), truth);
        }
    }

    @Test
    void systemSkillKeepsItsGuildBoard() {
        assertTrue(StoryPresets.find(StoryPresets.SYSTEM_SKILL).orElseThrow().guildBoard());
    }

    @Test
    void arcNotesCarryTheCutawayOnlyWhenThereIsOne() {
        String with = StoryPrompts.arcNotes(List.of(), "day 3", "a clue", "an event", "they act", null, null,
                "A man in a grey hood burns a letter.");
        assertTrue(with.contains("MEANWHILE"));
        assertTrue(with.contains("grey hood"));
        String without = StoryPrompts.arcNotes(List.of(), "day 3", "a clue", "an event", "they act", null, null, "");
        assertFalse(without.contains("MEANWHILE"));
    }

    @Test
    void arcNotesRevealOnlyWhatTheDirectorReleases() {
        String hidden = StoryPrompts.arcNotes(List.of(), "day 3", "a clue", "an event", "they act", "", null, null);
        assertTrue(hidden.contains("keep every secret hidden"));
        String hint = StoryPrompts.arcNotes(List.of(), "day 3", "a clue", "an event", "they act",
                "a hint that Old Gu notices more than he lets on", null, null);
        assertTrue(hint.contains("Old Gu notices more"));
    }

    @Test
    void aDirectorCountingFromZeroStillMeansTheFirstBeat() {
        var plan = new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcPlan("new", "t", "s", "a", List.of(), List.of(), 0,
                "tw", "", null, null);
        assertEquals(1, plan.withBeatFromOne().currentBeat());
        assertEquals(3, new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcPlan("keep", "t", "s", "a", List.of(), List.of(),
                3, "tw", "", null, null).withBeatFromOne().currentBeat());
    }
}
