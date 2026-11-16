package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The v0.5 attributes on the character sheet (02-stats.md, Gaining attributes; 30-engine-switch.md stage 3). */
class AttributesTest {

    private static CharacterSheet sheet(int qi, int body) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Lin Shu";
        sheet.levels.put(Realms.QI, qi);
        sheet.levels.put(Realms.BODY, body);
        return sheet;
    }

    @Test
    void freePointsAre10PlusEveryLayerOfBothRoots() {
        assertEquals(10 + 1, Cultivation.freePoints(sheet(1, 0)), 1e-9);
        double five = 0;
        for (int l = 1; l <= 5; l++) five += Math.pow(1.15, l - 1);
        assertEquals(10 + five + five, Cultivation.freePoints(sheet(5, 5)), 1e-9);
    }

    @Test
    void theRootBonusSplits2To1To1AndABreakthroughLayerGives4MoreTimes() {
        double toTen = 0;
        for (int l = 1; l <= 10; l++) toTen += Math.pow(1.15, l - 1);
        assertEquals(toTen, Cultivation.rootBonus(10), 1e-9);
        assertEquals(toTen + 5 * Math.pow(1.15, 10), Cultivation.rootBonus(11), 1e-9);

        CharacterSheet qi = sheet(11, 0);
        qi.placed = new java.util.EnumMap<>(Attribute.class);
        Map<Attribute, Double> a = Cultivation.attributes(qi);
        double b = Cultivation.rootBonus(11);
        assertEquals(b / 2, a.get(Attribute.VITALITY), 1e-9);
        assertEquals(b / 4, a.get(Attribute.DIVINE_SENSE), 1e-9);
        assertEquals(b / 4, a.get(Attribute.ESSENCE), 1e-9);
        assertEquals(0, a.get(Attribute.STRENGTH), 1e-9);
        // Dao Heart from the major breakthrough: a seventh of that layer's points
        assertEquals(Math.pow(1.15, 10) / 7, a.get(Attribute.DAO_HEART), 1e-9);

        CharacterSheet body = sheet(0, 11);
        body.placed = new java.util.EnumMap<>(Attribute.class);
        Map<Attribute, Double> c = Cultivation.attributes(body);
        assertEquals(b / 4, c.get(Attribute.PHYSIQUE), 1e-9);
        assertEquals(b / 4, c.get(Attribute.STRENGTH), 1e-9);
    }

    @Test
    void anEmptyFocusFollowsTheSimulationsSplitForTheStrongerRoot() {
        Map<Attribute, Integer> qi = Cultivation.focusOf(sheet(5, 0));
        assertEquals(40, qi.get(Attribute.ESSENCE));
        Map<Attribute, Integer> body = Cultivation.focusOf(sheet(0, 5));
        assertEquals(40, body.get(Attribute.STRENGTH));
        CharacterSheet own = sheet(5, 0);
        own.focus.put(Attribute.AGILITY, 1);
        assertEquals(Map.of(Attribute.AGILITY, 1), Cultivation.focusOf(own));
    }

    @Test
    void hpAndArmourComeFromTheAttributes() {
        CharacterSheet sheet = sheet(15, 0);
        Stats s = Cultivation.stats(sheet, null, false);
        var p = Cultivation.profile(sheet, false, null, null);
        assertEquals(20 + s.vitality() * 20, p.maxHp(), 1e-9);
        assertEquals(s.physique() * 12, p.maxPa(), 1e-9);
        assertEquals(s.divineSense() * 12, p.maxSa(), 1e-9);
        assertEquals(s.essence(), p.spellAtk(), 1e-9);
    }
}
