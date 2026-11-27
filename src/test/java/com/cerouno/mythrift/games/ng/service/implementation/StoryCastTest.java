package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MemoryUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastKnow;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastSpread;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastStranger;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Story 26's people (docs/games/story/01-npc-registry.md): Lu Qingyin, Bai Wanqing and the woman with the silver hairpin. */
class StoryCastTest {

    private static List<StoryCast.Card> cast() {
        List<StoryCast.Card> cards = new ArrayList<>();
        cards.add(seeded(1L, "Lu Qingyin", "Lu clan applicant", "mortal", 5,
                "tall, slender, cold finely cut face, long black hair with a silver pin, embroidered blue robe"));
        cards.add(seeded(2L, "Bai Wanqing", "inner disciple of the Pill Hall", "8th layer of Qi Condensation", 0,
                "soft smiling face, warm hazel eyes, jade-green robe, scent of medicinal herbs"));
        cards.add(seeded(3L, "Han Ba", "gate disciple", "fourth layer of Qi Condensation", 0, "ugly, broad as a door, shaved head"));
        return cards;
    }

    private static StoryCast.Card seeded(Long id, String name, String role, String level, int months, String looks) {
        StoryCast.Card c = StoryCast.fromSeed(new StoryCast.SeedPerson(name, role, level, months, "", looks, "", "", "", List.of(), List.of()),
                "Day 3, Month 3, Year 1");
        c.id = id;
        return c;
    }

    private static StoryCastPerson person(String card, String label, String feeling, StoryCastKnow... learned) {
        return new StoryCastPerson(card, label, null, false, null, null, null, null, null, null, feeling, null, null, null,
                List.of(learned), List.of(), List.of());
    }

    @Test
    void seededLevelsAreInFull() {
        List<StoryCast.Card> cards = cast();
        assertEquals("4th layer of Qi Condensation", StoryCast.find(cards, "Han Ba").level);
        assertEquals(StoryCast.CAST, StoryCast.find(cards, "Bai Wanqing").source);
        assertFalse(StoryCast.find(cards, "Bai Wanqing").known());
    }

    /** The relationship lines story 26 had: cast members keep the world's level, the rest become incidental cards. */
    @Test
    void oldRelationshipLinesBecomeCards() {
        List<StoryCast.Card> cards = cast();
        StoryCast.fromRelationship(cards, "Bai Wanqing (Pill Hall Disciple)",
                "She watches Su Qing with cold, calculating appraisal; 3rd layer of Qi Condensation.", 200);
        StoryCast.fromRelationship(cards, "Woman with the silver hairpin (Unknown)",
                "She views Su Qing with predatory interest after discovering his twenty-five-day advancement; 5th layer of Qi Condensation.", 200);
        StoryCast.fromRelationship(cards, "Pale boy (Deceased)", "Dragged away to the Enforcement Hall.", 200);
        StoryCast.Card bai = StoryCast.find(cards, "Bai Wanqing");
        assertEquals("8th layer of Qi Condensation", bai.level);
        assertEquals("She watches Su Qing with cold, calculating appraisal.", bai.feeling);
        assertTrue(bai.known());
        StoryCast.Card woman = StoryCast.find(cards, "Woman with the silver hairpin");
        assertEquals(StoryCast.INCIDENTAL, woman.source);
        assertNull(woman.name);
        assertNull(woman.role);
        assertFalse(woman.reviewed);
        assertTrue(StoryCast.find(cards, "Pale boy").dead());
        assertFalse(StoryCast.properName("Gaunt disciple"));
        assertTrue(StoryCast.properName("Liu"));
    }

    /** The cistern: the woman learns his speed; Bai Wanqing, not there, learns nothing. */
    @Test
    void knowledgeStaysWithWhoeverLearnedIt() {
        List<StoryCast.Card> cards = cast();
        StoryCast.applyPeople(26L, cards, List.of(person("new", "Woman with the silver hairpin", "She sees him as a useful dog.",
                new StoryCastKnow("Su Qing crossed three layers in 25 days", "he told her at the cistern, Day 25"))), 193);
        StoryCast.Card woman = StoryCast.find(cards, "Woman with the silver hairpin");
        assertEquals(1, woman.knows.size());
        assertTrue(StoryCast.find(cards, "Bai Wanqing").knows.isEmpty());
        String bai = StoryCast.hereCard(StoryCast.find(cards, "Bai Wanqing"), cards, "Su Qing");
        assertTrue(bai.contains("knows about Su Qing: nothing beyond what anyone could see"), bai);
        // The same exchange listed twice doesn't count two scenes
        StoryCast.applyPeople(26L, cards, List.of(person(String.valueOf(woman.id), "Woman with the silver hairpin", "Same.")), 193);
        assertEquals(1, woman.sceneCount());
    }

