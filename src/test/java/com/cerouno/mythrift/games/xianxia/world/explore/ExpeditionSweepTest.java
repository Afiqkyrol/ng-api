package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle5.Gear;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The expedition sweep (31-expeditions.md, Tuning): a player at the middle of each region's levels, on Thunder or Spear
 * with Mid gear of the region's tier, fights what an expedition meets at each depth, played by the planner on both sides.
 * Prints each depth's win rate and, from the region's own fight odds, how likely a Hunt is to get that deep without a
 * loss (every fight starting whole: real HP carries over, so this is the hopeful side). Checks the danger rises with
 * depth and the shallow days stay mostly safe.
 */
class ExpeditionSweepTest {
    private static final Bestiary BESTIARY = Bestiary.load();
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    private static final int[] DEPTHS = {1, 4, 8, 12, 16};
    private static final int FIGHTS = Integer.getInteger("sweep.expedition", 8);

    @Test
    void dangerRisesWithDepth() {
        StringBuilder out = new StringBuilder("\nExpedition (Hunt)   win% at depth 1 / 4 / 8 / 12 / 16      reach 4 / 8 / 12 / 16 without a loss\n");
        double[] winSum = new double[DEPTHS.length];
        int regions = 0;
        long seed = 11;
        for (RegionCatalog.Region region : REGIONS.regions()) {
            RegionCatalog.LevelRange range = region.levelRange();
            if (range == null || region.fights().isEmpty()) continue;
            int level = (range.lo() + range.hi()) / 2;
            int tier = Math.max(1, Realms.realm(level));
            double[] win = new double[DEPTHS.length];
            for (int d = 0; d < DEPTHS.length; d++) {
                int won = 0, n = 0;
                for (String art : List.of("thunder", "spear")) {
                    CharacterSheet sheet = EnemySweepTest.player(art, level);
                    LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), EnemySweepTest.weapon(art, tier), EnemySweepTest.armour(art, tier));
                    for (int i = 0; i < FIGHTS; i++) {
                        Rng rng = new Rng(seed * 31 + i);
                        RegionCatalog.FightEntry entry = Expeditions.pickFight(region, DEPTHS[d], rng);
                        OpenFight fight = Encounters.open(sheet, region, entry, BESTIARY, rng, seed++, 0,
                                Expeditions.deeper(range, DEPTHS[d]));
                        if (LiveFights.autoPlay(fight, me).phase() == LiveFight.Phase.WON) won++;
                        n++;
                    }
                }
                win[d] = (double) won / n;
                winSum[d] += win[d];
            }
            // The chance a day brings a fight on a Hunt, at a depth: the region's odds, tilted
            Expeditions.Expedition e = new Expeditions.Expedition();
            e.focus = Expeditions.Focus.HUNT;
            double survive = 1;
            StringBuilder reach = new StringBuilder();
            for (int day = 1; day <= 16; day++) {
                e.depth = day;
                double total = 0, fight = 0;
                for (Encounters.Result r : Encounters.Result.values()) {
                    double w = region.encounters().getOrDefault(r.name(), 0) * Expeditions.weight(e, r);
                    total += w;
                    if (r == Encounters.Result.FIGHT) fight = w;
                }
                double p = total == 0 ? 0 : fight / total;
                int at = 0;
                while (at < DEPTHS.length - 1 && DEPTHS[at + 1] <= day) at++;
                survive *= 1 - p * (1 - win[at]);
                if (day == 4 || day == 8 || day == 12 || day == 16) reach.append(String.format(Locale.ROOT, " %3.0f%%", 100 * survive));
            }
            out.append(String.format(Locale.ROOT, "%-18s Lv%-3d", region.id(), level));
            for (double w : win) out.append(String.format(Locale.ROOT, " %4.0f%%", 100 * w));
            out.append("    ").append(reach).append('\n');
            regions++;
        }
        System.out.println(out);
        double shallow = winSum[0] / regions, deep = winSum[DEPTHS.length - 1] / regions;
        assertTrue(shallow >= 0.6, "shallow fights won " + shallow);
        assertTrue(deep < shallow, "deep " + deep + " vs shallow " + shallow);
    }
}
