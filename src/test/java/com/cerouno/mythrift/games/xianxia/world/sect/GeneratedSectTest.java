package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneratedSectTest {

    static final Items ITEMS = new Items(ItemCatalog.load(), Content.load());
    static final Sects SECTS = Sects.load(ITEMS);

    @Test
    void aFoundSectTeachesItsArtsAndPostsMissions() {
        Sects.Sect sect = Sects.generate("gsect_1", "The Ashen Hall", "gen_1", 3, "misty_pine_hills",
                List.of("ice", "spear"), "stone_guardian", "sword_iron", List.of("violet_qi_pill@MID"));
        assertEquals(4, sect.missions().size());
        assertEquals(3, sect.treasury().stream().filter(t -> t.manual() != null || t.item() != null).count());
        assertEquals(List.of(1, 2, 3, 4), sect.treasury().getFirst().volumes());
        Sects world = SECTS.with(List.of(sect));
        assertEquals("The Ashen Hall", world.sect("gsect_1").name());
        assertNull(SECTS.sect("gsect_1"), "the hand-made sects are untouched");
    }
}
