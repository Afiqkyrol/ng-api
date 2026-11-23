package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The retriever, on the example walked through with the player (docs/games/story/03-archive.md). */
class StoryRecallTest {

    private static StoryRecall.Row row(int seq, int day, String summary, List<String> people, List<String> places,
                                       List<String> things, List<String> words, int importance) {
        return new StoryRecall.Row(seq, "Day " + day + ", Month 3, Year 1", 60 + day, summary, people, places, things, words, "event", importance);
    }

    private static final List<StoryRecall.Row> ARCHIVE = List.of(
            row(24, 6, "Bai Wanqing promised to erase the Deep Edge patrol order and grant a month of seclusion; Su Qing agreed to serve the Pill Hall.",
                    List.of("Bai Wanqing"), List.of(), List.of("Pill Hall"), List.of("promise", "seclusion"), 4),
            row(62, 12, "Bai's promise broke: Enforcement Hall agents came to his door.",
                    List.of("Bai Wanqing"), List.of("Seventh Dormitory"), List.of("Enforcement Hall"), List.of("betrayal", "broken promise"), 4),
            row(66, 12, "Su Qing grabbed Bai Wanqing's throat and made her his secretary; she handed him the Pill Hall seal.",
                    List.of("Bai Wanqing"), List.of("herb garden"), List.of("Pill Hall seal", "Pill Hall"), List.of("secretary", "threat"), 5),
            row(116, 19, "Bought a jade hairpin at the Mistfoot market for 3 silver.",
                    List.of(), List.of("Mistfoot"), List.of("jade hairpin"), List.of("purchase"), 1),
            row(154, 27, "Old Gu at the archive said the well is fed by disciples' Qi.",
                    List.of("Old Gu"), List.of("Archive"), List.of("well"), List.of("secret", "well"), 4),
            row(180, 35, "Bai Wanqing blushed when Su Qing gave her the jade hairpin.",
                    List.of("Bai Wanqing"), List.of(), List.of("jade hairpin"), List.of("gift"), 3),
            row(190, 38, "Han Ba owes Su Qing 5 silver.",
                    List.of("Han Ba"), List.of(), List.of(), List.of("debt"), 2));

    private static StoryRecall.Moment moment(String input, List<String> present, List<String> deals) {
        return new StoryRecall.Moment(input, "The Pill Hall courtyard is quiet.", present, deals, 100);
    }

    @Test
    void walkingIntoBaisGardenBringsBackHer() {
        var picked = StoryRecall.recall(ARCHIVE, moment("*I walk into Bai Wanqing's herb garden and ask her whether the Pill Hall seal still works.*",
                List.of(), List.of("Bai Wanqing")), 400);
        List<Integer> seqs = picked.stream().map(s -> s.row().seq()).toList();
        assertEquals(66, seqs.get(0), StoryRecall.explain(picked));
        assertTrue(seqs.containsAll(List.of(24, 62, 180)), StoryRecall.explain(picked));
        // The hairpin purchase, Old Gu and Han Ba's debt have nothing of the moment in them
        assertFalse(seqs.contains(116) || seqs.contains(154) || seqs.contains(190), StoryRecall.explain(picked));
        String section = StoryRecall.section("Su Qing", picked);
        assertTrue(section.startsWith("What Su Qing remembers that matters now"), section);
        // Oldest first, as a memory of events, with the short date
        assertTrue(section.indexOf("Day 6, Month 3:") < section.indexOf("Day 12, Month 3:"), section);
    }

    /** The inner mind: the player's question is the key, and the memory is its own. */
    @Test
    void theInnerMindRemembersWhatItIsAskedAbout() {
        var picked = StoryRecall.recall(ARCHIVE, moment("Who owes me money?", List.of(), List.of()), 400);
        assertTrue(picked.isEmpty(), "no name and no tagged word: " + StoryRecall.explain(picked));
        picked = StoryRecall.recall(ARCHIVE, moment("Does Han Ba still owe me? What was that debt?", List.of(), List.of()), 400);
        assertEquals(190, picked.get(0).row().seq(), StoryRecall.explain(picked));
        String section = StoryRecall.section("Su Qing", picked, "What you remember that matters now");
        assertTrue(section.startsWith("What you remember that matters now:"), section);
    }

