package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SpiritRootsTest {

    @Test
    void rootsFavourArtsAndNeverCapThem() {
        List<Element> hunter = List.of(Element.METAL, Element.WOOD, Element.EARTH);
        assertEquals(0.15, SpiritRoots.affinity(hunter, "saber"));
        assertEquals(0.15, SpiritRoots.affinity(hunter, "iron"));
        assertEquals(0, SpiritRoots.affinity(hunter, "thunder"));
        assertEquals(0.20, SpiritRoots.affinity(List.of(Element.LIGHTNING), "thunder"));
        // No root caps an art: Thunder without a Lightning root can reach its root's level
        CharacterSheet sheet = new CharacterSheet();
        sheet.spiritRoots = new java.util.ArrayList<>(hunter);
        sheet.levels.put("qi_refining", 45);
        sheet.manuals.put("thunder", 6);
        assertEquals(45, Cultivation.branchCap(sheet, ArtCatalog.shared().get("thunder")));
    }

    @Test
    void lifeBonusesByElement() {
        assertEquals(10, SpiritRoots.craftScore(List.of(Element.FIRE), "alchemy"));
        assertEquals(10, SpiritRoots.craftScore(List.of(Element.METAL), "craft"));
        assertEquals(0, SpiritRoots.craftScore(List.of(Element.FIRE), "craft"));
        assertEquals(1.15, SpiritRoots.healTaken(List.of(Element.WOOD)));
        assertEquals(1.2, SpiritRoots.mineYield(List.of(Element.EARTH)));
        // Water mends sooner: a Heavy injury (30 days) lasts 23
        CharacterSheet sheet = new CharacterSheet();
        sheet.spiritRoots = new java.util.ArrayList<>(List.of(Element.WATER));
        Cultivation.injure(sheet, Injury.HEAVY, 100);
        assertEquals(123, sheet.injuryUntil);
    }

    @Test
    void anNpcAlwaysHasTheSameRootsAndHalfFavourTheirArt() {
        assertEquals(SpiritRoots.rollFor("Lu Ting", "fire"), SpiritRoots.rollFor("Lu Ting", "fire"));
        int favoured = 0, n = 400;
        for (int i = 0; i < n; i++) if (SpiritRoots.affinity(SpiritRoots.rollFor("Cultivator " + i, "fire"), "fire") > 0) favoured++;
        assertTrue(favoured > n * 0.35 && favoured < n * 0.75, favoured + " of " + n);
    }
}
