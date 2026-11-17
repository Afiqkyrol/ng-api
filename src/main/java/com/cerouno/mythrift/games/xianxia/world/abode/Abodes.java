package com.cerouno.mythrift.games.xianxia.world.abode;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.explore.Sites;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cave abodes on spirit veins (docs/games/xianxia/29-abodes-founding-and-lords.md, section 1): the vein sites, what
 * claiming one costs, the stone yield and the herb garden, the buildings, and the yearly raid. Pure rules; the service
 * checks where the character is, takes the stones and plays the seizing fight.
 */
public final class Abodes {

    private Abodes() {
    }

    /** Days in an abode month: the yield, the garden and building work all count in these. */
    public static final int MONTH = 30;
    /** Months of yield an abode banks while you're away, and with a Stone Vault. */
    public static final int BANK_MONTHS = 12;
    public static final int VAULT_MONTHS = 36;
    /** What a raid on an unguarded abode takes of the banked stones (none with a Stone Vault). */
    public static final double RAID_TAKES = 0.25;
    /** Days a damaged building is out of use. */
    public static final int REPAIR_DAYS = 30;
    /** The realm an abode needs: Foundation Establishment. */
    public static final int MIN_REALM = 2;
    /** Years a dead owner's vein stands empty before someone else takes it (10–30). */
    public static final int EMPTY_YEARS_MIN = 10, EMPTY_YEARS_MAX = 30;

    /** A vein's grade: meditation, breakthrough bonus, yield a month (× D(tier)), building slots, cutting cost, raid chance. */
    public enum Grade {
        MINOR("Minor vein", 2.0, 10, 0.9, 2, 30, 0.10),
        MIDDLE("Middle vein", 2.5, 10, 1.6, 3, 60, 0.15),
        MAJOR("Major vein", 3.0, 15, 5, 4, 120, 0.25);

        public final String label;
        public final double meditation;
        public final int breakthrough;
        public final double yieldD;
        public final int slots;
        public final double cuttingD;
        public final double raid;

        Grade(String label, double meditation, int breakthrough, double yieldD, int slots, double cuttingD, double raid) {
            this.label = label;
            this.meditation = meditation;
            this.breakthrough = breakthrough;
            this.yieldD = Double.parseDouble(System.getProperty("xianxia.yield." + name(), String.valueOf(yieldD)));
            this.slots = slots;
            this.cuttingD = cuttingD;
            this.raid = raid;
        }
    }

    /** A building: its cost at each level (× D(tier)) and what it does (shown in the UI). */
    public enum Building {
        GATHERING_ARRAY("Gathering Array", "Stone yield +50%", 40),
        DEFENSIVE_FORMATION("Defensive Formation", "Each level: raid chance −5%, and it holds against raids while you're away", 30, 60, 120),
        HERB_GARDEN("Herb Garden", "Grows 2 materials of the region each month", 20),
        ALCHEMY_ROOM("Alchemy Room", "Pills crafted here: +10 skill, −20% time", 30),
        REFINING_ROOM("Refining Room", "Gear, talismans and arrays crafted here: +10 skill, −20% time", 30),
        STONE_VAULT("Stone Vault", "Raids can't take the banked stones; banks up to 36 months", 15);

        public final String label;
        public final String about;
        public final double[] costD;

        Building(String label, String about, double... costD) {
            this.label = label;
            this.about = about;
            this.costD = costD;
        }

        public int maxLevel() {
            return costD.length;
        }
    }

    /** A vein site where an abode can be cut: its id ({@code region:<id>} or {@code site:<id>}), region, grade and tier. */
    public record Vein(String id, String region, String name, Grade grade, int tier) {
    }

    /**
     * The region's own vein, if it has one (12-world-map.md): the weak vein under Misty Pine Hills, Jade Spring's
     * spring, a Middle vein in each tier 3 region and a Major one in each tier 4–6 region.
     */
    public static Vein regionVein(RegionCatalog.Region region) {
        if (region == null) return null;
        Grade grade;
        String name;
        if ("misty_pine_hills".equals(region.id())) {
            grade = Grade.MINOR;
            name = "The weak vein under the pine caves";
        } else if ("jade_spring_valley".equals(region.id())) {
            grade = Grade.MIDDLE;
            name = "The Jade Spring";
        } else if (region.tier() == 3) {
            grade = Grade.MIDDLE;
            name = "A spirit vein of " + region.name();
        } else if (region.tier() >= 4) {
            grade = Grade.MAJOR;
            name = "The great vein of " + region.name();
        } else {
            return null;
        }
        return new Vein("region:" + region.id(), region.id(), name, grade, region.tier());
    }

    /** A spirit vein found while exploring: a Minor vein of its region's tier. */
    public static Vein siteVein(Sites.Site site) {
        if (site == null || site.kind != Sites.Kind.SPIRIT_VEIN) return null;
        return new Vein("site:" + site.id, site.region, site.name, Grade.MINOR, Math.max(1, site.tier));
    }

