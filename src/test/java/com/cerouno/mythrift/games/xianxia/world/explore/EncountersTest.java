package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.world.explore.Outcome;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.common.Realms;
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
    private static final Bestiary BESTIARY = Bestiary.load();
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

    /** The planner plays both sides to the end (battle5). */
    private static LiveFight.State autoPlay(CharacterSheet sheet, OpenFight fight) {
        return LiveFights.autoPlay(fight, LiveFights.player(sheet, 0, List.of(), null, null));
    }

    @Test
    void everyFightInEveryRegionSpawnsValidEnemiesAndPlaysOut() {
        Rng rng = new Rng(7);
        long seed = 1;
        for (RegionCatalog.Region region : REGIONS.regions()) {
            for (RegionCatalog.FightEntry entry : region.fights()) {
                for (int level : new int[]{1, 5, 10, 15, 20}) {
                    CharacterSheet sheet = swordsman(level, Math.min(level, 10));
                    OpenFight fight = Encounters.open(sheet, region, entry, BESTIARY, rng, seed++, 0);
                    assertFalse(fight.enemies.isEmpty(), entry.template());
                    LiveFight.State end = autoPlay(sheet, fight);
                    assertNotEquals(LiveFight.Phase.PLAYER_TURN, end.phase(), region.id() + " " + entry.template() + " at " + level);
                }
            }
        }
    }

    /**
     * v0.5 placement (30-engine-switch.md, stage 4): a normal fight's enemies stand at least 2 layers below the player
     * and 2 more for each other member, at most 3 of them; an elite is one alpha, level with the player (a beast one above),
     * never above the region's top + 1.
     */
    @Test
    void theRegionSetsTheEnemiesNotThePlayer() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        RegionCatalog.FightEntry wolves = new RegionCatalog.FightEntry("grey_wolf", 1, false, null);
        for (int seed = 0; seed < 200; seed++) {
            // The same seed gives the same enemies to a Lv 1 and a Lv 9 player
            OpenFight low = Encounters.open(swordsman(1, 1), valley, wolves, BESTIARY, new Rng(seed), 1, 0);
            OpenFight high = Encounters.open(swordsman(9, 5), valley, wolves, BESTIARY, new Rng(seed), 1, 0);
            assertEquals(low.enemies.stream().map(OpenFight.Enemy::level).toList(), high.enemies.stream().map(OpenFight.Enemy::level).toList(),
                    "the player's level changes nothing");
            int size = high.enemies.size();
            assertTrue(size >= 1 && size <= 3, "at most 3: " + size);
            for (OpenFight.Enemy e : high.enemies) assertTrue(e.level() >= 1 && e.level() <= 8, "level " + e.level() + " in a group of " + size);
            if (size == 1) assertTrue(high.enemies.getFirst().level() >= 1, "a lone enemy stands in the range");
        }
        RegionCatalog.FightEntry alpha = new RegionCatalog.FightEntry("grey_wolf", 1, true, null);
        OpenFight elite = Encounters.open(swordsman(4, 4), valley, alpha, BESTIARY, new Rng(3), 1, 0);
        assertTrue(elite.enemies.getFirst().spec().name().startsWith("Alpha"));
        assertEquals(6, elite.enemies.getFirst().level(), "an alpha stands one above the region's top, whoever comes");
        assertEquals(6, Encounters.open(swordsman(1, 1), valley, alpha, BESTIARY, new Rng(3), 1, 0).enemies.getFirst().level());
        OpenFight later = Encounters.open(swordsman(9, 5), REGIONS.region("old_iron_mine"), alpha, BESTIARY, new Rng(3), 1, 0);
        assertEquals(10, later.enemies.getFirst().level(), "one above the top, never into the next realm");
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

    /** People fight on the nearest new art; beasts and undead on a monster family (30-engine-switch.md, stage 4). */
    @Test
    void enemiesGetV05Builds() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        OpenFight wolves = Encounters.open(swordsman(9, 6), valley, new RegionCatalog.FightEntry("grey_wolf", 1, false, null),
                BESTIARY, new Rng(5), 1, 0);
        assertEquals("PACK", wolves.enemies.getFirst().spec().family());
        OpenFight bandits = Encounters.openGroup(swordsman(9, 6), "stonebrook_valley", BESTIARY.template("demonic_guard"), 2, null,
                false, new Rng(5), 1, 0);
        assertEquals("corpse", bandits.enemies.getFirst().spec().art(), "ghost → Corpse");
        assertEquals("UNDEAD", LiveFights.family(BESTIARY.template("mine_corpse")).name());
        assertEquals("VENOMOUS", LiveFights.family(BESTIARY.template("shadow_spider")).name());
    }

    @Test
    void aWinGivesCultivationAndLootAndADefeatAnInjury() {
        RegionCatalog.Region valley = REGIONS.region("stonebrook_valley");
        RegionCatalog.FightEntry wolves = new RegionCatalog.FightEntry("grey_wolf", 1, false, null);
        CharacterSheet sheet = swordsman(9, 6);
        OpenFight fight = Encounters.open(sheet, valley, wolves, BESTIARY, new Rng(5), 1, 0);

        Encounters.Aftermath win = Encounters.resolve(sheet, fight, Outcome.PLAYER_WIN, 0, new Rng(1));
        // 0.5 cycles for a normal fight, less when the region's enemies stand well below the player
        assertTrue(win.cycles() > 0 && win.cycles() <= 0.5, "cycles " + win.cycles());
        assertTrue(sheet.progressOf(Realms.QI) > 0);
        assertTrue(win.items().keySet().stream().anyMatch(id -> id.startsWith("wolf_pelt@")));
        assertTrue(sheet.items.keySet().stream().anyMatch(id -> id.startsWith("wolf_pelt@")));

        Encounters.Aftermath loss = Encounters.resolve(sheet, fight, Outcome.ENEMY_WIN, 0, new Rng(1));
        assertEquals(Injury.HEAVY, loss.injury(), "a knockout is a Heavy injury now");
        assertEquals(-20, loss.stones());
        assertEquals(80, sheet.stones);

        Encounters.Aftermath fled = Encounters.resolve(sheet, fight, Outcome.PLAYER_FLED, 0, new Rng(1));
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
        OpenFight duel = Encounters.open(sheet, valley, wolves, BESTIARY, new Rng(5), 1, 0);
        duel.rivalId = 7;
        Encounters.Aftermath loss = Encounters.resolve(sheet, duel, Outcome.ENEMY_WIN, 0, new Rng(1), 0);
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
        OpenFight fight = Encounters.open(strong, valley, boar, BESTIARY, new Rng(5), 1, 0);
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
        OpenFight elite = Encounters.open(swordsman(10, 10), mine, entry, BESTIARY, new Rng(3), 1, 0);
        assertEquals(10, elite.enemies.getFirst().level(), "a realm-1 region's alpha stays in realm 1");
    }

    /** A boss is a higher cultivator by its level, never a stat multiplier (05-combat.md, Enemies). */
    @Test
    void aBossIsNotAStatMultiplier() {
        Bestiary.Template king = BESTIARY.template("drowned_king");
        OpenFight fight = Encounters.openGroup(swordsman(30, 30), "sunken_palace_lake", king, 1, null, true,
                new RegionCatalog.LevelRange(26, 30), new Rng(1), 1, 0);
        fight.player = LiveFights.player(swordsman(30, 30), 0, List.of(), null, null);
        double plain = LiveFights.setup(fight, Map.of()).fighters().get(1).maxHp;
        fight.boss = true;
        assertEquals(plain, LiveFights.setup(fight, Map.of()).fighters().get(1).maxHp, 1e-9);
    }
}
