package com.cerouno.mythrift.games.xianxia.world.art;

import com.cerouno.mythrift.games.xianxia.battle5.Kit;
import com.cerouno.mythrift.games.xianxia.battle5.Sim5;
import com.cerouno.mythrift.games.xianxia.battle5.Skill;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The live game's arts (30-engine-switch.md, stage 3) match the battle5 kits and their docs. */
class ArtCatalogTest {

    private static final ArtCatalog ARTS = ArtCatalog.shared();

    @Test
    void theElevenArtsMatchTheirKits() {
        assertEquals(List.of("thunder", "corpse", "water", "fire", "ice", "sword", "spear", "shadow", "iron", "fist", "saber", "blood"),
                ARTS.all().stream().map(ArtCatalog.ArtDef::id).toList());
        for (ArtCatalog.ArtDef art : ARTS.all()) {
            Kit kit = Sim5.kit(art.id());
            assertEquals(art.id(), kit.id());
            Set<String> kitSkills = new HashSet<>();
            for (Skill s : kit.skills()) kitSkills.add(s.id() + "@" + s.level() + "/" + s.ap() + "/" + s.cooldown());
            Set<String> catalog = new HashSet<>();
            for (ArtCatalog.ArtSkill s : art.skills()) catalog.add(s.id() + "@" + s.level() + "/" + s.ap() + "/" + s.cooldown());
            assertEquals(kitSkills, catalog, art.id() + "'s skills");
            assertEquals(8, art.skills().stream().filter(ArtCatalog.ArtSkill::battle).count(), art.id() + " has 8 battle skills");
            assertEquals(60, art.levels().size(), art.id() + " has a reward at every level");
            for (int lv = 1; lv <= 60; lv++) assertEquals(lv, art.levels().get(lv - 1).level());
        }
    }

    @Test
    void elementArtsCarryTheirElementForTheRootRule() {
        assertEquals("LIGHTNING", ARTS.get("thunder").element().name());
        assertEquals("FIRE", ARTS.get("fire").element().name());
        assertEquals("WATER", ARTS.get("water").element().name());
        assertEquals("ICE", ARTS.get("ice").element().name());
        assertNull(ARTS.get("sword").element());
        assertEquals("qi_refining", ARTS.get("sword").root());
        assertEquals("body_refining", ARTS.get("iron").root());
    }

    @Test
    void artsThatShareSkillIdsCanShareALoadout() {
        // Fire and Corpse both have "palm" and "sea": a loadout names them art:skill
        var kits = List.of(Sim5.kit("fire"), Sim5.kit("corpse"));
        assertDoesNotThrow(() -> new com.cerouno.mythrift.games.xianxia.battle5.MultiKit(kits,
                List.of("fire:palm", "corpse:palm", "fire:sea", "corpse:sea")));
        assertThrows(IllegalArgumentException.class, () -> new com.cerouno.mythrift.games.xianxia.battle5.MultiKit(kits, List.of("corpse:ball")));
    }

    @Test
    void removedArtsMapToTheNearestNewOne() {
        for (String old : List.of("lightning", "ghost", "wood", "iron_body", "earth", "metal", "wind", "archery", "blood", "light", "dark",
                "sound", "illusion", "staff", "shield", "bloodline", "hidden_weapons", "beast")) {
            assertTrue(ARTS.isArt(ArtCatalog.nearest(old)), old + " maps to one of the 11");
        }
        for (ArtCatalog.ArtDef a : ARTS.all()) assertEquals(a.id(), ArtCatalog.nearest(a.id()));
    }
}
