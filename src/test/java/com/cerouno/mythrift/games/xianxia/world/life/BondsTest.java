package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.event.NpcTicks;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Companion bonds (docs/games/xianxia/29-abodes-founding-and-lords.md, section 3). */
class BondsTest {

    static Npc npc(String gender, String... traits) {
        Npc n = new Npc();
        n.id = 7;
        n.name = "Lan";
        n.gender = gender;
        n.level = 15;
        n.region = "riverbend_town";
        n.traits.addAll(List.of(traits));
        return n;
    }

    @Test
    void theMarksAreTrustedCloseBondedAndSworn() {
        assertEquals("Companion", Bonds.title(10));
        assertEquals("Trusted", Bonds.title(25));
        assertEquals("Close", Bonds.title(50));
        assertEquals("Bonded", Bonds.title(75));
        assertEquals("Sworn", Bonds.title(100));
        assertEquals("Cold", Bonds.title(-5));
        assertEquals("bond50:3", Bonds.markFact(50, 3));
    }

    @Test
    void swornAfterTenWinsIsFifteenNotTheTop() {
        Npc n = npc("female", "curious", "lazy");
        n.facts.add("friend");
        assertEquals(40, NpcTicks.affinity(n));
        n.facts.add("sworn");
        assertEquals(55, NpcTicks.affinity(n));
    }

    @Test
    void moodMovesAffinityAndSetAffinityHitsTheMark() {
        Npc n = npc("male", "curious", "lazy");
        n.facts.add("friend");
        Bonds.move(n, Bonds.QUEST_DONE);
        assertEquals(60, NpcTicks.affinity(n));
        Bonds.move(n, Bonds.FELL);
        assertEquals(50, NpcTicks.affinity(n));
        Bonds.setAffinity(n, 50);
        assertEquals(50, NpcTicks.affinity(n));
        Bonds.setAffinity(n, -30);
        assertEquals(-30, NpcTicks.affinity(n));
    }

    @Test
    void aGiftIsWorthTwoToTenByItsPriceAgainstTheirDayOfIncome() {
        assertEquals(2, Bonds.giftGain(5, 10));
        assertEquals(4, Bonds.giftGain(10, 10));
        assertEquals(6, Bonds.giftGain(30, 10));
        assertEquals(8, Bonds.giftGain(100, 10));
        assertEquals(10, Bonds.giftGain(300, 10));
    }

    @Test
    void aDaoCompanionIsOfTheOppositeSexAndWilling() {
        assertTrue(Bonds.willingDao(npc("female", "kind", "loyal"), "male"));
        assertFalse(Bonds.willingDao(npc("male", "kind", "loyal"), "male"), "the same sex: a sworn sibling instead");
        assertFalse(Bonds.willingDao(npc("female", "proud", "ambitious"), "male"), "Proud and Ambitious together won't");
        assertTrue(Bonds.willingDao(npc("female", "proud", "kind"), "male"));
        assertFalse(Bonds.willingDao(npc(null, "kind"), "male"));
    }

    @Test
    void betrayalIsFivePercentAYearDoubledForGreedRuthlessnessAndAmbition() {
        assertEquals(0.05, Bonds.betrayalChance(npc("male", "kind", "curious")), 1e-9);
        assertEquals(0.10, Bonds.betrayalChance(npc("male", "greedy", "curious")), 1e-9);
        assertEquals(0.10, Bonds.betrayalChance(npc("male", "ruthless", "kind")), 1e-9);
        assertEquals(0.10, Bonds.betrayalChance(npc("male", "ambitious", "lazy")), 1e-9);
        assertEquals(Bonds.Betrayal.TURN, Bonds.betrayal(npc("male", "ruthless", "greedy")));
        assertEquals(Bonds.Betrayal.STEAL, Bonds.betrayal(npc("male", "greedy", "lazy")));
        assertEquals(Bonds.Betrayal.FLEE, Bonds.betrayal(npc("male", "kind", "lazy")));
    }

    @Test
    void ordersAreRefusedByTraits() {
        assertTrue(Bonds.refuses(npc("male", "kind", "lazy"), Bonds.Order.EVIL, null));
        assertFalse(Bonds.refuses(npc("male", "ruthless", "lazy"), Bonds.Order.EVIL, null));
        Npc loyal = npc("male", "loyal", "lazy");
        loyal.facts.add("sect:green_reed_sect");
        assertTrue(Bonds.refuses(loyal, Bonds.Order.AGAINST_ITS_SECT, "green_reed_sect"));
        assertFalse(Bonds.refuses(loyal, Bonds.Order.AGAINST_ITS_SECT, "jade_spring_sect"), "only its own sect");
        assertTrue(Bonds.refuses(npc("male", "cautious", "lazy"), Bonds.Order.HOPELESS_DEATH_FIGHT, null));
        assertEquals(3, Bonds.likes(npc("male", "kind", "lazy"), 2, 0));
        assertEquals(3, Bonds.likes(npc("male", "ruthless", "lazy"), -2, 0));
        assertEquals(3, Bonds.likes(npc("male", "greedy", "lazy"), 0, 10));
        assertEquals(0, Bonds.likes(npc("male", "kind", "lazy"), -2, 0));
    }

    @Test
    void meditatingWithYourDaoCompanionIsTwentyPercentASwornSiblingTen() {
        Npc dao = npc("female", "kind", "lazy");
        Npc sibling = npc("male", "kind", "lazy");
        dao.facts.add(Bonds.daoFact(2));
        sibling.facts.add(Bonds.siblingFact(2));
        assertEquals(0.20, Bonds.meditationBonus(List.of(sibling, dao), 2), 1e-9);
        assertEquals(0.10, Bonds.meditationBonus(List.of(sibling), 2), 1e-9);
        assertEquals(0, Bonds.meditationBonus(List.of(sibling), 3), 1e-9, "a past life's vow counts again only when sworn anew");
    }

    @Test
    void aGoalMakesItsQuest() {
        assertEquals(Bonds.QuestKind.HUNT, Bonds.kindFor("avenge a brother"));
        assertEquals(Bonds.QuestKind.GATHER, Bonds.kindFor("find a herb for a sick mother"));
        assertEquals(Bonds.QuestKind.JOURNEY, Bonds.kindFor("see the capital once"));
        Npc n = npc("female", "kind", "lazy");
        n.goal = "find a manual worth dying for";
        Bonds.Quest q = Bonds.quest(n, 1, List.of("cloudrest_city"), List.of("spirit_grass"), "Wu Feng", 16, new Rng(1));
        assertEquals(Bonds.QuestKind.GATHER, q.kind);
        assertEquals("spirit_grass", q.item);
        assertEquals(3, q.count);
        n.goal = "avenge a brother";
        q = Bonds.quest(n, 1, List.of("cloudrest_city"), List.of(), "Wu Feng", 16, new Rng(1));
        assertEquals("cloudrest_city", q.region);
        assertEquals("Wu Feng", q.foe);
        assertEquals(16, q.foeLevel);
        n.goal = "find a herb for a sick mother";
        assertEquals(Bonds.QuestKind.JOURNEY, Bonds.quest(n, 1, List.of("cloudrest_city"), List.of(), "x", 1, new Rng(1)).kind,
                "no materials at its tier: a journey instead");
    }
}
