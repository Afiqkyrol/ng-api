package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryExtras;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.entity.DtStory;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An AI-only story has no director (the player, 2026-11-24, after ooc.ai): nothing can plan for it or hand its narrator,
 * memory step or /askai plot notes, even a story whose saved extras still say the director is on (story 51).
 */
class StoryNoDirectorTest {

    private static DtStory story(boolean aiOnly) {
        DtStory s = new DtStory();
        s.setAiOnly(aiOnly);
        return s;
    }

    private static StoryExtras directorOn() {
        return new StoryExtras(null, null, 0, null, null, true, null, null, null);
    }

    @Test
    void anAiOnlyStoryNeverHasTheDirectorOn() {
        assertFalse(StoryServiceImpl.directorOff(story(true), directorOn()).hiddenArc());
        StoryExtras other = directorOn();
        assertSame(other, StoryServiceImpl.directorOff(story(false), other), "other stories keep their director");
    }

    @Test
    void noAiOnlyPromptMentionsTheDirectorOrItsNotes() {
        String narrator = StoryPrompts.narrator(true, true) + StoryPrompts.NARRATOR_AI_ONLY;
        String keeper = StoryPrompts.memoryKeeper(true) + StoryPrompts.keeperPeople(true) + StoryPrompts.KEEPER_AI_ONLY;
        for (String text : new String[]{narrator, keeper, StoryPrompts.WORLD_GEN, StoryPrompts.hiddenTruths("THE ELDER'S BURDEN\nx")}) {
            for (String leftover : new String[]{"director", "plot notes", "plot event", "beatHappened", "Month 1"}) {
                assertFalse(text.contains(leftover), leftover + " in: " + text.substring(0, 60));
            }
        }
        assertFalse(narrator.contains("MEANWHILE panel"));
        assertFalse(narrator.contains("pulls the reader on"), "replies end where the player acts, not on a hook");
        assertTrue(narrator.contains("End where the player's character would act next"));
        assertTrue(narrator.contains("At most one danger is under way at a time"));
        assertTrue(narrator.contains("Never give it a cost, strain"));
        assertTrue(keeper.contains("want: what they want right now"));
        assertEquals(StoryPrompts.KEEPER_PEOPLE, StoryPrompts.keeperPeople(false));
    }

    @Test
    void theSuggestionsPathGetsTheAiOnlyMemoryRules() {
        String p = StoryPrompts.memoryKeeper(true) + StoryPrompts.SUGGESTIONS_PART;
        assertFalse(p.contains("Qi Points"));
        assertTrue(StoryPrompts.SUGGESTIONS_PART.contains("suggestions:"));
        assertEquals(StoryPrompts.KEEPER_WITH_SUGGESTIONS, StoryPrompts.MEMORY_KEEPER + StoryPrompts.SUGGESTIONS_PART);
    }

    @Test
    void hiddenTruthsAreKeptAndLetOutSlowly() {
        String h = StoryPrompts.hiddenTruths("SECT PLOTS: 1. THE SILENT AUCTION (Month 1)");
        assertTrue(h.contains("THE SILENT AUCTION"));
        assertTrue(h.contains("not a schedule"));
        assertTrue(h.contains("At most one serious danger"));
    }

    @Test
    void theMemoryStepGivesANewcomerTheirNatureAndWant() {
        List<StoryCast.Card> cards = new ArrayList<>();
        StoryCast.applyPeople(1L, cards, List.of(new StoryCastPerson("new", "The pill-hall steward", null, false, "steward", "stooped",
                null, null, null, null, "wary of him", null, null, null, null, null, null, null, "fussy, counts every copper",
                "wants the hall's debts paid")), 3);
        assertEquals(1, cards.size());
        assertEquals("fussy, counts every copper", cards.get(0).personality);
        assertEquals("wants the hall's debts paid", cards.get(0).want);
        // Nature is set once; the want follows the story
        StoryCast.applyPeople(1L, cards, List.of(new StoryCastPerson("The pill-hall steward", "The pill-hall steward", null, false, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, "cheerful", "wants to retire")), 5);
        assertEquals("fussy, counts every copper", cards.get(0).personality);
        assertEquals("wants to retire", cards.get(0).want);
    }

    /** Story 58 (2026-11-26): Lu Qingyin reached the 5th layer and her cast card stayed at the 4th; no director moves it. */
    @Test
    void withoutADirectorTheLevelTheStoryShowsReachesTheCard() {
        StoryCast.Card qingyin = new StoryCast.Card();
        qingyin.name = "Lu Qingyin";
        qingyin.nameKnown = true;
        qingyin.source = "cast";
        qingyin.level = "4th layer of Qi Condensation";
        qingyin.levelAsOf = "Day 3, Month 3, Year 1";
        List<StoryCast.Card> cards = new ArrayList<>(List.of(qingyin));
        StoryCastPerson fifth = new StoryCastPerson("Lu Qingyin", null, "Lu Qingyin", true, null, null,
                "5th layer of Qi Condensation", null, null, null, null, null, null, null, null, null, null, null, null, null);
        StoryCast.applyPeople(58L, cards, List.of(fifth), 89);
        assertEquals("4th layer of Qi Condensation", qingyin.level, "with a director, the card wins");
        StoryCast.applyPeople(58L, cards, List.of(fifth), 89, true);
        assertEquals("5th layer of Qi Condensation", qingyin.level);
        assertNull(qingyin.levelAsOf);
    }
}
