package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The power's numbers are counted by the memory keeper, not copied from the narrator's panel. */
class StoryPowerCountTest {

    @Test
    void aCardWithoutPowerStillReads() {
        assertNull(new StatusFields("none", List.of(), List.of(), "Mortal").power());
    }

    @Test
    void theKeeperSumsItselfAndTheNarratorStartsFromIt() {
        assertTrue(StoryPrompts.MEMORY_KEEPER.contains("trust your sum, not its panel"));
        assertTrue(StoryPrompts.NARRATOR.contains("The Power line under Status holds its true current numbers"));
    }
}
