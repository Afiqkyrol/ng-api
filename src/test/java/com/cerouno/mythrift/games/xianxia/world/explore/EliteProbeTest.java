package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.Move;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Balance probe: every region's elite fights, played by a few plain builds (no gear, no companions) at the top of the
 * region's level range and three above it, alone and with one companion; and each secret realm's boss. Prints tables;
 * asserts nothing. Runs only when asked:
 *
 * <pre>./mvnw -q test -Dtest=EliteProbeTest -Dxianxia.probe=true</pre>
 */
class EliteProbeTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    private static final int RUNS = 40;

    private static CharacterSheet build(String kind, int level) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = kind;
        switch (kind) {
            case "Sword" -> {
                sheet.spiritRoots = new ArrayList<>(List.of(Element.METAL));
                sheet.levels.put(Realms.QI, level);
                sheet.levels.put("sword", level);
                sheet.focus.put(Attribute.ESSENCE, 2);
                sheet.focus.put(Attribute.PHYSIQUE, 2);
            }
            case "Fire" -> {
                sheet.spiritRoots = new ArrayList<>(List.of(Element.FIRE));
                sheet.levels.put(Realms.QI, level);
                sheet.levels.put("fire", level);
                sheet.focus.put(Attribute.ESSENCE, 3);
                sheet.focus.put(Attribute.PHYSIQUE, 1);
            }
            default -> {
                sheet.spiritRoots = new ArrayList<>(List.of(Element.EARTH));
                sheet.levels.put(Realms.BODY, level);
                sheet.levels.put("fist", level);
                sheet.focus.put(Attribute.PHYSIQUE, 2);
                sheet.focus.put(Attribute.AGILITY, 2);
            }
        }
        return sheet;
    }

    @Test
    void elitesByRegion() {
        org.junit.jupiter.api.Assumptions.assumeTrue(Boolean.getBoolean("xianxia.probe"));
        StringBuilder out = new StringBuilder("\nregion | tier | range | elite | build@level: win% (rounds)\n");
        for (RegionCatalog.Region region : REGIONS.regions()) {
            if (region.levelRange() == null) continue;
            int hi = region.levelRange().hi();
            for (RegionCatalog.FightEntry entry : region.fights()) {
                if (!entry.elite()) continue;
                out.append(region.id()).append(" | T").append(region.tier()).append(" | ")
                        .append(region.levelRange().lo()).append("-").append(hi).append(" | ").append(entry.template()).append(" |");
                for (int level : new int[]{hi, hi + 3}) {
                    for (String kind : List.of("Sword", "Fist", "Fire", "Sword+1")) {
                        int wins = 0;
                        int rounds = 0;
                        for (int seed = 0; seed < RUNS; seed++) {
                            OpenFight fight = Encounters.open(build(kind.replace("+1", ""), level), region, entry, BESTIARY, CONTENT,
                                    new Rng(seed * 7919L + 3), seed + 1, 0);
                            if (kind.endsWith("+1")) fight.companions.add(new OpenFight.Companion(1, level, Encounters.npcBuild("Friend", "fist", Math.min(level, 60), CONTENT), "FOLLOW"));
                            for (int i = 0; i < 40; i++) fight.moves.add(Move.auto());
                            Battle.Progress p = Encounters.battle(fight, CONTENT).play();
                            if (p.result().outcome() == Battle.Outcome.PLAYER_WIN) wins++;
                            rounds += p.result().rounds();
                        }
                        out.append(String.format(" %s@%d: %d%% (%.1f)", kind, level, wins * 100 / RUNS, rounds / (double) RUNS));
                    }
                    out.append(" ||");
                }
                out.append('\n');
            }
        }
        System.out.println(out);
    }

    @Test
    void secretRealmBosses() {
        org.junit.jupiter.api.Assumptions.assumeTrue(Boolean.getBoolean("xianxia.probe"));
        var realms = com.cerouno.mythrift.games.xianxia.world.realm.SecretRealms.load(
                com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.load(), BESTIARY);
        StringBuilder out = new StringBuilder("\nboss | zone | build@level hurt: win% (rounds)\n");
        for (var realm : realms.all()) {
            var zone = realm.zones().getLast();
            int cap = Math.min(Realms.MAX_LEVEL, realm.realmCap() * 10);
            out.append(realm.boss().template()).append(" | ").append(zone.lo()).append("-").append(zone.hi()).append(" |");
            for (double hurt : new double[]{0, 0.3}) {
                for (String kind : List.of("Sword", "Fist", "Fire", "Sword+1")) {
                    int wins = 0;
                    int rounds = 0;
                    for (int seed = 0; seed < RUNS; seed++) {
                        OpenFight fight = Encounters.openGroup(build(kind.replace("+1", ""), cap), realm.region(),
                                BESTIARY.template(realm.boss().template()), 1, null, true,
                                new RegionCatalog.LevelRange(zone.lo(), zone.hi()), CONTENT, new Rng(seed * 31L + 5), seed + 1, 0);
                        fight.hurt = hurt;
                        fight.boss = true;
                        if (kind.endsWith("+1")) fight.companions.add(new OpenFight.Companion(1, cap, Encounters.npcBuild("Friend", "fist", cap, CONTENT), "FOLLOW"));
                        for (int i = 0; i < 40; i++) fight.moves.add(Move.auto());
                        Battle.Progress p = Encounters.battle(fight, CONTENT).play();
                        if (p.result().outcome() == Battle.Outcome.PLAYER_WIN) wins++;
                        rounds += p.result().rounds();
                    }
                    out.append(String.format(" %s@%d %.0f%%: %d%% (%.1f)", kind, cap, hurt * 100, wins * 100 / RUNS, rounds / (double) RUNS));
                }
                out.append(" ||");
            }
            out.append(String.format(" boss Lv %d%n", Math.min(Realms.realm(zone.hi()) * 10, zone.hi() + 1)));
        }
        System.out.println(out);
    }
}
