package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.Stats;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CultivationTest {
    private static final OriginCatalog ORIGINS = OriginCatalog.load();

    private static CharacterSheet orphan() {
        StartingOption option = StartingOptions.firstLife(ORIGINS, new Rng(1)).getFirst();
        return Cultivation.newLife(option, ORIGINS, 0, "Han");
    }

    private static CharacterSheet disciple() {
        StartingOption option = StartingOptions.firstLife(ORIGINS, new Rng(1)).get(1);
        return Cultivation.newLife(option, ORIGINS, 0, "Su");
    }

    /** A character with stones enough to meditate at full speed (the pacing tests measure that speed). */
    private static CharacterSheet fed(CharacterSheet sheet) {
        sheet.stones = 1_000_000;
        return sheet;
    }

    @Test
    void firstLifeOffersTheThreeDesignedStartsAndOneRandom() {
        List<StartingOption> options = StartingOptions.firstLife(ORIGINS, new Rng(7));
        assertEquals(List.of("hard_road", "sect_way", "hunters_eye", "random"), options.stream().map(StartingOption::key).toList());
        assertEquals(RootGrade.MIXED, options.getFirst().rootGrade());
        assertEquals(Constitution.STRONG, options.getFirst().constitution());
    }

    @Test
    void newLifeStartsTheOriginsRootAndCarriesItsKit() {
        CharacterSheet orphan = orphan();
        assertEquals(1, orphan.body());
        assertEquals(0, orphan.qi());
        assertEquals(1, orphan.itemCount("escape_talisman@LOW"));
        assertEquals("stonebrook_valley", orphan.region);
        assertEquals(1, orphan.bonusStats.get(Attribute.STRENGTH));
        assertEquals(1, orphan.bonusStats.get(Attribute.VITALITY));

        CharacterSheet disciple = disciple();
        assertEquals(1, disciple.qi());
        assertEquals("green_reed_sect", disciple.sect);
    }

    @Test
    void anOriginThatStartsQiStartsBodyWithoutASpiritRoot() {
        StartingOption noRoot = new StartingOption("x", "x", "x", "merchants_child", List.of(), Constitution.STRONG, null);
        CharacterSheet sheet = Cultivation.newLife(noRoot, ORIGINS, 0, "Mo");
        assertEquals(0, sheet.qi());
        assertEquals(1, sheet.body());
        assertThrows(IllegalStateException.class, () -> Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.LAYER, 0, 0, 1));
    }

    @Test
    void costsAndCalendarFollowThePacingDoc() {
        assertEquals(100, Cultivation.layerCost(1), 1e-6);
        assertEquals(100 * Math.pow(1.2, 10) * 3, Cultivation.layerCost(11), 1e-6);
        assertEquals(20, Cultivation.daysPerCycle(5));
        assertEquals(90, Cultivation.daysPerCycle(11));
        assertEquals(2700, Cultivation.daysPerCycle(55));
    }

    @Test
    void meditationGainsLayersAndStopsAtTheRealmPeak() {
        CharacterSheet sheet = fed(disciple());
        Cultivation.Meditation m = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.BREAKTHROUGH, 0, 0, 1);
        assertEquals(Cultivation.Stop.BREAKTHROUGH_READY, m.stop());
        assertEquals(10, sheet.qi());
        assertTrue(Cultivation.breakthroughReady(sheet, Realms.QI));
        // Lv 1 → 10 plus the breakthrough layer's cultivation (×3) at a Human root: about 73 cycles of 20 days, 4 years.
        assertEquals(72.6, m.cycles(), 0.5);
        assertEquals(1453, m.days(), 10);

        Cultivation.Meditation again = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.CYCLES, 5, m.days(), 1);
        assertEquals(Cultivation.Stop.BREAKTHROUGH_READY, again.stop());
        assertEquals(0, again.cycles(), 1e-9);
    }

    @Test
    void untilLayerStopsAfterOneLayerAndRootSpeedMatters() {
        CharacterSheet human = fed(disciple());
        Cultivation.Meditation m = Cultivation.meditate(human, Realms.QI, Cultivation.Until.LAYER, 0, 0, 1);
        assertEquals(Cultivation.Stop.LAYER, m.stop());
        assertEquals(2, human.qi());
        assertEquals(4.8, m.cycles(), 1e-6); // layer 2 costs 120 at 25 per cycle

        CharacterSheet strong = fed(orphan()); // Strong constitution: Body ×1.2
        Cultivation.Meditation b = Cultivation.meditate(strong, Realms.BODY, Cultivation.Until.LAYER, 0, 0, 1);
        assertEquals(4.8 / 1.2, b.cycles(), 1e-6);
    }

    @Test
    void cyclesModeSpendsExactlyTheCyclesAsked() {
        CharacterSheet sheet = fed(disciple());
        Cultivation.Meditation m = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.CYCLES, 6, 0, 1);
        assertEquals(Cultivation.Stop.DONE, m.stop());
        assertEquals(6, m.cycles(), 1e-6);
        assertEquals(120, m.days());
        assertEquals(2, sheet.qi());
    }

    @Test
    void withoutStonesMeditationGoesAtAQuarter() {
        CharacterSheet poor = disciple();
        poor.stones = 0;
        Cultivation.Meditation m = Cultivation.meditate(poor, Realms.QI, Cultivation.Until.LAYER, 0, 0, 1);
        assertEquals(4.8 * 4, m.cycles(), 1e-6);
        assertEquals(0, m.stonesUsed());
        assertEquals(m.days(), m.slowDays(), 1);

        // Turned off, a full purse is left alone and the pace is the same
        CharacterSheet saving = disciple();
        saving.stones = 500;
        saving.useStones = false;
        Cultivation.Meditation s = Cultivation.meditate(saving, Realms.QI, Cultivation.Until.LAYER, 0, 0, 1);
        assertEquals(4.8 * 4, s.cycles(), 1e-6);
        assertEquals(500, saving.stones);
    }

    @Test
    void stonesAreAbsorbedPerDayAndRunningOutSlowsTheRest() {
        CharacterSheet sheet = disciple();
        sheet.stones = 1000;
        Cultivation.Meditation m = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.LAYER, 0, 0, 1);
        // Layer 2 at Lv 1: 4.8 cycles of 20 days, the realm-1 share of D(1) = 2 a day
        assertEquals(4.8, m.cycles(), 1e-6);
        assertEquals(Math.ceil(96 * Cultivation.STONES_PER_DAY[0] * 2 - 1e-6), m.stonesUsed(), 1e-9);
        assertEquals(1000 - m.stonesUsed(), sheet.stones);

        // 10 stones feed the first part of the layer; the rest takes four times as long
        CharacterSheet short_ = disciple();
        short_.stones = 10;
        Cultivation.Meditation h = Cultivation.meditate(short_, Realms.QI, Cultivation.Until.LAYER, 0, 0, 1);
        double fedDays = 10 / (Cultivation.STONES_PER_DAY[0] * 2), fedCycles = fedDays / 20;
        assertEquals(10, h.stonesUsed());
        assertEquals(0, short_.stones);
        assertEquals(fedCycles + (4.8 - fedCycles) * 4, h.cycles(), 1e-6);
        assertEquals(fedDays + (4.8 - fedCycles) * 4 * 20, h.days(), 1);
        assertEquals(2, short_.qi());
    }

    @Test
    void breakthroughSucceedsOrFailsByTheRules() {
        int successes = 0;
        int failures = 0;
        for (int seed = 0; seed < 200; seed++) {
            CharacterSheet sheet = disciple();
            sheet.addItem("foundation_pill@MID", 1);
            Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.BREAKTHROUGH, 0, 0, 1);
            Cultivation.Breakthrough b = Cultivation.breakthrough(sheet, Realms.QI, 1000, new Rng(seed));
            assertEquals("foundation_pill@MID", b.itemUsed());
            assertEquals(0, sheet.itemCount("foundation_pill@MID"));
            if (b.outcome() == Cultivation.Outcome.SUCCESS) {
                successes++;
                assertEquals(11, sheet.qi());
                assertEquals(Realms.realm(11), 2);
            } else {
                failures++;
                assertEquals(Injury.HEAVY, sheet.injury);
                assertTrue(sheet.qi() == 10 || sheet.qi() == 9);
                assertThrows(IllegalStateException.class, () -> Cultivation.breakthrough(sheet, Realms.QI, 1001, new Rng(1)));
            }
        }
        assertTrue(successes > 60 && failures > 20, "successes " + successes + ", failures " + failures);
    }

    @Test
    void breakingIntoRealmFourCallsATribulationFirst() {
        int tribulations = 0;
        for (int seed = 0; seed < 100; seed++) {
            CharacterSheet sheet = disciple();
            sheet.levels.put(Realms.QI, 30);
            sheet.progress.put(Realms.QI, Cultivation.layerCost(31));
            sheet.addItem("soul_infant_fruit@PEAK", 1);
            Cultivation.Breakthrough b = Cultivation.breakthrough(sheet, Realms.QI, 1000, new Rng(seed));
            if (b.outcome() == Cultivation.Outcome.TRIBULATION) {
                tribulations++;
                assertEquals(30, sheet.qi(), "the realm waits on the lightning");
                assertEquals(31, b.toLevel());
                int heart = sheet.bonusStats.getOrDefault(Attribute.DAO_HEART, 0);
                int gained = Cultivation.passTribulation(sheet, Realms.QI, b.toLevel());
                assertEquals(31, sheet.qi());
                assertTrue(gained >= 2);
                assertEquals(heart + gained, sheet.bonusStats.get(Attribute.DAO_HEART));
            }
        }
        assertTrue(tribulations > 30, "tribulations " + tribulations);
        assertEquals(2, Cultivation.tribulationBolts(4));
        assertEquals(4, Cultivation.tribulationBolts(6));
    }

    @Test
    void ascensionNeedsTheRiftAndTheTopLevel() {
        CharacterSheet sheet = disciple();
        assertNotNull(Cultivation.whyNotAscend(sheet, 0));
        sheet.region = Cultivation.ASCENSION_REGION;
        assertNotNull(Cultivation.whyNotAscend(sheet, 0));
        sheet.levels.put(Realms.BODY, Realms.MAX_LEVEL);
        assertNull(Cultivation.whyNotAscend(sheet, 0));
    }

    @Test
    void aBareBreakthroughIsAllowedButHarder() {
        CharacterSheet sheet = disciple();
        Stats stats = Cultivation.stats(sheet, 0);
        Cultivation.Chance bare = Cultivation.chance(sheet, Realms.QI, null, stats, 0, 0);
        Cultivation.Chance mid = Cultivation.chance(sheet, Realms.QI, "foundation_pill@MID", stats, 0, 0);
        assertEquals(30, mid.total() - bare.total());
    }

    @Test
    void injuriesEscalateAndHeal() {
        CharacterSheet sheet = orphan();
        assertEquals(Injury.LIGHT, Cultivation.injure(sheet, Injury.LIGHT, 0));
        assertEquals(Injury.HEAVY, Cultivation.injure(sheet, Injury.LIGHT, 1));
        // A Heavy injury lasts 30 days; the orphan's Water root mends it in 75% of that (23)
        assertEquals(24, sheet.injuryUntil);
        Cultivation.heal(sheet, 24);
        assertNull(sheet.injury);
    }

    @Test
    void branchPointsNeedAManualAndRespectTheCap() {
        CharacterSheet sheet = orphan();
        assertEquals(1, Cultivation.branchPoints(sheet, Realms.BODY));
        assertThrows(IllegalStateException.class, () -> Cultivation.spendBranchPoints(sheet, "fist", 1));
        sheet.manuals.put("fist", 1);
        assertEquals(1, Cultivation.spendBranchPoints(sheet, "fist", 1));
        assertEquals(0, Cultivation.branchPoints(sheet, Realms.BODY));
        Cultivation.meditate(sheet, Realms.BODY, Cultivation.Until.BREAKTHROUGH, 0, 0, 1);
        assertEquals(9, Cultivation.branchPoints(sheet, Realms.BODY));
        assertThrows(IllegalStateException.class, () -> Cultivation.spendBranchPoints(sheet, "fist", 10));
        assertEquals(10, Cultivation.spendBranchPoints(sheet, "fist", 9));
    }

    @Test
    void noRootCapsAnArt() {
        CharacterSheet sheet = disciple(); // Wood, Water, Earth
        sheet.manuals.put("fire", 6);
        sheet.levels.put(Realms.QI, 45);
        var arts = com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog.shared();
        // Spirit roots favour arts, never cap them (18 November 2026): Fire without a Fire root reaches the root's level
        assertEquals(45, Cultivation.branchCap(sheet, arts.get("fire")));
        // The v0.5 arts (30-engine-switch.md): Water has its root here; Sword has no element, so no root rule
        sheet.manuals.put("water", 6);
        assertEquals(45, Cultivation.branchCap(sheet, arts.get("water")));
        sheet.manuals.put("sword", 6);
        assertEquals(45, Cultivation.branchCap(sheet, arts.get("sword")));
    }

    @Test
    void statsComeFromLevelsAndBonusesAndInjuriesLowerThem() {
        CharacterSheet sheet = orphan();
        Stats healthy = Cultivation.stats(sheet, 0);
        assertTrue(healthy.vitality() > 1);
        Cultivation.injure(sheet, Injury.HEAVY, 0);
        Stats hurt = Cultivation.stats(sheet, 0);
        assertTrue(hurt.vitality() < healthy.vitality());
    }

    @Test
    void oldAgeEndsMeditation() {
        StartingOption option = new StartingOption("x", "x", "x", "merchants_child", List.of(Element.FIRE, Element.WATER, Element.WOOD, Element.EARTH),
                Constitution.ORDINARY, null);
        CharacterSheet sheet = Cultivation.newLife(option, ORIGINS, 0, "Old");
        sheet.levels.put(Realms.QI, 20);
        sheet.progress.put(Realms.QI, 0.0);
        // Realm 2: lifespan 150, born at 16 → dies on day (150 − 16) × 360.
        int death = Cultivation.deathDay(sheet);
        assertEquals((150 - 16) * 360, death);
        Cultivation.Meditation m = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.BREAKTHROUGH, 0, death - 100, 1);
        assertEquals(Cultivation.Stop.OLD_AGE, m.stop());
        assertEquals(100, m.days());
        assertEquals(150, Cultivation.age(sheet, death));
    }

    @Test
    void meditatingOnASetNumberOfStonesStopsWhenTheyreSpent() {
        CharacterSheet sheet = fed(disciple());
        sheet.useStones = false;
        Cultivation.Meditation m = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.STONES, 5, 0, 1);
        assertEquals(Cultivation.Stop.STONES_SPENT, m.stop());
        assertEquals(5, m.stonesUsed());
        assertEquals(1_000_000 - 5, sheet.stones);
        assertEquals(0, m.slowDays());
        assertThrows(IllegalStateException.class, () -> Cultivation.meditate(disciple(), Realms.QI, Cultivation.Until.STONES, 0, 0, 1));
    }

    @Test
    void meditatingForDaysStopsWhenTheDaysAreDone() {
        CharacterSheet sheet = fed(disciple());
        Cultivation.Meditation m = Cultivation.meditate(sheet, Realms.QI, Cultivation.Until.DAYS, 7, 0, 1);
        assertEquals(7, m.days());
        assertEquals(Cultivation.Stop.DONE, m.stop());
    }

    @Test
    void freePointsArePlacedByHandAndALostLayerHoldsTheNewestBack() {
        CharacterSheet sheet = disciple();
        assertEquals(11, Cultivation.unplaced(sheet), "a new life places its points itself: the starting 10 and layer 1's");
        int vitality = Cultivation.stats(sheet, false).get(Attribute.VITALITY);
        Cultivation.place(sheet, java.util.Map.of(Attribute.VITALITY, 11));
        assertEquals(vitality + 11, Cultivation.stats(sheet, false).get(Attribute.VITALITY));
        // Up to layer 5, its new points on Essence
        sheet.levels.put(Realms.QI, 5);
        int more = Cultivation.unplaced(sheet);
        assertTrue(more > 0);
        Cultivation.place(sheet, java.util.Map.of(Attribute.ESSENCE, more));
        int essence = Cultivation.stats(sheet, false).get(Attribute.ESSENCE);
        // A lost layer: the newest placements stop counting, and nothing can be placed anew
        Cultivation.loseLayer(sheet);
        assertTrue(Cultivation.heldBack(sheet) > 0);
        assertEquals(0, Cultivation.unplaced(sheet));
        assertTrue(Cultivation.stats(sheet, false).get(Attribute.ESSENCE) < essence);
        // Won back: the same points come back to Essence, still none to place
        Cultivation.rootUp(sheet, Realms.QI, 5);
        assertEquals(0, Cultivation.heldBack(sheet));
        assertEquals(0, Cultivation.unplaced(sheet));
        assertEquals(essence, Cultivation.stats(sheet, false).get(Attribute.ESSENCE));
    }

    @Test
    void artLevelsALostLayerTookComeBackOnTheClimbBack() {
        CharacterSheet sheet = disciple();
        sheet.levels.put(Realms.QI, 6);
        String art = "thunder";
        sheet.manuals.put(art, 1);
        if (!sheet.spiritRoots.contains(Element.LIGHTNING)) sheet.spiritRoots.add(Element.LIGHTNING);
        Cultivation.spendBranchPoints(sheet, art, 6);
        Cultivation.loseLayer(sheet);
        assertEquals(5, sheet.level(art), "the art can't stay above its root");
        // The freed point can't be spent elsewhere: it's held for the art
        assertEquals(1, Cultivation.heldBackArts(sheet, Realms.QI));
        Cultivation.rootUp(sheet, Realms.QI, 6);
        assertEquals(6, sheet.level(art), "the art's level comes back by itself");
        assertEquals(0, Cultivation.heldBackArts(sheet, Realms.QI));
    }
}
