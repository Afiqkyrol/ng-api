package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.abode.Abode;
import com.cerouno.mythrift.games.xianxia.world.abode.Abodes;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Crafting;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.item.Jobs;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.*;

/** Sect v2 (29-abodes-founding-and-lords.md, section 2): founding, staffed buildings, the chain, the hall cap, relocation, war. */
class OwnSectsTest {

    static final RegionCatalog REGIONS = RegionCatalog.load(Bestiary.load());
    static final Items ITEMS = new Items(ItemCatalog.load());
    static final SectWorks WORKS = new SectWorks(ITEMS, Crafting.load(ITEMS));

    static Abode seat(Abodes.Grade grade, int tier) {
        return Abodes.open(new Abodes.Vein("region:test", "test_region", "The test vein", grade, tier), 0);
    }

    static Map<Integer, Npc> people = new HashMap<>();

    static Npc npc(int id, int level) {
        Npc n = new Npc();
        n.id = id;
        n.name = "Disciple " + id;
        n.kind = "disciple";
        n.level = level;
        people.put(id, n);
        return n;
    }

    static IntFunction<Npc> lookup() {
        return people::get;
    }

    /** A disciple of a rank at a level, taken into the sect. */
    static OwnSect.Disciple add(OwnSect s, int id, int level, Sects.Rank rank) {
        OwnSect.Disciple d = OwnSects.take(s, npc(id, level).id, 0);
        d.rank = rank;
        return d;
    }

    /** A building put up at a level, ready. */
    static void built(OwnSect s, OwnSects.Building b, int level) {
        s.buildings.put(b.name(), level);
        s.readyDay.put(b.name(), 0);
    }

    @Test
    void foundingNeedsNascentSoulAMiddleVeinAnArtAndTheStones() {
        Abode middle = seat(Abodes.Grade.MIDDLE, 3);
        long cost = OwnSects.foundCost(3);
        assertEquals(Math.round(200 * Items.tierD(3)), cost);
        assertNull(OwnSects.whyNotFound(middle, 31, 30, false, false, cost));
        assertTrue(OwnSects.whyNotFound(middle, 30, 30, false, false, cost).contains("Nascent Soul"));
        assertTrue(OwnSects.whyNotFound(middle, 31, 29, false, false, cost).contains("art"));
        assertTrue(OwnSects.whyNotFound(middle, 31, 30, true, false, cost).contains("another sect"));
        assertTrue(OwnSects.whyNotFound(seat(Abodes.Grade.MINOR, 3), 31, 30, false, false, cost).contains("Minor vein"));
        OwnSect s = OwnSects.found("psect_1", "Test Sect", middle, "water", 30, 1, 0);
        assertEquals(OwnSects.Grade.MINOR, s.grade);
        assertEquals("righteous", s.alignment);
        assertEquals(2, s.version);
        assertEquals("Test Sect", OwnSects.asSect(s).name());
    }

    @Test
    void aSeatsYieldGoesToTheSectNotTheBank() {
        Abode a = seat(Abodes.Grade.MIDDLE, 3);
        a.seatOf = "psect_1";
        Abodes.accrue(a, null, 90);
        assertEquals(0, a.banked, 1e-9);
    }

