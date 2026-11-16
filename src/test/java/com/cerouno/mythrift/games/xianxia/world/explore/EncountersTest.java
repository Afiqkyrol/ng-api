package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.Move;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Exploring and fights out in the world (docs/games/xianxia/05-combat.md, 06-progression.md, 22-bestiary.md). */
class EncountersTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);

    private static CharacterSheet swordsman(int qi, int sword) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Su Qing";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.METAL));
        sheet.levels.put(Realms.QI, qi);
        if (sword > 0) sheet.levels.put("sword", sword);
        sheet.manuals.put("sword", 2);
        sheet.focus.put(Attribute.ESSENCE, 3);
        sheet.focus.put(Attribute.PHYSIQUE, 1);
        sheet.stones = 100;
        return sheet;
    }

    /** All moves AUTO: the fight plays as the AI would, to its end. */
    private static Battle.Progress autoPlay(OpenFight fight) {
        for (int i = 0; i < 40; i++) fight.moves.add(Move.auto());
        return Encounters.battle(fight, CONTENT).play();
    }

    @Test
    void everyFightInEveryRegionSpawnsValidEnemiesAndPlaysOut() {
        Rng rng = new Rng(7);
        long seed = 1;
        for (RegionCatalog.Region region : REGIONS.regions()) {
            for (RegionCatalog.FightEntry entry : region.fights()) {
                for (int level : new int[]{1, 5, 10, 15, 20}) {
                    CharacterSheet sheet = swordsman(level, Math.min(level, 10));
                    OpenFight fight = Encounters.open(sheet, region, entry, BESTIARY, CONTENT, rng, seed++, 0);
                    assertFalse(fight.enemies.isEmpty(), entry.template());
                    Battle.Progress progress = autoPlay(fight);
                    assertTrue(progress.finished(), region.id() + " " + entry.template() + " at " + level);
                }
            }
        }
    }

    @Test
    void groupsAreSetBelowThePlayerByTheirSize() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        RegionCatalog.FightEntry wolves = new RegionCatalog.FightEntry("grey_wolf", 1, false, null);
        // Stonebrook's enemies come at 1-5, the lower likelier, a few 1-3 above.
        int[] counts = new int[9];
        for (int seed = 0; seed < 400; seed++) {
            OpenFight fight = Encounters.open(swordsman(9, 5), valley, wolves, BESTIARY, CONTENT, new Rng(seed), 1, 0);
            for (OpenFight.Enemy e : fight.enemies) {
                assertTrue(e.level() >= 1 && e.level() <= 8, "level " + e.level());
                counts[e.level()]++;
            }
        }
        assertTrue(counts[1] > counts[3] && counts[3] > counts[5], java.util.Arrays.toString(counts));
        assertTrue(counts[6] + counts[7] + counts[8] > 0, "some come from above the range");
        // A player below the range meets a smaller group.
        for (int seed = 0; seed < 20; seed++) {
            OpenFight weak = Encounters.open(swordsman(2, 0), valley, wolves, BESTIARY, CONTENT, new Rng(seed), 1, 0);
            assertEquals(1, weak.enemies.size(), "a Lv 2 player meets one wolf");
        }
        RegionCatalog.FightEntry alpha = new RegionCatalog.FightEntry("grey_wolf", 1, true, null);
        OpenFight elite = Encounters.open(swordsman(9, 5), valley, alpha, BESTIARY, CONTENT, new Rng(3), 1, 0);
        assertEquals(3, elite.enemies.size(), "an alpha and two of its pack");
        assertTrue(elite.enemies.getFirst().build().name().startsWith("Alpha"));
        assertEquals(6, elite.enemies.getFirst().level(), "the alpha stands one above the range");
    }

    /** A fresh player in a region above them: a lone enemy can't shrink, so it's weaker by the layers it stands above. */
    @Test
    void aLoneEnemyAboveAFreshPlayerIsWeakened() {
        RegionCatalog.Region town = REGIONS.region("riverbend_town");
        RegionCatalog.FightEntry rogue = new RegionCatalog.FightEntry("rogue_cultivator", 1, false, null);
        boolean sawAbove = false;
        for (int seed = 0; seed < 40; seed++) {
            OpenFight fight = Encounters.open(swordsman(2, 2), town, rogue, BESTIARY, CONTENT, new Rng(seed), 1, 0);
            int level = fight.enemies.getFirst().level();
            if (level > 2) {
                sawAbove = true;
                assertTrue(fight.enemyHp > 0 && fight.enemyHp < 1, "a Lv " + level + " rogue against a Lv 2 player");
            }
        }
        assertTrue(sawAbove, "the town's range (2-6) puts some above a Lv 2 player");
        // A player at home in the region meets its enemies at full strength.
        OpenFight peer = Encounters.open(swordsman(9, 9), town, rogue, BESTIARY, CONTENT, new Rng(1), 1, 0);
        assertEquals(0, peer.enemyHp, 1e-9);
    }

    /** Stats grow ×1.15 a layer, so the same layers below are worth less high up: a group is set lower there. */
    @Test
    void highUpAGroupIsSetFurtherBelowToStayAboutOnePeer() {
        assertEquals(5, Encounters.groupOffset(3, 10), "the table at Lv 10");
        assertEquals(2, Encounters.groupOffset(1, 4), "and below it");
        assertEquals(9, Encounters.groupOffset(3, 60), "three at Lv 60: about a third of a peer each");
        assertEquals(9, Encounters.groupOffset(3, 30));
        for (int size = 1; size <= 5; size++)
            for (int level = 11; level <= 60; level++)
                assertTrue(Encounters.groupOffset(size, level) >= Encounters.baseOffset(size), "never less far than the table");
    }

    /** Fork skills reach the fight: they were checked without the forks taken, so every one was dropped. */
    @Test
    void thePlayerFightsWithTheirForkSkills() {
        CharacterSheet sheet = swordsman(60, 0);
        sheet.levels.put("beast", 60);
        sheet.manuals.put("beast", 9);
        sheet.forks.put("beast", "A");
        sheet.forks.put("beast:2", "A");
        String capstone = CONTENT.skills().stream().filter(s -> s.branch().equals("beast") && s.level() == 60 && "A".equals(s.fork()))
                .findFirst().orElseThrow().id();
        sheet.loadout = new ArrayList<>(List.of(capstone, "merge", "call_spirit_beast"));
        var build = Encounters.playerBuild(sheet, CONTENT);
        assertTrue(build.skills().contains(capstone), "the Lv 60 capstone of the fork taken: " + build.skills());
        assertTrue(build.skills().contains("merge"), "Merge, a Fork 2 skill: " + build.skills());
        sheet.forks.put("beast:2", "B");
        assertFalse(Encounters.playerBuild(sheet, CONTENT).skills().contains("merge"), "not on the other Fork 2 path");
    }

    @Test
    void thePlayerFightsWithTheSkillsTheirBranchesReach() {
        var build = Encounters.playerBuild(swordsman(10, 8), CONTENT);
        assertTrue(build.skills().contains("sword_qi_wave"));
        assertTrue(build.skills().size() <= Realms.skillSlots(1));
        assertTrue(Encounters.playerBuild(swordsman(3, 0), CONTENT).skills().isEmpty());
    }

    @Test
    void aWinGivesCultivationAndLootAndADefeatAnInjury() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        RegionCatalog.FightEntry wolves = new RegionCatalog.FightEntry("grey_wolf", 1, false, null);
        CharacterSheet sheet = swordsman(9, 6);
        OpenFight fight = Encounters.open(sheet, valley, wolves, BESTIARY, CONTENT, new Rng(5), 1, 0);

        Encounters.Aftermath win = Encounters.resolve(sheet, fight, Battle.Outcome.PLAYER_WIN, 0, new Rng(1));
        assertEquals(0.5, win.cycles(), 1e-9);
        assertTrue(sheet.progressOf(Realms.QI) > 0);
        assertTrue(win.items().keySet().stream().anyMatch(id -> id.startsWith("wolf_pelt@")));
        assertTrue(sheet.items.keySet().stream().anyMatch(id -> id.startsWith("wolf_pelt@")));

        Encounters.Aftermath loss = Encounters.resolve(sheet, fight, Battle.Outcome.ENEMY_WIN, 0, new Rng(1));
        assertEquals(Injury.HEAVY, loss.injury(), "a knockout is a Heavy injury now");
        assertEquals(-20, loss.stones());
        assertEquals(80, sheet.stones);

        Encounters.Aftermath fled = Encounters.resolve(sheet, fight, Battle.Outcome.PLAYER_FLED, 0, new Rng(1));
        assertEquals(0, fled.cycles());
        assertTrue(fled.items().isEmpty());
    }

    /** A rival's duel is to first blood: losing it is a Light injury, and nothing is taken. */
    @Test
    void losingARivalsDuelIsOnlyFirstBlood() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        RegionCatalog.FightEntry wolves = new RegionCatalog.FightEntry("grey_wolf", 1, false, null);
        CharacterSheet sheet = swordsman(9, 6);
        sheet.addItem("wolf_pelt@LOW", 3);
        OpenFight duel = Encounters.open(sheet, valley, wolves, BESTIARY, CONTENT, new Rng(5), 1, 0);
        duel.rivalId = 7;
        Encounters.Aftermath loss = Encounters.resolve(sheet, duel, Battle.Outcome.ENEMY_WIN, 0, new Rng(1), 0, CONTENT);
        assertEquals(Injury.LIGHT, loss.injury());
        assertNull(loss.layerLost());
        assertEquals(0, loss.stones());
        assertTrue(loss.itemsLost().isEmpty());
        assertEquals(9, sheet.level(Realms.QI));
        assertEquals(100, sheet.stones);
    }

    @Test
    void enemiesFarBelowGiveAlmostNothing() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        RegionCatalog.FightEntry boar = new RegionCatalog.FightEntry("wild_boar", 1, false, null);
        CharacterSheet strong = swordsman(30, 10);
        OpenFight fight = Encounters.open(strong, valley, boar, BESTIARY, CONTENT, new Rng(5), 1, 0);
        assertTrue(Encounters.threat(strong, fight) <= 0.1);
    }

    @Test
    void encounterRollsFollowTheRegionsWeights() {
        RegionCatalog.Region mine = REGIONS.region("old_iron_mine");
        Rng rng = new Rng(11);
        int fights = 0;
        for (int i = 0; i < 2000; i++) if (Encounters.roll(mine, rng) == Encounters.Result.FIGHT) fights++;
        assertEquals(0.5, fights / 2000.0, 0.05);
        assertTrue(Encounters.gather(mine, rng).matches("(iron_ore|spirit_stone_chips|bat_guano)@(LOW|MID|HIGH)"));
        assertEquals(2, REGIONS.roadsFrom("stonebrook_valley").size());
        assertTrue(REGIONS.road("misty_pine_hills", "stonebrook_valley").isPresent());
    }
    @Test
    void anAlphaNeverStandsInTheNextRealm() {
        RegionCatalog.Region mine = REGIONS.region("old_iron_mine");
        RegionCatalog.FightEntry entry = mine.fights().stream().filter(RegionCatalog.FightEntry::elite).findFirst().orElseThrow();
        OpenFight elite = Encounters.open(swordsman(10, 10), mine, entry, BESTIARY, CONTENT, new Rng(3), 1, 0);
        assertEquals(10, elite.enemies.getFirst().level(), "a realm-1 region's alpha stays in realm 1");
    }

    @Test
    void aBossHasMoreOfEverythingThatKeepsItStanding() {
        Bestiary.Template king = BESTIARY.template("drowned_king");
        OpenFight fight = Encounters.openGroup(swordsman(30, 30), "sunken_palace_lake", king, 1, null, true,
                new RegionCatalog.LevelRange(26, 30), CONTENT, new Rng(1), 1, 0);
        var plain = Encounters.battle(fight, CONTENT).fighters().get(1);
        fight.boss = true;
        var boss = Encounters.battle(fight, CONTENT).fighters().get(1);
        assertTrue(boss.boss());
        assertEquals(Math.round(plain.maxHp() * Encounters.BOSS_HP), boss.maxHp(), 1);
        assertEquals(Math.round(plain.barrierMax() * Encounters.BOSS_HP), boss.barrierMax(), 1);
    }
}