    /** The director decides she is Lu Qingyin: one card, her level from the world, her name still hidden. */
    @Test
    void theDirectorBindsAStrangerToHerCard() {
        List<StoryCast.Card> cards = cast();
        StoryCast.applyPeople(26L, cards, List.of(person("new", "Woman with the silver hairpin", "She sees him as a useful dog.",
                new StoryCastKnow("Su Qing crossed three layers in 25 days", "he told her"))), 193);
        StoryCast.Card temp = StoryCast.find(cards, "Woman with the silver hairpin");
        temp.id = 9L;
        List<StoryCast.Card> gone = StoryCast.applyDirector(26L, cards, List.of(new StoryCastStranger("Woman with the silver hairpin",
                "card:1", "The Lu clan wants a fast-rising novice as a tool", "test him", null, null, null, null, null, null, null)), List.of(), List.of());
        assertEquals(List.of(temp), gone);
        StoryCast.Card lu = StoryCast.find(cards, "Lu Qingyin");
        assertEquals("Woman with the silver hairpin", lu.label);
        assertEquals("mortal", lu.level);
        assertEquals("test him", lu.purpose);
        assertEquals(1, lu.knows.size());
        assertFalse(lu.known());
        String here = StoryCast.hereCard(lu, cards, "Su Qing");
        assertFalse(here.contains("Lu Qingyin"), here);
        assertFalse(here.contains("Qingyin"), here);
        assertTrue(here.contains("Woman with the silver hairpin (Su Qing hasn't heard their name; never write it)"), here);
        // Her name said aloud: now it shows
        StoryCast.applyPeople(26L, cards, List.of(new StoryCastPerson("1", "Woman with the silver hairpin", "Lu Qingyin", true,
                null, null, null, null, null, null, null, null, null, null, List.of(), List.of(), List.of())), 205);
        assertTrue(StoryCast.hereCard(lu, cards, "Su Qing").startsWith("- Lu Qingyin"));
    }

    /** A local play: the director called the gate disciple with the whip "new" with no name, beside Han Ba's card. */
    @Test
    void aNamelessNewStrangerWhoIsPlainlyACastMemberIsBound() {
        List<StoryCast.Card> cards = cast();
        StoryCast.find(cards, "Han Ba").role = "outer disciple posted at the gate";
        StoryCast.find(cards, "Han Ba").looks = "ugly and broad as a door, a flattened nose, a shaved head and a leather whip at his belt";
        StoryCast.applyPeople(26L, cards, List.of(person("new", "The gate disciple with the whip", "He sneers at the applicants.")), 5);
        StoryCast.Card temp = StoryCast.find(cards, "The gate disciple with the whip");
        temp.id = 9L;
        List<StoryCast.Card> gone = StoryCast.applyDirector(26L, cards, List.of(new StoryCastStranger("The gate disciple with the whip",
                "new", "the enforcer of the dormitory's secrets", "keep order", null, null, null, null, null, null, null)), List.of(), List.of());
        assertEquals(List.of(temp), gone);
        assertEquals("The gate disciple with the whip", StoryCast.find(cards, "Han Ba").label);
        // Someone who matches nobody stays new
        StoryCast.applyPeople(26L, cards, List.of(person("new", "An old cook", "Kind.")), 6);
        assertTrue(StoryCast.applyDirector(26L, cards, List.of(new StoryCastStranger("An old cook", "new", "a cook", "feed them",
                null, null, null, null, null, null, null)), List.of(), List.of()).isEmpty());
    }