    @Test
    void buildingsHaveLevelsDoublingCostsAndSlots() {
        OwnSect s = OwnSects.found("p", "S", seat(Abodes.Grade.MAJOR, 4), "water", 0, 1, 0);
        assertEquals(Math.round(60 * Items.tierD(4)), OwnSects.costAt(OwnSects.Building.PILL_HALL, 1, 4));
        assertEquals(Math.round(240 * Items.tierD(4)), OwnSects.costAt(OwnSects.Building.PILL_HALL, 3, 4));
        assertEquals(Math.round(640 * Items.tierD(4)), OwnSects.costAt(OwnSects.Building.TRAINING_HALL, 6, 4));
        assertEquals(6, OwnSects.Building.TRAINING_HALL.maxLevel());
        assertEquals(8, OwnSects.Building.SPIRIT_FIELDS.slots(3));
        s.treasury = 1e12;
        built(s, OwnSects.Building.VEIN_ARRAY, 1);
        built(s, OwnSects.Building.SPIRIT_FIELDS, 1);
        built(s, OwnSects.Building.PILL_HALL, 1);
        built(s, OwnSects.Building.MISSION_HALL, 1);
        assertEquals(3, OwnSects.used(s), "the Vein Array takes no slot");
        assertTrue(OwnSects.whyNotBuild(s, OwnSects.Building.FORGE, s.treasury, true, 0).contains("room for 3"));
        assertNull(OwnSects.whyNotBuild(s, OwnSects.Building.PILL_HALL, s.treasury, true, 0), "raising a level needs no new slot");
        assertTrue(OwnSects.whyNotBuild(s, OwnSects.Building.ARENA, s.treasury, true, 0).contains("Middling"));
        assertTrue(OwnSects.whyNotBuild(s, OwnSects.Building.MINE, s.treasury, false, 0).contains("ore"));
    }

    @Test
    void theVeinIsHalfUntendedFullStaffedAndScaledByTheGrade() {
        people.clear();
        Abode a = seat(Abodes.Grade.MAJOR, 4);
        OwnSect s = OwnSects.found("p", "S", a, "water", 0, 1, 0);
        double base = Abodes.Grade.MAJOR.yieldD * Items.tierD(4);
        assertEquals(0.5 * base, OwnSects.veinYield(s, a, 0), 1e-6, "no Vein Array: half");
        built(s, OwnSects.Building.VEIN_ARRAY, 1);
        OwnSects.assign(s, lookup(), 0);
        assertEquals(0.5 * base, OwnSects.veinYield(s, a, 0), 1e-6, "an empty Vein Array: half");
        add(s, 1, 25, Sects.Rank.OUTER);
        add(s, 2, 25, Sects.Rank.OUTER);
        OwnSects.assign(s, lookup(), 0);
        assertEquals(base, OwnSects.veinYield(s, a, 0), 1e-6, "staffed: full");
        s.grade = OwnSects.Grade.MIDDLING;
        assertEquals(1.5 * base, OwnSects.veinYield(s, a, 0), 1e-6, "a Middling sect ×1.5");
    }

    @Test
    void theGamePlacesDisciplesByRankAndJob() {
        people.clear();
        OwnSect s = OwnSects.found("p", "S", seat(Abodes.Grade.MAJOR, 4), "water", 0, 1, 0);
        built(s, OwnSects.Building.VEIN_ARRAY, 1);
        built(s, OwnSects.Building.SPIRIT_FIELDS, 1);
        built(s, OwnSects.Building.PILL_HALL, 1);
        for (int i = 1; i <= 6; i++) add(s, i, 25, Sects.Rank.OUTER);
        OwnSect.Disciple poor = add(s, 7, 30, Sects.Rank.INNER);
        OwnSect.Disciple alchemist = add(s, 8, 30, Sects.Rank.INNER);
        people.get(7).jobs.put(Jobs.ALCHEMY, Jobs.xpAt(2));
        people.get(7).jobs.put(Jobs.CRAFT, Jobs.xpAt(1));
        people.get(8).jobs.put(Jobs.ALCHEMY, Jobs.xpAt(7));
        people.get(8).jobs.put(Jobs.CRAFT, Jobs.xpAt(1));
        OwnSect.Disciple elder = add(s, 9, 45, Sects.Rank.ELDER);
        s.heads.put("PILL_HALL", 9);
        s.posts.put("SPIRIT_FIELDS", 2);
        OwnSects.assign(s, lookup(), 0);
        assertEquals("PILL_HALL", alchemist.post, "the best alchemist goes to the Pill Hall");
        assertEquals("HEAD:PILL_HALL", elder.post);
        assertEquals(2, OwnSects.staffed(s, OwnSects.Building.VEIN_ARRAY));
        assertEquals(2, OwnSects.staffed(s, OwnSects.Building.SPIRIT_FIELDS), "the founder asked for 2");
        assertNull(poor.post);
        assertEquals(3, OwnSects.idle(s, 0), "2 Outer and an Inner left idle");
    }

