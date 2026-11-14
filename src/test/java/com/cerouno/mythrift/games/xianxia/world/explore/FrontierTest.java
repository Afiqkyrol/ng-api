package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FrontierTest {

    static final Content CONTENT = Content.load();
    static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    static final ItemCatalog ITEMS = ItemCatalog.load();

    @Test
    void theFirstContinentHasFiveExitsFromRealRegions() {
        assertEquals(5, Frontier.anchors().size());
        for (Frontier.Slot s : Frontier.anchors()) {
            assertTrue(REGIONS.has(s.from), s.from);
            assertTrue(s.open());
        }
    }

    @Test
    void aNewRegionIsBuiltFromTheEnginesSkeleton() {
        for (int seed = 0; seed < 40; seed++) {
            Frontier.Slot slot = Frontier.anchors().get(seed % 5);
            RegionCatalog.Region parent = REGIONS.region(slot.from);
            Frontier.Generated g = Frontier.generate(slot, parent, REGIONS, BESTIARY, ITEMS, seed + 1, 14, new Rng(seed));
            RegionCatalog.Region r = g.region();
            assertTrue(r.tier() >= slot.lo && r.tier() <= slot.hi, "tier " + r.tier());
            assertFalse(r.fights().isEmpty());
            for (RegionCatalog.FightEntry f : r.fights()) BESTIARY.template(f.template());
            for (RegionCatalog.GatherEntry e : r.gather()) assertEquals(r.tier(), ITEMS.item(e.item()).tierOrOne());
            assertNotNull(r.levelRange());
            assertEquals(1, g.roads().size());
            assertFalse(g.slots().isEmpty(), "it opens exits beyond");
            // The map can take it
            RegionCatalog world = REGIONS.with(java.util.List.of(r), g.roads());
            assertEquals(r.name(), world.region(r.id()).name());
            assertTrue(world.roadsFrom(slot.from).stream().anyMatch(road -> road.to().equals(r.id())));
        }
    }

    @Test
    void aFullContinentEndsAtACoast() {
        Frontier.Slot slot = Frontier.anchors().getFirst();
        Frontier.Generated g = Frontier.generate(slot, REGIONS.region(slot.from), REGIONS, BESTIARY, ITEMS, 1,
                Frontier.CONTINENT_BUDGET, new Rng(1));
        assertEquals(1, g.slots().size());
        assertTrue(g.slots().getFirst().coast);
    }

    @Test
    void voyagesReachTheFourContinentsInTurn() {
        assertEquals(Frontier.ContinentTemplate.ISLANDS, Frontier.continent(1).template);
        assertEquals(Frontier.ContinentTemplate.FLOATING, Frontier.continent(4).template);
        assertEquals(Frontier.ContinentTemplate.ISLANDS, Frontier.continent(5).template);
        assertNotEquals(Frontier.continent(1).name, Frontier.continent(5).name);
        Frontier.Slot slot = Frontier.anchors().getFirst();
        slot.continent = "continent_2";
        Frontier.Generated g = Frontier.generate(slot, REGIONS.region(slot.from), REGIONS, BESTIARY, ITEMS, 1, 0,
                Frontier.ContinentTemplate.NORTH, new Rng(4));
        assertEquals("continent_2", g.region().continent());
    }

    @Test
    void theAisCardMustFollowTheRules() {
        Set<String> used = Set.of("Misty Pine Hills");
        assertNotNull(Frontier.validate("Withered Lotus Marsh", "A drowned marsh where lotus roots strangle anything that wades in.", used));
        assertNull(Frontier.validate("Misty Pine Hills", "A drowned marsh where lotus roots strangle anything that wades in.", used), "a used name");
        assertNull(Frontier.validate("Marsh", "A drowned marsh where lotus roots strangle anything that wades in.", used), "one word");
        assertNull(Frontier.validate("Lotus Marsh", "Level 30 beasts drop 5 stones.", used), "numbers");
        assertNull(Frontier.validate("Lotus <b>Marsh</b>", "A drowned marsh where lotus roots strangle anything that wades in.", used));
    }
}