    /** The player asked (2026-11-23): arts count, so a 2nd layer with a top art can beat a 3rd layer with none. */
    @Test
    void powerInTheSceneWeighsLevelsAndArts() {
        List<StoryCast.Card> cards = cast();
        StoryCast.Card han = StoryCast.find(cards, "Han Ba");
        han.nameKnown = true;
        String two = StoryCast.powerHere("Su Qing", "2nd layer of Qi Condensation", List.of(
                "Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)",
                "Flowing Cloud Sword (Yellow high sword art): Perfection"), List.of(han), cards);
        assertTrue(two.contains("Su Qing: 2nd layer of Qi Condensation; fights with Flowing Cloud Sword"), two);
        assertFalse(two.contains("Azure Mist Breathing Art"), two);
        assertTrue(two.contains("2 layers above Su Qing: only a trick or preparation"), two);
        assertTrue(two.contains("fights with Mortal high or Yellow low arts at Minor or Major (by role)"), two);
        han.level = "3rd layer of Qi Condensation";
        han.arts = new java.util.ArrayList<>(List.of("none"));
        String one = StoryCast.powerHere("Su Qing", "2nd layer of Qi Condensation", List.of("Flowing Cloud Sword (Yellow high sword art): Perfection"), List.of(han), cards);
        assertTrue(one.contains("1 layer above Su Qing: skill can win it"), one);
        han.level = "early Foundation Establishment";
        assertTrue(StoryCast.powerHere("Su Qing", "9th layer of Qi Condensation", List.of(), List.of(han), cards).contains("a whole realm above"));
        // Someone who can feel he is stronger acts with sense (the player, 2026-11-23: "they should have brain")
        String above = StoryCast.powerHere("Su Qing", "middle Foundation Establishment", List.of(), List.of(han), cards);
        assertTrue(above.contains("can tell Su Qing is stronger than them"), above);
        assertTrue(above.contains("People act with sense"));
        assertFalse(StoryCast.powerHere("Su Qing", "early Foundation Establishment", List.of(), List.of(han), cards).contains("is stronger than them"));
        // An art shown in a fight replaces the role default
        StoryCast.addArt(han, "Mortal high whip art (Iron Lash), Major");
        StoryCast.addArt(han, "Mortal high whip art (Iron Lash), Perfection");
        assertEquals(2, han.arts.size());
    }

    /** Story 30's Yellow concealment ring (2026-11-23): only worn, the shown layer is the player's, the rank limits who it stops. */
    @Test
    void aWornConcealmentHidesTheLayerNotTheStrength() {
        String stored = "a Yellow concealment ring (hides his layer from anyone who would sense it)";
        StoryCast.Concealment off = StoryCast.concealment(List.of("grey robe", stored));
        assertFalse(off.worn());
        assertTrue(StoryCast.concealNote("Su Qing", "2nd layer of Qi Condensation", off).contains("isn't wearing it"));
        StoryCast.Concealment on = StoryCast.concealment(List.of(stored + " (worn)"));
        String note = StoryCast.concealNote("Su Qing", "3rd layer of Qi Condensation", on);
        assertTrue(note.contains("he seems to be at the 2nd layer of Qi Condensation"), note);
        assertTrue(note.contains("still decides every contest"), note);
        StoryCast.Concealment set = StoryCast.concealment(List.of("a Yellow concealment ring (worn, showing the 1st layer)"));
        assertEquals("1st layer of Qi Condensation", StoryCast.shownLevel(set, "3rd layer of Qi Condensation"));
        // Han Ba (4th layer) is fooled; someone at Foundation Establishment sees through a Yellow ring
        List<StoryCast.Card> cards = cast();
        StoryCast.Card han = StoryCast.find(cards, "Han Ba");
        han.nameKnown = true;
        String fooled = StoryCast.powerHere("Su Qing", "3rd layer of Qi Condensation", List.of(), List.of(han), cards, set);
        assertTrue(fooled.contains("senses Su Qing only as 1st layer of Qi Condensation (the ring)"), fooled);
        han.level = "early Foundation Establishment";
        assertTrue(StoryCast.powerHere("Su Qing", "3rd layer of Qi Condensation", List.of(), List.of(han), cards, set).contains("sees through Su Qing's ring"));
        assertEquals(12, StoryCast.concealLimit("Profound"));
    }

    @Test
    void spreadIsTheOnlyWayAFactReachesSomeoneAway() {
        List<StoryCast.Card> cards = cast();
        StoryCast.applyDirector(26L, cards, List.of(), List.of(new StoryCastSpread("1", "2", "Su Qing crossed three layers in 25 days",
                "Lu Qingyin reported it to the Pill Hall that night")), List.of());
        assertEquals("Su Qing crossed three layers in 25 days", StoryCast.find(cards, "Bai Wanqing").knows.get(0).fact);
    }

    @Test
    void aNameNotHeardIsHiddenEverywhere() {
        List<StoryCast.Card> cards = cast();
        StoryCast.Card lu = StoryCast.find(cards, "Lu Qingyin");
        lu.label = "Woman with the silver hairpin";
        assertEquals("Woman with the silver hairpin smiled.", StoryCast.hideNames(cards, "Lu Qingyin smiled."));
        // Someone only heard of, with no label, keeps their name ("Patriarch Wei")
        assertEquals("Han Ba waits.", StoryCast.hideNames(cards, "Han Ba waits."));
    }

