package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.abode.Abode;
import com.cerouno.mythrift.games.xianxia.world.abode.Abodes;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.*;

class OwnSectsTest {

    static Abode seat(Abodes.Grade grade, int tier) {
        Abode a = Abodes.open(new Abodes.Vein("region:test", "test_region", "The test vein", grade, tier), 0);
        return a;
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

    @Test
    void foundingNeedsNascentSoulAMiddleVeinAnArtAndTheStones() {
        Abode middle = seat(Abodes.Grade.MIDDLE, 3);
        long cost = OwnSects.foundCost(3);
        assertEquals(Math.round(200 * Items.tierD(3)), cost);
        assertNull(OwnSects.whyNotFound(middle, 31, 30, false, false, cost));
        assertTrue(OwnSects.whyNotFound(middle, 30, 30, false, false, cost).contains("Nascent Soul"));
        assertTrue(OwnSects.whyNotFound(middle, 31, 29, false, false, cost).contains("art"));
        assertTrue(OwnSects.whyNotFound(middle, 31, 30, true, false, cost).contains("another sect"));
        assertTrue(OwnSects.whyNotFound(middle, 31, 30, false, true, cost).contains("already"));
        assertTrue(OwnSects.whyNotFound(seat(Abodes.Grade.MINOR, 3), 31, 30, false, false, cost).contains("Minor vein"));
        assertTrue(OwnSects.whyNotFound(null, 31, 30, false, false, cost).contains("seat"));
        assertTrue(OwnSects.whyNotFound(middle, 31, 30, false, false, cost - 1).contains("costs"));

        OwnSect s = OwnSects.found("psect_1", "Test Sect", middle, "water", 30, 1, 0);
        assertEquals(OwnSects.Grade.MINOR, s.grade);
        assertEquals("righteous", s.alignment);
        assertEquals("demonic", OwnSects.alignment(-25));
        assertEquals("neutral", OwnSects.alignment(0));
        assertEquals("Test Sect", OwnSects.asSect(s).name(), "the rest of the game knows it as a sect");
    }

    @Test
    void aSeatsYieldGoesToTheTreasuryNotTheBank() {
        Abode a = seat(Abodes.Grade.MIDDLE, 3);
        a.seatOf = "psect_1";
        Abodes.accrue(a, null, 90);
        assertEquals(0, a.banked, 1e-9, "a seat banks nothing: its vein feeds the sect");
    }

    @Test
    void theMonthPaysTheVeinAndWorkAndPaysOutStipendsAndDefenders() {
        people.clear();
        Abode a = seat(Abodes.Grade.MAJOR, 4);
        OwnSect s = OwnSects.found("psect_1", "Test Sect", a, "water", 0, 1, 0);
        for (int i = 1; i <= 6; i++) OwnSects.take(s, npc(i, 25).id, 0);
        OwnSects.Ledger l = OwnSects.ledger(s, a, lookup(), 0);
        assertEquals(8 * Items.tierD(4), l.vein(), 1e-6);
        assertEquals(6 * 0.5 * Encounters.stonesPerDay(25), l.work(), 1e-6);
        assertEquals(6 * 0.25 * Encounters.stonesPerDay(25) * 30 / 7.0, l.stipends(), 1e-6, "Outer stipend, ×4.3 a month");
        assertEquals(2 * Items.tierD(4), l.defenders(), 1e-6, "one defender per 5 disciples");
        assertTrue(l.work() < l.stipends(), "disciples cost more than their errands bring");

        // The Gathering Array and the Gathering Hall add: +100% together
        a.buildings.put(Abodes.Building.GATHERING_ARRAY.name(), 1);
        s.buildings.put(OwnSects.Building.GATHERING_HALL.name(), 1);
        assertEquals(2 * 8 * Items.tierD(4), OwnSects.veinYield(s, a, 100), 1e-6);

        double before = s.treasury;
        OwnSects.months(s, a, lookup(), 40, 30, new Rng(1));
        assertTrue(s.treasury > before, "a Major vein carries six disciples: " + s.treasury);
    }

    @Test
    void anUnpaidMonthSoursEveryDisciple() {
        people.clear();
        Abode a = seat(Abodes.Grade.MIDDLE, 3);
        a.seatOf = "x";
        OwnSect s = OwnSects.found("psect_1", "Poor Sect", a, "water", 0, 1, 0);
        Npc n = npc(1, 40);
        OwnSects.take(s, 1, 0).rank = Sects.Rank.ELDER;
        OwnSects.months(s, null, lookup(), 45, 30, new Rng(2));
        assertTrue(s.treasury < 0, "with no vein, an Elder's stipend puts the treasury in debt");
        assertEquals(-10, n.mood);
    }

    @Test
    void missionOddsFollowTheLevelGapAndTheDanger() {
        assertEquals(0.60, OwnSects.successChance(25, 25, OwnSects.Danger.NORMAL, false), 1e-9);
        assertEquals(0.76, OwnSects.successChance(27, 25, OwnSects.Danger.NORMAL, false), 1e-9);
        assertEquals(0.45, OwnSects.successChance(25, 25, OwnSects.Danger.ELITE, false), 1e-9);
        assertEquals(0.95, OwnSects.successChance(60, 25, OwnSects.Danger.NORMAL, false), 1e-9, "at most 95%");
        assertEquals(0.10, OwnSects.successChance(5, 25, OwnSects.Danger.BOSS, false), 1e-9, "at least 10%");
        assertEquals(0.65, OwnSects.successChance(25, 25, OwnSects.Danger.NORMAL, true), 1e-9, "Mission Hall +5%");
    }

    @Test
    void aSettledMissionPaysOrHurts() {
        people.clear();
        OwnSect s = OwnSects.found("psect_1", "Test Sect", seat(Abodes.Grade.MIDDLE, 3), "water", 0, 1, 0);
        OwnSect.Disciple strong = OwnSects.take(s, npc(1, 60).id, 0);
        OwnSect.Posted m = OwnSects.post(s, strong, Sects.MissionType.HUNT, OwnSects.Danger.NORMAL, 1, 0);
        assertEquals(m.id, strong.mission);
        assertNotNull(OwnSects.whyNotPost(s, strong, 1, 0), "a disciple on a mission can't take another");
        OwnSects.settle(s, m, people.get(1), 63, m.deadline, new Rng(3));
        assertEquals(m.stones, s.treasury, 1e-9, "a 95% mission pays the treasury");
        assertEquals(5, s.reputation);
        assertNull(strong.mission);

        OwnSect.Disciple weak = OwnSects.take(s, npc(2, 1).id, 0);
        OwnSect.Posted hard = OwnSects.post(s, weak, Sects.MissionType.HUNT, OwnSects.Danger.NORMAL, 6, 0);
        OwnSects.settle(s, hard, people.get(2), 63, hard.deadline, new Rng(4));
        assertTrue(weak.injuredUntil > hard.deadline || !people.get(2).alive, "a hopeless mission fails and hurts");
        assertEquals(0, s.reputation, "−10 a failure, never below 0");
    }

    @Test
    void theGradeRisesWhenTheSectMeetsIt() {
        people.clear();
        OwnSect s = OwnSects.found("psect_1", "Test Sect", seat(Abodes.Grade.MIDDLE, 3), "water", 0, 1, 0);
        s.grade = OwnSects.Grade.MINOR;
        for (int i = 1; i <= 10; i++) OwnSects.take(s, npc(i, 30).id, 0);
        assertTrue(OwnSects.nextGradeNeeds(s, lookup(), 45).contains("reputation"));
        s.reputation = 500;
        assertTrue(OwnSects.nextGradeNeeds(s, lookup(), 45).contains("Core"));
        s.disciples.get(0).rank = Sects.Rank.CORE;
        assertTrue(OwnSects.nextGradeNeeds(s, lookup(), 40).contains("founder"));
        assertEquals("", OwnSects.nextGradeNeeds(s, lookup(), 45));
        OwnSects.rise(s, lookup(), 45);
        assertEquals(OwnSects.Grade.MIDDLING, s.grade);
    }

    @Test
    void aLostWarTakesStonesAndDamagesButNeverTakesTheSect() {
        people.clear();
        OwnSect s = OwnSects.found("psect_1", "Test Sect", seat(Abodes.Grade.MIDDLE, 3), "water", 0, 1, 0);
        s.treasury = 1000;
        s.reputation = 300;
        s.buildings.put(OwnSects.Building.PILL_HALL.name(), 1);
        OwnSects.lose(s, "Blood River Sect", 400, new Rng(5));
        assertEquals(750, s.treasury, 1e-9);
        assertEquals(200, s.reputation);
        assertFalse(OwnSects.active(s, OwnSects.Building.PILL_HALL, 400), "a building is down for a month");
        assertTrue(OwnSects.active(s, OwnSects.Building.PILL_HALL, 400 + OwnSects.MONTH));
        assertEquals(OwnSects.Grade.MINOR, s.grade, "the sect stands");
        OwnSects.win(s, "Blood River Sect", 3);
        assertEquals(1, s.warsWon);
        assertEquals(250, s.reputation);
    }

    @Test
    void theFoundersDeathLeavesTheHighestDiscipleInCharge() {
        people.clear();
        OwnSect s = OwnSects.found("psect_1", "Test Sect", seat(Abodes.Grade.MIDDLE, 3), "water", 0, 1, 0);
        OwnSects.take(s, npc(1, 30).id, 0);
        OwnSects.take(s, npc(2, 20).id, 0).rank = Sects.Rank.CORE;
        OwnSects.founderDied(s, lookup());
        assertFalse(s.founderAlive);
        assertEquals(2, s.leader, "rank first, then level");
    }

    @Test
    void theYearlyReportAndLoyalty() {
        people.clear();
        OwnSect s = OwnSects.found("psect_1", "Test Sect", seat(Abodes.Grade.MIDDLE, 3), "water", 0, 1, 0);
        Npc sour = npc(1, 20);
        sour.mood = -50;
        OwnSects.take(s, 1, 0);
        int day = 0;
        for (int y = 1; y <= 30 && !s.disciples.isEmpty(); y++) {
            day = y * Cultivation.DAYS_PER_YEAR;
            OwnSects.years(s, lookup(), n -> n.mood, day, new Rng(y));
        }
        assertTrue(s.disciples.isEmpty(), "a disciple who hates you leaves in the end");
        assertFalse(s.report.isEmpty());
        assertTrue(s.report.get(0).startsWith("Year "));
    }
}
