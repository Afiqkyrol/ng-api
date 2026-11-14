package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.event.NpcTicks;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Death and the next life (docs/games/xianxia/07-death-and-reincarnation.md), and NPCs growing off-screen (15-npcs.md). */
class ReincarnationTest {

    private static final Content CONTENT = Content.load();
    private static final OriginCatalog ORIGINS = OriginCatalog.load();

    private static CharacterSheet sheet(int qi) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Han";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.FIRE));
        sheet.levels.put(Realms.QI, qi);
        sheet.region = "stonebrook_valley";
        return sheet;
    }

    @Test
    void anEscapeTalismanSavesALostDeathFightFirstThenARootEscapeOncePerRealm() {
        CharacterSheet sheet = sheet(32);
        sheet.progress.put(Realms.QI, 500.0);
        sheet.addItem("escape_talisman@LOW", 1);
        assertEquals(Reincarnation.Escape.TALISMAN, Reincarnation.escape(sheet, 0));
        assertEquals(0, sheet.itemCount("escape_talisman@LOW"));
        assertEquals(Injury.CRIPPLING, sheet.injury);
        assertEquals(0.0, sheet.progressOf(Realms.QI));
        assertEquals(Reincarnation.Escape.NASCENT_SOUL, Reincarnation.escape(sheet, 100));
        assertNull(Reincarnation.escape(sheet, 200), "Nascent Soul Escape is once per realm");
        assertNull(Reincarnation.escape(sheet(12), 0), "no escape below Lv 31 without a talisman");
    }

    @Test
    void aDeathLeavesItsInsightDaoHeartAndBelongings() {
        CharacterSheet sheet = sheet(25);
        sheet.levels.put("fire", 22);
        sheet.levels.put("sword", 8);
        sheet.addItem("wolf_pelt@MID", 2);
        sheet.addItem("sect_token", 1);
        sheet.equipped.put("weapon", "river_jade_orb@HIGH");
        sheet.stones = 120;
        WorldState state = new WorldState();
        Reincarnation.onDeath(sheet, state, 1, 21, CONTENT);
        assertEquals(List.of(new WorldState.Insight("fire", 22)), state.insightOffer, "only branches at Lv 20+");
        assertEquals(5, state.daoHeartCarry, "25% of 21");
        WorldState.Legacy legacy = state.legacies.getFirst();
        assertEquals(2, legacy.items.get("wolf_pelt@MID"));
        assertEquals(1, legacy.items.get("river_jade_orb@HIGH"), "worn gear stays too");
        assertNull(legacy.items.get("sect_token"));
        assertEquals(120, legacy.stones);
        assertEquals(25, Reincarnation.merit(sheet));
    }

    @Test
    void theNextLifeTakesTheInsightAndItSpeedsTheBranchUpToHalf() {
        WorldState state = new WorldState();
        state.insightOffer = List.of(new WorldState.Insight("fire", 22));
        state.daoHeartCarry = 5;
        CharacterSheet next = sheet(20);
        next.manuals.put("fire", 2);
        Reincarnation.begin(next, state, "fire");
        assertEquals("fire", next.insightBranch);
        assertEquals(11, next.insightCap);
        assertEquals(5, next.bonusStats.get(Stat.DAO_HEART));
        assertTrue(state.insightOffer.isEmpty());
        assertEquals(new WorldState.Insight("fire", 22), state.insight, "kept for later lives");
        // 8 points give 12 levels: 1 extra per 2 points until Fire reaches 11.
        int level = Cultivation.spendBranchPoints(next, "fire", 8, CONTENT);
        assertTrue(level >= 11 && level <= 12, "level " + level);
        assertEquals(Realms.branchPoints(20) - 8, Cultivation.branchPoints(next, Realms.QI, CONTENT), "the extra levels cost no points");
        assertThrows(IllegalStateException.class, () -> Reincarnation.begin(sheet(1), state, "sword"));
    }

    @Test
    void meritImprovesTheOptions() {
        Rng rng = new Rng(3);
        assertTrue(Reincarnation.options(ORIGINS, rng, 5).stream().noneMatch(o -> o.line().contains("merit")));
        List<StartingOption> good = Reincarnation.options(ORIGINS, rng, 20);
        assertEquals(2, good.getFirst().spiritRoots().size());
        assertEquals(1, good.stream().filter(o -> o.line().contains("merit")).count());
        List<StartingOption> great = Reincarnation.options(ORIGINS, rng, 55);
        assertEquals(2, great.stream().filter(o -> o.spiritRoots().size() == 1 && o.line().contains("merit")).count());
        assertEquals(3, great.size());
    }

    @Test
    void legaciesMayBeLootedBetweenLives() {
        int looted = 0;
        for (int seed = 0; seed < 400; seed++) {
            WorldState state = new WorldState();
            WorldState.Legacy legacy = new WorldState.Legacy();
            legacy.stones = 10;
            state.legacies.add(legacy);
            Reincarnation.lootLegacies(state, new Rng(seed));
            if (legacy.looted) looted++;
        }
        assertEquals(0.2, looted / 400.0, 0.06);
    }

    @Test
    void npcsAgeGrowAndDieAndTheirDeathsAreNewsWhenTheyMatter() {
        WorldState state = new WorldState();
        Rng rng = new Rng(7);
        Npc friend = new Npc();
        friend.name = "Lin Feng";
        friend.kind = "mortal";
        friend.facts.add("owes_you");
        NpcTicks.born(friend, 0, rng);
        friend.bornDay = -79 * Cultivation.DAYS_PER_YEAR;
        Npc rogue = new Npc();
        rogue.name = "Wu Gang";
        rogue.kind = "cultivator";
        NpcTicks.born(rogue, 0, rng);
        int before = rogue.level;
        state.npcs.add(friend);
        state.npcs.add(rogue);
        List<String> news = NpcTicks.tick(state, 3 * Cultivation.DAYS_PER_YEAR, rng);
        assertFalse(friend.alive, "a mortal of 80 dies of old age");
        assertTrue(news.stream().anyMatch(n -> n.contains("Lin Feng") && n.contains("old age")));
        assertEquals(3, state.tickedYear);
        assertTrue(rogue.level > before || !rogue.alive, "cultivators grow");
        assertTrue(news.stream().noneMatch(n -> n.contains("Wu Gang")), "a stranger's death isn't news");
        assertTrue(NpcTicks.tick(state, 3 * Cultivation.DAYS_PER_YEAR + 100, rng).isEmpty(), "a year ticks once");
    }

    @Test
    void deedsAddToMerit() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.levels.put(com.cerouno.mythrift.games.xianxia.battle.model.Realms.QI, 25);
        assertEquals(25, Reincarnation.merit(sheet));
        sheet.sect = "green_reed_sect";
        sheet.sectRank = "INNER";
        for (int i = 0; i < 6; i++) sheet.flags.add("deed:rival:" + i);
        sheet.flags.add("deed:inheritance:sunken_palace:0");
        assertEquals(25 + 2 + 4 + 5, Reincarnation.merit(sheet), "inner +2, rivals at most +4, an inheritance +5");
        sheet.levels.put(com.cerouno.mythrift.games.xianxia.battle.model.Realms.QI, 60);
        assertEquals(Reincarnation.ASCENSION_MERIT - 1, Reincarnation.merit(sheet), "only Ascension reaches the top");
    }
}
