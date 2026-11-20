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
                StoryServiceImpl.countPower("Qi Points 15; breakthrough needs 10", card, changes).power());
    }

    @Test
    void aBreakthroughCostsWhatTheCountSaidNotWhatTheKeeperBent() {
        StatusFields card = new StatusFields("none", List.of(), List.of(), "Mortal", "Qi Points 7; breakthrough needs 15");
        List<PowerChange> changes = List.of(new PowerChange("Qi Points", 8, "Guard's Patrol B: hid deeper"),
                new PowerChange("Qi Points", -16, "breakthrough to the 1st layer"),
                new PowerChange("Qi Points", 8, "breakthrough needs adjusted by system to 15"));
        assertEquals("Qi Points 13; breakthrough needs 15",
                StoryServiceImpl.countPower("Qi Points 15; breakthrough needs 10", card, changes).power());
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
