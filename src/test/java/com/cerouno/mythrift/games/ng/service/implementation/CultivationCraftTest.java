package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Crafting, building and the market (phase 2 step 3 of docs/games/cultivation/01-design.md, §12–13). */
class CultivationCraftTest {

    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    private static Space place(String holding, Map<String, Integer> facilities) {
        return new Space("Lin Courtyard", "courtyard", null, null, holding, 1, facilities, 2, List.of(), List.of(), List.of(), true, List.of(), DAY_10);
    }

    private static Sheet hero(List<Item> items, Money money, Map<String, Integer> crafts) {
        return new Sheet(null, "Lin Feng", 1, 3, 0.0, "average", null, "Azure Breath", 0, "righteous", 0, DAY_10 - 16 * 360,
                List.of(), null, null, List.of(), items, 0.0, List.of(), money, crafts, 0, null, false, null);
    }

    private static CultState state(Sheet h, Space s) {
        return new CultState(h, List.of(), 8 * 60, null, DAY_10, List.of(), List.of(), null, s, null, null, null, null, null);
    }

    @Test
    void theRecipeListCoversEveryGradeAndEveryGate() {
        assertEquals(1, CultivationCraft.levelFor(0));
        assertEquals(2, CultivationCraft.levelFor(3));
        assertEquals(3, CultivationCraft.levelFor(4));
        assertEquals(6, CultivationCraft.levelFor(11));
        assertEquals(9, CultivationCraft.levelFor(15));
        for (int realm = 2; realm <= 9; realm++) {
            assertNotNull(CultivationCraft.recipe(CultivationRules.keyPill(realm)), "a recipe for the gate to " + CultivationRules.REALMS[realm]);
        }
        for (int step = 0; step < 16; step++) {
            int s = step;
            assertTrue(CultivationCraft.RECIPES.stream().anyMatch(r -> r.step() == s && r.kind().equals("pill:cultivation")));
        }
        assertEquals(4, CultivationCraft.recipe("Qi Gathering Pill").hours());
        assertEquals("Greater Qi Gathering Pill", CultivationCraft.recipe("Recipe: Greater Qi Gathering Pill").name());
    }

    @Test
    void theChanceFollowsTheDesign() {
        CultivationCraft.Recipe r = CultivationCraft.recipe("Qi Gathering Pill");
        Sheet novice = hero(List.of(), Money.ZERO, Map.of());
        // 50% at the recipe's level, −20 without an alchemy room, +5 for a tier-1 place
        assertEquals(35, CultivationCraft.chance(novice, r, place("owner", Map.of())));
        assertEquals(50 + 10 + 5, CultivationCraft.chance(novice, r, place("owner", Map.of("alchemy room", 2))));
        Sheet master = hero(List.of(), Money.ZERO, Map.of("alchemy", 9));
        assertEquals(95, CultivationCraft.chance(master, r, place("owner", Map.of("alchemy room", 3))), "never above 95");
        assertEquals(new int[]{2, 0}[0], CultivationCraft.gain(1, 40, 10)[0], "50 xp leaves level 1");
        assertEquals(9, CultivationCraft.gain(8, 0, 1_000_000)[0], "never past 9");
    }

