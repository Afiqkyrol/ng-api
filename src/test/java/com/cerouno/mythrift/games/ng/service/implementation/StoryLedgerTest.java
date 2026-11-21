package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PowerChange;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryExtras;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import org.junit.jupiter.api.Test;

import java.util.List;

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
        assertTrue(note.contains("Day 30, Month 3: rest day"));
        assertTrue(note.contains("Day 1, Month 4: the monthly ration"));
        assertFalse(note.contains("not part"));
        assertFalse(note.contains(".."));
        assertNull(StoryServiceImpl.calendarNote(WORLD, "Day 3, Month 3, Year 1"));

        String tide = StoryServiceImpl.calendarNote(WORLD, "Day 12, Month 9, Year 1");
        assertTrue(tide.contains("All of Month 9: the beast tide"));
        assertTrue(StoryServiceImpl.calendarNote(WORLD, "Day 30, Month 5, Year 2").contains("Day 1, Month 6: the Misty Valley"));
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
}
