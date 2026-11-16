package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle5.DamageType;
import com.cerouno.mythrift.games.xianxia.battle5.FightItem;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.battle5.MultiKit;
import com.cerouno.mythrift.games.xianxia.battle5.Sim5;
import com.cerouno.mythrift.games.xianxia.battle5.Skill;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The live game's fights on battle5 (30-engine-switch.md, stage 4). */
class LiveFightsTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);

    static CharacterSheet thunder(int level) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Lei";
        sheet.levels.put(Realms.QI, level);
        sheet.levels.put("thunder", level);
        sheet.manuals.put("thunder", 6);
        sheet.spiritRoots = new ArrayList<>(List.of(Element.LIGHTNING));
        return sheet;
    }

    static OpenFight wolves(CharacterSheet sheet, long seed) {
        OpenFight fight = Encounters.open(sheet, REGIONS.region("stonebrook_valley"),
                new RegionCatalog.FightEntry("grey_wolf", 1, false, null), BESTIARY, CONTENT, new Rng(seed), seed, 0);
        fight.player = LiveFights.player(sheet, 0, List.of(), null, null);
        return fight;
    }

    @Test
    void theSameFightAndMovesReplayTheSame() {
        CharacterSheet sheet = thunder(9);
        OpenFight fight = wolves(sheet, 4);
        LiveFight.State first = LiveFight.play(LiveFights.setup(fight, Map.of()), fight.moves);
        assertEquals(LiveFight.Phase.PLAYER_TURN, first.phase());
        // A move by hand, then the same again from the stored setup and moves
        LiveFight.Option skill = first.options().stream().filter(o -> o.move().kind() == LiveFight.Move.Kind.SKILL).findFirst().orElseThrow();
        fight.moves.add(skill.move());
        LiveFight.State a = LiveFight.play(LiveFights.setup(fight, Map.of()), fight.moves);
        LiveFight.State b = LiveFight.play(LiveFights.setup(fight, Map.of()), fight.moves);
        assertEquals(a.log(), b.log());
        assertEquals(a.ap(), b.ap());
        LiveFight.State endA = LiveFight.play(LiveFights.setup(fight, Map.of()), fight.moves, true);
        LiveFight.State endB = LiveFight.play(LiveFights.setup(fight, Map.of()), fight.moves, true);
        assertEquals(endA.phase(), endB.phase());
        assertEquals(endA.log(), endB.log());
        assertNotEquals(LiveFight.Phase.PLAYER_TURN, endA.phase());
    }

    @Test
    void thePlayersArtsAreCappedByTheirRootAndCarryTheLoadout() {
        CharacterSheet sheet = thunder(40);
        sheet.spiritRoots = new ArrayList<>(List.of(Element.FIRE));
        LiveFights.Spec me = LiveFights.player(sheet, 0, List.of("thunder:spark", "thunder:arc"), null, null);
        assertEquals(30, me.arts().get("thunder"), "no Lightning root: Thunder stops at Lv 30");
        assertEquals(List.of("thunder:spark", "thunder:arc"), me.loadout());
        var f = LiveFights.fighter(me, 0);
        assertTrue(f.kit instanceof MultiKit);
        assertTrue(f.maxHp > 0 && f.maxPa > 0 && f.maxSa > 0);
    }

    @Test
    void peopleFightOnTheNearestNewArtAndBeastsOnAFamily() {
        LiveFights.Spec rogue = LiveFights.person("Rogue", "lightning", 12, 12);
        assertEquals("thunder", rogue.art());
        var f = LiveFights.fighter(rogue, 1);
        assertEquals(12, f.arts.get("thunder"));
        var wolf = LiveFights.fighter(LiveFights.monster("Wolf", com.cerouno.mythrift.games.xianxia.battle5.MonsterKit.Family.PACK, 5), 1);
        assertEquals("monster_pack", wolf.kit.id());
    }

    @Test
    void fightItemsOnTheV05Rules() {
        FightItem pill = LiveFights.item("blood_recovery_pill@MID", "blood_recovery_pill", "Blood Recovery Pill", 1, 1);
        assertEquals(0.225, pill.heal(), 1e-9);
        FightItem fire = LiveFights.item("fireball_talisman@LOW", "fireball_talisman", "Fireball Talisman", 1, 0);
        assertEquals(DamageType.FIRE, fire.type());
        assertEquals("burn", fire.status());
        // Stage 4 part 2: the three that had no v0.5 counterpart
        FightItem rage = LiveFights.item("berserk_pill@HIGH", "berserk_pill", "Berserk Pill", 1, 2);
        assertEquals(3, rage.rounds());
        assertEquals(0.25, rage.dealtUp(), 1e-9);
        assertTrue(LiveFights.item("antidote_pill@LOW", "antidote_pill", "Antidote Pill", 1, 0).cleanse());
        assertEquals(0.5, LiveFights.item("divine_wind_talisman@LOW", "divine_wind_talisman", "Divine Wind Talisman", 1, 0).fleeUp(), 1e-9);
    }

    /** Grasping Dead is an upgrade's action: it takes no loadout slot (30-engine-switch.md, stage 3). */
    @Test
    void graspingDeadNeedsNoLoadoutSlot() {
        MultiKit kit = new MultiKit(List.of(Sim5.kit("corpse")), List.of("corpse:palm"));
        var f = new com.cerouno.mythrift.games.xianxia.battle5.Fighter();
        f.arts = new java.util.LinkedHashMap<>(Map.of("corpse", 30));
        Skill grasp = Sim5.kit("corpse").skills().stream().filter(s -> s.id().equals("grasp")).findFirst().orElseThrow();
        Skill rend = Sim5.kit("corpse").skills().stream().filter(s -> s.id().equals("rend")).findFirst().orElseThrow();
        assertTrue(kit.knows(f, grasp));
        assertFalse(kit.knows(f, rend), "outside the loadout");
    }
}
