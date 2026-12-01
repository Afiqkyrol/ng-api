package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The 1 Dec QA: the cast reader wrote age "deceased" and role "Late mother of Lin Feng", but every card was made alive, so
 * his dead mother came visiting his hut. The dead stay dead: on their card, their sheet, and out of his places.
 */
class CultivationDeadTest {

    private static StoryCast.SeedPerson seed(String name, String role, String age, Boolean dead) {
        PersonLife life = new PersonLife("female", age, "", "", List.of(), List.of(), List.of(), List.of(), null);
        return new StoryCast.SeedPerson(name, role, "mortal", 0, "", "", "", "", "", List.of(), List.of(), life, true, false, true, dead);
    }

    @Test
    void theCastReaderMarksTheDead() {
        assertEquals(StoryCast.DEAD, StoryCast.fromSeed(seed("Yan Yue", "Mother of Lin Feng", "about thirty", true), null).status, "its own field");
        assertEquals(StoryCast.DEAD, StoryCast.fromSeed(seed("Yan Yue", "Late mother of Lin Feng", "deceased", false), null).status,
                "the safety net: what the card itself says");
        assertEquals("alive", StoryCast.fromSeed(seed("Lin De", "Paternal uncle", "late 40s", false), null).status, "late 40s is an age");
    }

    @Test
    void theSafetyNetReadsDeathNotStages() {
        assertTrue(StoryCast.seemsDead("Late father of Lin Feng, hunter", null));
        assertTrue(StoryCast.seemsDead("The late sect master", null));
        assertTrue(StoryCast.seemsDead("Deceased trapper", null));
        assertTrue(StoryCast.seemsDead(null, "deceased"));
        assertTrue(StoryCast.seemsDead(null, "died ten years ago"));
        assertFalse(StoryCast.seemsDead("late Golden Core elder of the Azure Sect", null), "a stage");
        assertFalse(StoryCast.seemsDead("Late-night watchman", null));
        assertFalse(StoryCast.seemsDead("Elder of the Pill Hall", "late 60s"));
    }

    @Test
    void aDeadCardsSheetIsDeadAndNeverMade() {
        StoryCast.Card mother = new StoryCast.Card();
        mother.id = 8588L;
        mother.name = "Yan Yue";
        mother.level = "mortal";
        mother.status = "alive";
        Sheet hero = new Sheet(null, "Lin Feng", 0, 0, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null,
                List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        CultState c = new CultState(hero, List.of(), 360, 16 * 360, 100, List.of(), List.of(), null, null, null, null, null, null, null);
        CultState living = Cultivation.withPeople(c, List.of(mother), 100);
        assertFalse(Boolean.TRUE.equals(Cultivation.sheetOf(living.peopleOrEmpty(), 8588L).dead()));
        mother.status = StoryCast.DEAD;
        assertTrue(Cultivation.sheetOf(Cultivation.withPeople(living, List.of(mother), 100).peopleOrEmpty(), 8588L).dead(), "her sheet follows");
        assertEquals(null, Cultivation.sheetOf(Cultivation.withPeople(c, List.of(mother), 100).peopleOrEmpty(), 8588L), "no sheet made for the dead");
    }

    @Test
    void theDeadAreNoGuestsAndNoResidents() {
        StoryCast.Card mother = new StoryCast.Card();
        mother.id = 8588L;
        mother.name = "Yan Yue";
        mother.status = StoryCast.DEAD;
        Space hut = new Space("his father's hunting hut", "hut", null, null, "owner", 0, Map.of(), 1, List.of(), List.of(8588L), List.of(8588L),
                true, List.of(), null);
        Space k = CultivationSpace.withCards(hut, List.of(mother));
        assertTrue(k.guestsOrEmpty().isEmpty());
        assertTrue(k.residentsOrEmpty().isEmpty());
    }
}
