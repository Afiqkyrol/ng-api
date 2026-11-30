package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Act;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterArc;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Opening;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chapters the player chooses (2026-11-29): they move only on his effort, and a dated one keeps its day. */
class StoryChaptersTest {

    private static final Opening TOURNEY = new Opening("The Outer Sect Tournament", "The outer sect holds its tournament; the "
            + "winner enters the inner court.", "Day 30, Month 3, Year 1", "Wei Lan won and entered the inner court.", true, 6);
    private static final Opening HERBS = new Opening("Old Fen's Lost Herbs", "Old Fen, the herb keeper, wants someone to find "
            + "who keeps stealing from her garden.", null, "Old Fen caught the thief herself.", false, 6);

    private static List<Act> acts() {
        return List.of(new Act("Build-up", "He signs up and meets the other entrants.", "Wei Lan trains at night.", "He is entered."),
                new Act("Complication", "A rival bribes the judges.", "", "He learns of the bribe."),
                new Act("Turn", "The bribe was the elder's test.", "", "He chooses what to do."),
                new Act("Climax", "The final bout.", "", "The final ends."),
                new Act("Aftermath", "Rewards and talk.", "", "The talk settles."));
    }

    private static ChapterArc arc(Opening o) {
        return StoryChapters.written(o, "The Tournament", "The elder rigged it to test him.", acts(), 1, 10);
    }

    private static Chapters with(ChapterArc arc) {
        return new Chapters(List.of(HERBS), arc, List.of(), List.of(), 1, 6);
    }

    private static ChapterUpdate worked(boolean done) {
        return new ChapterUpdate(List.of(), null, true, done, false);
    }

    private static final ChapterUpdate ELSEWHERE = new ChapterUpdate(List.of(), null, false, false, false);
    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    @Test
    void aChapterSeenThroughGivesItsHiddenReward() {
        // The player, 1 Dec: every chapter holds a reward fitting its situation, kept through its acts, given at its end
        var reward = new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterReward("Manual", "Wind-Splitting Sword Manual",
                "the elder hands it over at the banquet");
        ChapterArc arc = StoryChapters.written(HERBS, "The Tournament", "The elder rigged it.", acts(), 1, 10, reward);
        assertEquals("manual", arc.reward().kind());
        assertNull(StoryChapters.written(HERBS, "T", "t", acts(), 1, 10,
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterReward("castle", "A castle", "")).reward(), "only kinds the code gives");
        Chapters c = with(arc);
        int seq = 12;
        ChapterArc finished = null;
        while (c.active() != null && seq < 200) {
            assertEquals("Wind-Splitting Sword Manual", c.active().reward().name(), "kept through every act");
            StoryChapters.After a = StoryChapters.after(1L, c, worked(true), null, seq += 2);
            if (a.finished() != null) finished = a.finished();
            c = a.chapters();
        }
        assertNotNull(finished, "seen through");
        // Given up: no reward
        StoryChapters.After quit = StoryChapters.after(1L, with(arc), new ChapterUpdate(List.of(), null, false, false, true), null, 12);
        assertNull(quit.finished());
    }

    @Test
    void calmTurnsNeverMoveAChapter() {
        Chapters c = with(arc(TOURNEY));
        for (int seq = 12; seq < 60; seq += 2) c = StoryChapters.after(1L, c, ELSEWHERE, DAY_10, seq).chapters();
        assertEquals(1, c.active().actNow());
        assertEquals(0, c.active().workedNow());
    }

    @Test
    void anActNeedsTwoExchangesAndClosesAtSixAtMost() {
        Chapters c = with(arc(HERBS));
        c = StoryChapters.after(1L, c, worked(true), null, 12).chapters();
        assertEquals(1, c.active().actNow(), "an act can't close on its first exchange");
        c = StoryChapters.after(1L, c, worked(true), null, 14).chapters();
        assertEquals(2, c.active().actNow());
        for (int i = 0; i < 6; i++) c = StoryChapters.after(1L, c, worked(false), null, 16 + 2 * i).chapters();
        assertEquals(3, c.active().actNow(), "an act that drags closes at its longest");
    }

