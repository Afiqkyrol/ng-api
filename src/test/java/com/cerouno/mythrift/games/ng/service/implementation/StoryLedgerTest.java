package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PowerChange;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryExtras;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.entity.DtStoryMessage;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the code counts and remembers beyond the main balance: other counters, arts, training days, the shop, the calendar. */
class StoryLedgerTest {

    private static StatusFields card(String power) {
        return new StatusFields("9 copper", List.of(), List.of(), "Mortal", power);
    }

    @Test
    void contributionIsCountedLikeQi() {
        String before = "Qi Points 58; breakthrough needs 100; Contribution 20; missions: none";
        List<PowerChange> changes = List.of(new PowerChange("+2 Qi Points", "Qi Points", 2, "training"),
                new PowerChange("10 contribution points", "Contribution", 10, "four hours at the woodpiles"));
        // The keeper copied a wrong panel for both
        StatusFields counted = StoryServiceImpl.countPower(before, card("Qi Points 61; breakthrough needs 100; Contribution 40"), changes);
        assertEquals("Qi Points 60; breakthrough needs 100; Contribution 30", counted.power());
    }

    @Test
    void aCounterTheLastLineDidntHaveIsLeftToTheKeeper() {
        StatusFields counted = StoryServiceImpl.countPower("Qi Points 30", card("Qi Points 30; Contribution 10"),
                List.of(new PowerChange("Contribution", 10, "work")));
        assertEquals("Qi Points 30; Contribution 10", counted.power());
    }

    @Test
    void numbersWithCommasAreRead() {
        StatusFields counted = StoryServiceImpl.countPower("Qi Points 1,600; breakthrough needs 3,200", card("Qi Points 1,600"),
                List.of(new PowerChange("Qi Points", 64, "seclusion")));
        assertTrue(counted.power().startsWith("Qi Points 1664"));
    }

