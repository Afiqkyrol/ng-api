package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What fleeing and losing cost, and the killers that fight to the death (05-combat.md, Stakes). */
class StakesTest {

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
        sheet.focus.put(Stat.ESSENCE, 3);
        sheet.stones = 100;
        sheet.region = "stonebrook_valley";
        return sheet;
    }

    private static OpenFight wolves(CharacterSheet sheet) {
        return Encounters.open(sheet, REGIONS.region("stonebrook_valley"),
                new RegionCatalog.FightEntry("grey_wolf", 1, false, null), BESTIARY, CONTENT, new Rng(5), 1, 0);
    }

    private static Encounters.Aftermath flee(double hpShare) {
        CharacterSheet sheet = swordsman(9, 5);
        return Encounters.resolve(sheet, wolves(sheet), Battle.Outcome.PLAYER_FLED, 0, new Rng(1), hpShare, CONTENT);
    }

    @Test
    void fleeingCostsByTheHpLeft() {
        Encounters.Aftermath unhurt = flee(1.0);
        assertNull(unhurt.injury());
        assertNull(unhurt.layerLost());

        assertEquals(Injury.LIGHT, flee(0.8).injury());
        assertNull(flee(0.8).layerLost());

        assertEquals(Injury.HEAVY, flee(0.3).injury());
        assertNull(flee(0.3).layerLost());

        Encounters.Aftermath close = flee(0.1);
        assertEquals(Injury.HEAVY, close.injury());
        assertNotNull(close.layerLost(), "under 20% HP costs a layer");
        assertEquals(close.layerLost().fromLevel() - 1, close.layerLost().toLevel());
    }

    @Test
    void aKnockoutCostsAHeavyInjuryALayerStonesAndSomeItems() {
        CharacterSheet sheet = swordsman(9, 5);
        for (int i = 0; i < 12; i++) sheet.addItem("wolf_pelt_" + i + "@LOW", 2);
        sheet.addItem("green_reed_token", 1);
        Encounters.Aftermath a = Encounters.resolve(sheet, wolves(sheet), Battle.Outcome.ENEMY_WIN, 0, new Rng(3), 0, CONTENT);
        assertEquals(Injury.HEAVY, a.injury());
        assertEquals(-20, a.stones());
        assertEquals(8, sheet.level(Realms.QI), "a layer lost");
        assertEquals(0.0, sheet.progressOf(Realms.QI));
        assertFalse(a.itemsLost().isEmpty(), "some items go");
        assertTrue(a.itemsLost().size() < 12, "not all of them");
        assertEquals(1, sheet.itemCount("green_reed_token"), "tokens and keys stay");
    }

    @Test
    void losingALayerKeepsArtsWithinTheRootAndItsPoints() {
        CharacterSheet sheet = swordsman(9, 9);
        Cultivation.LayerLoss loss = Cultivation.loseLayer(sheet, CONTENT);
        assertEquals(9, loss.fromLevel());
        assertEquals(8, loss.toLevel());
        assertTrue(sheet.level("sword") <= 8, "an art can't pass its root");
        assertTrue(Cultivation.branchPoints(sheet, Realms.QI, CONTENT) >= 0, "no art points spent beyond what's left");

        CharacterSheet beginner = swordsman(1, 0);
        assertNull(Cultivation.loseLayer(beginner, CONTENT), "nothing to lose at layer 1");
    }

    @Test
    void killersOnlyAppearFromRealmTwo() {
        RegionCatalog.FightEntry guards = new RegionCatalog.FightEntry("demonic_guard", 1, false, null);
        RegionCatalog.Region mine = REGIONS.region("old_iron_mine");
        int lethal = 0;
        for (int seed = 0; seed < 200; seed++) {
            if (Encounters.open(swordsman(9, 5), mine, guards, BESTIARY, CONTENT, new Rng(seed), seed, 0).lethal) lethal++;
        }
        assertEquals(0, lethal, "none in realm 1");
        for (int seed = 0; seed < 200; seed++) {
            if (Encounters.open(swordsman(15, 10), mine, guards, BESTIARY, CONTENT, new Rng(seed), seed, 0).lethal) lethal++;
        }
        assertTrue(lethal > 20 && lethal < 120, "about 30% of demonic guards fight to kill: " + lethal + " of 200");
    }
}