    @Test
    void aClosedChapterGoesToThePastAndTheNextNumberComes() {
        Chapters c = with(arc(HERBS));
        int seq = 12;
        while (c.active() != null && seq < 200) c = StoryChapters.after(1L, c, worked(true), null, seq += 2).chapters();
        assertNull(c.active());
        assertEquals(List.of("Chapter 1: The Tournament"), c.past());
        assertEquals(2, c.number());
    }

    @Test
    void theDayOfADatedChapterBringsTheClimaxAndPassesWithoutHim() {
        Chapters c = with(arc(TOURNEY));
        int day30 = StoryServiceImpl.dayNumber("Day 30, Month 3, Year 1");
        c = StoryChapters.after(1L, c, ELSEWHERE, day30, 20).chapters();
        assertEquals(StoryChapters.CLIMAX, c.active().actNow(), "the day came while he was still in the build-up");
        assertTrue(StoryChapters.note(c, "I meditate", 20, day30, "Ren").contains("Its day has come"));
        c = StoryChapters.after(1L, c, ELSEWHERE, day30 + 3, 22).chapters();
        assertNull(c.active(), "he stayed away past its day");
        assertTrue(c.past().get(0).contains("(missed)"));
        assertTrue(c.newsOrEmpty().get(0).contains("Wei Lan won"));
    }

    @Test
    void aClimaxHeFoughtIsntMissedForAQuietTurnAfter() {
        Chapters c = with(arc(TOURNEY));
        int day30 = StoryServiceImpl.dayNumber("Day 30, Month 3, Year 1");
        c = StoryChapters.after(1L, c, worked(false), day30, 20).chapters();
        c = StoryChapters.after(1L, c, ELSEWHERE, day30 + 4, 22).chapters();
        assertNotNull(c.active());
    }

    @Test
    void anOpeningHeTookIsReturnedAndOnlyFromThoseOnOffer() {
        Chapters c = new Chapters(List.of(TOURNEY, HERBS), null, List.of(), List.of(), 1, 6);
        StoryChapters.After a = StoryChapters.after(1L, c, new ChapterUpdate(List.of(), "old fen's lost herbs", false, false, false), DAY_10, 12);
        assertEquals("Old Fen's Lost Herbs", a.taken().title());
        assertEquals(1, a.chapters().openingsOrEmpty().size());
        assertNull(StoryChapters.after(1L, c, new ChapterUpdate(List.of(), "A dragon hunt", false, false, false), DAY_10, 12).taken());
    }

    @Test
    void openingsAreToldOnceAndPassedOnesBecomeNews() {
        Chapters c = new Chapters(List.of(TOURNEY, HERBS), null, List.of(), List.of(), 1, 6);
        String note = StoryChapters.note(c, "I walk to the market", 10, DAY_10, "Ren");
        assertTrue(note.contains("Old Fen"), "the untold one is offered");
        assertTrue(note.contains("never press it on him"));
        c = StoryChapters.after(1L, c, new ChapterUpdate(List.of("Old Fen's Lost Herbs"), null, false, false, false), DAY_10, 12).chapters();
        assertNull(StoryChapters.note(c, "I walk to the market", 12, DAY_10, "Ren"), "nothing left to tell");
        c = StoryChapters.after(1L, c, ELSEWHERE, StoryServiceImpl.dayNumber("Day 2, Month 4, Year 1"), 14).chapters();
        assertEquals(1, c.openingsOrEmpty().size(), "the tournament's day passed");
        assertTrue(StoryChapters.note(c, "I rest", 14, null, "Ren").contains("Wei Lan won"));
        c = StoryChapters.after(1L, c, ELSEWHERE, null, 16).chapters();
        assertTrue(c.newsOrEmpty().isEmpty(), "news is given once");
    }