    /**
     * The player (2026-11-23): living people. Sex, age and origin are fixed once set; likes, dislikes, interests and habits
     * grow and change, a new like of something disliked moving it across; the narrator sees it all.
     */
    @Test
    void aCardLivesButItsFixedFactsNeverChange() {
        StoryCast.Card bai = new StoryCast.Card();
        bai.name = "Bai Wanqing";
        bai.nameKnown = true;
        var born = new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife("female", "24", "Lotus Hollow, south of Mistfoot",
                "clipped and polite, never raises her voice", List.of("taps her rings when bored"), List.of("rare herbs"),
                List.of("bitter tea"), List.of("Su Qing", "crowds"));
        StoryCast.applyLife(bai, born, true);
        // The memory step tries to change her sex and origin, and shows she now likes Su Qing
        var later = new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife("male", "40", "the capital", "loud",
                List.of("hums while sorting pills"), null, List.of("Su Qing"), null, "he saved her brother at the gate");
        StoryCast.applyLife(bai, later, false);
        assertEquals("female", bai.sex);
        assertEquals("24", bai.age);
        assertEquals("Lotus Hollow, south of Mistfoot", bai.origin);
        assertEquals("clipped and polite, never raises her voice", bai.voice, "the memory step doesn't change how she talks");
        assertEquals(List.of("bitter tea", "Su Qing"), bai.likes);
        assertEquals(List.of("crowds"), bai.dislikes);
        assertEquals(List.of("taps her rings when bored", "hums while sorting pills"), bai.habits);
        String here = StoryCast.hereCard(bai, List.of(bai), "Su Qing");
        assertTrue(here.contains("sex: female") && here.contains("from: Lotus Hollow") && here.contains("likes: bitter tea, Su Qing")
                && here.contains("habits: taps her rings when bored"), here);
        // An old card with none of it still reads
        var old = GameDefs.read("{\"name\":\"Han Ba\",\"nameKnown\":true}", StoryCast.Card.class);
        assertTrue(old.likes.isEmpty());
        assertFalse(StoryCast.hereCard(old, List.of(old), "Su Qing").contains("likes"));
    }

    /** Story 30: "Hall Master Yan Kuo" turned every "Pill Hall" into "Pill Enforcement Hall guard (heavy aura)". */
    @Test
    void aTitleInAHiddenNameIsLeftAlone() {
        StoryCast.Card yan = new StoryCast.Card();
        yan.name = "Hall Master Yan Kuo";
        yan.label = "Enforcement Hall guard (heavy aura)";
        yan.nameKnown = false;
        List<StoryCast.Card> cards = List.of(yan);
        assertEquals("The Pill Hall wants him; the Enforcement Hall master waits.",
                StoryCast.hideNames(cards, "The Pill Hall wants him; the Enforcement Hall master waits."));
        assertEquals("Enforcement Hall guard (heavy aura) arrived. Enforcement Hall guard (heavy aura) nodded.",
                StoryCast.hideNames(cards, "Hall Master Yan Kuo arrived. Yan Kuo nodded."));
    }

