package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Jobs (10-crafting.md): Alchemy and Craft, Lv 1–10, from crafting and books; old crafting arts become jobs. */
class JobsTest {

    private static final Content CONTENT = Content.load();

    @Test
    void levelsFollowTheXpTableAndGateTiers() {
        assertEquals(1, Jobs.level(0));
        assertEquals(1, Jobs.level(399));
        assertEquals(2, Jobs.level(400));
        assertEquals(10, Jobs.level(18400));
        assertEquals(10, Jobs.level(1_000_000));
        for (int lv = 1; lv <= 10; lv++) assertEquals(lv, Jobs.level(Jobs.xpAt(lv)));
        assertEquals(-1, Jobs.nextAt(10));
        assertEquals(new int[]{1, 1, 2, 2, 3, 3, 4, 4, 5, 6}[4], Jobs.maxTier(5));
        assertEquals(2, Jobs.topLevel(1));
        assertEquals(9, Jobs.topLevel(5));
        assertEquals(10, Jobs.topLevel(6));
    }

    @Test
    void craftingXpGrowsWithTierAndQualityAndShrinksForOldRecipes() {
        assertEquals(10, Jobs.craftXp(1, 1, ItemCatalog.Grade.LOW));
        assertEquals(20, Jobs.craftXp(1, 1, ItemCatalog.Grade.PEAK));
        assertEquals(2, Jobs.craftXp(1, 1, null), "a failure teaches a fifth");
        assertEquals(40, Jobs.craftXp(3, 3, ItemCatalog.Grade.LOW));
        assertEquals(10, Jobs.craftXp(3, 5, ItemCatalog.Grade.LOW), "two tiers below the top: a quarter");
        // About 40 crafts of its tier a level: Lv 1 → 2 is 400 XP at 10 a craft
        assertEquals(40, Jobs.xpAt(2) / Jobs.craftXp(1, 1, ItemCatalog.Grade.LOW));
    }

    @Test
    void aBookGivesXpButNotPastItsTier() {
        CharacterSheet s = new CharacterSheet();
        assertEquals(300, Jobs.read(s, Jobs.CRAFT, 1));
        assertEquals(1, Jobs.level(s, Jobs.CRAFT));
        assertEquals(300, Jobs.read(s, Jobs.CRAFT, 1));
        assertEquals(2, Jobs.level(s, Jobs.CRAFT));
        assertEquals(199, Jobs.read(s, Jobs.CRAFT, 1), "the third tier 1 book stops just short of Lv 3");
        assertEquals(2, Jobs.level(s, Jobs.CRAFT));
        assertEquals(0, Jobs.read(s, Jobs.CRAFT, 1), "nothing left in a tier 1 book");
        assertEquals(600, Jobs.read(s, Jobs.CRAFT, 2));
        assertEquals(3, Jobs.level(s, Jobs.CRAFT));
        assertEquals(1, Jobs.level(s, Jobs.ALCHEMY), "the other job is untouched");
    }

    @Test
    void anOldSavesCraftingArtsBecomeJobsAndTheirPointsComeBack() {
        CharacterSheet s = new CharacterSheet();
        s.levels.put(Realms.QI, 30);
        s.levels.put("alchemy", 23);
        s.levels.put("artifact", 12);
        s.levels.put("talisman", 17);
        s.levels.put("fire", 5);
        s.manuals.put("alchemy", 3);
        s.forks.put("alchemy", "A");
        int before = Cultivation.branchPoints(s, Realms.QI, CONTENT);
        assertTrue(Jobs.migrate(s));
        assertFalse(s.levels.containsKey("alchemy"));
        assertFalse(s.levels.containsKey("talisman"));
        assertEquals(5, s.levels.get("fire"));
        assertFalse(s.manuals.containsKey("alchemy"));
        assertFalse(s.forks.containsKey("alchemy"));
        assertEquals(5, Jobs.level(s, Jobs.ALCHEMY), "Alchemy Lv 23 (tier 3, low half) → job Lv 5");
        assertEquals(4, Jobs.level(s, Jobs.CRAFT), "the best of Artifact 12 (→ 3) and Talisman 17 (→ 4)");
        assertEquals(before, Cultivation.branchPoints(s, Realms.QI, CONTENT),
                "the removed arts weren't counted as spent anyway (their branches are gone), so the points are free");
        assertFalse(Jobs.migrate(s), "a migrated sheet stays as it is");
        assertEquals(9, Jobs.fromArtLevel(45));
        assertEquals(10, Jobs.fromArtLevel(60));
        assertEquals(2, Jobs.fromArtLevel(8));
    }

    @Test
    void anNpcRollsItsJobsOnceAndKeepsThem() {
        Npc n = new Npc();
        n.id = 42;
        n.level = 35;
        int a = Jobs.npcLevel(n, Jobs.ALCHEMY);
        int c = Jobs.npcLevel(n, Jobs.CRAFT);
        assertTrue(Math.max(a, c) >= 5 && Math.max(a, c) <= 8, "a Nascent Soul cultivator's main job sits near its realm: " + a + "/" + c);
        assertEquals(a, Jobs.npcLevel(n, Jobs.ALCHEMY));
        assertEquals(2, n.jobs.size());
    }
}
