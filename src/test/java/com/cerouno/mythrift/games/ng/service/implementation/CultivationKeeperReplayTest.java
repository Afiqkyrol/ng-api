package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Learned;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Mod;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real memory-step reports from the keeper comparison (30 Nov, gemini-3-flash-preview) through the code. */
class CultivationKeeperReplayTest {

    private static final int DAY = StoryServiceImpl.dayNumber("Day 17, Month 1, Year 1");
    private static final Cultivation.Rolls ROLLS = new Cultivation.Rolls(1, 0.95, 0.5, 0.5);

    private static CultState state() {
        Sheet h = new Sheet(null, "Afiq", 1, 3, 0.0, "average", null, "Azure Breath", 0, "righteous", 0, DAY - 16 * 360, List.of(), null, null,
                List.of(), List.of(), 0.0, List.of(), new Money(0, 20, 0, 32, 0, 0, 0), Map.of(), 0, null, false, null);
        return new CultState(h, List.of(), 9 * 60, null, DAY, List.of(), List.of(), null, null, null, null, null, List.of(), null);
    }

    private static CultUpdate report(List<Learned> learned, List<Thing> gained, Coins money, List<Effect> effects) {
        return new CultUpdate("10:00", null, null, null, null, learned, gained, null, null, money, null, null, null, null, effects);
    }

    private static Effect fx(String type, String source, String from, String what, String kind, String grade, Integer count, String dir,
                             Coins coins, List<Mod> mods, String element) {
        return new Effect(type, source, from, what, kind, grade, count, dir, null, coins, mods, null, null, null, null, null, element);
    }

    @Test
    void aStallPurchaseIsPaidOnce() {
        // The rules prompt's report: money -6 and a money effect of 6 more
        CultUpdate u = report(null, List.of(new Thing("Qi Gathering Pill", "pill", "Mortal", 3, null, "trade", "Stall-keeper")),
                new Coins(null, null, null, -6L, null, null, null),
                List.of(fx("money", "trade", "Stall-keeper", "low-grade stones", null, null, null, "lose", new Coins(null, null, null, -6L, null, null, null), null, null)));
        CultState c = Cultivation.apply(1L, state(), u, DAY, DAY, List.of(), ROLLS, "I buy three Qi Gathering Pills at the pill stall.").state();
        assertEquals(26, c.hero().moneyOrZero().low(), "32 - 6, not 32 - 12");
        assertEquals(3, Cultivation.itemNamed(c.hero().itemsOrEmpty(), "Qi Gathering Pill").countNow());
    }

    @Test
    void theStepsReportsStallKeepsItsCount() {
        // The steps prompt's report: gained 3, and an item effect of the same pill with no count
        CultUpdate u = report(null, List.of(new Thing("Qi Gathering Pill", "pill:cultivation", "Mortal-low", 3, null, "trade", null)),
                new Coins(null, null, null, -6L, null, null, null),
                List.of(fx("item", "trade", null, "Qi Gathering Pill", null, null, null, "gain", null, null, null)));
        CultState c = Cultivation.apply(1L, state(), u, DAY, DAY, List.of(), ROLLS, "I buy three Qi Gathering Pills at the pill stall.").state();
        assertEquals(3, Cultivation.itemNamed(c.hero().itemsOrEmpty(), "Qi Gathering Pill").countNow());
        assertEquals(26, c.hero().moneyOrZero().low());
    }