    /** Story 66 (2026-11-23): what the play showed the retriever getting wrong. */
    @Test
    void whatStory66Showed() {
        var root = row(3, 1, "Su Qing passed the root test and became a novice outer disciple.", List.of("Steward Qiu Heng"), List.of(),
                List.of(), List.of("novice", "outer", "disciple", "triple", "root"), 4);
        var drunk = row(25, 10, "A drunken outer disciple attacked Su Qing on the mountain path.", List.of("Drunken outer disciple"),
                List.of(), List.of(), List.of("attack"), 3);
        var chen = row(29, 12, "Chen told Su Qing the dormitory is a siphon.", List.of("Chen", "Han Ba"), List.of(), List.of(),
                List.of("siphon", "thin boy"), 4);
        List<StoryRecall.Row> rows = List.of(root, drunk, chen);
        // Words every disciple uses no longer bring back the root test
        var onTheRoad = StoryRecall.recall(rows, moment("*On the road back a drunk outer disciple blocks my way.*", List.of(), List.of()), 400);
        assertTrue(onTheRoad.stream().noneMatch(s -> s.row().seq() == 3), StoryRecall.explain(onTheRoad));
        // "drunk" finds the drunken disciple's label
        assertEquals(25, onTheRoad.get(0).row().seq(), StoryRecall.explain(onTheRoad));
        // Asked about the drunk, the inner mind puts him above the people standing around
        var asked = StoryRecall.recall(rows, new StoryRecall.Moment("What happened with the drunk on the road?", null,
                List.of("Chen", "Han Ba"), List.of(), 100, true), 400);
        assertEquals(25, asked.get(0).row().seq(), StoryRecall.explain(asked));
        // "the thin boy" finds Chen through the words the memory step gave him
        var thinBoy = StoryRecall.recall(rows, new StoryRecall.Moment("What do I know about the thin boy?", null, List.of(), List.of(), 100, true), 400);
        assertEquals(29, thinBoy.get(0).row().seq(), StoryRecall.explain(thinBoy));
        // A label isn't named by one of its small or common words
        assertFalse(StoryRecall.callsBy("What about the thin boy in the next bunk?", "Woman in a patched apron"));
        assertFalse(StoryRecall.callsBy("the woman smiled", "Woman in a patched apron"));
        assertTrue(StoryRecall.callsBy("the woman in the patched apron", "Woman in a patched apron"));
        assertTrue(StoryRecall.callsBy("I bow to Lu", "Patriarch Lu"));
        assertTrue(StoryRecall.callsBy("Han Ba nods", "Han Ba (Outer disciple at the gate)"));
    }

    @Test
    void plainWordsFindWhatNoNameDoes() {
        var picked = StoryRecall.recall(ARCHIVE, moment("I think about the woman who betrayed me.", List.of(), List.of()), 400);
        assertEquals(62, picked.get(0).row().seq(), StoryRecall.explain(picked));
        assertTrue(StoryRecall.explain(picked).contains("\"betrayal\""), StoryRecall.explain(picked));
    }

    @Test
    void someoneStandingHereCountsWithoutBeingNamed() {
        var picked = StoryRecall.recall(ARCHIVE, moment("*I ask her how her day was.*", List.of("Bai Wanqing"), List.of()), 400);
        assertTrue(picked.stream().anyMatch(s -> s.row().seq() == 66), StoryRecall.explain(picked));
        assertTrue(StoryRecall.explain(picked).contains("(here)"));
    }

    @Test
    void whatTheNarratorAlreadySeesIsLeftOut() {
        var picked = StoryRecall.recall(ARCHIVE, moment("I ask Bai Wanqing about the seal.", List.of(), List.of()), 66);
        assertTrue(picked.stream().noneMatch(s -> s.row().seq() >= 66), StoryRecall.explain(picked));
    }

    @Test
    void nothingOfTheMomentBringsNothing() {
        assertTrue(StoryRecall.recall(ARCHIVE, moment("*I meditate in silence.*", List.of(), List.of()), 400).isEmpty());
        assertNull(StoryRecall.section("Su Qing", List.of()));
    }

    @Test
    void matching() {
        assertTrue(StoryRecall.named("he betrayed me", "betrayal"));
        assertTrue(StoryRecall.named("show me the seals", "seal"));
        assertTrue(StoryRecall.named("the Pill Hall's seal", "Pill Hall seal"));
        assertFalse(StoryRecall.named("the hall is empty", "Pill Hall seal"));
        assertTrue(StoryRecall.samePerson("Bai", "Senior Sister Bai Wanqing"));
        assertFalse(StoryRecall.samePerson("Senior Sister Lin", "Senior Sister Bai Wanqing"));
        assertEquals("a | b", StoryRecall.join(List.of("a", " ", "b"), 50));
        assertEquals(List.of("a", "b"), StoryRecall.split("a | b"));
    }

    @Test
    void oldButImportantSurvivesAge() {
        var old = row(10, 1, "Patriarch Lu spared his life and named him a disciple.", List.of("Patriarch Lu"), List.of(), List.of(), List.of(), 5);
        var far = new StoryRecall.Moment("I bow to Patriarch Lu.", null, List.of(), List.of(), 61 + 900);
        StoryRecall.Scored s = StoryRecall.score(old, far);
        assertTrue(s.score() >= StoryRecall.MIN_SCORE, "score " + s.score());
    }
}
