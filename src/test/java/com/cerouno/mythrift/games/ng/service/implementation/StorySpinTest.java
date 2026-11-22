package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The daily spin (docs/games/story/02-daily-spin.md), walked through every realm. */
class StorySpinTest {

    @Test
    void aWorldSaysItSpins() {
        assertTrue(StorySpin.spinWorld("The System gives no missions; one lucky spin a day, taken with /spin, saved if unused."));
        assertFalse(StorySpin.spinWorld("The System offers exactly one mission at a time."));
    }

    @Test
    void levelsAreOneLadder() {
        assertEquals(0, StorySpin.position("mortal"));
        assertEquals(3, StorySpin.position("3rd layer of Qi Condensation"));
        assertEquals(10, StorySpin.position("early Foundation Establishment"));
        assertEquals(12, StorySpin.position("late Foundation Establishment"));
        assertEquals(14, StorySpin.position("middle Golden Core"));
        assertEquals(15, StorySpin.position("peak of Golden Core"));
        assertNull(StorySpin.position("Iron rank adventurer"));
        assertEquals(3, StorySpin.methodCap(List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)")));
        assertEquals(12, StorySpin.methodCap(List.of("Earth Vein Sutra (cultivation method, Earth low, ×3, up to late Foundation Establishment)")));
    }

    /** The first table's mistake: a Foundation Establishment Pill at Golden Core. Each realm gets its own aid, near its end. */
    @Test
    void theBottleneckAidFitsTheRealm() {
        assertNull(StorySpin.pool(3).aid());
        assertNull(StorySpin.pool(6).aid());
        assertTrue(StorySpin.pool(8).aid().contains("Foundation Establishment Pill"));
        assertNull(StorySpin.pool(10).aid());
        // Only the first step needs an item; a realm ending in a tribulation gives a ward near its end
        assertNull(StorySpin.pool(11).aid());
        assertTrue(StorySpin.pool(12).aid().contains("Tribulation Ward"));
        assertEquals("4th-grade pills", StorySpin.pool(10).pills());
        assertEquals("3rd-grade pills", StorySpin.pool(8).pills());
        assertNull(StorySpin.pool(13).aid());
        assertTrue(StorySpin.pool(15).aid().contains("Tribulation Ward"));
        assertEquals("Heaven low", StorySpin.pool(11).above());
        assertEquals("1st-grade pills", StorySpin.pool(2).pills());
        assertEquals("top-grade spirit stones", StorySpin.pool(14).stones());
    }

    @Test
    void theOddsAreAsTheTableSays() {
        assertEquals(StorySpin.Tier.COMMON, StorySpin.tier(0));
        assertEquals(StorySpin.Tier.COMMON, StorySpin.tier(54.9));
        assertEquals(StorySpin.Tier.UNCOMMON, StorySpin.tier(55));
        assertEquals(StorySpin.Tier.RARE, StorySpin.tier(85));
        assertEquals(StorySpin.Tier.EPIC, StorySpin.tier(96));
        assertEquals(StorySpin.Tier.LEGENDARY, StorySpin.tier(99.6));
        // Over many spins the average is about 9.4% of B
        StorySpin.Rolled many = StorySpin.roll(new Random(7), 20000, 10000, 4, null, 0, 0);
        double average = many.totalQi() / 20000.0 / 10000.0 * 100;
        assertTrue(average > 7 && average < 11, "average " + average);
    }

    @Test
    void pityGuaranteesRareAndEpic() {
        Random alwaysCommon = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };
        StorySpin.Rolled ten = StorySpin.roll(alwaysCommon, 10, 800, 3, null, 0, 0);
        assertEquals(StorySpin.Tier.RARE, ten.results().get(9).tier());
        assertEquals(0, ten.sinceRare());
        StorySpin.Rolled fifty = StorySpin.roll(alwaysCommon, 1, 800, 3, null, 0, 49);
        assertEquals(StorySpin.Tier.EPIC, fifty.results().get(0).tier());
    }

    /** The path ahead: at the 3rd layer with a method up to the 3rd, a Rare's item is a method that reaches further. */
    @Test
    void aCappedMethodGetsAWayOn() {
        Random rare = new Random() {
            @Override
            public double nextDouble() {
                return 0.9;
            }
        };
        StorySpin.Result r = StorySpin.roll(rare, 1, 800, 3, 3, 0, 0).results().get(0);
        assertEquals(StorySpin.Tier.RARE, r.tier());
        assertEquals(200, r.qi());
        assertTrue(r.item().contains("Yellow-rank cultivation method"), r.item());
        // Not capped yet (1st layer, method to the 3rd): any Rare item
        StorySpin.Result free = StorySpin.roll(rare, 1, 200, 1, 3, 0, 0).results().get(0);
        assertFalse(free.item().contains("cultivation method"), free.item());
        assertTrue(StorySpin.methodPast(9).contains("Earth-rank"));
    }

    @Test
    void spinsAreSavedWithNoCap() {
        assertEquals(1, StorySpin.accrue(0, null, "Day 3, Month 3, Year 1", false));
        assertEquals(1, StorySpin.accrue(1, "Day 3, Month 3, Year 1", "Day 3, Month 3, Year 1", false));
        // A 30-day time skip loses none
        assertEquals(31, StorySpin.accrue(1, "Day 3, Month 3, Year 1", "Day 3, Month 4, Year 1", false));
        // A breakthrough adds one
        assertEquals(2, StorySpin.accrue(1, "Day 3, Month 3, Year 1", "Day 3, Month 3, Year 1", true));
    }

    @Test
    void theNarratorIsToldExactly() {
        StorySpin.Rolled one = new StorySpin.Rolled(List.of(new StorySpin.Result(StorySpin.Tier.UNCOMMON, 80, null)), 1, 1);
        String d = StorySpin.directive(one, 361, 800, 2);
        assertTrue(d.contains("1. Uncommon: +80 Qi Points"), d);
        assertTrue(d.contains("Qi Points 361 + 80 = 441"), d);
        assertTrue(d.contains("\"Spins saved: 2\""), d);
        assertTrue(StorySpin.status(0, 0).contains("none ready"));
        assertTrue(StorySpin.status(3, 3).contains("ready (3 saved) | Rare within 7"), StorySpin.status(3, 3));
        assertTrue(StorySpin.ownShopPrices("The System shop stocks items. A low-grade spirit stone costs 12."));
        assertFalse(StorySpin.ownShopPrices("The System shop stocks four to six items."));
        assertTrue(StorySpin.shopPrices(800, 3).contains("Rare 240 to 320"));
    }

    @Test
    void theDirectorPullsHimOutward() {
        StoryCast.Card han = new StoryCast.Card();
        han.name = "Han Ba";
        han.nameKnown = true;
        han.level = "4th layer of Qi Condensation";
        han.scenes = 3;
        han.lastSeq = 300;
        assertNull(StoryServiceImpl.outgrownNote("Su Qing", "3rd layer of Qi Condensation", List.of(han), 310));
        String note = StoryServiceImpl.outgrownNote("Su Qing", "6th layer of Qi Condensation", List.of(han), 310);
        assertTrue(note.contains("past everyone around him") && note.contains("Han Ba, 4th layer"), note);
        // Someone not seen lately doesn't count as around him
        assertNull(StoryServiceImpl.outgrownNote("Su Qing", "6th layer of Qi Condensation", List.of(han), 400));
    }
}