    @Test
    void theChapterIsInTheNoteOnlyWhenHeIsAtItAndTheTruthOnlyAtTheClimax() {
        Chapters c = with(arc(HERBS));
        assertNull(StoryChapters.note(new Chapters(List.of(), c.active(), List.of(), List.of(), 1, 6), "I cook dinner with Aoi", 12, null, "Ren"),
                "he started it at seq 10 and is elsewhere now");
        String asked = StoryChapters.note(c, "I go back to the tournament grounds", 12, null, "Ren");
        assertTrue(asked.contains("Act 1 of 5"));
        assertFalse(asked.contains("rigged"), "the hidden truth stays hidden before the climax");
        c = StoryChapters.after(1L, c, worked(true), null, 12).chapters();
        assertTrue(StoryChapters.note(c, "I keep at it", 12, null, "Ren").contains("Act 1 of 5"), "worked on last exchange");
        ChapterArc climax = new ChapterArc("T", "h", null, null, "The elder rigged it.", acts(), 4, 0, 1, 10, 12, false);
        assertTrue(StoryChapters.note(with(climax), "I fight", 12, null, "Ren").contains("rigged"));
        ChapterArc last = new ChapterArc("T", "h", null, null, "x", acts(), 5, 0, 1, 10, 12, false);
        assertTrue(StoryChapters.note(with(last), "go on", 12, null, "Ren").contains("End of Chapter 1: T"));
    }

    @Test
    void openingsComeAfterACalmStartAndNotWhileAChapterRuns() {
        assertFalse(StoryChapters.wantsOpenings(Chapters.EMPTY, 2));
        assertTrue(StoryChapters.wantsOpenings(Chapters.EMPTY, StoryChapters.FIRST_AT_SEQ));
        assertFalse(StoryChapters.wantsOpenings(with(arc(HERBS)), 100));
        Chapters three = StoryChapters.withOpenings(Chapters.EMPTY, List.of(TOURNEY, HERBS,
                new Opening("A Third", "x", "", "y", null, null), new Opening("A Fourth", "x", "", "y", null, null)), DAY_10, 6);
        assertEquals(3, three.openingsOrEmpty().size());
        assertFalse(three.openingsOrEmpty().get(0).toldNow(), "a new opening is untold");
        Chapters soon = StoryChapters.withOpenings(Chapters.EMPTY, List.of(
                new Opening("Trials This Weekend", "x", "Day 14, Month 3, Year 1", "y", null, null), HERBS), DAY_10, 6);
        assertEquals(List.of("Old Fen's Lost Herbs"), soon.openingsOrEmpty().stream().map(Opening::title).toList(),
                "a dated opening four days off leaves no time for the acts before its day");
    }

    @Test
    void theWritersKeepToTheRules() {
        assertTrue(StoryPrompts.OPENINGS_WRITER.contains("never a threat"));
        assertTrue(StoryPrompts.OPENINGS_WRITER.contains("never something that comes after him"));
        assertTrue(StoryPrompts.CHAPTER_WRITER.contains("never the truth itself before act 4"));
        assertTrue(StoryPrompts.KEEPER_CHAPTERS.contains("hearing of one, asking about it or saying maybe is not taking it"));
        // The 29 Nov Campus test: the climax waited on "Afiq ... scores a stunning goal", which the player never did
        assertTrue(StoryPrompts.CHAPTER_WRITER.contains("never what he does, says or chooses, nor whether he wins or fails"));
        assertTrue(StoryPrompts.CHAPTER_WRITER.contains("never an act or a success of his"));
        assertTrue(StoryPrompts.KEEPER_CHAPTERS.contains("plainly passed in the story however it went"));
        assertTrue(StoryPrompts.OPENINGS_WRITER.contains("never \"this weekend\""));
    }
}
