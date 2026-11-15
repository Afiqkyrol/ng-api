package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.Move;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * A new life's first fights: a group can't sit below a layer-1 player, so it fights at reduced HP instead. A new life
 * with no art and no weapon fights with its bare hands (Physical; 05-combat.md, Basic attack), and is meant to struggle:
 * it was 60%+ against the first boar while every basic strike took the best attack (Sword Qi for balanced stats).
 */
class OpeningFightTest {
    @Test
    void theReducedHpHelpsANewLifeAgainstItsFirstBoar() {
        Content content = Content.load();
        Bestiary bestiary = Bestiary.load(content);
        for (String tpl : List.of("wild_boar")) {
            int count = 1;
            int[] wins = new int[2];
            for (int seed = 0; seed < 100; seed++) {
                for (int mode = 0; mode < 2; mode++) {
                    CharacterSheet sheet = new CharacterSheet();
                    sheet.name = "Lin";
                    sheet.spiritRoots = new ArrayList<>(List.of(Element.WOOD, Element.WATER));
                    sheet.levels.put(Realms.BODY, 1);
                    OpenFight fight = Encounters.openGroup(sheet, "stonebrook_valley", bestiary.template(tpl), count, null, false,
                            content, new Rng(seed), seed + 1, 0);
                    if (mode == 0) fight.enemyHp = 0;
                    for (int i = 0; i < 40; i++) fight.moves.add(Move.auto());
                    if (Encounters.battle(fight, content).play().result().outcome() == Battle.Outcome.PLAYER_WIN) wins[mode]++;
                }
            }
            org.junit.jupiter.api.Assertions.assertTrue(wins[1] >= wins[0], "at reduced HP (" + wins[1] + "%) no worse than at full HP (" + wins[0] + "%)");
            org.junit.jupiter.api.Assertions.assertTrue(wins[1] > 0, "an unarmed new life can still win it sometimes: " + wins[1] + "%");
        }
    }
}