    @Test
    void practiceDaysAreCountedFromTheChanges() {
        List<String> before = List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)",
                "Azure Mist Swordplay (Mortal high sword art): Initial, 9 practice days");
        // The keeper bumped the days by itself to 12 and listed one practice day
        StatusFields now = card("Qi Points 60").withArts(List.of(before.get(0),
                "Azure Mist Swordplay (Mortal high sword art): Minor, 12 practice days"));
        StatusFields counted = StoryServiceImpl.countPractice(before, now,
                List.of(new PowerChange("Azure Mist Swordplay practice days", 1, "practice")));
        assertEquals("Azure Mist Swordplay (Mortal high sword art): Minor, 10 practice days", counted.arts().get(1));
        assertEquals(before.get(0), counted.arts().get(0));
    }

    @Test
    void aNewArtStartsFromWhatTheKeeperWrote() {
        StatusFields now = card("Qi Points 60").withArts(List.of("Iron Palm (Mortal mid palm art): Initial, 0 practice days"));
        StatusFields counted = StoryServiceImpl.countPractice(List.of(), now, List.of(new PowerChange("Iron Palm", 1, "practice")));
        assertEquals("Iron Palm (Mortal mid palm art): Initial, 1 practice days", counted.arts().get(0));
    }

    /** Story 21: an evening of training and then three more hours the same night both counted. */
    @Test
    void trainingCountsOnceADay() {
        PowerChange evening = new PowerChange("Training (Evening): +2 Qi Points", "Qi Points", 2, "evening training");
        assertEquals(List.of(evening), StoryServiceImpl.trainingOncePerDay(21L, List.of(evening, evening), null, "Day 4, Month 3, Year 1"));
        assertEquals(List.of(), StoryServiceImpl.trainingOncePerDay(21L, List.of(evening), "Day 4, Month 3, Year 1", "Day 4, Month 3, Year 1"));
        assertEquals(List.of(evening), StoryServiceImpl.trainingOncePerDay(21L, List.of(evening), "Day 3, Month 3, Year 1", "Day 4, Month 3, Year 1"));
        // Seclusion, missions and stones are not training
        PowerChange seclusion = new PowerChange("Training (Seclusion/Study): +8 Qi Points", "Qi Points", 8, "seclusion study");
        PowerChange mission = new PowerChange("Reward: +15 Qi Points", "Qi Points", 15, "The Well's Secret A");
        assertEquals(List.of(seclusion, mission), StoryServiceImpl.trainingOncePerDay(21L, List.of(seclusion, mission),
                "Day 4, Month 3, Year 1", "Day 4, Month 3, Year 1"));
    }

    /** Story 26: a four-day time skip from Day 20 (already trained) to Day 24 kept one day's gains and dropped three. */
    @Test
    void aTimeSkipTrainsOnEachDayItCovers() {
        String d20 = "Day 20, Month 3, Year 1", d24 = "Day 24, Month 3, Year 1";
        PowerChange qi = new PowerChange("Training 4 points", "Qi Points", 4, "training");
        PowerChange work = new PowerChange("Work 4 hours, Training 4 points (25 + 4 = 29), Contribution 50 + 10 = 60", "Contribution", 10, "work");
        List<PowerChange> fourDays = List.of(qi, work, qi, work, qi, work, qi, work);
        assertEquals(fourDays, StoryServiceImpl.trainingOncePerDay(26L, fourDays, d20, d20, d24, null));
        // A fifth day's gain in a four-day skip is still too many
        List<PowerChange> fiveQi = List.of(qi, qi, qi, qi, qi);
        assertEquals(4, StoryServiceImpl.trainingOncePerDay(26L, fiveQi, d20, d20, d24, null).size());
        // Day 20 not trained yet: it counts too
        assertEquals(5, StoryServiceImpl.trainingDays("Day 19, Month 3, Year 1", d20, d24));
        // One day, as before
        assertEquals(0, StoryServiceImpl.trainingDays(d20, d20, d20));
        assertEquals(1, StoryServiceImpl.trainingDays(d20, d20, "Day 21, Month 3, Year 1"));
    }

    /** Story 26, seq 162: taking The Silent Witness's B gave only the day's training, not its 80 Qi Points. */
    @Test
    void takingAMissionPathNamesItsReward() {
        DtStoryMessage offer = narrator("...the barrier has shattered.\n\n━━━━━━━━━━━━━━━━━━━━\nActive Mission: [Choice] The Silent Witness\n"
                + "A: Check on the disciple under the floorboards, potentially saving him or finding he has expired. (Reward: 40 Qi Points)\n"
                + "B: Leave the disciple and immediately begin practicing the Azure Mist Swordplay to consolidate your new cultivation level. (Reward: 80 Qi Points)\n"
                + "━━━━━━━━━━━━━━━━━━━━");
        String note = StoryServiceImpl.missionTakenNote(List.of(offer),
                "*Leave the disciple and immediately begin practicing the Azure Mist Swordplay to consolidate your new cultivation level*");
        assertTrue(note.contains("path B of the System mission \"The Silent Witness\" (Reward: 80 Qi Points)"), note);
        assertTrue(StoryServiceImpl.missionTakenNote(List.of(offer), "I choose A").contains("Reward: 40 Qi Points"));
        assertNull(StoryServiceImpl.missionTakenNote(List.of(offer), "*I go to the window and look outside.*"));
        // The /system panel's one-line form
        DtStoryMessage panel = narrator("Active Mission: [Choice] The Watcher's Gift | A: Dismantle the talisman. (Reward: 40 Qi Points) | B: Ignore the talisman. (Reward: 80 Qi Points)");
        assertTrue(StoryServiceImpl.missionTakenNote(List.of(offer, panel), "*I ignore the talisman and go back to bed*").contains("80 Qi Points"));
        // An older offer isn't open once a newer reply has none
        assertNull(StoryServiceImpl.missionTakenNote(List.of(offer, narrator("Active Mission: none")), "B"));
    }

    private static final String CAST = "WORLD\n\nThe Azure Continent is vast.\n\n"
            + "Han Ba is an outer disciple posted at the gate to keep the queue in order, twenty-six, at the fourth layer of "
            + "Qi Condensation: ugly and broad as a door. He has been stuck at the 4th layer for three years.\n\n"
            + "Lu Qingyin is an applicant in the queue, nineteen, a daughter of a lesser branch of the Lu clan: tall and slender, "
            + "with long black hair held with a silver pin. She stands alone, aloof and proud. Still a mortal applicant, she has "
            + "a double root of water and metal: she will grow about twice as fast as an ordinary disciple, a layer every four "
            + "to six months.\n\nThe Enforcement Hall keeps the sect's laws.";

    @Test
    void theCastsLevelsAreRead() {
        Map<String, String> cast = StoryServiceImpl.castLevels(CAST);
        assertEquals("4th layer of Qi Condensation", cast.get("Han Ba"));
        assertTrue(cast.get("Lu Qingyin").contains("Still a mortal applicant"), cast.get("Lu Qingyin"));
        assertTrue(cast.get("Lu Qingyin").contains("a layer every four to six months"));
        assertFalse(cast.containsKey("The Enforcement Hall"));
        assertEquals("Foundation Establishment", StoryServiceImpl.levelIn("an elder at Foundation Establishment"));
    }

    /** The player asked (2026-11-22): every level in full; nine layers of Qi Condensation, then early/middle/late stages. */
    @Test
    void levelsAreWrittenInFull() {
        assertEquals("3rd layer of Qi Condensation", StoryServiceImpl.levelIn("3rd layer"));
        assertEquals("8th layer of Qi Condensation", StoryServiceImpl.levelIn("She is at the 8th layer of Qi Condensation"));
        assertEquals("late Golden Core", StoryServiceImpl.levelIn("the Great Elder at late Golden Core"));
        assertEquals("peak Golden Core", StoryServiceImpl.levelIn("an old blind swordsman at the peak of Golden Core"));
        assertEquals("middle Golden Core", StoryServiceImpl.levelIn("a towering man at middle Golden Core"));
        assertEquals("early Foundation Establishment", StoryServiceImpl.levelIn("Foundation Establishment (early stage)"));
        assertEquals("9th layer of Qi Condensation", StoryServiceImpl.levelIn("at the peak of the 9th layer with a single fire root"));
        assertEquals("3rd layer of Body Tempering", StoryServiceImpl.levelIn("now at the third layer of Body Tempering"));
        assertEquals("2nd layer of Qi Condensation", StoryServiceImpl.levelIn("the 2nd layer of the old tower"));
        Map<String, String> rels = new LinkedHashMap<>();
        rels.put("Elder Mo (Elder)", "An old swordsman; early Foundation Establishment");
        rels.put("Lu Zhan (Inner Disciple)", "Arrogant; 9th layer of Qi Condensation");
        String note = StoryServiceImpl.fightNote("3rd layer of Qi Condensation", rels, Map.of(), "Elder Mo and Lu Zhan");
        assertTrue(note.contains("They are at the 3rd layer of Qi Condensation."), note);
        assertTrue(note.contains("Elder Mo: early Foundation Establishment (a whole realm above them)"), note);
        assertTrue(note.contains("Lu Zhan: 9th layer of Qi Condensation (6 layers above them)"), note);
        assertTrue(StoryServiceImpl.rankNote("3rd layer").contains("Their cultivation level: 3rd layer of Qi Condensation."));
        assertNull(StoryServiceImpl.rankNote("Iron rank adventurer"));
    }

    /** Story 26, seq 186: a 3-day sword art floored a woman "at least at the 5th layer" in one reply. */
    @Test
    void aFightNamesTheLevelsAndTheGap() {
        assertTrue(StoryServiceImpl.isFight("*i feign to give the parchment to get closer then, Use the Azure Mist Swordplay to strike at the woman*"));
        assertFalse(StoryServiceImpl.isFight("*I hand over the parchment.*"));
        assertFalse(StoryServiceImpl.isFight("/system"));
        // Story 30: grappling is fighting, and so is anything done while a blow is coming
        assertTrue(StoryServiceImpl.isFight("*I seize Han Ba's wrist, my gaze locked onto his eyes as I force his arm downward.*"));
        assertTrue(StoryServiceImpl.isFight("*I stare back at him.*", "...his fist tightening as he pulls back to swing."));
        assertFalse(StoryServiceImpl.isFight("*I stare back at him.*", "He smiles and pours the tea."));
        Map<String, String> rels = new LinkedHashMap<>();
        rels.put("Han Ba (Gate Disciple)", "A brutal gate disciple who hates Su Qing.");
        rels.put("Steward Qiu (Steward)", "An observant steward.");
        String note = StoryServiceImpl.fightNote("3rd layer of Qi Condensation", rels, StoryServiceImpl.castLevels(CAST),
                "*I strike at Han Ba*\nHan Ba sneers.");
        assertTrue(note.contains("Han Ba: 4th layer of Qi Condensation (1 layer above them)"), note);
        assertFalse(note.contains("Steward Qiu"));
        assertTrue(note.contains("still undecided when this reply ends"));
        rels.put("Han Ba (Gate Disciple)", "A brutal gate disciple; 6th layer of Qi Condensation");
        assertTrue(StoryServiceImpl.fightNote("3rd layer", rels, Map.of(), "Han Ba").contains("Han Ba: 6th layer of Qi Condensation (3 layers above them)"));
    }

    /** Story 26: at the 3rd layer, where its method stops, the shop's only manual went to the 2nd. */
    @Test
    void aCappedMethodAsksTheShopForAWayOn() {
        StatusFields at3 = new StatusFields(null, null, null, "3rd layer of Qi Condensation", "Qi Points 361", null, null)
                .withArts(List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)"));
        String note = StoryServiceImpl.methodCappedNote(at3);
        assertTrue(note.contains("goes beyond the 3rd layer"), note);
        StatusFields at2 = new StatusFields(null, null, null, "2nd layer of Qi Condensation", "Qi Points 361", null, null)
                .withArts(at3.arts());
        assertNull(StoryServiceImpl.methodCappedNote(at2));
    }

    /** The player asked (2026-11-22): mortal to the 3rd layer in 22 days should draw reactions. */
    @Test
    void aBreakthroughIsWeighedForAWeek() {
        Ledger rose = Ledger.EMPTY.withRose("3rd layer of Qi Condensation", "Day 25, Month 3, Year 1");
        String note = StoryServiceImpl.growthNote(rose, "Day 3, Month 3, Year 1", "Day 25, Month 3, Year 1");
        assertTrue(note.contains("3rd layer of Qi Condensation on Day 25, Month 3, Year 1, 23 days after"), note);
        assertTrue(StoryServiceImpl.growthNote(rose, null, "Day 32, Month 3, Year 1") != null);
        assertNull(StoryServiceImpl.growthNote(rose, null, "Day 3, Month 4, Year 1"));
        assertNull(StoryServiceImpl.growthNote(Ledger.EMPTY, null, "Day 25, Month 3, Year 1"));
    }

    /** Story 26: rising to the 3rd layer left "breakthrough needs 400"; the panel after said 800. */
    @Test
    void aBreakthroughMovesTheRequirementOn() {
        String before = "Qi Points 665; breakthrough needs 400; Contribution 90";
        StatusFields kept = card("Qi Points 265; breakthrough needs 400; Contribution 90");
        assertEquals("Qi Points 265; breakthrough needs 800; Contribution 90",
                StoryServiceImpl.nextRequirement(26L, before, kept, "Breakthrough: 665 - 400 = 265\nNext breakthrough needs: 800").power());
        assertEquals("Qi Points 265; breakthrough needs 800; Contribution 90",
                StoryServiceImpl.nextRequirement(26L, before, kept, "Qi Need to Breakthrough: 800 Points").power());
        // Stated nowhere: left alone
        assertEquals(kept.power(), StoryServiceImpl.nextRequirement(26L, before, kept, "The barrier shattered.").power());
        // The keeper moved it itself: left alone
        StatusFields moved = card("Qi Points 265; breakthrough needs 800");
        assertEquals(moved.power(), StoryServiceImpl.nextRequirement(26L, before, moved, "Next breakthrough needs: 900").power());
    }

    /** Story 26: a mission's +60 for choosing "aggressive training" was dropped as the day's second training. */
    @Test
    void aMissionRewardIsNotADaysTraining() {
        String d24 = "Day 24, Month 3, Year 1";
        String power = "Qi Points 41; breakthrough needs 200; Contribution 90; Copper 7; training 4/day, seclusion 8/day";
        PowerChange arena = new PowerChange("Qi Points", 60, "The Arena Challenge: aggressive training");
        assertEquals(List.of(arena), StoryServiceImpl.trainingOncePerDay(26L, List.of(arena), d24, d24, d24, power));
        PowerChange named = new PowerChange("Mission Completed (Reward: 20 Qi Points)", "Qi Points", 20, "training choice");
        assertEquals(List.of(named), StoryServiceImpl.trainingOncePerDay(26L, List.of(named), d24, d24, d24, null));
        // A day's training on a day already trained is still dropped
        PowerChange again = new PowerChange("Training: +4 Qi Points", "Qi Points", 4, "training");
        assertEquals(List.of(), StoryServiceImpl.trainingOncePerDay(26L, List.of(again), d24, d24, d24, power));
    }

    /** Story 30: the later date wins, so a reply that moved days on without a date line still moves the story. */
    @Test
    void theLaterDateWins() {
        assertEquals("Day 12, Month 3, Year 1", StoryServiceImpl.later("Day 6, Month 3, Year 1", "Day 12, Month 3, Year 1"));
        assertEquals("Day 6, Month 3, Year 1", StoryServiceImpl.later("Day 6, Month 3, Year 1", null));
        assertEquals("Day 1, Month 4, Year 1", StoryServiceImpl.later("Day 30, Month 3, Year 1", "Day 1, Month 4, Year 1"));
        assertNull(StoryServiceImpl.later(null, null));
    }

    @Test
    void thePanelDateIsRead() {
        assertEquals("Day 4, Month 3, Year 1", StoryServiceImpl.panelDate("...\nDate: Day 3, Month 3\n...\nDate: Day 4, Month 3\nName: Su Qing"));
        assertEquals("Day 15, Month 8, Year 2", StoryServiceImpl.panelDate("Date: Day 15, Month 8, Year 2"));
        assertNull(StoryServiceImpl.panelDate("no panel"));
        assertEquals(360 + 7 * 30 + 15, StoryServiceImpl.dayNumber("Day 15, Month 8, Year 2"));
    }

    /** Story 22's shop listing, as the narrator wrote it. */
    @Test
    void theShopListingIsFoundAndShownAgain() {
        String reply = "You mentally call upon the hidden interface.\n\n━━━━━━━━━━━━━━━━━━━━\nSystem Shop (Refresh in 30 days)\n"
                + "1. Azure Mist Breathing Manual (x1) - 30 Qi Points\n2. Basic Ironwood Dagger (x1) - 40 Qi Points\n"
                + "3. Vitality Pill (x3) - 25 Qi Points\n━━━━━━━━━━━━━━━━━━━━\n\nThe wind whispers.\n\nDate: Day 4, Month 3";
        String shop = StoryServiceImpl.shopListing(reply);
        assertEquals("System Shop (Refresh in 30 days)\n1. Azure Mist Breathing Manual (x1) - 30 Qi Points\n"
                + "2. Basic Ironwood Dagger (x1) - 40 Qi Points\n3. Vitality Pill (x3) - 25 Qi Points", shop);
        assertNull(StoryServiceImpl.shopListing("She talks about the pill shop in Mistfoot.\n1. Not a list"
                .replace("\n1. Not a list", "")));

        Ledger ledger = Ledger.EMPTY.withShop(shop, "Day 4, Month 3, Year 1");
        String note = StoryServiceImpl.shopNote(ledger, "Day 11, Month 3, Year 1", "system, open the shop");
        assertTrue(note.contains("7 days ago, on Day 4, Month 3, Year 1"));
        assertTrue(note.contains("2. Basic Ironwood Dagger (x1) - 40 Qi Points"));
        assertNull(StoryServiceImpl.shopNote(ledger, "Day 11, Month 3, Year 1", "I go to sleep"));
    }

    private static final String WORLD = """
            Some world text.

            CALENDAR (one event a line)
            Every month, day 1: the monthly ration of one low-grade spirit stone at the Outer Courtyard Office.
            Every month, days 10, 20 and 30: rest day; Mistfoot's great market and the Drifting Lantern auction.
            Month 9: the beast tide surges out of the deep Misty Forest.
            Month 10, day 1: the Outer Sect Trial begins.
            Year 2, month 6, day 1: the Misty Valley Secret Realm opens.

            ━━━━━━━━━━━━━━━━━━━━
            Month 4: not part of the calendar.
            """;

    @Test
    void theCalendarIsReadFromTheWorld() {
        List<StoryServiceImpl.CalendarEvent> events = StoryServiceImpl.calendarOf(WORLD);
        assertEquals(5, events.size());
        String note = StoryServiceImpl.calendarNote(WORLD, "Day 29, Month 3, Year 1");
        assertTrue(note.contains("If this reply goes on to Day 30, Month 3, that day is: rest day"));
        assertTrue(note.contains("If this reply goes on to Day 1, Month 4, that day is: the monthly ration"));
        assertFalse(note.contains("not part"));
        assertFalse(note.contains(".."));
        assertNull(StoryServiceImpl.calendarNote(WORLD, "Day 3, Month 3, Year 1"));

        String tide = StoryServiceImpl.calendarNote(WORLD, "Day 12, Month 9, Year 1");
        assertTrue(tide.contains("All of Month 9 is: the beast tide"));
        assertTrue(StoryServiceImpl.calendarNote(WORLD, "Day 30, Month 5, Year 2").contains("Day 1, Month 6, that day is: the Misty Valley"));
        assertFalse(StoryServiceImpl.calendarNote(WORLD, "Day 30, Month 5, Year 1").contains("Misty Valley"));
        assertNull(StoryServiceImpl.calendarNote("no calendar here", "Day 1, Month 4, Year 1"));
    }

    @Test
    void artsSurviveARewindToAnOldSnapshotAndTheSavedExtrasStillRead() {
        StatusFields was = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 10");
        StatusFields now = card("Qi Points 30").withArts(List.of("Iron Palm (Mortal mid palm art): Initial, 2 practice days"));
        assertEquals(now.arts(), StoryServiceImpl.keepPower(was, now).arts());
        assertEquals("Qi Points 10", StoryServiceImpl.keepPower(was, now).power());

        // Extras saved before the ledger existed
        StoryExtras old = GameDefs.read("{\"status\":{\"money\":\"9 copper\",\"items\":[],\"injuries\":[],\"rank\":\"Mortal\","
                + "\"power\":\"Qi Points 58\"},\"contract\":null,\"contractsDone\":0,\"board\":null,\"boardSeq\":null,"
                + "\"hiddenArc\":true,\"arc\":null,\"arcSeq\":null}", StoryExtras.class);
        assertNull(old.ledger());
        assertNull(old.status().arts());
        assertEquals(Ledger.EMPTY, old.ledgerOrEmpty());
    }

    @Test
    void artsRideBesideTheMessage() {
        assertNull(StoryServiceImpl.artsNote(List.of()));
        assertTrue(StoryServiceImpl.artsNote(List.of("Iron Palm (Mortal mid palm art): Initial, 2 practice days"))
                .contains("Iron Palm (Mortal mid palm art): Initial, 2 practice days"));
    }

    private static DtStoryMessage narrator(String content) {
        DtStoryMessage m = new DtStoryMessage();
        m.setRole("narrator");
        m.setContent(content);
        return m;
    }

    private static DtStoryMessage player(String content) {
        DtStoryMessage m = new DtStoryMessage();
        m.setRole("player");
        m.setContent(content);
        return m;
    }

    /** Story 23 gave its breathing method "1 practice days"; only entries that keep practice days get them. */
    @Test
    void aMethodWithoutPracticeDaysGetsNone() {
        String method = "Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)";
        StatusFields now = card("Qi Points 3").withArts(List.of(method));
        StatusFields counted = StoryServiceImpl.countPractice(List.of(method), now,
                List.of(new PowerChange("Azure Mist Breathing Art practice days", 1, "practice")));
        assertEquals(method, counted.arts().get(0));
    }

    /** Story 23: the same list shown on Day 7 moved its date from Day 4, so the refresh would never come. */
    @Test
    void theSameListingKeepsItsDate() {
        String a = "System Shop (Refreshes in 30 days)\n1. Low-grade spirit stone (x10) | 12 Qi Points";
        assertTrue(StoryServiceImpl.sameListing(a, a.replace("\n", "\n  ")));
        assertFalse(StoryServiceImpl.sameListing(a, a.replace("12", "14")));
        assertFalse(StoryServiceImpl.sameListing(a, null));
    }

    @Test
    void otherWordsAskForTheShop() {
        Ledger ledger = Ledger.EMPTY.withShop("System Shop\n1. Pill (x1) 12 Qi Points", "Day 4, Month 3, Year 1");
        assertTrue(StoryServiceImpl.shopNote(ledger, "Day 5, Month 3, Year 1", "System, what can I buy?") != null);
        assertTrue(StoryServiceImpl.shopNote(ledger, "Day 5, Month 3, Year 1", "I want to sell this herb") != null);
        assertNull(StoryServiceImpl.shopNote(ledger, "Day 5, Month 3, Year 1", "I look at the buyer's stall"));
    }

    /** Story 23: fifteen replies of "[Choice] none | A: none" through crowded scenes. */
    @Test
    void aQuietSystemIsNudged() {
        String none = "...\nActive Mission:\n[Choice] none | A: none (Reward: none) | B: none (Reward: none)\n━━";
        String plain = "...\nActive Mission: none\n━━";
        String offered = "...\nActive Mission:\n[Choice] The Gate Keeper's Toll | A: pay (Reward: 5 Qi Points) | B: refuse (Reward: 15)\n━━";
        assertNull(StoryServiceImpl.missionNote(List.of(narrator(offered), player("x"), narrator(none))));
        String note = StoryServiceImpl.missionNote(List.of(narrator(offered), narrator(none), player("x"),
                narrator("the shop, no panel"), narrator(plain)));
        assertTrue(note.contains("for 2 replies"));
        assertEquals(0, StoryServiceImpl.repliesWithoutMission(List.of(narrator(none), narrator(offered))));
        assertEquals(0, StoryServiceImpl.repliesWithoutMission(List.of(narrator("a world without missions"))));
    }

    @Test
    void daysSkippedBySeclusionAreTold() {
        String note = StoryServiceImpl.passedNote(WORLD, "Day 28, Month 3, Year 1", "Day 12, Month 4, Year 1");
        assertTrue(note.contains("Day 30, Month 3: rest day"));
        assertTrue(note.contains("Day 1, Month 4: the monthly ration"));
        assertTrue(note.contains("Day 10, Month 4: rest day"));
        assertFalse(note.contains("Day 12, Month 4: "));
        assertNull(StoryServiceImpl.passedNote(WORLD, "Day 8, Month 3, Year 1", "Day 9, Month 3, Year 1"));
        assertNull(StoryServiceImpl.passedNote(WORLD, "Day 4, Month 3, Year 1", "Day 7, Month 3, Year 1"));

        List<DtStoryMessage> all = List.of(narrator("Date: Day 4, Month 3, Year 1"), player("seclusion"),
                narrator("Date: Day 7, Month 3, Year 1"), player("shop"), narrator("the shop, no panel"));
        assertEquals("Day 7, Month 3, Year 1", StoryServiceImpl.lastPanelDate(all));
        assertEquals("Day 4, Month 3, Year 1", StoryServiceImpl.panelDateBefore(all, "Day 7, Month 3, Year 1"));
    }

    /** Story 24: practising "well past midnight" moved the panel to Day 4 and took Day 4's training too. */
    @Test
    void aSessionPastMidnightBelongsToTheDayItBegan() {
        String d3 = "Day 3, Month 3, Year 1", d4 = "Day 4, Month 3, Year 1";
        assertEquals(d3, StoryServiceImpl.trainingDay(d3, d4, "*I keep practising the breathing for another three hours, well past midnight.*"));
        assertEquals(d4, StoryServiceImpl.trainingDay(d3, d4, "*The next morning I work, and in the evening I train.*"));
        assertEquals(d4, StoryServiceImpl.trainingDay(d3, d4, "*I go to sleep, and train after waking.*"));
        assertEquals(d3, StoryServiceImpl.trainingDay(d3, d3, "*I train.*"));
        assertEquals(d3, StoryServiceImpl.trainingDay(d3, null, "*I train.*"));
        PowerChange more = new PowerChange("Training: 1 × 0.75 = 1 Qi Point (16 + 1 = 17)", "Qi Points", 1, "training past midnight");
        assertEquals(List.of(), StoryServiceImpl.trainingOncePerDay(24L, List.of(more), d3,
                StoryServiceImpl.trainingDay(d3, d4, "*I can't sleep, so I keep practising for another three hours.*")));
    }

    /** The player picked (2026-11-21): reaching the cost does nothing; only asking breaks through. */
    @Test
    void onlyThePlayerChoosesABreakthrough() {
        String power = "Qi Points 113; breakthrough needs 100; Contribution 60; Copper 9";
        assertTrue(StoryServiceImpl.breakthroughNote(power, "*I go into seclusion for 4 days.*").contains("they do not break through"));
        assertTrue(StoryServiceImpl.breakthroughNote(power, "*I try to break through to the 1st layer.*").contains("113 - 100 = 13"));
        assertNull(StoryServiceImpl.breakthroughNote("Qi Points 58; breakthrough needs 100", "*I train.*"));
        assertTrue(StoryServiceImpl.breakthroughNote("Qi Points 58; breakthrough needs 100", "*I attempt a breakthrough.*")
                .contains("58 of the 100"));
        assertNull(StoryServiceImpl.breakthroughNote("none", "*I break through.*"));
    }

    private static StoryDtos.ArcBeat beat(String n) {
        return new StoryDtos.ArcBeat("Day " + n, "clue " + n, "event " + n, "if " + n, "reveals " + n);
    }

    private static StoryDtos.ArcPlan plot(String action, String title, int at, Integer started) {
        return new StoryDtos.ArcPlan(action, title, "truth of " + title, "foe", List.of(), List.of(beat("1"), beat("2"), beat("3")), at,
                "twist", "off", null, "hint", started);
    }

    /** Story 30 had 12 plots in 88 turns, renamed under "advance" and dropped before any answer. */
    @Test
    void onePlotUntilItEnds() {
        StoryDtos.ArcPlan old = plot("advance", "The Foundation Hunt", 2, 100);
        // Renamed under advance: the title, truth and reveals stay, the beat moves one step
        StoryDtos.ArcPlan renamed = StoryServiceImpl.lockedPlot(30L, old, plot("advance", "The Golden Core Rebellion", 5, null), "the current beat happened", null, 110);
        assertEquals("The Foundation Hunt", renamed.title());
        assertEquals("truth of The Foundation Hunt", renamed.secretTruth());
        assertEquals(3, renamed.currentBeat());
        assertEquals(100, renamed.startedSeq());
        // Never back
        assertEquals(2, StoryServiceImpl.lockedPlot(30L, old, plot("keep", "The Foundation Hunt", 1, null), null, null, 110).currentBeat());
        // A replace before the end is refused
        StoryDtos.ArcPlan refused = StoryServiceImpl.lockedPlot(30L, old, plot("replace", "Flight", 1, null), "a new person: x", null, 110);
        assertEquals("The Foundation Hunt", refused.title());
        assertEquals(2, refused.currentBeat());
        // On the last beat, once it happened, or past it: the next plot starts
        StoryDtos.ArcPlan last = plot("advance", "The Foundation Hunt", 3, 100);
        StoryDtos.ArcPlan next = StoryServiceImpl.lockedPlot(30L, last, plot("replace", "Beyond the Sect", 1, null), "the current beat happened", null, 130);
        assertEquals("Beyond the Sect", next.title());
        assertEquals(130, next.startedSeq());
        StoryDtos.ArcPlan over = StoryServiceImpl.lockedPlot(30L, last, plot("advance", "The Foundation Hunt", 4, null), "the current beat happened", null, 130);
        assertTrue(over.ended());
        // Parking needs a lead and some time in the plot
        assertEquals("The Foundation Hunt", StoryServiceImpl.lockedPlot(30L, old, plot("park", "Away", 1, null), null, "lead", 110).title());
        StoryDtos.ArcPlan parked = StoryServiceImpl.lockedPlot(30L, old, plot("park", "Away", 1, null), null, "The formation still feeds", 120);
        assertEquals("Away", parked.title());
        assertEquals("park", parked.action());
        Ledger leads = StoryServiceImpl.withParkedLead(Ledger.EMPTY.withLeads(List.of("a", "b", "c")), "The formation still feeds");
        assertEquals(List.of("The formation still feeds", "a", "b", "c"), leads.leads());
    }

    @Test
    void whatYouKnowIsKeptAndShown() {
        Ledger l = StoryServiceImpl.withKnownFacts(Ledger.EMPTY, List.of("The archivist says the tide is a cull", "",
                "The energy drain is a deliberate harvest of disciple vitality (unseen)."));
        l = StoryServiceImpl.withKnownFacts(l, List.of("the archivist says the tide is a cull", "The formation runs to the sealed peak"));
        assertEquals(2, l.known().size());
        String panel = StoryServiceImpl.leadsPanel(List.of("A grave on Bamboo Ridge"), l.known());
        assertTrue(panel.contains("WHAT YOU KNOW\n- The archivist says the tide is a cull"));
        assertTrue(panel.contains("LEADS\n1. A grave on Bamboo Ridge"));
        for (int i = 0; i < 12; i++) l = StoryServiceImpl.withKnownFacts(l, List.of("fact " + i));
        assertEquals(10, l.known().size());
        assertEquals("fact 11", l.known().get(9));
    }

    /** A local play (2026-11-23): a failed second breakthrough cost 200 and left -87; leaving the sect dropped the method. */
    @Test
    void aFailedBreakthroughCostsNothingAndArtsStay() {
        String before = "Qi Points 113; breakthrough needs 200";
        StatusFields card = new StatusFields("9 copper", List.of(), List.of(), "1st layer of Qi Condensation", before);
        List<PowerChange> failed = List.of(new PowerChange("Breakthrough: 113 - 200 = -87", "Qi Points", -200, "failed breakthrough"));
        assertEquals("Qi Points 113; breakthrough needs 200", StoryServiceImpl.countPower(before, card, failed, false).power());
        // A rise whose cost the count never stated pays what was listed
        String noNeeds = "Qi Points 323; Contribution 90";
        StatusFields rose = new StatusFields("9 copper", List.of(), List.of(), "1st layer of Qi Condensation", noNeeds);
        List<PowerChange> paid = List.of(new PowerChange("323 - 100 = 223", "Qi Points", -100, "breakthrough"));
        assertEquals("Qi Points 223; Contribution 90", StoryServiceImpl.countPower(noNeeds, rose, paid, true).power());
        List<PowerChange> odd = List.of(new PowerChange("Fine", "Qi Points", -500, "a fine"));
        assertEquals("Qi Points 0; breakthrough needs 200", StoryServiceImpl.countPower(before, card, odd, false).power());
        List<String> was = List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)", "Copper Skin (body tempering, Initial)");
        assertEquals(List.of("Iron Bones (body tempering, Initial)", "Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)"),
                StoryServiceImpl.keepArts(was, List.of("Iron Bones (body tempering, Initial)")));
        assertEquals(1, StoryServiceImpl.keepArts(was.subList(0, 1), List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer): mastered")).size());
    }

    /** Story 30 broke through six times on Day 12, Mortal to late Foundation Establishment in 9 days, and nobody was shaken. */
    @Test
    void oneBreakthroughADayAndTheLeapIsSpelledOut() {
        String power = "Qi Points 30000; breakthrough needs 25600";
        List<String> arts = List.of("Profound manual (cultivation method, Profound low, ×2, up to the 9th layer of Qi Condensation)");
        String day = "Day 12, Month 3, Year 1";
        assertTrue(StoryServiceImpl.breakthroughNote(power, "I break through again", "8th layer of Qi Condensation", arts, day, day)
                .contains("day of recovery"));
        assertNull(StoryServiceImpl.breakthroughNote(power, "I train", "8th layer of Qi Condensation", arts, day, day));
        String next = StoryServiceImpl.breakthroughNote(power, "I break through", "8th layer of Qi Condensation", arts, day, "Day 13, Month 3, Year 1");
        assertTrue(next.contains("They choose to break through now") && next.contains("enemies present"));
        StatusFields was = new StatusFields("9 copper", List.of(), List.of(), "8th layer of Qi Condensation", power, arts);
        StatusFields wrote = new StatusFields("9 copper", List.of(), List.of(), "9th layer of Qi Condensation", power, arts);
        assertEquals("8th layer of Qi Condensation", StoryServiceImpl.oncePerDay(30L, was, wrote, day, day).rank());
        assertEquals("9th layer of Qi Condensation", StoryServiceImpl.oncePerDay(30L, was, wrote, day, "Day 13, Month 3, Year 1").rank());
        Ledger rose = Ledger.EMPTY.withRose("late Foundation Establishment", day);
        String shock = StoryServiceImpl.growthNote(rose, "Day 3, Month 3, Year 1", day, "Mortal");
        assertTrue(shock.contains("From Mortal to late Foundation Establishment: 12 levels in 10 days"), shock);
        assertTrue(shock.contains("unheard of"));
        assertFalse(StoryServiceImpl.growthNote(Ledger.EMPTY.withRose("1st layer of Qi Condensation", day), "Day 3, Month 3, Year 1", day, "Mortal")
                .contains("unheard of"));
        DtStoryMessage panel = new DtStoryMessage();
        panel.setRole("narrator");
        panel.setContent("━━━━\nDate: Day 3, Month 3, Year 1\nName: Su Qing\nCultivation Level: Mortal\n━━━━");
        assertEquals("Mortal", StoryServiceImpl.firstPanelLevel(List.of(panel)));
        assertTrue(StoryServiceImpl.roleNote("Rogue cultivator; no sect, no pay").contains("Rogue cultivator; no sect, no pay"));
        assertNull(StoryServiceImpl.roleNote(" "));
        assertFalse(StoryServiceImpl.roleShifted("Outer disciple applicant of the Azure Mist Sect; waiting; no pay",
                "Outer disciple of the Azure Mist Sect, Seventh Dormitory; under Steward Qiu; no pay"));
        assertTrue(StoryServiceImpl.roleShifted("Outer disciple of the Azure Mist Sect, Seventh Dormitory; no pay", "Rogue cultivator; no sect, no pay"));
        assertTrue(StoryServiceImpl.roleShifted("Rogue cultivator; no pay", "Royal Guardian of the Kingdom of Liang; 20 silver a month"));
        assertFalse(StoryServiceImpl.roleShifted(null, "Rogue cultivator"));
        assertEquals("Royal Guardian", Ledger.EMPTY.withRole("Royal Guardian").withKnown(List.of("x")).withLeads(List.of()).role());
    }

    /** Story 30 broke through to Golden Core with a Profound method that stops at the 9th layer. */
    @Test
    void noBreakthroughPastTheMethod() {
        String power = "Qi Points 1482934; breakthrough needs 900000";
        List<String> arts = List.of("Azure Tide Sutra (cultivation method, Yellow low, ×1.5, up to the 6th layer)",
                "Profound-rank cultivation manual (cultivation method, Profound rank, ×2, up to the 9th layer of Qi Condensation)");
        String asked = StoryServiceImpl.breakthroughNote(power, "* i breakthrough to core formation*", "late Foundation Establishment", arts);
        assertTrue(asked.contains("no further than the 9th layer of Qi Condensation"));
        assertTrue(asked.contains("Heaven-rank"));
        assertTrue(StoryServiceImpl.breakthroughNote(power, "I train", "late Foundation Establishment", arts).contains("needs a method that reaches further"));
        // Within reach: as before
        assertTrue(StoryServiceImpl.breakthroughNote("Qi Points 30000; breakthrough needs 25600", "I break through", "8th layer of Qi Condensation", arts)
                .contains("They choose to break through now"));
        // A method still being studied doesn't count yet; a Heaven one has no limit
        List<String> studying = List.of(arts.get(1), "Earth manual (cultivation method, Earth low, ×3, studying since Day 12, Month 3, Year 1, 15 days, up to late Foundation Establishment)");
        assertEquals(9, StoryServiceImpl.usableMethodCap(studying));
        assertEquals(Integer.MAX_VALUE, StoryServiceImpl.usableMethodCap(List.of("Sky Sutra (cultivation method, Heaven low, ×5, up to beyond)")));
        assertEquals("late Foundation Establishment", StoryServiceImpl.levelAt(12));
        assertEquals("early Golden Core", StoryServiceImpl.levelAt(13));
        // The memory step's rise is refused past the reach
        StatusFields was = new StatusFields("9 copper", List.of(), List.of(), "late Foundation Establishment", power, arts);
        StatusFields wrote = new StatusFields("9 copper", List.of(), List.of(), "early Golden Core", power, arts);
        assertEquals("late Foundation Establishment", StoryServiceImpl.withinMethodReach(30L, was, wrote).rank());
        StatusFields eighth = new StatusFields("9 copper", List.of(), List.of(), "8th layer of Qi Condensation", power, arts);
        StatusFields ninth = new StatusFields("9 copper", List.of(), List.of(), "9th layer of Qi Condensation", power, arts);
        assertEquals("9th layer of Qi Condensation", StoryServiceImpl.withinMethodReach(30L, eighth, ninth).rank());
    }

    /** Story 30: the reply's panel said early Golden Core and the keeper kept late Foundation Establishment. */
    @Test
    void theBreakthroughPanelSetsTheRank() {
        String power = "Qi Points 1482934; breakthrough needs 900000; Contribution 20";
        StatusFields kept = new StatusFields("9 copper", List.of(), List.of(), "late Foundation Establishment", power);
        String scene = "You compress it.\n\n━━━━━━━━━━━━━━━━━━━━\nBreakthrough: late Foundation Establishment to early Golden Core\n"
                + "Cost: 900,000 Qi Points\nNext breakthrough needs: 9,000,000 Qi Points\n━━━━━━━━━━━━━━━━━━━━\n";
        assertEquals("early Golden Core", StoryServiceImpl.withPanelBreakthrough(30L, kept, scene, "* i breakthrough to core formation*", power).rank());
        assertEquals("early Golden Core", StoryServiceImpl.withPanelBreakthrough(30L, kept, scene.replace("Breakthrough:", "**Breakthrough:**"), "I break through", power).rank());
        // Not asked for, or not enough to pay: the keeper's rank stands
        assertEquals("late Foundation Establishment", StoryServiceImpl.withPanelBreakthrough(30L, kept, scene, "I attack the man", power).rank());
        String poor = "Qi Points 100; breakthrough needs 900000";
        assertEquals("late Foundation Establishment", StoryServiceImpl.withPanelBreakthrough(30L, kept, scene, "I break through", poor).rank());
        // A keeper that already wrote it is left alone
        StatusFields done = new StatusFields("9 copper", List.of(), List.of(), "early Golden Core", power);
        assertEquals("early Golden Core", StoryServiceImpl.withPanelBreakthrough(30L, done, scene, "I break through", power).rank());
    }

    /** In tests the narrator reached the 1st layer and kept all 102 Qi Points: a rise in rank pays the cost. */
    @Test
    void aRiseInRankPaysTheCostNobodyListed() {
        String before = "Qi Points 90; breakthrough needs 100";
        StatusFields after = new StatusFields("9 copper", List.of(), List.of(), "1st layer of Qi Condensation", "Qi Points 102; breakthrough needs 200");
        List<PowerChange> seclusion = List.of(new PowerChange("Seclusion", "Qi Points", 12, "4 days of seclusion"));
        assertEquals("Qi Points 2; breakthrough needs 200", StoryServiceImpl.countPower(before, after, seclusion, true).power());
        // Listed already: paid once
        List<PowerChange> paid = List.of(seclusion.get(0), new PowerChange("Qi Points", -100, "breakthrough to the 1st layer"));
        assertEquals("Qi Points 2; breakthrough needs 200", StoryServiceImpl.countPower(before, after, paid, true).power());
        assertTrue(StoryServiceImpl.rankRose("Mortal", "1st layer of Qi Condensation"));
        assertFalse(StoryServiceImpl.rankRose("Mortal", "Mortal (Uninitiated)"));
        assertFalse(StoryServiceImpl.rankRose(null, "1st layer"));
        // A local play: the sect standing written where the level was is not a breakthrough
        assertFalse(StoryServiceImpl.rankRose("Mortal", "Novice Outer Disciple"));
        assertFalse(StoryServiceImpl.rankRose("3rd layer of Qi Condensation", "2nd layer of Qi Condensation"));
        assertTrue(StoryServiceImpl.rankRose("9th layer of Qi Condensation", "early Foundation Establishment"));
        PowerChange training = new PowerChange("Training: 2 Qi Points (104 + 2 = 106)", "Qi Points", 2, "training");
        PowerChange penalty = new PowerChange("Local Qi disturbance: −25% (106, rounding applied: +2 Qi Points)", "Qi Points", 2, "Local Qi disturbance");
        assertEquals(List.of(training), StoryServiceImpl.withoutPenaltyGains(56L, List.of(training, penalty)));
        // Story 30: the seclusion gain itself, naming the penalty inside it, is kept
        PowerChange nightGain = new PowerChange("Seclusion: 8 × 0.75 = 6 Qi Points (0 + 6 = 6)", "Qi Points", 6, "Night of seclusion hampered by local spirit disturbance");
        assertEquals(List.of(nightGain), StoryServiceImpl.withoutPenaltyGains(30L, List.of(nightGain)));
    }

    /** Story 24: "Contribution none" stayed after joining, so four hours of work never counted. */
    @Test
    void aCounterAtNoneStartsFromNothing() {
        StatusFields counted = StoryServiceImpl.countPower("Qi Points 22; breakthrough needs 100; Contribution none; Copper 6",
                card("Qi Points 22; breakthrough needs 100; Contribution none; Copper 6"),
                List.of(new PowerChange("Contribution", 10, "four hours of sect work")));
        assertEquals("Qi Points 22; breakthrough needs 100; Contribution 10; Copper 6", counted.power());
        assertTrue(StoryServiceImpl.artsNote(List.of("Azure Mist Breathing Art (cultivation method, Mortal high)"))
                .contains("take multipliers and rates from the world's rules"));
    }

    /** /map shows only the places the character knows; the list never forgets one the keeper left out. */
    @Test
    void theMapKnowsOnlyKnownPlaces() {
        List<String> before = List.of("Mistfoot - market town an hour below the outer courtyard",
                "Dripstone Cave - spirit vein a day into the Misty Forest");
        List<String> now = List.of("Mistfoot - market town an hour below the outer courtyard, with Rat Lane",
                "Willow Ford - market town three days up the Imperial Road");
        List<String> kept = StoryServiceImpl.keepPlaces(before, now);
        assertEquals(3, kept.size());
        assertTrue(kept.get(0).contains("Rat Lane"));
        assertTrue(kept.get(2).startsWith("Dripstone Cave"));

        StatusFields s = card("Qi Points 40").withPlaces(kept);
        s = new StatusFields(s.money(), List.of("Granny Lin's map of the Misty Forest", "grey robe"), s.injuries(), s.rank(),
                s.power(), s.arts(), s.places());
        String map = StoryServiceImpl.mapDirective(s);
        assertTrue(map.contains("Willow Ford") && map.contains("Granny Lin's map of the Misty Forest"));
        assertFalse(map.contains("grey robe"));
        assertTrue(StoryServiceImpl.mapDirective(null).contains("only those the story so far has shown them"));
    }

    /** The full panel shows only when the player calls it, so a reply's plain date line gives the date. */
    @Test
    void aPlainDateLineGivesTheDate() {
        assertEquals("Day 5, Month 3, Year 1", StoryServiceImpl.panelDate("Day 5, Month 3, Year 1\n\nThe morning bell rings."));
        assertEquals("Day 7, Month 3, Year 1", StoryServiceImpl.panelDate("Date: Day 4, Month 3\n...\nDay 7, Month 3, Year 1\n..."));
        assertNull(StoryServiceImpl.panelDate("On the third day of the month he left."));
    }

    /** Without a panel each reply, the memory's "missions: none" tells the code the System has gone quiet. */
    @Test
    void aQuietSystemIsNudgedWithoutPanels() {
        String power = "Qi Points 40; breakthrough needs 100; missions: none";
        List<DtStoryMessage> all = List.of(narrator("[Choice] The Basket | A: help (Reward: 15) | B: walk on (Reward: 5)"),
                narrator("Mission complete: The Basket. +15 Qi Points (25 + 15 = 40)"), player("x"), narrator("A quiet walk."));
        assertTrue(StoryServiceImpl.missionNote(all, power).contains("for 2 replies"));
        assertNull(StoryServiceImpl.missionNote(all, "Qi Points 40; missions: The Basket A help +15"));
        assertNull(StoryServiceImpl.missionNote(all, null));
    }

    @Test
    void moneyInTheSmallestCoinIsCounted() {
        StatusFields counted = StoryServiceImpl.countPower("Qi Points 14; Contribution 30; Copper 9",
                card("Qi Points 14; Contribution 30; Copper 9"), List.of(new PowerChange("Copper", -3, "bowl of noodles")));
        assertEquals("Qi Points 14; Contribution 30; Copper 6", counted.power());
    }

    /** Story 33 (2026-11-23): Mortal to the 1st layer with "Method: none (×0.5)", in a world that allows no such thing. */
    @Test
    void noMethodNoBreakthroughWhereTheWorldSaysSo() {
        String world = "With no method at all: ×0.5, and no breakthrough. A method at its limit still gathers Qi Points.";
        List<String> arts = List.of("Copper Skin (body tempering: takes blows as if one layer higher)");
        assertEquals(0, StoryServiceImpl.methodCapFor(arts, world));
        assertNull(StoryServiceImpl.methodCapFor(arts, "Cultivators gather Qi as they please."));
        assertEquals(3, StoryServiceImpl.methodCapFor(List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)"), world));
        String note = StoryServiceImpl.breakthroughNote("Qi Points 100; breakthrough needs 100", "*i breakthrough silently*", "Mortal", arts,
                null, "Day 3, Month 3, Year 1", world);
        assertTrue(note.contains("no cultivation method yet") && note.contains("no Qi Points are spent"), note);
        StatusFields was = new StatusFields("9 copper", List.of(), List.of(), "Mortal", "Qi Points 100", arts);
        StatusFields rose = new StatusFields("9 copper", List.of(), List.of(), "1st layer of Qi Condensation", "Qi Points 0", arts);
        assertEquals("Mortal", StoryServiceImpl.withinMethodReach(33L, was, rose, world).rank());
        assertEquals("1st layer of Qi Condensation", StoryServiceImpl.withinMethodReach(33L, was, rose, "no such rule").rank());
    }

    /** /stat and /askai (2026-11-23): what the command asks about, and fixes to a list said in lines. */
    @Test
    void statTopicsAndListFixes() {
        assertEquals("", StoryServiceImpl.statTopic("/stat"));
        assertEquals("items", StoryServiceImpl.statTopic("/stat items"));
        assertEquals("Bai Wanqing", StoryServiceImpl.statTopic("/stat  Bai Wanqing "));
        assertTrue(StoryServiceImpl.STAT_COMMANDS.contains("status"));
        List<String> said = new java.util.ArrayList<>();
        List<String> items = StoryServiceImpl.changeList(List.of("wooden token", "cheap whetstone", "spare shirt"),
                List.of("bronze mirror", "spare shirt"), List.of("whetstone"), "items", said);
        assertEquals(List.of("wooden token", "spare shirt", "bronze mirror"), items);
        assertEquals(List.of("items: removed whetstone", "items: added bronze mirror"), said);
    }

    /** Story 34: a spin's root upgrade was listed among the items. */
    @Test
    void anUpgradeIsNotAnItem() {
        StatusFields s = new StatusFields("9 copper", List.of("spare shirt", "spiritual root one step better (training and seclusion ×1.3)",
                "Copper Skin (body tempering)", "wooden token"), List.of(), "Mortal", "root double ×1.3");
        assertEquals(List.of("spare shirt", "wooden token"), StoryServiceImpl.cleanStatus(s).items());
    }

    /** Story 33: the narrator wrote "Daily spin: +1 saved (total: 2)" when the count was 1. */
    @Test
    void aWrongSpinTotalIsCorrected() {
        String reply = "Breakthrough successful: Mortal -> 1st layer of Qi Condensation\nDaily spin: +1 saved (total: 2)\n";
        assertEquals("Breakthrough successful: Mortal -> 1st layer of Qi Condensation\nDaily spin: +1 saved (total: 1)\n",
                StoryServiceImpl.spinTotalFixed(reply, 1));
        assertNull(StoryServiceImpl.spinTotalFixed(reply, 2));
        assertNull(StoryServiceImpl.spinTotalFixed("No spin line here.", 1));
    }

    /** Story 48: an /askai fix to the spins was lost because the next turn never heard of it. */
    @Test
    void askAiFixesAfterTheLastReplyReachTheNextTurn() {
        DtStoryMessage before = narrator("Earlier fix.\n\nFixed:\n- counts: old");
        before.setKind("ooc");
        DtStoryMessage reply = narrator("No saved spins remain.");
        reply.setKind("story");
        DtStoryMessage ask = player("/askai my spin");
        ask.setKind("ooc");
        DtStoryMessage fix = narrator("You were right.\n\nFixed:\n- counts: Saved Spins 0 → Saved Spins 1\n- items: none\n\nMore text");
        fix.setKind("ooc");
        assertEquals(List.of("counts: Saved Spins 0 → Saved Spins 1", "items: none"),
                StoryServiceImpl.correctionsAfterLastReply(List.of(before, reply, ask, fix)));
        DtStoryMessage next = narrator("The wheel turns.");
        next.setKind("story");
        assertTrue(StoryServiceImpl.correctionsAfterLastReply(List.of(before, reply, ask, fix, next)).isEmpty());
    }
}
