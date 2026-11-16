package com.cerouno.mythrift.games.xianxia.world.abode;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AbodesTest {

    static final RegionCatalog REGIONS = RegionCatalog.load(Bestiary.load(Content.load()));
    static final int YEAR = Cultivation.DAYS_PER_YEAR;

    static Abode misty(int day) {
        return Abodes.open(Abodes.regionVein(REGIONS.region("misty_pine_hills")), day);
    }

    @Test
    void regionsHaveTheirVeinsAndHolders() {
        assertEquals(Abodes.Grade.MINOR, Abodes.regionVein(REGIONS.region("misty_pine_hills")).grade());
        assertEquals(Abodes.Grade.MIDDLE, Abodes.regionVein(REGIONS.region("jade_spring_valley")).grade());
        assertEquals(Abodes.Grade.MAJOR, Abodes.regionVein(REGIONS.region("heavens_rift")).grade());
        assertNull(Abodes.regionVein(REGIONS.region("stonebrook_valley")), "not every region has a vein");

        WorldState state = new WorldState();
        Abodes.Vein misty = Abodes.regionVein(REGIONS.region("misty_pine_hills"));
        Abodes.Vein jade = Abodes.regionVein(REGIONS.region("jade_spring_valley"));
        assertEquals(Abodes.EMPTY, Abodes.holder(misty, state, REGIONS.region("misty_pine_hills"), Set.of()), "a tier 1 vein starts empty");
        assertEquals("sect:jade_spring_sect", Abodes.holder(jade, state, REGIONS.region("jade_spring_valley"), Set.of("jade_spring_sect")),
                "a sect's region keeps its vein");
        state.veinHolders.put(jade.id(), Abodes.YOU);
        assertEquals(Abodes.YOU, Abodes.holder(jade, state, REGIONS.region("jade_spring_valley"), Set.of("jade_spring_sect")));
        assertEquals(Math.round(30 * Items.tierD(1)), Abodes.cuttingCost(misty));
    }

    @Test
    void theVeinYieldsMonthlyUpToItsBank() {
        Abode a = misty(0);
        Abodes.accrue(a, REGIONS.region("misty_pine_hills"), 29);
        assertEquals(0, a.banked, 1e-9, "nothing before a month");
        Abodes.accrue(a, REGIONS.region("misty_pine_hills"), 65);
        assertEquals(2 * Abodes.monthlyYield(a, 65), a.banked, 1e-9);
        Abodes.accrue(a, REGIONS.region("misty_pine_hills"), 30 * 100);
        assertEquals(Abodes.bankCap(a, 30 * 100), a.banked, 1e-9, "it banks at most 12 months");
        Map<String, Integer> got = new LinkedHashMap<>();
        long stones = Abodes.collect(a, got);
        assertEquals((long) Math.floor(Abodes.monthlyYield(a, 0) * 12), stones);
    }

    @Test
    void buildingsCostSlotsAndTakeAMonth() {
        Abode a = misty(0);
        long cost = Abodes.buildCost(a, Abodes.Building.GATHERING_ARRAY);
        assertNotNull(Abodes.whyNotBuild(a, Abodes.Building.GATHERING_ARRAY, cost - 1, 0), "not enough stones");
        assertNull(Abodes.whyNotBuild(a, Abodes.Building.GATHERING_ARRAY, cost, 0));
        double before = Abodes.monthlyYield(a, 0);
        Abodes.build(a, Abodes.Building.GATHERING_ARRAY, 0);
        assertEquals(before, Abodes.monthlyYield(a, 10), 1e-9, "not working while it's built");
        assertEquals(before * 1.5, Abodes.monthlyYield(a, 30), 1e-9, "+50% once ready");
        Abodes.build(a, Abodes.Building.HERB_GARDEN, 0);
        assertNotNull(Abodes.whyNotBuild(a, Abodes.Building.STONE_VAULT, 1_000_000, 40), "a Minor vein has 2 slots");
        assertNotNull(Abodes.whyNotBuild(a, Abodes.Building.GATHERING_ARRAY, 1_000_000, 40), "one level only");
    }

    @Test
    void theHerbGardenGrowsTheRegionsMaterials() {
        Abode a = misty(0);
        Abodes.build(a, Abodes.Building.HERB_GARDEN, 0);
        Abodes.accrue(a, REGIONS.region("misty_pine_hills"), 30 * 4);
        assertEquals(8, a.stock.values().stream().mapToInt(Integer::intValue).sum(), "2 a month from the month it is ready (months 1–4)");
    }

    @Test
    void raidsDamageButNeverTakeTheAbode() {
        int raided = 0;
        for (int seed = 0; seed < 200; seed++) {
            Abode a = Abodes.open(Abodes.regionVein(REGIONS.region("heavens_rift")), 0);
            Abodes.build(a, Abodes.Building.GATHERING_ARRAY, 0);
            a.banked = 1000;
            Abodes.raids(a, 5 * YEAR, false, false, new Rng(seed));
            assertTrue(a.banked >= 0 && a.buildings.get("GATHERING_ARRAY") == 1, "stones may go, the abode and buildings stay");
            if (a.banked < 1000) {
                raided++;
                assertTrue(a.readyDay.get("GATHERING_ARRAY") > 5 * YEAR, "the building needs repair");
            }
        }
        assertTrue(raided > 50, "a Major vein is raided often over five years: " + raided);
    }

    @Test
    void aVaultAndAFormationProtect() {
        for (int seed = 0; seed < 100; seed++) {
            Abode a = Abodes.open(Abodes.regionVein(REGIONS.region("heavens_rift")), 0);
            a.buildings.put("STONE_VAULT", 1);
            a.banked = 1000;
            Abodes.raids(a, 5 * YEAR, false, false, new Rng(seed));
            assertEquals(1000, a.banked, 1e-9, "the vault keeps the stones");
        }
        Abode a = misty(0);
        a.buildings.put("DEFENSIVE_FORMATION", 2);
        assertEquals(0, Abodes.raidChance(a, 0, false), 1e-9, "10% − 2 × 5%");
        Abode b = misty(0);
        b.banked = 500;
        for (int seed = 0; seed < 50; seed++) Abodes.raids(b, (seed + 1) * YEAR, true, false, new Rng(seed));
        assertEquals(500, b.banked, 1e-9, "the owner at home drives raiders off");
    }

    @Test
    void theVeinSpeedsMeditationAndBreakthroughs() {
        assertEquals(2.0, Abodes.meditation(misty(0)));
        assertEquals(10, Abodes.breakthrough(misty(0)));
        Abode major = Abodes.open(Abodes.regionVein(REGIONS.region("heavens_rift")), 0);
        assertEquals(3.0, Abodes.meditation(major));
        assertEquals(15, Abodes.breakthrough(major));
        assertTrue(Abodes.meditation(misty(0)) > 1.5, "better than a sect cave");
    }
}
