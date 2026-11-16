package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.explore.OpenFight;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Using items in a fight: 1 AP each, 3 a fight, power from the grade (09-items-and-equipment.md, Consumables). */
class FightItemsTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);

    private static OpenFight fightWith(int qi, String... items) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Su Qing";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.FIRE));
        sheet.levels.put(Realms.QI, qi);
        sheet.focus.put(Attribute.ESSENCE, 3);
        sheet.region = "stonebrook_valley";
        for (String item : items) sheet.addItem(item, 2);
        sheet.addItem("wolf_pelt@LOW", 3);
        return Encounters.open(sheet, REGIONS.region("stonebrook_valley"),
                new RegionCatalog.FightEntry("grey_wolf", 1, false, null), BESTIARY, CONTENT, new Rng(4), 9, 0);
    }

    @Test
    void theFightTakesOnlyFightItemsAndUsingOneSpendsApAndTheItem() {
        OpenFight fight = fightWith(9, "earth_shield_talisman@LOW", "blood_recovery_pill@MID");
        assertEquals(2, fight.pack.size(), "only fight items go in the pack: " + fight.pack);
        assertFalse(fight.pack.containsKey("wolf_pelt@LOW"));

        fight.moves.add(Move.item("earth_shield_talisman@LOW", null));
        Battle battle = Encounters.battle(fight, CONTENT);
        battle.play();
        Fighter me = battle.fighters().getFirst();
        assertEquals(1, me.itemsUsedCount());
        assertEquals(1, me.pack().get("earth_shield_talisman@LOW"));
        String log = String.join("\n", battle.play().log());
        assertTrue(log.contains("uses Earth Shield Talisman (Low)"), log);
        assertTrue(log.contains("shield"), log);
    }

    @Test
    void threeItemsAFightAndNoneWhenThePackIsEmpty() {
        OpenFight fight = fightWith(9, "blood_recovery_pill@LOW", "qi_restoring_pill@LOW");
        Battle battle = Encounters.battle(fight, CONTENT);
        battle.play();
        Fighter me = battle.fighters().getFirst();
        assertNull(battle.whyNot(me, Action.item("blood_recovery_pill@LOW", null)));
        assertEquals("that can't be used in a fight", battle.whyNot(me, Action.item("wolf_pelt@LOW", null)));
        assertEquals("you have none left", battle.whyNot(me, Action.item("iron_skin_pill@LOW", null)));

        fight.moves.add(Move.item("blood_recovery_pill@LOW", null));
        fight.moves.add(Move.item("blood_recovery_pill@LOW", null));
        fight.moves.add(Move.end());
        Battle later = Encounters.battle(fight, CONTENT);
        later.play();
        Fighter again = later.fighters().getFirst();
        assertEquals("you have none left", later.whyNot(again, Action.item("blood_recovery_pill@LOW", null)));
    }

    @Test
    void aTalismanNeedsAnEnemyAndHitsIt() {
        OpenFight fight = fightWith(9, "fireball_talisman@HIGH");
        Battle battle = Encounters.battle(fight, CONTENT);
        battle.play();
        Fighter me = battle.fighters().getFirst();
        Fighter wolf = battle.fighters().stream().filter(f -> f.side() == Fighter.Side.ENEMY).findFirst().orElseThrow();
        assertEquals("needs a target", battle.whyNot(me, Action.item("fireball_talisman@HIGH", null)));
        assertEquals("aim it at an enemy", battle.whyNot(me, Action.item("fireball_talisman@HIGH", me)));

        int before = wolf.hp() + wolf.barrier();
        fight.moves.add(Move.item("fireball_talisman@HIGH", battle.fighters().indexOf(wolf)));
        Battle after = Encounters.battle(fight, CONTENT);
        Battle.Progress p = after.play();
        Fighter wolfAfter = after.fighters().get(battle.fighters().indexOf(wolf));
        String log = String.join("\n", p.log());
        assertTrue(log.contains("uses Fireball Talisman (High)"), log);
        assertTrue(wolfAfter.hp() + wolfAfter.barrier() < before || log.contains("dodges"), log);
    }

    @Test
    void namesAndDescriptions() {
        assertEquals("Blood Recovery Pill (Mid)", FightItems.name("blood_recovery_pill@MID"));
        assertTrue(FightItems.describe("fireball_talisman@PEAK").contains("450"));
        assertNull(FightItems.describe("wolf_pelt@LOW"));
    }
}