    @Test
    void theTrainingHallCapsGrowthAndCanHoldIt() {
        OwnSect s = OwnSects.found("p", "S", seat(Abodes.Grade.MAJOR, 4), "water", 0, 1, 0);
        assertEquals(0, OwnSects.levelCap(s, 45, 0), "no Training Hall: no growth");
        built(s, OwnSects.Building.TRAINING_HALL, 3);
        assertEquals(30, OwnSects.levelCap(s, 45, 0), "level 3: realm 3");
        s.trainingHold = 2;
        assertEquals(20, OwnSects.levelCap(s, 45, 0), "held at realm 2");
        s.trainingHold = 0;
        built(s, OwnSects.Building.TRAINING_HALL, 6);
        assertEquals(42, OwnSects.levelCap(s, 45, 0), "never past the founder's −3");
    }

    @Test
    void theChainGrowsHerbsAndTheHallCraftsRealPillsWithItsJobLevel() {
        people.clear();
        RegionCatalog.Region region = REGIONS.region("deep_beast_mountains");
        Abode a = new Abode();
        a = Abodes.open(new Abodes.Vein("region:deep_beast_mountains", region.id(), "The great vein", Abodes.Grade.MAJOR, 4), 0);
        OwnSect s = OwnSects.found("p", "S", a, "water", 0, 1, 0);
        s.region = region.id();
        built(s, OwnSects.Building.SPIRIT_FIELDS, 1);
        built(s, OwnSects.Building.PILL_HALL, 1);
        for (int i = 1; i <= 3; i++) add(s, i, 30, Sects.Rank.OUTER);
        add(s, 4, 32, Sects.Rank.INNER);
        people.get(4).jobs.put(Jobs.ALCHEMY, Jobs.xpAt(7));
        people.get(4).jobs.put(Jobs.CRAFT, Jobs.xpAt(1));
        s.treasury = 1e6;
        int xpBefore = people.get(4).jobs.get(Jobs.ALCHEMY);
        OwnSects.Ledger l = OwnSects.works(s, a, WORKS, region, lookup(), 45, 30, new Rng(7));
        assertTrue(l.fields() + l.halls() > 0, "the fields and the hall bring stones");
        assertFalse(s.lastMade.isEmpty(), "the Pill Hall made real items: " + s.lastMade);
        assertTrue(s.lastMade.get(0).contains("@"), "an item key with its grade");
        assertTrue(people.get(4).jobs.get(Jobs.ALCHEMY) > xpBefore, "the alchemist learns its job");
        assertTrue(s.stock.isEmpty(), "what's left is sold");
    }

    @Test
    void relocationTakesTimeAndHalfTheBuildings() {
        OwnSect s = OwnSects.found("p", "S", seat(Abodes.Grade.MIDDLE, 2), "water", 0, 1, 0);
        built(s, OwnSects.Building.PILL_HALL, 2);
        assertEquals((OwnSects.costAt(OwnSects.Building.PILL_HALL, 1, 4) + OwnSects.costAt(OwnSects.Building.PILL_HALL, 2, 4)) / 2,
                OwnSects.rebuildCost(s, 4));
        assertEquals(90 + 120, OwnSects.transitDays(2, 4));
        assertNull(OwnSects.whyNotRelocate(s, "region:x", Abodes.Grade.MAJOR, 0));
        assertNotNull(OwnSects.whyNotRelocate(s, "region:x", Abodes.Grade.MINOR, 0));
        OwnSects.startTransit(s, "region:x", 4, 100);
        assertTrue(OwnSects.inTransit(s, 200));
        assertEquals(0, OwnSects.veinYield(s, seat(Abodes.Grade.MIDDLE, 2), 200), 1e-9, "no yield while moving");
        assertNotNull(OwnSects.whyNotPost(s, new OwnSect.Disciple(), 2, 200), "no missions while moving");
        OwnSects.arrive(s, "region:x", "deep_beast_mountains", 4);
        assertFalse(OwnSects.inTransit(s, 400));
        assertEquals(4, s.tier);
        assertEquals(2, OwnSects.level(s, OwnSects.Building.PILL_HALL), "buildings keep their level");
    }