    @Test
    void aGiftOfStonesCountsOnce() {
        CultUpdate u = report(null, List.of(new Thing("Heaven-grade sword", "gear:weapon", "Heaven-low", 1, null, "gift", "Passing merchant"),
                        new Thing("Mid-grade spirit stones", "money", "mid", 50, null, "gift", "Passing merchant")),
                new Coins(null, null, null, null, 50L, null, null),
                List.of(fx("item", "gift", "Passing merchant", "Heaven-grade sword", "gear:weapon", "Heaven-low", 1, "gain", null, null, null),
                        fx("money", "gift", "Passing merchant", "Mid-grade spirit stones", null, null, null, "gain", new Coins(null, null, null, null, 50L, null, null), null, null)));
        CultState c = Cultivation.apply(1L, state(), u, DAY, DAY, List.of(), ROLLS, "A passing merchant gifts me his sword and stones.").state();
        long stonesBefore = CultivationRules.copperValue(state().hero().moneyOrZero());
        long gained = CultivationRules.copperValue(c.hero().moneyOrZero()) - stonesBefore;
        assertTrue(gained >= 0 && gained <= 50L * 100 * 100_000, "at most 50 mid once (a stranger's gift is capped): " + gained);
        assertTrue(c.hero().itemsOrEmpty().stream().noneMatch(i -> i.name().toLowerCase().contains("stone")), "stones are money, not a thing");
    }

    @Test
    void aFoundBladeKeepsTheSignatureFromItsEffect() {
        // gained has the grade, the effect the mods
        CultUpdate u = report(null, List.of(new Thing("Ninefold Shade", "gear", "Earth", 1, "weapon", "found", "Old Shrine Tomb")), null,
                List.of(fx("item", "found", "Old Shrine Tomb", "Ninefold Shade", "gear:weapon", null, null, "gain", null, List.of(new Mod("bp", 0.5)), null)));
        CultState c = Cultivation.apply(1L, state(), u, DAY, DAY, List.of(), ROLLS, "I search the collapsed tomb under the old shrine.").state();
        assertNotNull(c.fxOrEmpty().itemModsOrEmpty().get("Ninefold Shade"), "the signature survived the gained copy");
        assertTrue(CultivationEffects.mod(c, "bp", DAY) > 0);
    }

    @Test
    void anArtInLearnedAndAsAnEffectGoesThroughTheTeachingCap() {
        CultUpdate u = report(List.of(new Learned("Lightning Step", "movement", null, "Immortal-peak")), null, null,
                List.of(fx("art", "teaching", null, "Lightning Step", "movement", "Immortal-peak", null, "gain", null, null, "lightning")));
        CultState c = Cultivation.apply(1L, state(), u, DAY, DAY, List.of(), ROLLS, "I ask him to teach me a movement art.").state();
        var art = Cultivation.artNamed(c.hero().artsOrEmpty(), "Lightning Step");
        assertEquals("thunder", art.element());
        assertTrue(art.stepNow() <= CultivationRules.normStep(1, 3) + 1, "held to what can be taught at his level: " + art.stepNow());
        assertEquals(1, c.hero().artsOrEmpty().size());
        // learned alone goes the same way
        CultUpdate only = report(List.of(new Learned("Frost Palm", "attack", null, "Heaven-high")), null, null, null);
        var frost = Cultivation.artNamed(Cultivation.apply(1L, state(), only, DAY, DAY, List.of(), ROLLS, "teach me").state().hero().artsOrEmpty(), "Frost Palm");
        assertEquals("ice", frost.element());
        assertTrue(frost.stepNow() <= CultivationRules.normStep(1, 3) + 1);
    }

    @Test
    void aHarmWithNeitherDaysNorCureWearsOff() {
        CultUpdate u = report(null, null, null, List.of(new Effect("condition", "injury", null, "Sun-Bleached Scorpion Poison", null, null, null, "gain",
                null, null, List.of(new Mod("speed", -0.8), new Mod("block:fight", 1.0)), null, null, "stung", null, null, null)));
        CultState c = Cultivation.apply(1L, state(), u, DAY, DAY, List.of(), ROLLS, "a scorpion stings my ankle").state();
        assertTrue(CultivationEffects.blocked(c, "fight", DAY));
        assertTrue(!CultivationEffects.blocked(c, "fight", DAY + 8), "gone after a week");
    }
}
