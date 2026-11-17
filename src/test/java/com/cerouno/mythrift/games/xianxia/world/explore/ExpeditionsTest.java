package com.cerouno.mythrift.games.xianxia.world.explore;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExpeditionsTest {

    static Expeditions.Expedition out(Expeditions.Focus focus, int depth) {
        Expeditions.Expedition e = new Expeditions.Expedition();
        e.focus = focus;
        e.depth = depth;
        return e;
    }

    @Test
    void theFocusTiltsTheDaysAndDepthBringsFights() {
        assertEquals(2.0, Expeditions.weight(out(Expeditions.Focus.FORAGE, 0), Encounters.Result.GATHER));
        assertEquals(2.5, Expeditions.weight(out(Expeditions.Focus.DELVE, 0), Encounters.Result.DISCOVERY));
        assertEquals(2.5, Expeditions.weight(out(Expeditions.Focus.SEEK, 0), Encounters.Result.MEETING));
        double near = Expeditions.weight(out(Expeditions.Focus.HUNT, 1), Encounters.Result.FIGHT);
        double deep = Expeditions.weight(out(Expeditions.Focus.HUNT, 10), Encounters.Result.FIGHT);
        assertTrue(deep > near && near > 1.5, near + " then " + deep);
    }

    @Test
    void deeperLeansToTheTopOfTheRangeAndPastItInTheDeepWilds() {
        RegionCatalog.LevelRange r = new RegionCatalog.LevelRange(1, 3);
        assertEquals(r, Expeditions.deeper(r, 0));
        assertEquals(new RegionCatalog.LevelRange(2, 3), Expeditions.deeper(r, 4));
        assertEquals(new RegionCatalog.LevelRange(3, 3), Expeditions.deeper(r, 9));
        assertEquals(new RegionCatalog.LevelRange(3, 4), Expeditions.deeper(r, 14));
        // Never into the next realm
        RegionCatalog.LevelRange top = new RegionCatalog.LevelRange(8, 10);
        assertEquals(10, Expeditions.deeper(top, 20).hi());
    }

    @Test
    void theWayHomeIsHalfTheWayOutAndALostFightCostsHalfTheHaul() {
        assertEquals(1, Expeditions.daysHome(1));
        assertEquals(1, Expeditions.daysHome(2));
        assertEquals(5, Expeditions.daysHome(10));
        assertEquals("Calm", Expeditions.danger(2));
        assertEquals("Deadly", Expeditions.danger(14));
        Expeditions.Expedition e = out(Expeditions.Focus.FORAGE, 6);
        e.haul.put("spirit_grass@LOW", 5);
        e.haul.put("iron_ore@MID", 1);
        Map<String, Integer> lost = Expeditions.loseHalf(e);
        assertEquals(Map.of("spirit_grass@LOW", 3, "iron_ore@MID", 1), lost);
        assertEquals(Map.of("spirit_grass@LOW", 2), e.haul);
    }
}
