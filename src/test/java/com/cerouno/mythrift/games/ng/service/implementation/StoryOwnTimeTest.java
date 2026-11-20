package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A message that does something gets the pacing note; one that asks the story to move doesn't. */
class StoryOwnTimeTest {

    @Test
    void anActionGetsThePacingNote() {
        assertTrue(StoryServiceImpl.actsOnItsOwn("lets buy essence gathering pill"));
        assertTrue(StoryServiceImpl.actsOnItsOwn("*I sit and train my breathing*"));
    }

    @Test
    void movingTheStoryOnGetsNone() {
        assertFalse(StoryServiceImpl.actsOnItsOwn("..."));
        assertFalse(StoryServiceImpl.actsOnItsOwn("ok"));
        assertFalse(StoryServiceImpl.actsOnItsOwn("Okay."));
        assertFalse(StoryServiceImpl.actsOnItsOwn("go on"));
        assertFalse(StoryServiceImpl.actsOnItsOwn("continue"));
    }

    @Test
    void theNoteKeepsVisitorsAwayAndLetsABreakthroughFinish() {
        assertTrue(StoryServiceImpl.OWN_TIME.contains("Nobody arrives"));
        assertTrue(StoryServiceImpl.OWN_TIME.contains("breakthrough completes"));
    }
}
