package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.Stats;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Placing free stat points by hand instead of by the focus (02-stats.md, Free points). */
class PlacingStatsTest {

    private static final Content CONTENT = Content.load();

    private static CharacterSheet sheet(int qi) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Su Qing";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.FIRE));
        sheet.levels.put(Realms.QI, qi);
        sheet.focus.put(Attribute.ESSENCE, 3);
        sheet.focus.put(Attribute.PHYSIQUE, 1);
        return sheet;
    }

    @Test
    void switchingToPlacingKeepsTheStatsTheFocusGave() {
        CharacterSheet sheet = sheet(9);
        Stats byFocus = Cultivation.stats(sheet, CONTENT, false);
        Cultivation.startPlacing(sheet, CONTENT);
        Stats byHand = Cultivation.stats(sheet, CONTENT, false);
        for (Attribute stat : Attribute.values()) {
            assertTrue(Math.abs(byFocus.get(stat) - byHand.get(stat)) <= 1, stat + ": " + byFocus.get(stat) + " → " + byHand.get(stat));
        }
        // What the rounding left over is free to place.
        assertTrue(Cultivation.unplaced(sheet, CONTENT) >= 0);
    }

    @Test
    void newLayersGiveFreePointsToPlaceAndPlacingSpendsThem() {
        CharacterSheet sheet = sheet(5);
        Cultivation.startPlacing(sheet, CONTENT);
        int before = Cultivation.unplaced(sheet, CONTENT);
        sheet.levels.put(Realms.QI, 6);
        int after = Cultivation.unplaced(sheet, CONTENT);
        assertTrue(after > before, "a layer adds free points: " + before + " → " + after);

        int agility = Cultivation.stats(sheet, CONTENT, false).agility();
        Cultivation.place(sheet, Map.of(Attribute.AGILITY, after), CONTENT);
        assertEquals(0, Cultivation.unplaced(sheet, CONTENT));
        assertEquals(agility + after, Cultivation.stats(sheet, CONTENT, false).agility());
        assertThrows(IllegalStateException.class, () -> Cultivation.place(sheet, Map.of(Attribute.AGILITY, 1), CONTENT));
    }

    @Test
    void everyPointCostsOneAndDaoHeartCantBeBought() {
        CharacterSheet sheet = sheet(9);
        Cultivation.startPlacing(sheet, CONTENT);
        sheet.levels.put(Realms.QI, 11);
        int free = Cultivation.unplaced(sheet, CONTENT);
        assertTrue(free >= 2);
        Cultivation.place(sheet, Map.of(Attribute.COMPREHENSION, 1), CONTENT);
        assertEquals(free - 1, Cultivation.unplaced(sheet, CONTENT));
        assertThrows(IllegalStateException.class, () -> Cultivation.place(sheet, Map.of(Attribute.DAO_HEART, 1), CONTENT));
    }

    @Test
    void goingBackToTheFocusDropsThePlacedPoints() {
        CharacterSheet sheet = sheet(9);
        Stats byFocus = Cultivation.stats(sheet, CONTENT, false);
        Cultivation.startPlacing(sheet, CONTENT);
        sheet.placed = null;
        assertEquals(byFocus, Cultivation.stats(sheet, CONTENT, false));
        assertEquals(0, Cultivation.unplaced(sheet, CONTENT));
    }
}
