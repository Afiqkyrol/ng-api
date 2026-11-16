package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.Stats;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Placing free stat points by hand instead of by the focus (02-stats.md, Free points). */
class PlacingStatsTest {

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
        Stats byFocus = Cultivation.stats(sheet, false);
        Cultivation.startPlacing(sheet);
        Stats byHand = Cultivation.stats(sheet, false);
        for (Attribute stat : Attribute.values()) {
            assertTrue(Math.abs(byFocus.get(stat) - byHand.get(stat)) <= 1, stat + ": " + byFocus.get(stat) + " → " + byHand.get(stat));
        }
        // What the rounding left over is free to place.
        assertTrue(Cultivation.unplaced(sheet) >= 0);
    }

    @Test
    void newLayersGiveFreePointsToPlaceAndPlacingSpendsThem() {
        CharacterSheet sheet = sheet(5);
        Cultivation.startPlacing(sheet);
        int before = Cultivation.unplaced(sheet);
        sheet.levels.put(Realms.QI, 6);
        int after = Cultivation.unplaced(sheet);
        assertTrue(after > before, "a layer adds free points: " + before + " → " + after);

        int agility = Cultivation.stats(sheet, false).agility();
        Cultivation.place(sheet, Map.of(Attribute.AGILITY, after));
        assertEquals(0, Cultivation.unplaced(sheet));
        assertEquals(agility + after, Cultivation.stats(sheet, false).agility());
        assertThrows(IllegalStateException.class, () -> Cultivation.place(sheet, Map.of(Attribute.AGILITY, 1)));
    }

    @Test
    void everyPointCostsOneAndDaoHeartCantBeBought() {
        CharacterSheet sheet = sheet(9);
        Cultivation.startPlacing(sheet);
        sheet.levels.put(Realms.QI, 11);
        int free = Cultivation.unplaced(sheet);
        assertTrue(free >= 2);
        Cultivation.place(sheet, Map.of(Attribute.COMPREHENSION, 1));
        assertEquals(free - 1, Cultivation.unplaced(sheet));
        assertThrows(IllegalStateException.class, () -> Cultivation.place(sheet, Map.of(Attribute.DAO_HEART, 1)));
    }

    @Test
    void goingBackToTheFocusDropsThePlacedPoints() {
        CharacterSheet sheet = sheet(9);
        Stats byFocus = Cultivation.stats(sheet, false);
        Cultivation.startPlacing(sheet);
        sheet.placed = null;
        assertEquals(byFocus, Cultivation.stats(sheet, false));
        assertEquals(0, Cultivation.unplaced(sheet));
    }
}
