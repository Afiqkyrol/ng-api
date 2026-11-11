package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Names of people the player hasn't met never reach the narrator or the guild board. No database, no AI. */
class StoryArcRedactTest {

    @Test
    void fullNamesAndTheirPartsAreHidden() {
        String out = StoryServiceImpl.redactNames("A rival bounty hunter named Vane works for Baron Aldric Vane.",
                List.of("Vane", "Baron Aldric Vane"));
        assertFalse(out.contains("Vane"), out);
        assertFalse(out.contains("Aldric"), out);
        assertTrue(out.contains("someone not met yet"), out);
    }

    @Test
    void titlesAndOtherWordsStay() {
        String out = StoryServiceImpl.redactNames("Guildmaster Thaddeus hides the truth from the Guild.", List.of("Guildmaster Thaddeus"));
        assertFalse(out.contains("Thaddeus"), out);
        assertTrue(out.contains("the Guild"), out);
    }

    @Test
    void nothingToHide() {
        assertEquals("Kaede waits.", StoryServiceImpl.redactNames("Kaede waits.", List.of()));
        assertEquals(null, StoryServiceImpl.redactNames(null, List.of("Vane")));
    }
}
