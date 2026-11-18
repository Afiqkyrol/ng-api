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
        // The secrets stay out of what the player can see on the story page.
        assertFalse(p.description().contains("granddaughter"));
        assertFalse(p.creatorPrompt().contains("granddaughter"));
        assertTrue(p.secrets().contains("granddaughter"));
    }

    @Test
    void systemSkillKeepsItsGuildBoard() {
        assertTrue(StoryPresets.find(StoryPresets.SYSTEM_SKILL).orElseThrow().guildBoard());
    }

    @Test
    void arcNotesCarryTheCutawayOnlyWhenThereIsOne() {
        String with = StoryPrompts.arcNotes("truth", "villain", List.of(), "day 3", "a clue", "an event", "they act",
                null, "A man in a grey hood burns a letter.");
        assertTrue(with.contains("MEANWHILE"));
        assertTrue(with.contains("grey hood"));
        String without = StoryPrompts.arcNotes("truth", "villain", List.of(), "day 3", "a clue", "an event", "they act", null, "");
        assertFalse(without.contains("MEANWHILE"));
    }
}
