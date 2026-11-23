package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PowerChange;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The power's numbers are counted by the memory keeper, not copied from the narrator's panel. */
class StoryPowerCountTest {

    @Test
    void aCardWithoutPowerStillReads() {
        assertNull(new StatusFields("none", List.of(), List.of(), "Mortal").power());
    }

    @Test
    void theTrueCountRidesBesideTheMessage() {
        assertNull(StoryServiceImpl.powerNote(null));
        assertTrue(StoryServiceImpl.powerNote("Qi Points 15").contains("true numbers before this reply: Qi Points 15."));
    }

    @Test
    void theKeeperSumsItselfAndTheNarratorStartsFromIt() {
        assertTrue(StoryPrompts.MEMORY_KEEPER.contains("trust your sum, not its panel"));
        assertTrue(StoryServiceImpl.powerNote("Qi Points 25").contains("Qi Points 25"));
        assertTrue(StoryServiceImpl.powerNote("Qi Points 25").contains("it was wrong"));
    }

    @Test
    void theCodeSumsTheListedChangesOverTheKeepersNumber() {
        StatusFields card = new StatusFields("none", List.of(), List.of(), "Qi Condensation (1st Layer)",
                "Qi Points 7; breakthrough needs 15");
        List<PowerChange> changes = List.of(new PowerChange("Qi Points", 8, "Guard's Patrol B"),
                new PowerChange("Qi Points", -10, "breakthrough"));
        assertEquals("Qi Points 13; breakthrough needs 15",
                StoryServiceImpl.countPower("Qi Points 15; breakthrough needs 10", card, changes, true).power());
    }

    @Test
    void aBreakthroughCostsWhatTheCountSaidNotWhatTheKeeperBent() {
        StatusFields card = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 7; breakthrough needs 15");
        List<PowerChange> changes = List.of(new PowerChange("Qi Points", 8, "Guard's Patrol B: hid deeper"),
                new PowerChange("Qi Points", -16, "breakthrough to the 1st layer"),
                new PowerChange("Qi Points", 8, "breakthrough needs adjusted by system to 15"));
        assertEquals("Qi Points 13; breakthrough needs 15",
                StoryServiceImpl.countPower("Qi Points 15; breakthrough needs 10", card, changes, true).power());
    }

    /** Story 21, the step outside: the keeper listed the two meditations before it again, and the count went 53 to 73. */
    @Test
    void aChangeQuotedFromAnEarlierExchangeIsNotCountedAgain() {
        String earlier = "Narrator:\nThe System logs the continuous effort.\n\nTraining (Seclusion): +8 Qi Points\n"
                + "Total Qi Points: 37 + 8 = 45 Qi Points\n\nSu Qing: *i ignore it and keep meditate*\n\nNarrator:\n"
                + "Training (Seclusion): +8 Qi Points\nTotal Qi Points: 45 + 8 = 53 Qi Points";
        String newest = "Su Qing: *i exit to check out ther*\n\nNarrator:\nYou slide the heavy wooden latch... Qi Points: 53";
        List<PowerChange> changes = List.of(
                new PowerChange("Total Qi Points: 37 + 8 = 45 Qi Points", "Qi Points", 8, "seclusion"),
                new PowerChange("Total Qi Points: 45 + 8 = 53 Qi Points", "Qi Points", 8, "seclusion"));
        StatusFields card = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 53; breakthrough needs 100");
        assertEquals("Qi Points 53; breakthrough needs 100", StoryServiceImpl.countPower("Qi Points 53; breakthrough needs 100",
                card, StoryServiceImpl.newestOnly(21L, changes, newest, earlier)).power());
    }

    /** Story 21, studying the breathing art: the +8 is new, the evening training's +4 came from the turn before. */
    @Test
    void theNewestChangeCountsAndTheRepeatedOneDoesNot() {
        String earlier = "Narrator:\nTraining (Evening): 0 + 4 = 4 Qi Points\nTotal Qi Points: 25 + 4 = 29 Qi Points";
        String newest = "Su Qing: *lets learn the basic Azure Mist Breathing Art*\n\nNarrator:\n"
                + "Training (Seclusion/Study): +8 Qi Points\nTotal Qi Points: 29 + 8 = 37 Qi Points";
        List<PowerChange> changes = List.of(
                new PowerChange("Training (Evening): 0 + 4 = 4 Qi Points", "Qi Points", 4, "evening training"),
                new PowerChange("Training (Seclusion/Study): +8 Qi Points", "Qi Points", 8, "seclusion study"));
        assertEquals(List.of(changes.get(1)), StoryServiceImpl.newestOnly(21L, changes, newest, earlier));
    }

    /** The same line in both (a seclusion each turn) belongs to the newest; the keeper's own words still count. */
    @Test
    void aRepeatedLineInTheNewestAndAnUnquotedRewardStillCount() {
        String earlier = "Narrator:\nTraining (Seclusion): +8 Qi Points";
        String newest = "Su Qing: *I choose B*\n\nNarrator:\nTraining (Seclusion): +8 Qi Points";
        List<PowerChange> changes = List.of(
                new PowerChange("Training (Seclusion): +8 Qi Points", "Qi Points", 8, "seclusion"),
                new PowerChange("the player took path B", "Qi Points", 10, "mission B, reply forgot it"),
                new PowerChange("", "Qi Points", 5, "no quote"));
        assertEquals(changes, StoryServiceImpl.newestOnly(21L, changes, newest, earlier));
    }

    @Test
    void aNumberDoesNotMatchInsideALargerOne() {
        List<PowerChange> changes = List.of(new PowerChange("8 Qi Points", "Qi Points", 8, "seclusion"));
        assertEquals(changes, StoryServiceImpl.newestOnly(1L, changes, "the reply forgot it", "gained 18 Qi Points"));
    }

    @Test
    void theKeepersReplyReadsWithAQuote() {
        PowerChange c = com.cerouno.mythrift.games.ng.engine.GameDefs.read(
                "{\"quote\":\"+8 Qi Points\",\"counter\":\"Qi Points\",\"change\":8,\"why\":\"seclusion\"}", PowerChange.class);
        assertEquals(new PowerChange("+8 Qi Points", "Qi Points", 8, "seclusion"), c);
    }

    @Test
    void noChangesKeepTheLastCount() {
        StatusFields card = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points: 20; breakthrough needs 100");
        assertEquals("Qi Points: 25; breakthrough needs 100", StoryServiceImpl.countPower("Qi Points 25", card, List.of()).power());
    }

    @Test
    void theFirstCountComesFromTheKeeper() {
        StatusFields card = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 20");
        assertEquals("Qi Points 20", StoryServiceImpl.countPower(null, card, List.of()).power());
    }

    @Test
    void restoringAnOldSnapshotKeepsTheCount() {
        StatusFields old = new StatusFields("none", List.of(), List.of(), "Mortal");
        StatusFields now = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 25");
        assertEquals("Qi Points 25", StoryServiceImpl.keepPower(old, now).power());
    }

    @Test
    void restoringANewSnapshotUsesItsOwnCount() {
        StatusFields was = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 10");
        StatusFields now = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 25");
        assertEquals("Qi Points 10", StoryServiceImpl.keepPower(was, now).power());
    }
}
