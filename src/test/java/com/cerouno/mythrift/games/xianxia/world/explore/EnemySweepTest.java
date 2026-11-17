package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;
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
    private static final Bestiary BESTIARY = Bestiary.load();
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    private static final Lords LORDS = Lords.load();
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
                            OpenFight fight = Encounters.open(sheet, region, entry, BESTIARY, rng, seed++, 0);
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

    /**
     * Realm 1 (layers 1–10): normal fights for a player on a starter art and for one with no art at all (Strike only),
     * in the tier 1 regions, by layer. The regions set the enemies, not the player (17 November 2026), so a fresh
     * player loses nearly every fight (enemies start whole, user's rule of 17 November 2026: a new cultivator
     * cultivates first), and cultivating turns that round: an art player wins at least 35% at Lv 5 and 65% at Lv 10.
     */
    @Test
    void earlyFights() {
        StringBuilder out = new StringBuilder("\nRealm 1 normal fights   Lv: ");
        int[] levels = {1, 2, 3, 4, 5, 6, 8, 10};
        for (int l : levels) out.append(String.format(Locale.ROOT, "%5d", l));
        double mid = 100;
        double top = 100;
        long seed = 7;
        int fights = Integer.getInteger("sweep.early", 10);
        for (String who : new String[]{"thunder", "spear", "fire", "none-qi", "none-body"}) {
            out.append(String.format(Locale.ROOT, "%n  %-22s", who.startsWith("none") ? "no art, " + who.substring(5) + " (Strike)" : who));
            for (int level : levels) {
                CharacterSheet sheet;
                Gear.Weapon w;
                if (who.startsWith("none")) {
                    boolean qi = who.endsWith("qi");
                    sheet = new CharacterSheet();
                    sheet.name = "Sweep";
                    sheet.levels.put(qi ? com.cerouno.mythrift.games.xianxia.common.Realms.QI : com.cerouno.mythrift.games.xianxia.common.Realms.BODY, level);
                    w = new Gear.Weapon(qi ? Gear.WeaponType.FOCUS : Gear.WeaponType.BLADE, 1, Gear.Grade.LOW);
                } else {
                    sheet = player(who, level);
                    w = weapon(who, 1);
                }
                LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), w, new Gear.Armour(Gear.ArmourType.LIGHT, 1, Gear.Grade.LOW));
                int won = 0, n = 0;
                for (RegionCatalog.Region region : REGIONS.regions()) {
                    RegionCatalog.LevelRange range = region.levelRange();
                    if (range == null || region.tier() != 1 || region.fights().isEmpty() || level > range.hi()) continue;
                    for (RegionCatalog.FightEntry entry : region.fights()) {
                        if (entry.elite()) continue;
                        for (int i = 0; i < fights; i++) {
                            OpenFight fight = Encounters.open(sheet, region, entry, BESTIARY, new Rng(seed * 31 + i), seed++, 0);
                            if (LiveFights.autoPlay(fight, me).phase() == LiveFight.Phase.WON) won++;
                            n++;
                        }
                    }
                }
                double r = n == 0 ? Double.NaN : 100.0 * won / n;
                if (n > 0 && !who.startsWith("none") && level == 5) mid = Math.min(mid, r);
                if (n > 0 && !who.startsWith("none") && level == 10) top = Math.min(top, r);
                out.append(n == 0 ? "    -" : String.format(Locale.ROOT, "%4.0f%%", r));
            }
        }
        System.out.println(out);
        assertTrue(mid >= 35, "an art player at Lv 5 wins " + mid + "%");
        assertTrue(top >= 65, "an art player at Lv 10 wins " + top + "%");
    }

    /** The companions a sweep party brings: three at the player's level − 2 on a healer, a tank and an assassin. */
    static List<OpenFight.Companion> party(int level, int n) {
        List<OpenFight.Companion> out = new ArrayList<>();
        String[] arts = {"water", "iron", "shadow"};
        for (int i = 0; i < n; i++) {
            int lv = Math.max(1, level - 2);
            out.add(new OpenFight.Companion(100 + i, lv, Encounters.npcSpec("Companion " + i, arts[i], lv), "FREE"));
        }
        return out;
    }

    private static double play(List<OpenFight> fights, CharacterSheet sheet, LiveFights.Spec me, int companions, int level) {
        int won = 0;
        for (OpenFight fight : fights) {
            fight.companions.addAll(party(level, companions));
            if (LiveFights.autoPlay(fight, me).phase() == LiveFight.Phase.WON) won++;
        }
        return 100.0 * won / fights.size();
    }

    /**
     * Boss rule (b) (05-combat.md): a Region Lord/s set piece (the lord at the region's top, 2 followers) against a party of
     * 4 at the region's natural level (top − 3); and a secret realm/s boss scaled to the party (alone, and with 3).
     */
    @Test
    void bossesAndLords() {
        StringBuilder out = new StringBuilder("\nRegion Lords (party of 4 at top - 3)\n");
        long seed = 9_001;
        int n = Integer.getInteger("sweep.bossFights", 8);
        double lordSum = 0;
        int lordN = 0;
        for (RegionCatalog.Region region : REGIONS.regions()) {
            RegionCatalog.LevelRange range = region.levelRange();
            if (range == null) continue;
            Lords.Lord lord = LORDS.all().get(region.id());
            if (lord == null) continue;
            int level = Lords.partyLevel(lord, range.hi());
            int tier = Math.max(1, Realms.realm(level));
            int won = 0;
            int played = 0;
            for (String art : ARTS) {
                CharacterSheet sheet = player(art, level);
                LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), weapon(art, tier), armour(art, tier));
                List<OpenFight> fights = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    fights.add(Lords.challenge(lord, region, seed++, 0));
                }
                double r = play(fights, sheet, me, 3, level);
                won += Math.round(r * fights.size() / 100);
                played += fights.size();
            }
            double rate = 100.0 * won / played;
            lordSum += rate;
            lordN++;
            out.append(String.format(Locale.ROOT, "  %-20s party Lv %2d  lord Lv %2d  %3.0f%%%n", region.id(), level, Lords.lordLevel(lord, range.hi()), rate));
        }
        out.append("Realm bosses (scaled to the party)\n");
        for (String id : List.of("drowned_king", "sword_tomb_master", "ghost_general", "rift_guardian")) {
            Bestiary.Template boss = BESTIARY.template(id);
            int level = (boss.levels().get(0) + boss.levels().get(1)) / 2;
            int tier = Math.max(1, Realms.realm(level));
            StringBuilder row = new StringBuilder(String.format(Locale.ROOT, "  %-20s Lv %2d", id, level));
            for (int comp : new int[]{0, 3}) {
                int won = 0;
                int played = 0;
                for (String art : ARTS) {
                    CharacterSheet sheet = player(art, level);
                    LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), weapon(art, tier), armour(art, tier));
                    List<OpenFight> fights = new ArrayList<>();
                    for (int i = 0; i < n; i++) {
                        fights.add(Encounters.openBoss(sheet, "x", boss, null, BESTIARY.template("sect_elite"), level, comp, false,
                                new Rng(seed * 7 + i), seed++, 0));
                    }
                    double r = play(fights, sheet, me, comp, level);
                    won += Math.round(r * fights.size() / 100);
                    played += fights.size();
                }
                row.append(String.format(Locale.ROOT, "  %s %3.0f%%", comp == 0 ? "alone" : "party of 4", 100.0 * won / played));
            }
            out.append(row).append("\n");
        }
        System.out.println(out);
        double avg = lordSum / lordN;
        assertTrue(avg >= 25 && avg <= 90, "lords average " + avg + "%");
    }

    /** Tribulations (a death fight, alone): the realm 4–6 breakthroughs and the Ascension's five bolts. */
    @Test
    void tribulations() {
        StringBuilder out = new StringBuilder("\nTribulations (alone)\n");
        Bestiary.Template bolt = BESTIARY.template("tribulation_lightning");
        long seed = 77;
        int n = Integer.getInteger("sweep.bossFights", 8);
        double sum = 0;
        int rows = 0;
        for (int[] tr : new int[][]{{30, 2}, {40, 3}, {50, 4}, {60, 5}}) {
            int from = tr[0];
            int to = Math.min(60, from + 1);
            int tier = Math.max(1, Realms.realm(from));
            int won = 0;
            int played = 0;
            for (String art : ARTS) {
                CharacterSheet sheet = player(art, from);
                LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), weapon(art, tier), armour(art, tier));
                for (int i = 0; i < n; i++) {
                    OpenFight fight = Encounters.openTribulation(bolt, tr[1], to, "x", new Rng(seed * 3 + i), seed++, 0);
                    fight.deathFight = true;
                    if (LiveFights.autoPlay(fight, me).phase() == LiveFight.Phase.WON) won++;
                    played++;
                }
            }
            double rate = 100.0 * won / played;
            sum += rate;
            rows++;
            out.append(String.format(Locale.ROOT, "  Lv %2d -> %2d, %d bolts  %3.0f%%%n", from, to, tr[1], rate));
        }
        System.out.println(out);
        assertTrue(sum / rows >= 40, "tribulations average " + sum / rows + "%");
    }
}
