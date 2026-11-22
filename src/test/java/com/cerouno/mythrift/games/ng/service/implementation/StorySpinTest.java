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
        // Over many spins about 33% of B comes as Qi Points, with pills and stones on top one time in three
        StorySpin.Rolled many = StorySpin.roll(new Random(7), 20000, 10000, 4, null, 0, 0, "");
        double average = many.totalQi() / 20000.0 / 10000.0 * 100;
        assertTrue(average > 29 && average < 37, "average " + average);
    }

    @Test
    void pityGuaranteesRareAndEpic() {
        Random alwaysCommon = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };
        StorySpin.Rolled ten = StorySpin.roll(alwaysCommon, 10, 800, 3, null, 0, 0, "");
        assertEquals(StorySpin.Tier.RARE, ten.results().get(9).tier());
        assertEquals(0, ten.sinceRare());
        StorySpin.Rolled fifty = StorySpin.roll(alwaysCommon, 1, 800, 3, null, 0, 49, "");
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
        StorySpin.Result r = StorySpin.roll(rare, 1, 800, 3, 3, 0, 0, "").results().get(0);
        assertEquals(StorySpin.Tier.RARE, r.tier());
        assertEquals(480, r.qi());
        assertTrue(r.item().contains("Yellow-rank cultivation method"), r.item());
        // Not capped yet (1st layer, method to the 3rd): any Rare item
        StorySpin.Result free = StorySpin.roll(rare, 1, 200, 1, 3, 0, 0, "").results().get(0);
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
        String d = StorySpin.block(one, 361, 2, 1);
        assertTrue(d.contains("1. Uncommon: +80 Qi Points"), d);
        assertTrue(d.contains("Qi Points: 361 + 80 = 441"), d);
        assertTrue(d.contains("Daily spin: ready (2 saved) | Rare within 9"), d);
        assertTrue(StorySpin.noneReadyBlock(0).contains("No spin saved"));
        assertTrue(StorySpin.status(0, 0).contains("none ready"));
        assertTrue(StorySpin.status(3, 3).contains("ready (3 saved) | Rare within 7"), StorySpin.status(3, 3));
        assertTrue(StorySpin.ownShopPrices("The System shop stocks items. A low-grade spirit stone costs 12."));
        assertFalse(StorySpin.ownShopPrices("The System shop stocks four to six items."));
        assertTrue(StorySpin.shopPrices(800, 3).contains("Rare 240 to 320"));
    }

    /** A local play: pills counted as Qi Points on arrival. Prizes go to the items; only Qi Points go to the count. */
    @Test
    void aSpinChangesTheStatusExactly() {
        com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields card = new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields(
                "9 copper", List.of("grey robe"), List.of(), "Mortal", "Qi Points 4; breakthrough needs 100; training 1/day, seclusion 2/day",
                List.of(), List.of());
        StorySpin.Rolled rolled = new StorySpin.Rolled(List.of(
                new StorySpin.Result(StorySpin.Tier.COMMON, 0, "1st-grade Qi-Gathering Pill ×1 (10 Qi Points each)", "1st-grade Qi-Gathering Pill ×1", false),
                new StorySpin.Result(StorySpin.Tier.LEGENDARY, 100, "spiritual root one step better", "spiritual root one step better", true)), 0, 0);
        var after = StoryServiceImpl.spinApplied(card, rolled, 4);
        assertEquals("Qi Points 104; breakthrough needs 100; training 1/day, seclusion 3/day; root double ×1.3", after.power());
        assertEquals(List.of("grey robe", "1st-grade Qi-Gathering Pill ×1", "spiritual root one step better"), after.items());
        // Before the memory has written a status, the prize is kept anyway
        var fresh = StoryServiceImpl.spinApplied(null, new StorySpin.Rolled(List.of(new StorySpin.Result(StorySpin.Tier.COMMON, 4, null, null, false)), 1, 1), 0);
        assertEquals("Qi Points 4", fresh.power());
        // The rates come from the world's tables: the next cost, the method and the root
        String world = "The table's Training and Seclusion rates (2% and 4% of the next breakthrough's cost) are multiplied";
        List<String> arts = StoryServiceImpl.fixedMethods(List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×0.5, up to the 3rd layer)"));
        assertEquals("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)", arts.get(0));
        assertEquals("Qi Points 12; breakthrough needs 100; training 2/day, seclusion 4/day",
                StoryServiceImpl.computedRates("Qi Points 12; breakthrough needs 100; training 1/day, seclusion 2/day", arts, world));
        assertEquals("Qi Points 12; breakthrough needs 100; training 1/day, seclusion 2/day",
                StoryServiceImpl.computedRates("Qi Points 12; breakthrough needs 100; training 5/day, seclusion 9/day", List.of(), world));
        assertEquals("Qi Points 1; breakthrough needs 800; training 21/day, seclusion 42/day; root double ×1.3",
                StoryServiceImpl.computedRates("Qi Points 1; breakthrough needs 800; training 16/day, seclusion 32/day; root double ×1.3", arts, world));
        assertEquals("x; root single ×1.6", StoryServiceImpl.rootStepUp("x; root double ×1.3"));
        // A second play: the dormitory's ×0.75 and a cap of the 1st layer written on a Mortal method
        assertEquals("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)",
                StoryServiceImpl.fixedMethods(List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×0.75, up to the 1st layer)")).get(0));
        // A method he holds that the world describes is one he knows
        String methods = "The Azure Mist Breathing Art is a Mortal high method (×1, up to the 3rd layer), handed to every new outer disciple. Its arts: Azure Tide Sutra (Yellow low cultivation method, water, ×1.5 up to the 6th layer) 300.";
        assertEquals(List.of("Azure Mist Breathing Art (cultivation method, Mortal high, ×1, up to the 3rd layer)"),
                StoryServiceImpl.methodsFromItems(List.of("grey robe", "Azure Mist Breathing Art booklet"), List.of(), methods));
        assertEquals(List.of(), StoryServiceImpl.methodsFromItems(List.of("grey robe"), List.of(), methods));
        // The requirement stays when the memory drops it
        assertEquals("Qi Points 13; breakthrough needs 100; Contribution 40",
                StoryServiceImpl.keepRequirement("Qi Points 12; breakthrough needs 100; Contribution 30", "Qi Points 13; Contribution 40"));
        // Story 30: a body stage goes with the arts, not the items
        var body = StoryServiceImpl.spinApplied(card, new StorySpin.Rolled(List.of(new StorySpin.Result(StorySpin.Tier.EPIC, 0,
                "body tempering: Copper Skin", "body tempering: Copper Skin", false)), 0, 0), 4);
        assertEquals(List.of("Copper Skin (body tempering: takes blows as if one layer higher)"), body.arts());
        assertFalse(body.items().contains("body tempering: Copper Skin"));
        // Old replies reach the narrator without their stale spin count
        assertEquals("Qi Points: 6\nTraining: 8/day\n",
                StoryServiceImpl.stalePanelLines("Qi Points: 6\nDaily spin: none ready (next with the next day) | Rare within 9\nTraining: 8/day\n"));
        // Story 30: a new method is studied for its rank's days before it applies, and never has practice days
        List<String> before = List.of("Azure Tide Sutra (cultivation method, Yellow low, ×1.5, up to the 6th layer)");
        List<String> learned = StoryServiceImpl.fixedMethods(List.of(before.get(0),
                "Profound-rank cultivation manual (cultivation method, Profound mid, 14 practice days)"));
        assertEquals("Profound-rank cultivation manual (cultivation method, Profound mid, ×2.2, up to the 9th layer)", learned.get(1));
        List<String> studying = StoryServiceImpl.withStudy(before, learned, "Day 5, Month 3, Year 1");
        assertEquals("Profound-rank cultivation manual (cultivation method, Profound mid, ×2.2, up to the 9th layer, studying since Day 5, Month 3, Year 1, 7 days)", studying.get(1));
        assertEquals(before.get(0), studying.get(0));
        assertTrue(StoryServiceImpl.studyNote(studying, "Day 6, Month 3, Year 1").contains("1 of 7 study days done, usable from Day 12, Month 3, Year 1"));
        // While studying it gives nothing: the rates stay on the Yellow method
        String w = "rates (2% and 4% of the next breakthrough's cost)";
        assertEquals("Qi Points 1; breakthrough needs 6400; training 192/day, seclusion 384/day",
                StoryServiceImpl.computedRates("Qi Points 1; breakthrough needs 6400; training 1/day, seclusion 1/day", studying, w));
        List<String> done = StoryServiceImpl.studyDone(studying, "Day 12, Month 3, Year 1");
        assertEquals(learned.get(1), done.get(1));
        assertEquals("Qi Points 1; breakthrough needs 6400; training 282/day, seclusion 563/day",
                StoryServiceImpl.computedRates("Qi Points 1; breakthrough needs 6400; training 1/day, seclusion 1/day", done, w));
        // Prizes are named from the world's tables
        assertEquals(5_000, StorySpin.pillWorth(4));
        assertEquals(640, StorySpin.pillWorth(3));
        assertEquals("mid-grade", StorySpin.stoneGrade(8));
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