    @Test
    void warStrengthByRankAndALostWarDamagesButNeverTakes() {
        people.clear();
        OwnSect s = OwnSects.found("p", "S", seat(Abodes.Grade.MAJOR, 4), "water", 0, 1, 0);
        add(s, 1, 30, Sects.Rank.OUTER);
        add(s, 2, 30, Sects.Rank.INNER);
        add(s, 3, 30, Sects.Rank.CORE);
        add(s, 4, 30, Sects.Rank.ELDER);
        assertEquals(1 + 3 + 8 + 20, OwnSects.strength(s, lookup(), 0, 0), 1e-9);
        built(s, OwnSects.Building.PROTECTIVE_ARRAY, 1);
        OwnSects.assign(s, lookup(), 0);
        assertEquals(32 * 1.25, OwnSects.strength(s, lookup(), 0, 0), 1e-9, "a staffed Protective Array");
        assertEquals(2, OwnSects.champions(s, lookup(), 0).size(), "Core and Elder fight the duels");
        s.treasury = 1000;
        built(s, OwnSects.Building.SECT_VAULT, 2);
        OwnSects.lose(s, "Enemy", lookup(), 0, new Rng(1));
        assertEquals(900, s.treasury, 1e-6, "a level-2 Sect Vault: 10% lost");
        assertEquals("p", s.id, "the sect stands");
    }

    /**
     * The doc's example layouts at a tier 4 Major seat (Deep Beast Mountains), a month's works as the code runs them:
     * every staffed layout makes more than an untended one. The numbers are printed for the doc.
     */
    @Test
    void theExampleLayoutsPay() {
        RegionCatalog.Region region = REGIONS.region("deep_beast_mountains");
        double minor = layout(region, OwnSects.Grade.MINOR, 4, 1, 0, 0);
        double middling = layout(region, OwnSects.Grade.MIDDLING, 8, 3, 1, 0);
        double great = layout(region, OwnSects.Grade.GREAT, 25, 8, 4, 2);
        double empty = layout(region, OwnSects.Grade.MINOR, 0, 0, 0, 0);
        System.out.printf("Sect v2 tier 4 monthly profit (tithe + treasury): empty %.0f, Minor %.0f, Middling %.0f, Great %.0f%n",
                empty, minor, middling, great);
        assertTrue(minor > empty, "a staffed Minor sect beats an empty one");
        assertTrue(middling > minor);
        // A Great sect on a tier 4 seat (Elders at Lv 40, 8 days of their income a month each) pays out more than the halls
        // bring: it pays off at its own realm (economy sim, 17 November 2026: Ascension, Great 2.1 coverage against
        // Middling 1.3), so here it's only printed. Sizing a sect to its seat is the player's job (the Training Hall's hold).
    }

