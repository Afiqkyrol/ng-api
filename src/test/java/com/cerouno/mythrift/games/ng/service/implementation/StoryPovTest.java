package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.entity.DtStoryMessage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * /changepov (the player, 2026-11-25): the story follows someone else, whom the narrator plays while the player watches,
 * until /changepov names the player's character again. It is read from the messages, so a rewind undoes it.
 */
class StoryPovTest {

    private static List<DtStoryMessage> chat(String... playerLines) {
        List<DtStoryMessage> out = new ArrayList<>();
        int seq = 1;
        for (String line : playerLines) {
            out.add(message(seq++, "player", line));
            out.add(message(seq++, "narrator", "(scene)"));
        }
        return out;
    }

    private static DtStoryMessage message(int seq, String role, String content) {
        DtStoryMessage m = new DtStoryMessage();
        m.setSeq(seq);
        m.setRole(role);
        m.setContent(content);
        return m;
    }

    @Test
    void theStoryFollowsTheLastChangepovUntilItNamesThePlayer() {
        assertNull(StoryServiceImpl.povStep(null, "*I draw my sword*", "Su Qing"));
        assertEquals("Lei Jing", StoryServiceImpl.povStep(null, "/changepov Lei Jing", "Su Qing"));
        assertEquals("Lei Jing", StoryServiceImpl.povStep("Lei Jing", "she goes to the market", "Su Qing"));
        assertNull(StoryServiceImpl.povStep("Lei Jing", "/changepov su qing", "Su Qing"));
        assertEquals("Lei Jing", StoryServiceImpl.povStep("Lei Jing", "/changepov", "Su Qing"), "no name changes nothing");
        assertEquals("Elder Han", StoryServiceImpl.povStep("Lei Jing", "/pov Elder Han", "Su Qing"));
    }

    @Test
    void eachMessageCarriesThePointOfViewItWasToldFrom() {
        List<DtStoryMessage> all = chat("*I look around*", "/changepov Lei Jing", "she reads the letter", "/changepov Su Qing");
        assertArrayEquals(new String[]{null, null, "Lei Jing", "Lei Jing", "Lei Jing", "Lei Jing", null, null},
                StoryServiceImpl.povTrack(all, "Su Qing"));
        assertNull(StoryServiceImpl.povBefore(all, Integer.MAX_VALUE, null, "Su Qing"));
        // Rewinding the switch back (seq 7 on) leaves the story on Lei Jing
        assertEquals("Lei Jing", StoryServiceImpl.povBefore(all, 7, null, "Su Qing"));
        // The message being sent counts too
        assertEquals("Elder Han", StoryServiceImpl.povBefore(all, Integer.MAX_VALUE, "/changepov Elder Han", "Su Qing"));
    }

    @Test
    void whileWatchingThePlayersLineIsADirectionNotTheirCharactersWords() {
        assertEquals("Su Qing: *I nod*", StoryServiceImpl.playerLine("Su Qing", null, "*I nod*"));
        String watching = StoryServiceImpl.playerLine("Su Qing", "Lei Jing", "she confronts the elder");
        assertFalse(watching.startsWith("Su Qing:"));
        assertTrue(watching.contains("watching Lei Jing's story"));
    }

    @Test
    void theNarratorPlaysTheFollowedPersonInFullSecretsIncluded() {
        String note = StoryServiceImpl.povNote("Lei Jing", "Su Qing", "- [3] Lei Jing; secret: a soul curse");
        assertTrue(note.contains("from Lei Jing's point of view"));
        assertTrue(note.contains("secrets shown openly"));
        assertTrue(note.contains("real choices and decisions included"));
        assertTrue(note.contains("Su Qing, if he is in the scene, does only small, obvious things"));
        assertTrue(note.contains("a soul curse"));
        assertFalse(StoryServiceImpl.povNote("Lei Jing", "Su Qing", null).contains("whole card"));
        // The reply ends at a pause, not where the player's character would act
        assertTrue(StoryServiceImpl.lengthNote("Su Qing", null, true).contains("natural pause"));
        assertEquals(StoryServiceImpl.lengthNote("Su Qing", null), StoryServiceImpl.lengthNote("Su Qing", null, false));
    }

    @Test
    void theMemoryNeverGivesThePlayersCharacterWhatOnlyTheFollowedPersonSaw() {
        String note = StoryServiceImpl.povKeeperNote("Lei Jing", "Su Qing");
        assertTrue(note.contains("never record what only Lei Jing saw"));
        assertTrue(note.contains("goes on Lei Jing's card"));
        // Nor in the memories written later, from the exchanges marked as watched
        assertTrue(StoryServiceImpl.povMemoriesNote("Su Qing").contains("never as something he knows, suspects or can use"));
    }

    @Test
    void aNameFindsItsPersonByAPartWhenOnlyOneFits() {
        StoryCast.Card lei = new StoryCast.Card();
        lei.name = "Lei Jing";
        StoryCast.Card han = new StoryCast.Card();
        han.name = "Elder Han";
        StoryCast.Card hanYu = new StoryCast.Card();
        hanYu.name = "Han Yu";
        List<StoryCast.Card> cards = List.of(lei, han, hanYu);
        assertSame(lei, StoryServiceImpl.povPerson(cards, "lei jing"));
        assertSame(lei, StoryServiceImpl.povPerson(cards, "Lei"));
        assertNull(StoryServiceImpl.povPerson(cards, "Han"), "two people fit");
        assertNull(StoryServiceImpl.povPerson(cards, "Mo"));
    }
}