    /** Every vein in a region: its own, and those found there. */
    public static List<Vein> veins(RegionCatalog.Region region, WorldState state) {
        List<Vein> out = new ArrayList<>();
        Vein own = regionVein(region);
        if (own != null) out.add(own);
        if (region != null) {
            for (Sites.Site s : state.sites) if (s.region.equals(region.id()) && s.kind == Sites.Kind.SPIRIT_VEIN) out.add(siteVein(s));
        }
        return out;
    }

    // ---- Who holds a vein ----

    public static final String EMPTY = "empty";
    public static final String NPC = "npc";
    public static final String YOU = "you";

    /**
     * Who sits on a vein: {@link #EMPTY}, {@link #NPC} (a rogue cultivator), {@code sect:<id>} (a sect's outpost) or
     * {@link #YOU}. A region's own vein starts held by its controlling sect, or by a cultivator from tier 2 up; a found
     * vein starts empty. {@code sectIds} are the sects that exist (a region's controller may be a temple or a gate).
     */
    public static String holder(Vein vein, WorldState state, RegionCatalog.Region region, java.util.Set<String> sectIds) {
        String held = state.veinHolders.get(vein.id());
        if (held != null) return held;
        if (vein.id().startsWith("site:")) return EMPTY;
        if (region != null && region.controller() != null && sectIds.contains(region.controller())) return "sect:" + region.controller();
        return vein.tier() >= 2 ? NPC : EMPTY;
    }

    /** Stones to cut the cave: the grade's cutting × D(tier); half to seize a held one, or to reclaim a past life's. */
    public static long cuttingCost(Vein vein) {
        return Math.round(vein.grade().cuttingD * Items.tierD(vein.tier()));
    }

    // ---- Living there ----

    /** Whether a building is built and in use (not under construction, not damaged). */
    public static boolean active(Abode a, Building b, int day) {
        Integer level = a.buildings.get(b.name());
        if (level == null || level <= 0) return false;
        return day >= a.readyDay.getOrDefault(b.name(), 0);
    }

    public static int level(Abode a, Building b, int day) {
        return active(a, b, day) ? a.buildings.getOrDefault(b.name(), 0) : 0;
    }

    /** Stones the vein gives a month, with a working Gathering Array. */
    public static double monthlyYield(Abode a, int day) {
        double y = a.grade.yieldD * Items.tierD(a.tier) * (a.rootYield > 0 ? a.rootYield : 1);
        if (active(a, Building.GATHERING_ARRAY, day)) y *= 1.5;
        return y;
    }

    /** The most stones the abode banks. */
    public static double bankCap(Abode a, int day) {
        return monthlyYield(a, day) * (active(a, Building.STONE_VAULT, day) ? VAULT_MONTHS : BANK_MONTHS);
    }

    /**
     * Brings the abode up to {@code day}: each whole month since it was last counted adds the vein's yield to the bank
     * (up to its cap) and two materials from the Herb Garden, picked from the region's gather table.
     */
    public static void accrue(Abode a, RegionCatalog.Region region, int day) {
        while (day - a.yieldDay >= MONTH) {
            a.yieldDay += MONTH;
            // A sect seat feeds the sect treasury instead (29-abodes-founding-and-lords.md, Income and upkeep)
            if (a.seatOf == null) a.banked = Math.min(bankCap(a, a.yieldDay), a.banked + monthlyYield(a, a.yieldDay));
            if (active(a, Building.HERB_GARDEN, a.yieldDay) && region != null && !region.gather().isEmpty()) {
                Rng rng = new Rng(a.claimedDay * 31L + a.yieldDay);
                for (int i = 0; i < 2; i++) {
                    String item = com.cerouno.mythrift.games.xianxia.world.explore.Encounters.gather(region, rng);
                    a.stock.merge(item, 1, Integer::sum);
                }
            }
        }
    }

    /** What a building's next level costs; null when it's at its top. */
    public static Long buildCost(Abode a, Building b) {
        int have = a.buildings.getOrDefault(b.name(), 0);
        if (have >= b.maxLevel()) return null;
        return Math.round(b.costD[have] * Items.tierD(a.tier));
    }

    /** Why a building can't be started now, or null. */
    public static String whyNotBuild(Abode a, Building b, long stones, int day) {
        int have = a.buildings.getOrDefault(b.name(), 0);
        if (have >= b.maxLevel()) return "The " + b.label + " is as strong as it gets";
        if (have > 0 && day < a.readyDay.getOrDefault(b.name(), 0)) return "The " + b.label + " is still being worked on";
        if (have == 0 && a.buildings.values().stream().filter(v -> v > 0).count() >= a.grade.slots) {
            return "A " + a.grade.label + " has room for " + a.grade.slots + " buildings";
        }
        Long cost = buildCost(a, b);
        if (cost != null && stones < cost) return "It costs " + cost + " spirit stones";
        return null;
    }

