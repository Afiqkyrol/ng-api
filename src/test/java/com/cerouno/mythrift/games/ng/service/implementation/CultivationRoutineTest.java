package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player, 1 Dec: "will the family never go out of the personal space?" Each has a routine, and trips. */
class CultivationRoutineTest {

    private static StoryCast.Card card(long id, String name, String role, String age) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.role = role;
        c.age = age;
        c.nameKnown = true;
        c.status = "alive";
        c.family = true;
        return c;
    }

    @Test
    void routinesComeFromTheirRoles() {
        assertEquals("field", CultivationSpace.routine(card(1, "Lin Hu", "his father, stonemason-farmer", "40")));
        assertEquals("workshop", CultivationSpace.routine(card(2, "Song Mei", "his mother, weaver", "38")));
        assertEquals("sect", CultivationSpace.routine(card(3, "Lin Yao", "his elder sister, outer disciple of the Azure Sect", "19")));
        assertEquals("trading", CultivationSpace.routine(card(4, "Uncle Ma", "his uncle, a travelling merchant", "45")));
        assertEquals("home", CultivationSpace.routine(card(5, "Lin Xiao", "his little brother, a farmer's son", "7")), "a child stays home");
        assertEquals("home", CultivationSpace.routine(card(6, "Old Madam Su", "his grandmother", "70")));
    }

    @Test
    void aSmallChildsMotherStaysHomeWithHim() {
        StoryCast.Card mother = card(41, "Su Yue", "his mother, outer disciple of the Azure Sect", "24");
        assertNull(CultivationSpace.away(7L, mother, 400, 10 * 60, 0.5), "a baby's mother stays with him");
        StoryCast.Card father = card(42, "Lin Tao", "his father, outer disciple of the Azure Sect", "26");
        boolean ever = false;
        for (int d = 400; d < 420; d++) ever |= CultivationSpace.away(7L, father, d, 10 * 60, 0.5) != null;
        assertTrue(ever, "his father still goes to the sect");
        int day = 400;
        while (CultivationSpace.away(7L, mother, day, 10 * 60, 30) == null) day++;
        assertNotNull(CultivationSpace.away(7L, mother, day, 10 * 60, 30), "a grown son's mother keeps her own routine");
    }

    @Test
    void aFarmerIsOutByDayAndHomeAtNight() {
        StoryCast.Card farmer = card(11, "Lin Hu", "his father, farmer", "40");
        // A day without a trip for him
        int day = 400;
        while (CultivationSpace.trip(7L, 11L, day, "field") != null) day++;
        assertNotNull(CultivationSpace.away(7L, farmer, day, 10 * 60));
        assertEquals("back about 18:00", CultivationSpace.away(7L, farmer, day, 10 * 60).back());
        assertNull(CultivationSpace.away(7L, farmer, day, 21 * 60), "home at night");
        assertNull(CultivationSpace.away(7L, card(12, "Song Mei", "his mother, weaver", "38"), day, 10 * 60), "a weaver works at home");
    }

    @Test
    void tripsAreSeededAndShowInTheInbox() {
        StoryCast.Card trader = card(21, "Uncle Ma", "his uncle, a travelling merchant", "45");
        Space house = new Space("the Lin farmhouse", "farmhouse", null, null, "owner", 0, Map.of(), 3, List.of(), List.of(21L), List.of(),
                true, List.of(), null);
        var trips = CultivationSpace.tripsBegun(7L, house, List.of(trader), 1, 400);
        assertTrue(trips.size() > 3, "a trader is often on the road: " + trips.size());
        assertEquals(trips, CultivationSpace.tripsBegun(7L, house, List.of(trader), 1, 400), "the same every time (a rewind sees the same)");
        assertTrue(trips.get(0).text().startsWith("Uncle Ma left, trading in the nearest town (back "), trips.get(0).text());
        int[] t = CultivationSpace.trip(7L, 21L, trips.get(0).day(), "trading");
        assertNotNull(CultivationSpace.away(7L, trader, trips.get(0).day() + t[1] - 1, 21 * 60), "away at night too, on a trip");
    }

    @Test
    void theAwayAreListedApartAndTheNarratorIsTold() {
        StoryCast.Card farmer = card(31, "Lin Hu", "his father, farmer", "40");
        StoryCast.Card mother = card(32, "Song Mei", "his mother, weaver", "38");
        Space house = new Space("the Lin farmhouse", "farmhouse", null, null, "owner", 0, Map.of(), 3, List.of(), List.of(31L, 32L), List.of(),
                true, List.of(), null);
        Sheet h = new Sheet(null, "Lin Feng", 1, 1, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null, List.of(),
                List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        int day = 400;
        while (CultivationSpace.trip(9L, 31L, day, "field") != null || CultivationSpace.trip(9L, 32L, day, "workshop") != null) day++;
        CultState noon = new CultState(h, List.of(), 10 * 60, 16 * 360, day, List.of(), List.of(), null, house, null, null, null, null, null);
        var v = CultivationSpace.view(9L, noon, List.of(farmer, mother), day, Chapters.EMPTY, null);
        assertEquals(List.of("Song Mei"), v.people().stream().map(p -> p.name()).toList(), "only who is home");
        assertEquals("Lin Hu", v.away().get(0).name());
        assertTrue(v.away().get(0).doing().startsWith("out at work"));
        assertTrue(CultivationSpace.awayLine(9L, noon, List.of(farmer, mother), day).contains("Lin Hu (out at work, back about 18:00)"));
        CultState night = new CultState(h, List.of(), 21 * 60, 16 * 360, day, List.of(), List.of(), null, house, null, null, null, null, null);
        assertEquals(2, CultivationSpace.view(9L, night, List.of(farmer, mother), day, Chapters.EMPTY, null).people().size(), "all home at night");
    }
}
