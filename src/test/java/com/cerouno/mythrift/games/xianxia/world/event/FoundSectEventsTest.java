package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FoundSectEventsTest {

    private static RegionCatalog.Region region(String id, String controller) {
        return new RegionCatalog.Region(id, "The Ashen Woods", 3, controller, "Woods.", Map.of("FIGHT", 1), List.of(), List.of(),
                0, 0, List.of(20, 28), null);
    }

    @Test
    void hereIsTheFoundSectThatRulesYourRegion() {
        WorldState state = new WorldState();
        CharacterSheet sheet = new CharacterSheet();
        sheet.region = "gen_1";
        assertNull(Events.here(sheet, state));
        state.discovered.add(region("gen_1", "gsect_1"));
        assertEquals("gsect_1", Events.here(sheet, state));
        state.discovered.set(0, region("gen_1", "heavens_gate"));
        assertNull(Events.here(sheet, state), "a gate is no sect");
    }

    @Test
    void foundSectEventsOnlyHappenInTheirLands() {
        EventCatalog catalog = EventCatalog.load(com.cerouno.mythrift.games.xianxia.world.explore.Bestiary.load(
                com.cerouno.mythrift.games.xianxia.battle.content.Content.load()));
        WorldState state = new WorldState();
        CharacterSheet sheet = new CharacterSheet();
        sheet.region = "gen_1";
        state.discovered.add(region("gen_1", null));
        assertTrue(Events.eligible(catalog, sheet, state, "gen_1", 3, 0).stream().noneMatch(e -> e.id().startsWith("fs.")));
        state.discovered.set(0, region("gen_1", "gsect_1"));
        assertTrue(Events.eligible(catalog, sheet, state, "gen_1", 3, 0).stream().anyMatch(e -> e.id().startsWith("fs.")));
    }
}
