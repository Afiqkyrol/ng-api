package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Crafting: recipes, tools, materials, fuel and the quality roll (10-crafting.md). */
class CraftingTest {

    private static final Content CONTENT = Content.load();
    private static final Items ITEMS = new Items(ItemCatalog.load(), CONTENT);
    private static final Crafting CRAFTING = Crafting.load(ITEMS);

    private static CharacterSheet alchemist(int alchemy) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Su Qing";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.WOOD));
        sheet.levels.put(Realms.QI, 20);
        sheet.levels.put("alchemy", alchemy);
        sheet.manuals.put("alchemy", 2);
        sheet.focus.put(Stat.COMPREHENSION, 1);
        sheet.stones = 500;
        sheet.addItem("alchemy_furnace@LOW", 1);
        sheet.addItem("spirit_grass@LOW", 10);
        sheet.addItem("mist_herb@MID", 5);
        return sheet;
    }

    private static Crafting.Option option(CharacterSheet sheet, String id) {
        return CRAFTING.options(sheet, CONTENT, 0).stream().filter(o -> o.recipe().id().equals(id)).findFirst().orElse(null);
    }

    @Test
    void everyRecipeLoadsAndTheTiersMapToArtLevels() {
        assertTrue(CRAFTING.recipes().size() >= 50);
        assertEquals(1, Crafting.maxTier(1));
        assertEquals(1, Crafting.maxTier(10));
        assertEquals(2, Crafting.maxTier(11));
        assertEquals(0, Crafting.maxTier(0));
    }

    @Test
    void aRecipeShowsWhatItNeedsAndItsChances() {
        Crafting.Option qi = option(alchemist(5), "r.qi_gathering_pill");
        assertNotNull(qi);
        assertNull(qi.whyNot(), qi.whyNot());
        assertEquals(3, qi.batch());
        assertEquals(1, qi.days());
        assertEquals(100, qi.chances().values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(10, qi.have().get("spirit_grass"));

        Crafting.Option tier2 = option(alchemist(5), "r.foundation_building_pill");
        assertEquals("Needs Alchemy Lv 11", tier2.whyNot());
        assertNull(option(alchemist(5), "r.foundation_pill"), "a rare recipe only shows once its scroll is carried");
    }

    @Test
    void craftingSpendsMaterialsAndFuelAndMakesABatchOrFails() {
        int made = 0;
        int failed = 0;
        for (int seed = 0; seed < 40; seed++) {
            CharacterSheet sheet = alchemist(8);
            Crafting.Result r = CRAFTING.craft(sheet, "r.qi_gathering_pill", new Rng(seed), CONTENT, 0);
            assertEquals(8, sheet.itemCount("spirit_grass@LOW"), "2 spirit grass used");
            assertEquals(4, sheet.itemCount("mist_herb@MID"), "1 mist herb used");
            assertEquals(500 - r.stones(), sheet.stones);
            if (r.made() != null) {
                made++;
                assertEquals(3, sheet.itemCount(r.made()));
                assertTrue(r.made().startsWith("qi_gathering_pill@"));
            } else {
                failed++;
            }
        }
        assertTrue(made > 0, "some succeed");
        assertTrue(made + failed == 40);
    }

    @Test
    void noToolNoArtOrNoMaterialsMeansNoCraft() {
        CharacterSheet noTool = alchemist(5);
        noTool.addItem("alchemy_furnace@LOW", -1);
        assertEquals("Needs an Alchemy Furnace", option(noTool, "r.qi_gathering_pill").whyNot());

        CharacterSheet noHerbs = alchemist(5);
        noHerbs.addItem("mist_herb@MID", -5);
        assertEquals("Not enough materials", option(noHerbs, "r.qi_gathering_pill").whyNot());
        assertThrows(IllegalStateException.class, () -> CRAFTING.craft(noHerbs, "r.qi_gathering_pill", new Rng(1), CONTENT, 0));

        CharacterSheet scroll = alchemist(5);
        scroll.addItem("recipe_foundation_pill", 1);
        assertNotNull(option(scroll, "r.foundation_pill"), "the scroll unlocks the rare recipe");
    }

    @Test
    void aBetterToolAndHigherLevelRaiseTheOdds() {
        Map<String, Integer> beginner = option(alchemist(1), "r.qi_gathering_pill").chances();
        CharacterSheet master = alchemist(10);
        master.addItem("alchemy_furnace@PEAK", 1);
        Map<String, Integer> expert = option(master, "r.qi_gathering_pill").chances();
        assertTrue(expert.get("FAIL") <= beginner.get("FAIL"), beginner + " vs " + expert);
        assertTrue(expert.get("PEAK") > beginner.get("PEAK"), beginner + " vs " + expert);
    }
}
