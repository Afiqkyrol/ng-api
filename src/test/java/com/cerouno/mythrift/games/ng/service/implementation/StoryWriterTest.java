package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CastCard;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetRelationship;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryDraft;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.WriterAnswer;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Preset;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StoryWriterTest {

    private static StoryDraft draft(String rank, Boolean guildBoard) {
        return new StoryDraft(null, "  a heist in a floating city ", List.of(new WriterAnswer("Tone?", " Grim "), new WriterAnswer("Romance?", " ")), "  Sky Thieves ", "desc", "The Dock",
                Arrays.asList(new CastCard("Mara", "Fence", "Sells anything."), new CastCard(" ", "x", "y"), null),
                "world", "opening", "goal",
                List.of(new PresetRelationship("Mara (Fence)", "Owes you one."), new PresetRelationship("Nobody", " ")),
                "motives", "secrets", guildBoard, rank);
    }

    @Test
    void cleanTrimsAndDropsEmptyEntries() {
        StoryDraft d = StoryWriterServiceImpl.clean(draft(null, null));
        assertEquals("Sky Thieves", d.title());
        assertEquals("a heist in a floating city", d.idea());
        assertEquals(1, d.characters().size());
        assertEquals(1, d.relationships().size());
        assertEquals("Rank", d.rankLabel());
        assertFalse(d.guildBoard());
        // Unanswered questions are dropped
        assertEquals(List.of(new WriterAnswer("Tone?", "Grim")), d.answers());
    }

    @Test
    void eachDraftGetsOneGoalKindAndOneSpark() {
        String spark = StoryWriterServiceImpl.spark(new java.util.Random(7));
        assertEquals(1, StoryWriterServiceImpl.GOAL_KINDS.stream().filter(spark::contains).count());
        assertEquals(1, StoryWriterServiceImpl.SPARKS.stream().filter(spark::contains).count());
        assertTrue(spark.contains("unless the idea or the answers say otherwise"));
        assertTrue(spark.contains("The first goal is not this trouble"));
    }

    @Test
    void theBriefCarriesTheAnswers() {
        String brief = StoryWriterServiceImpl.brief("pirates", List.of(new WriterAnswer("Tone?", "Funny")));
        assertTrue(brief.startsWith("# The player's idea\npirates"));
        assertTrue(brief.contains("- Tone? Funny"));
        assertEquals("# The player's idea\npirates", StoryWriterServiceImpl.brief("pirates", List.of()));
    }

    @Test
    void cleanCutsOverlongText() {
        String longTitle = "x".repeat(500);
        StoryDraft d = StoryWriterServiceImpl.clean(new StoryDraft(null, null, null, longTitle, null, null, null, null, null, null,
                null, null, null, true, "Realm"));
        assertEquals(80, d.title().length());
        assertTrue(d.guildBoard());
        assertEquals("Realm", d.rankLabel());
        assertTrue(d.characters().isEmpty());
    }

    @Test
    void tidyPutsSectionBarsOnTheirOwnLines() {
        String bar = "━━━━━━━━━━━━━━━━━━━━";
        assertEquals("Intro.\n\n" + bar + "\n\nWORLD: land.\n\n" + bar + "\n\nPOWER: ranks.",
                StoryWriterServiceImpl.tidy("Intro." + bar + "WORLD: land. " + bar + " POWER: ranks."));
        assertEquals("A\n\n" + bar + "\n\nB", StoryWriterServiceImpl.tidy("A\n\n\n" + bar + "\n\n\n\nB"));
        assertEquals("One.\n\nTwo.", StoryWriterServiceImpl.tidy("One.\r\n\r\n\r\nTwo."));
        assertNull(StoryWriterServiceImpl.tidy(null));
    }

    @Test
    void customKeysRoundTrip() {
        assertEquals("custom-12", StoryPresetStore.keyOf(12L));
        assertEquals(12L, StoryPresetStore.customId("Custom-12"));
        assertNull(StoryPresetStore.customId("ninth-peak"));
        assertNull(StoryPresetStore.customId("custom-abc"));
        assertNull(StoryPresetStore.customId(null));
    }

    @Test
    void aDraftPlaysLikeAReadyMadeStory() {
        Preset p = StoryPresetStore.toPreset(7L, StoryWriterServiceImpl.clean(draft("Tier", false)));
        assertEquals("custom-7", p.key());
        assertEquals("world", p.creatorPrompt());
        assertEquals("secrets", p.secrets());
        assertEquals("Mara", p.characters().get(0).name());
        assertEquals("Mara (Fence)", p.relationships().get(0).name());
        assertEquals("Tier", p.rankLabel());
        assertFalse(p.guildBoard());
        assertTrue(p.images().isEmpty());
    }
}
