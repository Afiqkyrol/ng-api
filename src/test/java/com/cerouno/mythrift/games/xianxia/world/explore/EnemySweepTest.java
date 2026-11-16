package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle5.Gear;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The enemy sweep (30-engine-switch.md, stage 4): a player at a region's levels, on one of the new arts with Mid gear of
 * the region's tier and the default attributes, against every fight of the region's table, played by the planner on both
 * sides. Prints the win rates (normal fights and elites apart) and checks they're in a sane band.
 */
class EnemySweepTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    /** The arts the sweep's players use: two Qi, two Body. */
    private static final List<String> ARTS = List.of("thunder", "fire", "spear", "saber");
    static final List<String> ARTS_FOR_PROBE = ARTS;
    private static final int FIGHTS = Integer.getInteger("sweep.fights", 6);
    private static final boolean DETAIL = Boolean.getBoolean("sweep.detail");
    private final java.util.Map<String, int[]> detail = new java.util.TreeMap<>();

    /** A player at {@code level} on {@code art}, its root and the art at that level, with the art's matching root. */
    static CharacterSheet player(String art, int level) {
        ArtCatalog.ArtDef def = ArtCatalog.shared().get(art);
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Sweep";
        sheet.levels.put(def.root(), level);
        sheet.levels.put(art, level);
        sheet.manuals.put(art, 6);
        if (def.element() != null) sheet.spiritRoots = new ArrayList<>(List.of(def.element()));
        return sheet;
    }

    static Gear.Weapon weapon(String art, int tier) {
        Gear.WeaponType type = switch (art) {
            case "spear" -> Gear.WeaponType.SPEAR;
            case "saber" -> Gear.WeaponType.SABER;
            default -> Gear.WeaponType.FOCUS;
        };
        return new Gear.Weapon(type, tier, Gear.Grade.MID);
    }

    static Gear.Armour armour(String art, int tier) {
        return new Gear.Armour("spear".equals(art) || "saber".equals(art) ? Gear.ArmourType.HEAVY : Gear.ArmourType.LIGHT, tier, Gear.Grade.MID);
    }

    @Test
    void everyRegionsFightsAtItsLevels() {
        StringBuilder out = new StringBuilder("\nRegion            levels  normal  elite\n");
        double normalSum = 0;
        int normalN = 0;
        long seed = 1;
        for (RegionCatalog.Region region : REGIONS.regions()) {
            RegionCatalog.LevelRange range = region.levelRange();
            if (range == null || region.fights().isEmpty()) continue;
            int[] won = new int[2];
            int[] played = new int[2];
            for (int level : new int[]{range.lo(), (range.lo() + range.hi()) / 2, range.hi()}) {
                int tier = Math.max(1, Realms.realm(level));
                for (String art : ARTS) {
                    CharacterSheet sheet = player(art, level);
                    LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), weapon(art, tier), armour(art, tier));
                    for (RegionCatalog.FightEntry entry : region.fights()) {
                        for (int i = 0; i < FIGHTS; i++) {
                            Rng rng = new Rng(seed * 31 + i);
                            OpenFight fight = Encounters.open(sheet, region, entry, BESTIARY, CONTENT, rng, seed++, 0);
                            LiveFight.State end = LiveFights.autoPlay(fight, me);
                            int k = entry.elite() ? 1 : 0;
                            played[k]++;
                            if (end.phase() == LiveFight.Phase.WON) won[k]++;
                            if (DETAIL) detail.merge(region.id() + " Lv" + level + " " + entry.template() + (entry.elite() ? "*" : ""),
                                    new int[]{end.phase() == LiveFight.Phase.WON ? 1 : 0, 1}, (a, b) -> new int[]{a[0] + b[0], a[1] + b[1]});
                        }
                    }
                }
            }
            double normal = played[0] == 0 ? Double.NaN : 100.0 * won[0] / played[0];
            double elite = played[1] == 0 ? Double.NaN : 100.0 * won[1] / played[1];
            if (played[0] > 0) {
                normalSum += normal;
                normalN++;
            }
            out.append(String.format(Locale.ROOT, "%-18s %2d-%-2d  %5.0f%%  %5s\n", region.id(), range.lo(), range.hi(), normal,
                    played[1] == 0 ? "-" : String.format(Locale.ROOT, "%.0f%%", elite)));
        }
        System.out.println(out);
        if (DETAIL) detail.forEach((k, v) -> System.out.println(String.format(Locale.ROOT, "  %-50s %3d%%", k, 100 * v[0] / v[1])));
        double avg = normalSum / normalN;
        assertTrue(avg >= 60 && avg <= 99, "normal fights average " + avg + "%");
    }
}
