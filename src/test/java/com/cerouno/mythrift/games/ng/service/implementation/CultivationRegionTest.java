package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Boon;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** First entries into a land or a hidden realm (§11), and the AI's names for System arts. */
class CultivationRegionTest {

    private static final Sheet H = new Sheet(null, "Lin Feng", 1, 4, 0.0, "genius:fire", null, null, null, "righteous", 0, 0, List.of(), null,
            null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);

    @Test
    void homeFirstThenEachNewLandOnceAndOnlyWhenTheStoryNamesIt() {
        SystemState s = SystemState.EMPTY;
        s = CultivationSystem.entered(1L, s, "Azure Mist Valley", false, "Fog lay over the Azure Mist Valley.", H, 10, Set.of());
        assertTrue(s.pendingOrEmpty().isEmpty(), "his first land is home");
        assertEquals(List.of("azure mist valley"), s.regionsOrEmpty());
        // The same land by another name is no new land
        SystemState same = CultivationSystem.entered(1L, s, "The Azure Mist Valley Region", false, "the azure mist valley", H, 11, Set.of());
        assertSame(s, same);
        // A land the reply never names: the memory step's word alone isn't enough
        assertSame(s, CultivationSystem.entered(1L, s, "Jinghe Prefecture", false, "He walked for three days along the road.", H, 12, Set.of()));
        // A new land the story shows
        SystemState jinghe = CultivationSystem.entered(1L, s, "Jinghe Prefecture", false, "The walls of Jinghe rose out of the plain.", H, 13, Set.of());
        assertEquals("First entry into Jinghe Prefecture", jinghe.pendingOrEmpty().get(0).why());
        assertNull(jinghe.pendingOrEmpty().get(0).index(), "a land isn't undone by a space undo");
        assertEquals(3, jinghe.pendingOrEmpty().get(0).options().size());
        // Back home, then Jinghe again: nothing
        SystemState back = CultivationSystem.entered(1L, jinghe, "Jinghe", false, "Jinghe again", H, 20, Set.of());
        assertEquals(1, back.pendingOrEmpty().size());
        // A hidden realm, even the very first entry anywhere
        SystemState realm = CultivationSystem.entered(1L, SystemState.EMPTY, "Sunken Lotus Secret Realm", true, "the Sunken Lotus opened", H, 30, Set.of());
        assertEquals("First entry into the hidden realm Sunken Lotus Secret Realm", realm.pendingOrEmpty().get(0).why());
        // Blank or too short: nothing
        assertSame(s, CultivationSystem.entered(1L, s, "  ", false, "x", H, 40, Set.of()));
    }

    @Test
    void namesReplaceOnlyTheArtAndMethodAndKeepTheirFacts() {
        List<Boon> drawn = List.of(new Boon("art", "Nine Suns Spear Technique", "A fire attack art of Mortal-high grade.", "attack", "fire", 2, null, null, null),
                new Boon("temper", "Tempered Bones (Qi Condensation)", "A blessing.", null, null, null, "bp", 0.05, null),
                new Boon("insight", "Dao Insight", "+30%.", null, null, null, null, 30.0, null));
        assertEquals(1, CultivationSystem.toName(drawn).size());
        assertTrue(CultivationSystem.toName(drawn).get(0).startsWith("attack art, fire element, Mortal-high grade"));
        List<Boon> named = CultivationSystem.renamed(drawn, List.<String[]>of(new String[]{"\"Ember Serpent Spear\"", "The spear trails a coiling flame."}));
        assertEquals("Ember Serpent Spear", named.get(0).title());
        assertEquals(2, named.get(0).step(), "the grade stays the code's");
        assertTrue(named.get(0).detail().startsWith("A fire attack art of Mortal-high grade.") && named.get(0).detail().endsWith("coiling flame."));
        assertEquals("Tempered Bones (Qi Condensation)", named.get(1).title());
        // A blank or overlong name keeps the typed one
        assertEquals("Nine Suns Spear Technique", CultivationSystem.renamed(drawn, List.<String[]>of(new String[]{"", null})).get(0).title());
    }
}