    @Test
    void craftingTakesMaterialsTimeAndRollsQuality() {
        Item recipe = new Item("Recipe: Qi Gathering Pill", "recipe", 0, null, 1);
        Item grass = new Item("Spirit Grass", "material", 0, null, 5);
        Sheet h = hero(List.of(recipe, grass), Money.ZERO, Map.of("alchemy", 5));
        CultState c = state(h, place("owner", Map.of("alchemy room", 3)));
        CultivationSpace.Done d = CultivationSpace.act(1L, c, "craft", null, false, "Qi Gathering Pill", false, DAY_10, Chapters.EMPTY);
        assertNull(d.warning(), d.warning());
        Sheet after = d.state().hero();
        assertEquals(3, Cultivation.itemNamed(after.itemsOrEmpty(), "Spirit Grass").countNow(), "2 Spirit Grass used");
        assertNotNull(Cultivation.itemNamed(after.itemsOrEmpty(), "Recipe: Qi Gathering Pill"), "a recipe is kept");
        assertEquals(12 * 60, d.minute(), "four hours");
        assertTrue(d.lines().get(0).startsWith("Crafted") || d.lines().get(0).startsWith("Crafting"));
        assertTrue(CultivationCraft.xp(after, "alchemy") > 0);
        // Without the materials, or the recipe, nothing happens
        Sheet bare = hero(List.of(recipe), Money.ZERO, Map.of());
        assertTrue(CultivationSpace.act(1L, state(bare, place("owner", Map.of())), "craft", null, false, "Qi Gathering Pill", false, DAY_10,
                Chapters.EMPTY).warning().startsWith("Not enough materials"));
        assertTrue(CultivationSpace.act(1L, c, "craft", null, false, "Earth Essence Pill", false, DAY_10, Chapters.EMPTY).warning()
                .contains("no recipe"));
    }

    @Test
    void qualityMakesMorePillsAndBetterGear() {
        CultivationCraft.Recipe pill = CultivationCraft.recipe("Qi Gathering Pill");
        CultivationCraft.Recipe sword = CultivationCraft.recipe("Iron Sword");
        Sheet master = hero(List.of(), Money.ZERO, Map.of("alchemy", 9, "forging", 9));
        Space s = place("owner", Map.of("alchemy room", 3, "forge", 3));
        boolean sawFour = false, sawBetterSword = false;
        Random rnd = new Random(7);
        for (int i = 0; i < 300; i++) {
            CultivationCraft.Batch p = CultivationCraft.roll(master, pill, s, rnd);
            if (p.success() && p.count() == 4) sawFour = true;
            CultivationCraft.Batch w = CultivationCraft.roll(master, sword, s, rnd);
            if (w.success() && w.step() > sword.step()) sawBetterSword = true;
        }
        assertTrue(sawFour, "a perfect batch is four pills");
        assertTrue(sawBetterSword, "high or perfect gear is a grade step better");
    }

    @Test
    void formationsAndFacilitiesNeedAPlaceOfHisOwn() {
        Item recipe = new Item("Recipe: Qi Gathering Formation", "recipe", 4, null, 1);
        Item ore = new Item("Spirit Iron", "material", 4, null, 8);
        Item core = new Item("Spirit Beast Core", "material", 4, null, 1);
        Sheet h = hero(List.of(recipe, ore, core), new Money(0, 0, 0, 600, 0, 0, 0), Map.of("formations", 5));
        CultivationSpace.Done set = CultivationSpace.act(1L, state(h, place("owner", Map.of())), "craft", null, false,
                "Qi Gathering Formation", true, DAY_10, Chapters.EMPTY);
        if (set.lines().get(0).startsWith("Set")) assertEquals(1, set.state().space().facility("gathering formation"));
        assertTrue(CultivationSpace.act(1L, state(h, place("dweller", Map.of())), "craft", null, false, "Qi Gathering Formation", true,
                DAY_10, Chapters.EMPTY).warning().contains("owns or rents"));
        // Building: level 1 is 50 low stones and 7 days, level 2 is 500 and 30
        CultivationSpace.Done built = CultivationSpace.act(1L, state(h, place("owner", Map.of())), "build", null, false, "Alchemy Room",
                true, DAY_10, Chapters.EMPTY);
        assertEquals(1, built.state().space().facility("alchemy room"));
        assertEquals(DAY_10 + 7, built.day());
        assertEquals(550L * 100_000, CultivationRules.copperValue(built.state().hero().moneyOrZero()), "change as the fewest coins: 5 mid, 50 low");
        assertTrue(CultivationSpace.act(1L, state(h, place("dweller", Map.of())), "build", null, false, "forge", true, DAY_10,
                Chapters.EMPTY).warning().contains("isn't his place"));
    }