    /** Starts a building's next level: it's ready a month later. Returns the stones it cost. */
    public static long build(Abode a, Building b, int day) {
        long cost = buildCost(a, b);
        a.buildings.merge(b.name(), 1, Integer::sum);
        a.readyDay.put(b.name(), day + MONTH);
        return cost;
    }

    /** Takes what the abode has banked and grown. Returns the stones (the items go into {@code into}). */
    public static long collect(Abode a, Map<String, Integer> into) {
        long stones = (long) Math.floor(a.banked);
        a.banked -= stones;
        a.stock.forEach((k, v) -> into.merge(k, v, Integer::sum));
        a.stock.clear();
        return stones;
    }

    /** Meditating at the abode: the vein's speed. */
    public static double meditation(Abode a) {
        return a.grade.meditation;
    }

    /** A breakthrough taken at the abode: the vein's bonus (%). */
    public static int breakthrough(Abode a) {
        return a.grade.breakthrough;
    }

    /** A craft at the abode: +10 skill and −20% time with the matching room. {@code art} is the recipe's art. */
    public static boolean craftRoom(Abode a, String art, int day) {
        if ("alchemy".equals(art)) return active(a, Building.ALCHEMY_ROOM, day);
        return active(a, Building.REFINING_ROOM, day);
    }

    // ---- Raids (yearly) ----

    /** This year's raid chance: the grade's, −5% a Defensive Formation level, +5% in a demonic sect's region. */
    public static double raidChance(Abode a, int day, boolean demonicRegion) {
        return Math.max(0, a.grade.raid - 0.05 * level(a, Building.DEFENSIVE_FORMATION, day) + (demonicRegion ? 0.05 : 0));
    }

    /**
     * Rolls the raids for every world year since the last one. {@code present}: the owner is at the abode (they and the
     * formation drive the raiders off). Away, the formation holds if its level reaches the raid's strength (1–3);
     * otherwise the raiders take a quarter of the banked stones (none with a Stone Vault) and the garden's stock, and
     * damage one building for a month. The abode is never lost. Returns news lines.
     */
    public static List<String> raids(Abode a, int day, boolean present, boolean demonicRegion, Rng rng) {
        List<String> news = new ArrayList<>();
        int year = day / Cultivation.DAYS_PER_YEAR;
        while (a.raidYear < year) {
            a.raidYear++;
            if (!rng.chance(raidChance(a, day, demonicRegion))) continue;
            if (present) {
                news.add(log(a, "Raiders came for " + a.name + " while you were there. You and the cave's stone sent them running."));
                continue;
            }
            int strength = 1 + rng.nextInt(3);
            int formation = level(a, Building.DEFENSIVE_FORMATION, day);
            if (formation >= strength) {
                news.add(log(a, "Raiders came for " + a.name + " while you were away. The Defensive Formation held."));
                continue;
            }
            long took = active(a, Building.STONE_VAULT, day) ? 0 : (long) Math.floor(a.banked * RAID_TAKES);
            a.banked -= took;
            boolean stock = !a.stock.isEmpty();
            a.stock.clear();
            List<String> built = new ArrayList<>();
            // The vault is cut into the rock under the vein: raiders can't damage it
            for (Map.Entry<String, Integer> e : a.buildings.entrySet()) if (e.getValue() > 0 && !e.getKey().equals(Building.STONE_VAULT.name())) built.add(e.getKey());
            String damaged = null;
            if (!built.isEmpty()) {
                damaged = built.get(rng.nextInt(built.size()));
                a.readyDay.put(damaged, Math.max(a.readyDay.getOrDefault(damaged, 0), day + REPAIR_DAYS));
            }
            StringBuilder s = new StringBuilder("Raiders broke into " + a.name + " while you were away");
            List<String> lost = new ArrayList<>();
            if (took > 0) lost.add(took + " spirit stones");
            if (stock) lost.add("the garden's harvest");
            if (!lost.isEmpty()) s.append(" and took ").append(String.join(" and ", lost));
            if (damaged != null) s.append("; the ").append(Building.valueOf(damaged).label).append(" needs a month of repair");
            s.append(". The cave is still yours.");
            news.add(log(a, s.toString()));
        }
        return news;
    }

    private static String log(Abode a, String line) {
        a.log.add(0, line);
        while (a.log.size() > 10) a.log.remove(a.log.size() - 1);
        return line;
    }

    /** A new abode on a vein, counted from {@code day}. */
    public static Abode open(Vein vein, int day) {
        Abode a = new Abode();
        a.vein = vein.id();
        a.region = vein.region();
        a.name = vein.name();
        a.grade = vein.grade();
        a.tier = vein.tier();
        a.claimedDay = day;
        a.yieldDay = day;
        a.raidYear = day / Cultivation.DAYS_PER_YEAR;
        return a;
    }

    /** A copy of the buildings, to leave for a later life (they stay with the vein). */
    public static Map<String, Integer> buildingsOf(Abode a) {
        return new LinkedHashMap<>(a.buildings);
    }
}
