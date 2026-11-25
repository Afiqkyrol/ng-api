package com.cerouno.mythrift.games.ng.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An AI-only story gets no System-story leftovers (Her Only Disciple, 2026-11-24: invented Qi Points, missions, practice days). */
class StoryPromptsAiOnlyTest {

    @Test
    void theAiOnlyNarratorHasNoSystemStoryRules() {
        String n = StoryPrompts.narrator(true, true);
        for (String leftover : new String[]{"status panel", "its first mission", "gives missions", "The Power line", "(25 + 15 = 40)",
                "For system messages"}) {
            assertFalse(n.contains(leftover), leftover);
        }
        assertTrue(n.contains(StoryPrompts.AI_ONLY_POWER));
        assertTrue(n.contains(StoryPrompts.AI_ONLY_PANELS));
        assertTrue(n.contains("third person and the past tense"));
        assertEquals(StoryPrompts.narrator(false), StoryPrompts.narrator(false, false));
    }

    @Test
    void theAiOnlyKeeperHasNoSystemStoryExamples() {
        String k = StoryPrompts.memoryKeeper(true);
        for (String leftover : new String[]{"Qi Points", "training 2/day", "missions:", "practice days", "×1", "Guard's Patrol",
                "current mission, deadline or reward"}) {
            assertFalse(k.contains(leftover), leftover);
        }
        assertTrue(k.contains(StoryPrompts.AI_ONLY_KEEPER_POWER));
        assertTrue(k.contains(StoryPrompts.AI_ONLY_KEEPER_ARTS));
        assertTrue(k.contains(StoryPrompts.AI_ONLY_KEEPER_CHANGES));
        assertTrue(k.contains("places: every place"), "the parts after arts are kept");
        assertTrue(k.contains("contractDone:"), "the part after powerChanges is kept");
        assertEquals(StoryPrompts.MEMORY_KEEPER, StoryPrompts.memoryKeeper(false));
    }

    @Test
    void theAiOnlyDirectivesHaveNoSystemMissions() {
        for (String d : new String[]{com.cerouno.mythrift.games.ng.service.implementation.StoryServiceTestAccess.firstReplyAiOnly(),
                com.cerouno.mythrift.games.ng.service.implementation.StoryServiceTestAccess.ownTimeAiOnly()}) {
            assertFalse(d.contains("status panel"), d);
            assertFalse(d.contains("System's missions"), d);
        }
    }

    /**
     * The player, 2026-11-26: danger only when they go looking for it, so calm roleplay is never interrupted. Story 56's
     * Mirror-Image came on a rest turn after "the player has stayed passive for several replies".
     */
    @Test
    void dangerComesOnlyWhenThePlayerSeeksIt() {
        String n = StoryPrompts.NARRATOR_AI_ONLY;
        assertTrue(n.contains("Danger comes only when the player goes looking for it"));
        assertTrue(n.contains("never invent an event just to have something to stop on"));
        assertFalse(n.contains("stayed passive"));
        assertFalse(n.contains("some quiet time has"));
        assertTrue(StoryPrompts.hiddenTruths("x").contains("never comes to the player's character unless they go looking for it"));
    }
}