    /** The 30 Nov local test: "Recipe: Qi Gathering Pill" was read as a pill, and a market purchase was charged twice. */
    @Test
    void recipesAreRecipesAndAMarketTradeIsntChargedAgain() {
        assertEquals("recipe", Cultivation.kindOf("recipe", "Recipe: Qi Gathering Pill"));
        assertEquals("manual", Cultivation.kindOf(null, "Manual: Flowing Cloud Steps (movement, Mortal-mid)"));
        assertEquals("pill:healing", Cultivation.kindOf("pill", "Wound Mending Pill"));
        Sheet h = hero(List.of(), new Money(0, 0, 0, 79, 0, 0, 0), Map.of());
        CultState c = new CultState(h, List.of(), 480, null, DAY_10, List.of(), List.of("Lin Feng bought Spirit Grass at the market for 2 gold, 50 silver."),
                null, place("owner", Map.of()), null, null, null, null, null);
        var u = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate(null, null, null, null, null, null,
                List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing("Spirit Grass", "material", null, 4, null)), null, null,
                new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins(null, null, null, -1L, null, null, null), null, null);
        Cultivation.Applied a = Cultivation.apply(1L, c, u, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0), "/home",
                "Lin Feng: /home\n\nNarrator:\nHe walked home with the Spirit Grass he had bought, his stones lighter.");
        assertEquals(79, a.state().hero().moneyOrZero().low(), "the market already took it");
        assertTrue(a.state().hero().itemsOrEmpty().isEmpty(), "the grass was already given");
        // The opening tells of what he starts with; the start sheet already has it
        CultState start = new CultState(h, List.of(), 480, null, DAY_10, List.of(), List.of(), null, place("owner", Map.of()), null, null, null, null, null);
        var opening = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate(null, null, null, null, null, null, null, null, null,
                new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins(null, null, null, 79L, null, null, null), null, null);
        assertEquals(79, Cultivation.apply(1L, start, opening, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0),
                "(The story begins.)", "He counted his seventy-nine low-grade stones.").state().hero().moneyOrZero().low());
    }

    @Test
    void theMarketKeepsItsStockForTheMonthAndPricesWithChange() {
        List<CultivationCraft.Offer> a = CultivationCraft.stock(1L, 1, 3, DAY_10);
        List<CultivationCraft.Offer> b = CultivationCraft.stock(1L, 1, 3, DAY_10 + 5);
        assertEquals(a, b, "the same month, the same stock");
        assertFalse(a.equals(CultivationCraft.stock(1L, 1, 3, DAY_10 + 40)), "a new month brings new stock");
        assertTrue(a.stream().anyMatch(o -> o.name().equals("Spirit Grass")));
        // Paying 0.3 low stones from 1 low stone leaves 7 gold in change
        assertEquals(new Money(0, 0, 7, 0, 0, 0, 0), CultivationCraft.pay(new Money(0, 0, 0, 1, 0, 0, 0), 0.3));
        assertNull(CultivationCraft.pay(new Money(5, 0, 0, 0, 0, 0, 0), 1));
        assertEquals("3 gold", CultivationCraft.priceText(0.3));
        CultivationCraft.Offer grass = a.stream().filter(o -> o.name().equals("Spirit Grass")).findFirst().orElseThrow();
        Sheet h = hero(List.of(), new Money(0, 0, 0, 10, 0, 0, 0), Map.of());
        CultivationCraft.Deal bought = CultivationCraft.trade(1L, h, DAY_10, "buy", "Spirit Grass", 2, List.of());
        assertEquals(2, Cultivation.itemNamed(bought.hero().itemsOrEmpty(), "Spirit Grass").countNow());
        assertTrue(CultivationRules.copperValue(bought.hero().moneyOrZero()) < CultivationRules.copperValue(h.moneyOrZero()));
        assertTrue(CultivationCraft.trade(1L, h, DAY_10, "buy", "Spirit Grass", grass.count(), List.of("Spirit Grass")).why().startsWith("Only"));
        CultivationCraft.Deal sold = CultivationCraft.trade(1L, bought.hero(), DAY_10, "sell", "Spirit Grass", 1, List.of());
        assertTrue(sold.line().startsWith("Sold Spirit Grass"));
    }
}