    /**
     * The player (2026-11-23): Bai Wanqing's promise broke with no sign, and her reason was made up when asked. A deal's fate
     * is decided once by the director, its sign and break are shown, and its truth is given only when its breaker is asked.
     */
    @Test
    void aDealIsDecidedOnceAndBreaksInSight() {
        var l = com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY;
        l = StoryServiceImpl.withDealUpdates(l, List.of(
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealUpdate("Bai Wanqing",
                        "erases the Deep Edge patrol order by sunrise and grants a month of seclusion; Su Qing serves the Pill Hall", "Day 13, Month 3, Year 1"),
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealUpdate("Chen", "pays 5 silver for the herbs", null)),
                null, "Day 12, Month 3, Year 1");
        assertEquals(2, l.pacts().size());
        String forDirector = StoryServiceImpl.dealsForDirector(l, "Day 12, Month 3, Year 1");
        assertTrue(forDirector.contains("1. Bai Wanqing: erases the Deep Edge patrol order"), forDirector);
        assertTrue(forDirector.contains("fate UNDECIDED"), forDirector);
        assertTrue(StoryServiceImpl.dealsForKeeper(l).startsWith("1. Bai Wanqing"));
        assertFalse(StoryServiceImpl.dealsForKeeper(l).contains("fate"));
        // A break with no reason becomes keep; a break with a real cause holds, and a second decision never changes it
        var noReason = new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate(1, "break", "", "", "Day 14");
        assertEquals("keep", StoryServiceImpl.withDealFates(null, l, List.of(noReason)).pacts().get(0).fate());
        l = StoryServiceImpl.withDealFates(null, l, List.of(
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate(1, "break", "hand",
                        "Hall Master Yan Kuo overruled her to sacrifice the Seventh Dormitory", "the patrol notice is still pinned to his door",
                        "Day 15: Enforcement Hall agents come to take him to the patrol"),
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate(2, "keep", null, null, null)),
                "Day 12, Month 3, Year 1", by -> false, true);
        l = StoryServiceImpl.withDealFates(null, l, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate(1, "keep", null, null, null)));
        assertEquals("break", l.pacts().get(0).fate());
        assertEquals("keep", l.pacts().get(1).fate());
        // The narrator: the sign and a visible break, never the reason
        String note = StoryServiceImpl.dealsNote(l, "I meditate");
        assertTrue(note.contains("Deals in force, which hold: Chen: pays 5 silver"), note);
        assertTrue(note.contains("the patrol notice is still pinned to his door"), note);
        assertTrue(note.contains("Don't explain why"), note);
        assertFalse(note.contains("overruled"), note);
        // The memory step sees it broken; the truth comes only when she is asked
        l = StoryServiceImpl.withDealUpdates(l, null, List.of(
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEnd(1, "broken", "agents came for him on Day 15")), "Day 15, Month 3, Year 1");
        assertEquals("broken", l.pacts().get(0).status());
        assertTrue(StoryServiceImpl.dealsForKeeper(l).startsWith("1. Chen"));
        assertFalse(String.valueOf(StoryServiceImpl.dealsNote(l, "I go back to my room")).contains("overruled"));
        String asked = StoryServiceImpl.dealsNote(l, "*I grab Bai Wanqing's collar* Why did you not keep your word?");
        assertTrue(asked.contains("Hall Master Yan Kuo overruled her"), asked);
        assertFalse(StoryServiceImpl.mentions("the Hall is quiet", "Hall Master Yan Kuo"));
    }

    private static com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate fate(int n, String fate, String cause) {
        return new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate(n, fate, cause, "the reason", "a sign", "Day 40: it shows");
    }

    private static com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealUpdate deal(String by, String terms, boolean lasting) {
        return new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealUpdate(by, terms, null, lasting);
    }

    /** The player (2026-11-23): a break comes from the situation, never at random, and rarely. */
    @Test
    void aBreakNeedsARealCauseAndIsRare() {
        String day = "Day 1, Month 4, Year 1";
        var l = StoryServiceImpl.withDealUpdates(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY,
                List.of(deal("Bai Wanqing", "gets him a seclusion permit", false), deal("Chen", "sells him a map", false),
                        deal("Han Ba", "keeps quiet about the well", false)), null, day);
        java.util.function.Predicate<String> baiHasAWant = by -> by.equals("Bai Wanqing");
        // "want" only for someone whose card already has one; "player" only after a strain; "hand" only with someone behind the plot
        assertEquals("keep", StoryServiceImpl.withDealFates(null, l, List.of(fate(2, "break", "want")), day, baiHasAWant, false).pacts().get(1).fate());
        assertEquals("keep", StoryServiceImpl.withDealFates(null, l, List.of(fate(2, "break", "player")), day, baiHasAWant, true).pacts().get(1).fate());
        assertEquals("keep", StoryServiceImpl.withDealFates(null, l, List.of(fate(2, "break", "hand")), day, baiHasAWant, false).pacts().get(1).fate());
        assertEquals("keep", StoryServiceImpl.withDealFates(null, l, List.of(fate(2, "break", "none")), day, baiHasAWant, true).pacts().get(1).fate());
        // A real cause holds, and then a second break at once is refused: one at a time
        l = StoryServiceImpl.withDealFates(null, l, List.of(fate(1, "break", "want"), fate(2, "break", "hand")), day, baiHasAWant, true);
        assertEquals("break", l.pacts().get(0).fate());
        assertEquals("want", l.pacts().get(0).cause());
        assertEquals("keep", l.pacts().get(1).fate());
        assertTrue(StoryServiceImpl.dealsForDirector(l, day).contains("No deal may be decided to break now"));
        // After it broke: still a month apart
        l = StoryServiceImpl.withDealUpdates(l, null, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEnd(1, "broken", "no permit")), "Day 10, Month 4, Year 1");
        assertEquals("keep", StoryServiceImpl.withDealFates(null, l, List.of(fate(2, "break", "hand")), "Day 10, Month 4, Year 1", baiHasAWant, true).pacts().get(2).fate());
        assertEquals("break", StoryServiceImpl.withDealFates(null, l, List.of(fate(2, "break", "hand")), "Day 5, Month 5, Year 1", baiHasAWant, true).pacts().get(2).fate());
    }

    /** A secretary or subordinate: never dropped, and turns only on what the story showed since the last decision. */
    @Test
    void aLastingDealTurnsOnlyOnWhatTheStoryShowed() {
        String day = "Day 1, Month 4, Year 1";
        var l = StoryServiceImpl.withDealUpdates(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY,
                List.of(deal("Bai Wanqing", "serves as Su Qing's secretary from now on", true)), null, day);
        assertTrue(StoryServiceImpl.dealsForKeeper(l).contains("(lasting)"));
        l = StoryServiceImpl.withDealFates(null, l, List.of(fate(1, "keep", "none")), day, by -> true, true);
        // Nine more one-off deals: the oldest one-offs go, the secretary stays
        for (int i = 0; i < 9; i++) l = StoryServiceImpl.withDealUpdates(l, List.of(deal("Trader " + i, "sells item " + i, false)), null, day);
        assertEquals(8, l.pacts().size());
        assertEquals("Bai Wanqing", l.pacts().get(0).by());
        // Asked to turn with nothing shown: stays loyal
        l = StoryServiceImpl.withDealFates(null, l, List.of(fate(1, "break", "player")), "Day 20, Month 4, Year 1", by -> true, true);
        assertEquals("keep", l.pacts().get(0).fate());
        // He humiliates her on screen: now she may turn, for that cause
        l = StoryServiceImpl.withDealUpdates(l, null, null, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEvent(1, "strain",
                "he struck her in front of the Pill Hall")), "Day 20, Month 4, Year 1");
        assertEquals(1, l.pacts().get(0).strainsSince());
        // The memory step calling his own broken promise "broken" only strains a lasting deal; it doesn't end it
        var struck = StoryServiceImpl.withDealUpdates(l, null, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEnd(1,
                "broken", "he took back her pay", "player")), "Day 20, Month 4, Year 1");
        assertTrue(struck.pacts().get(0).open());
        assertEquals(2, struck.pacts().get(0).strainsSince());
        l = StoryServiceImpl.withDealFates(null, l, List.of(fate(1, "break", "player")), "Day 20, Month 4, Year 1", by -> true, true);
        assertEquals("break", l.pacts().get(0).fate());
        assertEquals(0, l.pacts().get(0).strainsSince());
        // For a week only the sign shows; she still serves and nobody calls it broken
        String turning = StoryServiceImpl.dealsNote(l, "I call her over", "Day 22, Month 4, Year 1");
        assertTrue(turning.contains("only show this sign") && turning.contains("until Day 27, Month 4, Year 1"), turning);
        assertFalse(turning.contains("show plainly on screen who failed"), turning);
        assertTrue(StoryServiceImpl.dealsNote(l, "I call her over", "Day 27, Month 4, Year 1").contains("show plainly on screen who failed"));
        assertEquals("Day 30, Month 12, Year 1", StoryServiceImpl.dateOfDay(360));
        // A moment that is past or under a week away is no moment
        assertTrue(StoryServiceImpl.breaksTooSoon("The deal broke on Day 3, Month 2, Year 1, when he struck him", "Day 3, Month 2, Year 1"));
        assertTrue(StoryServiceImpl.breaksTooSoon("Day 6, Month 2: he flees", "Day 3, Month 2, Year 1"));
        assertFalse(StoryServiceImpl.breaksTooSoon("Day 10, Month 2, Year 1: he flees to Mistfoot", "Day 3, Month 2, Year 1"));
        assertFalse(StoryServiceImpl.breaksTooSoon("the next time he is sent with a message", "Day 3, Month 2, Year 1"));
        // Back to keep only after he wins her over
        l = StoryServiceImpl.withDealFates(null, l, List.of(fate(1, "keep", "none")), "Day 25, Month 4, Year 1", by -> true, true);
        assertEquals("break", l.pacts().get(0).fate());
        l = StoryServiceImpl.withDealUpdates(l, null, null, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEvent(1, "mend",
                "he saved her from the Hall Master's men")), "Day 26, Month 4, Year 1");
        l = StoryServiceImpl.withDealFates(null, l, List.of(fate(1, "keep", "none")), "Day 26, Month 4, Year 1", by -> true, true);
        assertEquals("keep", l.pacts().get(0).fate());
        // A one-off deal never changes, whatever is shown
        var once = StoryServiceImpl.withDealUpdates(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY,
                List.of(deal("Chen", "sells him a map", false)), null, day);
        once = StoryServiceImpl.withDealFates(null, once, List.of(fate(1, "keep", "none")), day, by -> true, true);
        once = StoryServiceImpl.withDealUpdates(once, null, null, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEvent(1, "strain", "he insulted Chen")), day);
        assertEquals("keep", StoryServiceImpl.withDealFates(null, once, List.of(fate(1, "break", "player")), "Day 9, Month 5, Year 1", by -> true, true).pacts().get(0).fate());
    }

    /** An old save's plain deal lines still read, as open deals with no fate yet. */
    @Test
    void oldDealLinesStillRead() {
        var x = GameDefs.read("{\"ledger\":{\"deals\":[\"Bai Wanqing: a month of seclusion\"]}}",
                com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryExtras.class);
        var deals = x.ledgerOrEmpty().dealsNow();
        assertEquals(1, deals.size());
        assertTrue(deals.get(0).open());
        assertTrue(StoryServiceImpl.dealsForDirector(x.ledgerOrEmpty(), null).contains("fate UNDECIDED"));
        // Written back as deals with fates, the old lines go
        var round = GameDefs.read(GameDefs.write(x.ledgerOrEmpty().withPacts(deals)),
                com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.class);
        assertNull(round.deals());
        assertEquals("Bai Wanqing: a month of seclusion", round.pacts().get(0).terms());
    }

    /** Story 30's broken blades: what struck the player with no cause shown waits for the director to answer it. */
    @Test
    void unexplainedThingsWaitForAnAnswer() {
        var l = com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY;
        l = StoryServiceImpl.withLooseEnds(l, List.of("A patrol was found dead with broken blades; who killed them is unknown",
                "Someone took his ration token"), null);
        assertEquals("1. A patrol was found dead with broken blades; who killed them is unknown\n2. Someone took his ration token",
                StoryServiceImpl.looseList(l));
        l = StoryServiceImpl.withLooseEnds(l, null, List.of(1));
        assertEquals(List.of("Someone took his ration token"), l.loose());
        assertNull(StoryServiceImpl.looseList(StoryServiceImpl.withLooseEnds(l, null, List.of(1))));
        var arc = GameDefs.read("{\"title\":\"x\"}", com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcPlan.class);
        assertTrue(StoryServiceImpl.directorRunsNow(arc, 100, 102, StoryServiceImpl.NEW_DEAL + "a month of seclusion"));
        assertTrue(StoryServiceImpl.directorRunsNow(arc, 100, 102, StoryServiceImpl.NEW_LOOSE + "the broken blades"));
    }

    /** The player asked (2026-11-22): levels grow by the calendar at the world's pace, and stop at the 9th layer. */
    @Test
    void theCalendarMovesCultivatorsOn() {
        List<StoryCast.Card> cards = cast();
        StoryCast.grow(26L, cards, "Day 26, Month 3, Year 1");
        assertEquals("mortal", StoryCast.find(cards, "Lu Qingyin").level);
        StoryCast.grow(26L, cards, "Day 3, Month 8, Year 1");
        assertEquals("1st layer of Qi Condensation", StoryCast.find(cards, "Lu Qingyin").level);
        assertEquals("Day 3, Month 8, Year 1", StoryCast.find(cards, "Lu Qingyin").levelAsOf);
        StoryCast.grow(26L, cards, "Day 3, Month 8, Year 6");
        assertEquals("9th layer of Qi Condensation", StoryCast.find(cards, "Lu Qingyin").level);
        // Stuck: no pace, no growth
        assertEquals("8th layer of Qi Condensation", StoryCast.find(cards, "Bai Wanqing").level);
    }

    @Test
    void thePanelLineGoesBothWays() {
        List<StoryCast.Card> cards = cast();
        StoryCast.Card han = StoryCast.find(cards, "Han Ba");
        han.nameKnown = true;
        han.feeling = "He is terrified of Su Qing.";
        StoryCast.learn(han, new StoryCast.Know("Su Qing knows about his deal with Steward Qiu", "Su Qing blackmailed him"));
        String line = StoryCast.mirrorLine(han, cards);
        assertEquals("He is terrified of Su Qing. Knows: Su Qing knows about his deal with Steward Qiu (Su Qing blackmailed him).", line);
        StoryCast.fromMirror(han, "He hates Su Qing now. Knows: Su Qing reached the 3rd layer (rumour); his name.");
        assertEquals("He hates Su Qing now.", han.feeling);
        assertEquals(2, han.knows.size());
        assertEquals("rumour", han.knows.get(0).how);
        assertNull(han.knows.get(1).how);
    }

    @Test
    void theDirectorRunsWhenSomethingHappens() {
        List<StoryCast.Card> cards = cast();
        MemoryUpdate quiet = GameDefs.read("{}", MemoryUpdate.class);
        assertNull(StoryServiceImpl.directorDue(cards, quiet, "Day 25, Month 3, Year 1", "Day 25, Month 3, Year 1"));
        // A new day or place no longer calls the director (story 30 was replanned five times in a few days)
        assertNull(StoryServiceImpl.directorDue(cards, quiet, "Day 25, Month 3, Year 1", "Day 26, Month 3, Year 1"));
        MemoryUpdate moved = GameDefs.read("{\"movedPlace\":true}", MemoryUpdate.class);
        assertNull(StoryServiceImpl.directorDue(cards, moved, null, null));
        MemoryUpdate beat = GameDefs.read("{\"beatHappened\":true}", MemoryUpdate.class);
        assertEquals("the current beat happened", StoryServiceImpl.directorDue(cards, beat, null, null));
        StoryCast.find(cards, "Han Ba").reviewed = false;
        assertTrue(StoryServiceImpl.directorDue(cards, quiet, null, null).startsWith(StoryServiceImpl.NEW_PERSON));
        com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcPlan arc = GameDefs.read("{\"title\":\"x\"}",
                com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcPlan.class);
        assertTrue(StoryServiceImpl.directorRunsNow(arc, 100, 102, StoryServiceImpl.NEW_PERSON + "a guard"));
        assertFalse(StoryServiceImpl.directorRunsNow(arc, 100, 104, "the current beat happened"));
        assertTrue(StoryServiceImpl.directorRunsNow(arc, 100, 108, "the current beat happened"));
        assertFalse(StoryServiceImpl.directorRunsNow(arc, 100, 106, null));
        assertTrue(StoryServiceImpl.directorRunsNow(arc, 100, 112, null));
    }

    /** The player asked (2026-11-23) for a player-led pace: protected time and deals hold. */
    @Test
    void protectedTimeAndDealsHold() {
        com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger l = com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY
                .withSafe("Day 30, Month 3, Year 1", "a month of seclusion granted by Bai Wanqing")
                .withDeals(List.of("Bai Wanqing: lifts the Deep Edge order and grants a month of seclusion from Day 6"));
        String inside = StoryServiceImpl.paceNote(l, "Day 12, Month 3, Year 1");
        assertTrue(inside.contains("Protected until Day 30, Month 3, Year 1 (a month of seclusion granted by Bai Wanqing)"), inside);
        // An old save's plain deal line holds for the narrator until the director decides it
        assertTrue(StoryServiceImpl.dealsNote(l, null).contains("Deals in force, which hold: Bai Wanqing: lifts the Deep Edge order"));
        assertFalse(StoryServiceImpl.paceNote(l, "Day 1, Month 4, Year 1").contains("Protected until"));
        assertTrue(StoryServiceImpl.paceNote(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger.EMPTY, null).startsWith("Pace: this story is player-led"));
        // Leads: at most three, kept when the director gives none, listed by /leads, never pushed
        var withLeads = StoryServiceImpl.leadsFrom(l, List.of("A grave on Bamboo Ridge", "The rest-day auction", "Xiao Tao's brother", "A fourth"));
        assertEquals(3, withLeads.leads().size());
        assertEquals(withLeads.leads(), StoryServiceImpl.leadsFrom(withLeads, List.of()).leads());
        assertTrue(StoryServiceImpl.leadsPanel(withLeads.leads()).contains("1. A grave on Bamboo Ridge"));
        assertTrue(StoryServiceImpl.leadsPanel(null).contains("None yet"));
        assertTrue(StoryServiceImpl.paceNote(withLeads, null).contains("Never push one"));
    }

    @Test
    void whoIsHere() {
        List<StoryCast.Card> cards = cast();
        StoryCast.find(cards, "Bai Wanqing").lastSeq = 201;
        StoryCast.find(cards, "Han Ba").nameKnown = true;
        List<StoryCast.Card> here = StoryCast.present(cards, 201, "*I look for Han Ba*");
        assertEquals(2, here.size());
        assertFalse(here.contains(StoryCast.find(cards, "Lu Qingyin")));
    }

    /** Campus Days (2026-11-26): the hero's own family was marked as names not heard yet. */
    @Test
    void someoneTheHeroAlreadyKnowsStartsWithTheirNameKnown() {
        StoryCast.Card ayah = StoryCast.fromSeed(new StoryCast.SeedPerson("Hamzah bin Yusof", "his father", "", 0, "", "", "", "", "",
                List.of(), List.of(), null, true), "Day 1");
        assertTrue(ayah.nameKnown);
        StoryCast.Card stranger = StoryCast.fromSeed(new StoryCast.SeedPerson("Sanjit Singh", "roommate", "", 0, "", "", "", "", "",
                List.of(), List.of(), null, false), "Day 1");
        assertFalse(stranger.nameKnown);
        assertFalse(StoryCast.fromSeed(new StoryCast.SeedPerson("Elder Mu", "elder", "", 0, "", "", "", "", "", List.of(), List.of()),
                "Day 1").nameKnown, "not said: a stranger, as before");
    }
}