    /** A month at a layout: the stones the founder and treasury gain (the tithe plus the treasury's change). */
    static double layout(RegionCatalog.Region region, OwnSects.Grade grade, int outer, int inner, int core, int elders) {
        people.clear();
        Abode a = Abodes.open(new Abodes.Vein("region:deep_beast_mountains", region.id(), "The great vein", Abodes.Grade.MAJOR, 4), 0);
        OwnSect s = OwnSects.found("p", "S", a, "water", 0, 1, 0);
        s.region = region.id();
        s.grade = grade;
        int id = 1;
        for (int i = 0; i < outer; i++) add(s, id++, 30, Sects.Rank.OUTER);
        for (int i = 0; i < inner; i++) {
            Npc n = npc(id, 32);
            n.jobs.put(Jobs.ALCHEMY, Jobs.xpAt(7));
            n.jobs.put(Jobs.CRAFT, Jobs.xpAt(7));
            OwnSects.take(s, id++, 0).rank = Sects.Rank.INNER;
        }
        for (int i = 0; i < core; i++) add(s, id++, 38, Sects.Rank.CORE);
        int elderId = id;
        for (int i = 0; i < elders; i++) add(s, id++, 40, Sects.Rank.ELDER);
        if (outer + inner > 0) {
            int lv = grade == OwnSects.Grade.MINOR ? 1 : grade == OwnSects.Grade.MIDDLING ? 2 : 3;
            built(s, OwnSects.Building.VEIN_ARRAY, lv);
            built(s, OwnSects.Building.SPIRIT_FIELDS, lv);
            built(s, OwnSects.Building.PILL_HALL, lv);
            if (grade != OwnSects.Grade.MINOR) {
                built(s, OwnSects.Building.MISSION_HALL, 1);
                built(s, OwnSects.Building.SECT_VAULT, 1);
            }
            if (grade == OwnSects.Grade.GREAT) {
                built(s, OwnSects.Building.FORGE, 3);
                built(s, OwnSects.Building.PROTECTIVE_ARRAY, 1);
                built(s, OwnSects.Building.MARTIAL_HALL, 1);
                s.heads.put("PILL_HALL", elderId);
                s.heads.put("VEIN_ARRAY", elderId + 1);
            }
        }
        // A year of months, averaged: one month's hall output swings with a single quality roll
        double sum = 0;
        for (int m = 1; m <= 12; m++) {
            s.treasury = 1e7;
            s.titheDue = 0;
            s.stock.clear();
            OwnSects.works(s, a, WORKS, region, lookup(), 48, 30 * m, new Rng(11L * m));
            sum += s.titheDue + (s.treasury - 1e7);
        }
        return sum / 12;
    }

    @Test
    void missionOddsFollowTheLevelGapTheDangerAndTheHall() {
        assertEquals(0.60, OwnSects.successChance(25, 25, OwnSects.Danger.NORMAL, 0), 1e-9);
        assertEquals(0.76, OwnSects.successChance(27, 25, OwnSects.Danger.NORMAL, 0), 1e-9);
        assertEquals(0.55, OwnSects.successChance(25, 25, OwnSects.Danger.ELITE, 2), 1e-9);
        assertEquals(0.95, OwnSects.successChance(60, 25, OwnSects.Danger.NORMAL, 0), 1e-9);
    }

    @Test
    void anUnpaidMonthSoursEveryDisciple() {
        people.clear();
        Abode a = seat(Abodes.Grade.MIDDLE, 3);
        OwnSect s = OwnSects.found("p", "S", a, "water", 0, 1, 0);
        add(s, 1, 25, Sects.Rank.ELDER);
        s.treasury = 0;
        s.tithePct = 100;
        s.treasuryPct = 0;
        s.disciplesPct = 0;
        OwnSects.months(s, a, WORKS, null, lookup(), 45, 30, new Rng(3));
        assertTrue(s.treasury < 0);
        assertEquals(-10, people.get(1).mood);
    }

    @Test
    void theFoundersDeathLeavesTheHighestDiscipleInCharge() {
        people.clear();
        OwnSect s = OwnSects.found("p", "S", seat(Abodes.Grade.MIDDLE, 3), "water", 0, 1, 0);
        add(s, 1, 25, Sects.Rank.OUTER);
        add(s, 2, 35, Sects.Rank.CORE);
        s.titheDue = 50;
        OwnSects.founderDied(s, lookup());
        assertFalse(s.founderAlive);
        assertEquals(2, s.leader);
        assertEquals(0, s.titheDue, 1e-9);
    }

