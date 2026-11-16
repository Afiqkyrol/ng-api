package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.battle5.MonsterKit;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 4 part 2 (30-engine-switch.md): every fight source's placement on v0.5. Bosses with followers (rule (b): a
 * Region Lord's set piece, a secret realm's boss scaled to the party, kept inside the party's realm), tribulations (heaven's
 * lightning, inside the caller's realm), and fights without a region range (events, sect fights) placed like a region's.
 * Each opened fight is played to its end through battle5 to show it runs.
 */
class FightSourcesTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);

    private static LiveFights.Spec me(CharacterSheet sheet, int level) {
        int tier = Math.max(1, Realms.realm(level));
        return LiveFights.player(sheet, 0, List.of(), EnemySweepTest.weapon("thunder", tier), EnemySweepTest.armour("thunder", tier));
    }

    private static void runs(OpenFight fight, LiveFights.Spec me) {
        LiveFight.State end = LiveFights.autoPlay(fight, me);
        assertNotEquals(LiveFight.Phase.PLAYER_TURN, end.phase(), "the fight played to its end");
    }

    @Test
    void aRegionLordIsTheSetPieceAtTheRegionsTop() {
        RegionCatalog.Region region = REGIONS.region("thousand_sword_peak");
        int party = Encounters.lordPartyLevel(region.levelRange().hi());
        CharacterSheet sheet = EnemySweepTest.player("thunder", party);
        OpenFight fight = Encounters.openLord(sheet, region, BESTIARY.template("sect_elite"), "Lord Mo", null, new Rng(1), 1, 0);
        assertTrue(fight.boss && fight.elite);
        assertEquals(3, fight.enemies.size());
        assertEquals(party + Encounters.BOSS_ABOVE, fight.enemies.getFirst().level());
        assertEquals(party - Encounters.FOLLOWERS_BELOW, fight.enemies.get(1).level());
        // The companions (party − 2) stay in the top's realm
        assertEquals(Realms.realm(region.levelRange().hi()), Realms.realm(party - Encounters.FOLLOWERS_BELOW));
        fight.companions.addAll(EnemySweepTest.party(party, 3));
        runs(fight, me(sheet, party));
    }

    @Test
    void aRealmBossIsScaledToThePartyAndStaysInItsRealm() {
        CharacterSheet sheet = EnemySweepTest.player("thunder", 30);
        OpenFight alone = Encounters.openBoss(sheet, "x", BESTIARY.template("drowned_king"), null, null, 30, 0, false, new Rng(2), 2, 0);
        assertEquals(1, alone.enemies.size());
        assertEquals(30, alone.enemies.getFirst().level());
        OpenFight four = Encounters.openBoss(sheet, "x", BESTIARY.template("drowned_king"), null, null, 30, 3, false, new Rng(3), 3, 0);
        assertEquals(3, four.enemies.size());
        // +3 would be Lv 33, across the realm line from companions at 28: it stays at 30
        assertEquals(30, four.enemies.getFirst().level());
        OpenFight mid = Encounters.openBoss(sheet, "x", BESTIARY.template("drowned_king"), null, null, 25, 3, false, new Rng(4), 4, 0);
        assertEquals(28, mid.enemies.getFirst().level());
        runs(alone, me(sheet, 30));
    }

    @Test
    void aTribulationIsHeavensLightningInsideTheCallersRealm() {
        CharacterSheet sheet = EnemySweepTest.player("thunder", 50);
        OpenFight fight = Encounters.openTribulation(BESTIARY.template("tribulation_lightning"), 4, 51, "x", new Rng(5), 5, 0);
        assertEquals(4, fight.enemies.size());
        for (OpenFight.Enemy e : fight.enemies) {
            assertEquals(MonsterKit.Family.LIGHTNING.name(), e.spec().family());
            assertTrue(e.level() >= 41, "a bolt stays in realm 5");
        }
        fight.deathFight = true;
        runs(fight, me(sheet, 50));
    }

    @Test
    void fightsWithoutARangeArePlacedLikeARegions() {
        CharacterSheet sheet = EnemySweepTest.player("thunder", 20);
        Bestiary.Template bandit = BESTIARY.template("rogue_cultivator");
        OpenFight group = Encounters.openGroup(sheet, "x", bandit, 3, null, false, CONTENT, new Rng(6), 6, 0);
        for (OpenFight.Enemy e : group.enemies) {
            assertTrue(e.level() <= 20 - Encounters.NORMAL_BELOW - Encounters.GROUP_STEP * 2, "a group of 3 stands well below: " + e.level());
        }
        OpenFight elite = Encounters.openGroup(sheet, "x", bandit, 3, null, true, CONTENT, new Rng(7), 7, 0);
        assertEquals(20, elite.enemies.getFirst().level());
        for (int i = 1; i < elite.enemies.size(); i++) assertEquals(20 - Encounters.ELITE_PACK_BELOW, elite.enemies.get(i).level());
        runs(group, me(sheet, 20));
        runs(elite, me(sheet, 20));
    }

    @Test
    void duelsAreOneOnOneOnTheNpcsArt() {
        CharacterSheet sheet = EnemySweepTest.player("thunder", 12);
        OpenFight duel = Encounters.openDuel(sheet, "x", "Rival", Encounters.npcSpec("Rival", "lightning", 12), 12, CONTENT, 8, 0);
        assertEquals(1, duel.enemies.size());
        assertEquals("thunder", duel.enemies.getFirst().spec().art(), "a removed art maps to the nearest new one");
        runs(duel, me(sheet, 12));
    }
}
