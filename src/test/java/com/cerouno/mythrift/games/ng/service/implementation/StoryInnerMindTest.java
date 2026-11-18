package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** The inner mind knows only what the player's character lived through. */
class StoryInnerMindTest {

    private static final String BAR = "━━━━━━━━━━━━━━━━━━━━";

    @Test
    void aMeanwhileSectionIsCutFromWhatTheCharacterRemembers() {
        String reply = "You hold the warm cup.\n\n" + BAR + "\nMEANWHILE\n" + BAR + "\n\nBehind the mist, a skeletal hand moves.";
        String known = StoryServiceImpl.withoutMeanwhile(reply);
        assertEquals("You hold the warm cup.", known);
        assertFalse(known.contains("skeletal"));
    }

    @Test
    void aReplyWithoutMeanwhileIsKeptWhole() {
        assertEquals("Old Gu pours the tea.", StoryServiceImpl.withoutMeanwhile("Old Gu pours the tea."));
    }
}