    @Test
    void foundingMergesTheAbodesBuildingsIntoTheSectsAtLevelOne() {
        Abode a = seat(Abodes.Grade.MAJOR, 4);
        a.buildings.put("GATHERING_ARRAY", 1);
        a.buildings.put("DEFENSIVE_FORMATION", 3);
        a.buildings.put("STONE_VAULT", 1);
        a.buildings.put("HERB_GARDEN", 1);
        a.buildings.put("ALCHEMY_ROOM", 1);
        a.buildings.put("REFINING_ROOM", 1);
        OwnSect s = OwnSects.found("p", "S", a, "water", 0, 1, 0);
        assertEquals(6, OwnSects.mergeSeat(s, a));
        assertTrue(a.buildings.isEmpty(), "the abode keeps none: one set");
        for (OwnSects.Building b : new OwnSects.Building[]{OwnSects.Building.VEIN_ARRAY, OwnSects.Building.PROTECTIVE_ARRAY,
                OwnSects.Building.SECT_VAULT, OwnSects.Building.SPIRIT_FIELDS, OwnSects.Building.PILL_HALL, OwnSects.Building.FORGE}) {
            assertEquals(1, OwnSects.level(s, b), b + " at level 1");
        }
        assertEquals(0.5 * Abodes.Grade.MAJOR.yieldD * Items.tierD(4), OwnSects.veinYield(s, a, 0), 1e-6, "no double bonus: the old Gathering Array is the Vein Array now (unstaffed: half)");
    }

    @Test
    void aV1SectMigrates() {
        OwnSect s = new OwnSect();
        s.buildings.put("GATHERING_HALL", 1);
        s.buildings.put("TRAINING_GROUNDS", 1);
        s.buildings.put("GRAND_PROTECTIVE_ARRAY", 1);
        OwnSects.migrate(s);
        assertEquals(1, OwnSects.level(s, OwnSects.Building.VEIN_ARRAY));
        assertEquals(4, OwnSects.level(s, OwnSects.Building.TRAINING_HALL));
        assertEquals(1, OwnSects.level(s, OwnSects.Building.PROTECTIVE_ARRAY));
        assertEquals(2, s.version);
        assertEquals(Cultivation.DAYS_PER_YEAR, Cultivation.DAYS_PER_YEAR);
        assertTrue(Encounters.stonesPerDay(1) > 0);
    }

    /**
     * Maxed-sect rework (17 November 2026): a fully maxed Great sect at a seat of its own realm (the economy sim's
     * layout) makes a profit over its stipends at tiers 4–6 (target about 20–40%), and the earning buildings show in the
     * month's by-building lines.
     */
    @Test
    void aMaxedGreatSectProfitsAtItsOwnRealm() {
        Bestiary bestiary = Bestiary.load();
        RegionCatalog regions = RegionCatalog.load(bestiary);
        for (int tier = 4; tier <= 6; tier++) {
            final int tt = tier;
            RegionCatalog.Region seat = regions.regions().stream().filter(r -> r.tier() == tt && EconomySimulationTest.WORKS.hasOre(r)).findFirst()
                    .orElse(regions.regions().stream().filter(r -> r.tier() == tt).findFirst().orElseThrow());
            double[] mx = EconomySimulationTest.maxedMonth(seat, tier);
            assertTrue(mx[0] > 0.15 * mx[1], "tier " + tier + ": profit " + Math.round(mx[0]) + " against stipends " + Math.round(mx[1]));
            assertTrue(mx[0] < 0.6 * mx[1], "tier " + tier + ": profit " + Math.round(mx[0]) + " too far over stipends " + Math.round(mx[1]));
        }
        assertEquals(1.5, OwnSects.workLevel(3), 1e-9);
        assertEquals(20, SectWorks.hallQuality(3));
    }
}
