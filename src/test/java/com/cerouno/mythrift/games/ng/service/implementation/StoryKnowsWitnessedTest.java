package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player, 1 Dec: Mu Rong said he killed three disciples; she had left before the fight (and two died). */
class StoryKnowsWitnessedTest {

    private static StoryCast.Card card() {
        StoryCast.Card c = new StoryCast.Card();
        c.id = 1L;
        c.name = "Mu Rong";
        c.nameKnown = true;
        return c;
    }

    @Test
    void aGuessIsNotLearned() {
        StoryCast.Card c = card();
        StoryCast.learnNew(71L, c, new StoryCast.Know("Lin Feng killed three Cresting Wave disciples.", "She saw the aftermath and guessed the count."));
        StoryCast.learnNew(71L, c, new StoryCast.Know("Lin Feng is a cultivator", "she assumed it from his speed"));
        StoryCast.learnNew(71L, c, new StoryCast.Know("He fought the sect", "he must have, from the blood"));
        assertTrue(c.knows.isEmpty());
    }

    @Test
    void whatSheSawOrWasToldIsLearned() {
        StoryCast.Card c = card();
        StoryCast.learnNew(71L, c, new StoryCast.Know("Lin Feng was wounded by the sect guards.", "She saw his blood-stained cloak at North Creek."));
        StoryCast.learnNew(71L, c, new StoryCast.Know("Lin Feng killed two disciples", "he told her at North Creek, Day 20"));
        StoryCast.learnNew(71L, c, new StoryCast.Know("He threw a stone to distract the guards", null));
        assertEquals(3, c.knows.size());
    }

    @Test
    void theNarratorAndKeeperAreTold() {
        assertTrue(StoryPrompts.NARRATOR.contains("Someone who wasn't there for an event knows nothing of it until"));
        assertTrue(StoryPrompts.KEEPER_PEOPLE.contains("never make up a \"how\""));
        assertFalse(StoryPrompts.NARRATOR.contains("\\"), "no stray backslash left in the prompt");
    }
}
