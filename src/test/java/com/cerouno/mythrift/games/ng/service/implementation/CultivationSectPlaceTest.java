package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player, 1 Dec: Elder Han gave him the Black Lotus Cave. A sect's cave is lent, not his to sell or keep. */
class CultivationSectPlaceTest {

    private static Effect home(String what, String from, String source, String holding) {
        return new Effect("home", source, from, what, "cave", null, null, "gain", null, null, null, null, null, null, holding, 2, null);
    }

    private static StoryCast.Card elder() {
        StoryCast.Card c = new StoryCast.Card();
        c.id = 9L;
        c.name = "Elder Han";
        c.nameKnown = true;
        c.role = "outer elder of the Azure Mist Sect";
        c.status = "alive";
        return c;
    }

    private static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState state() {
        var h = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet(null, "Lin Feng", 1, 1, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null, List.of(),
                List.of(), 0.0, List.of(), com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money.ZERO, java.util.Map.of(), 0, null, false, null);
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState(h, List.of(), 600, 5760, 400, List.of(), List.of(), null, null, null, null, null, null, null);
    }

    @Test
    void aCaveFromHisSectIsLentToHim() {
        Space s = CultivationEffects.placeOf(home("Black Lotus Cave", "Azure Mist Sect", "reward", null), "reward", List.of(), "Azure Mist Sect");
        assertEquals("dweller", s.holding());
        assertEquals("Azure Mist Sect", s.owner());
        assertEquals(2, s.tierNow());
    }

    @Test
    void anElderOfHisSectGivingItIsTheSectGivingIt() {
        Space s = CultivationEffects.placeOf(home("Black Lotus Cave", "Elder Han", "given", "owner"), "given", List.of(elder()), "Azure Mist Sect");
        assertEquals("dweller", s.holding(), "even when the report says owner");
        assertEquals("Azure Mist Sect", s.owner());
    }

    @Test
    void aSectNamedWithNoSectOnRecordIsStillLent() {
        assertEquals("dweller", CultivationEffects.placeOf(home("Black Lotus Cave", "Azure Mist Sect", "reward", null), "reward", List.of(), null).holding());
    }

    @Test
    void aGiftFromAPersonIsHis() {
        StoryCast.Card hermit = new StoryCast.Card();
        hermit.id = 3L;
        hermit.name = "Old Hermit Bai";
        hermit.nameKnown = true;
        hermit.role = "a dying hermit";
        Space s = CultivationEffects.placeOf(home("the hermit's cave", "Old Hermit Bai", "gift", null), "gift", List.of(hermit), "Azure Mist Sect");
        assertEquals("owner", s.holding());
        assertNull(s.owner());
    }

    @Test
    void aSectPlaceDoesNotSell() {
        Standing st = CultivationProperty.adopted(Standing.EMPTY,
                CultivationEffects.placeOf(home("Black Lotus Cave", "Azure Mist Sect", "reward", null), "reward", List.of(), "Azure Mist Sect"), new ArrayList<>());
        assertTrue(CultivationProperty.sold(state(), st, "Black Lotus Cave", true).refused() != null);
    }

    @Test
    void leavingTheSectGivesItBackAndKeepsHisOwn() {
        List<String> lines = new ArrayList<>();
        Standing st = CultivationProperty.adopted(Standing.EMPTY,
                CultivationEffects.placeOf(home("Black Lotus Cave", "Azure Mist Sect", "reward", null), "reward", List.of(), "Azure Mist Sect"), lines);
        st = CultivationProperty.adopted(st, CultivationEffects.placeOf(home("the riverside shack", null, "found", null), "found", List.of(), "Azure Mist Sect"), lines);
        Standing after = CultivationProperty.sectPlacesGone(st, "Azure Mist Sect", lines);
        assertEquals(List.of("the riverside shack"), after.propertiesOrEmpty().stream().map(p -> p.space().name()).toList());
        assertTrue(lines.contains("Back to Azure Mist Sect: Black Lotus Cave"));
    }

    @Test
    void theMemoryStepIsTold() {
        assertTrue(StoryPrompts.KEEPER_CULTIVATION.contains("holding dweller, from the sect's name"));
    }
}
