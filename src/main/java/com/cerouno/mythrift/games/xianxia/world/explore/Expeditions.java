package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.common.Rng;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Expeditions (docs/games/xianxia/31-expeditions.md): exploring as a trip out and back. The player sets out with a focus
 * (what they're looking for), goes deeper a leg at a time (better finds, worse danger), and chooses when to turn back;
 * what they gather is only theirs once they're home, and a lost fight out there costs half of it. Pure rules; the
 * service runs the days and keeps the expedition on the character sheet.
 */
public final class Expeditions {

    private Expeditions() {
    }

    /** What the player looks for: it tilts what the days bring. */
    public enum Focus {
        /** Beasts and bandits: fights, and what they drop. */
        HUNT("Hunt", "Track beasts and bandits"),
        /** Herbs, ores, spirit materials: more gathered, and better. */
        FORAGE("Forage", "Gather herbs and ores"),
        /** Ruins, caves, the past: places, legacies, hidden sites. */
        DELVE("Delve", "Search for ruins and secrets"),
        /** Travellers, hermits, trouble: meetings and stories. */
        SEEK("Seek people", "Find travellers and stories");

        public final String label;
        public final String line;

        Focus(String label, String line) {
            this.label = label;
            this.line = line;
        }
    }

    /** One expedition, kept on the character sheet while it lasts. */
    public static class Expedition {
        public String region;
        public Focus focus;
        /** Days out so far: how deep it is. */
        public int depth;
        public int startDay;
        /** What's been gathered: only the player's once home. */
        public Map<String, Integer> haul = new LinkedHashMap<>();
        /** Its cultivator has a Wood root: foraging finds more. */
        public boolean wood;
        /** Walking home: days of the way back still to go (-1: still out, going deeper or turning back). */
        public int homeLeft = -1;

        public Expedition() {
        }

        public boolean returning() {
            return homeLeft >= 0;
        }
    }

    /** Days a leg takes: each Press on goes this much deeper. */
    public static final int LEG_DAYS = Integer.getInteger("xianxia.legDays", 2);
    /** The life flag set while out, so the wayside events (events/wayside.json) can only happen on an expedition. */
    public static final String FLAG = "on.expedition";
    /** A day of the way home brings a fight this often (the road's chance, a little lower: the way back is known). */
    public static final double HOME_FIGHT_CHANCE = Double.parseDouble(System.getProperty("xianxia.homeFight", "0.10"));

    // ---- Depth: danger and reward ----

    /** Days back home from this deep: half the way, at least 1 (you know the way now). */
    public static int daysHome(int depth) {
        return Math.max(1, (depth + 1) / 2);
    }

    /** The danger a depth reads as, for the screen. */
    public static String danger(int depth) {
        if (depth <= 3) return "Calm";
        if (depth <= 7) return "Rising";
        if (depth <= 11) return "Dangerous";
        return "Deadly";
    }

    /** A Hunt finds this many times the fights (sim, 17 November 2026: ×2 lost most Hunts before day 8). */
    static final double HUNT_FIGHTS = Double.parseDouble(System.getProperty("xianxia.expHunt", "1.5"));
    /** Fights grow likelier the deeper it goes: +3% of their weight a day out (sim, 17 November 2026: was 6%). */
    static final double FIGHT_PER_DAY = Double.parseDouble(System.getProperty("xianxia.expFightPerDay", "0.03"));
    /** Enemies' levels lean to the top of the region's range: the bottom rises one level per this many days. */
    static final int RANGE_STEP = Integer.getInteger("xianxia.expRangeStep", 4);
    /** From this deep, the wilds hold one level more than the range. */
    static final int DEEP_WILDS = Integer.getInteger("xianxia.expDeepWilds", 14);
    /** From this deep, a fight may be the region's elite: this chance more a day past it. */
    static final int ELITE_FROM = Integer.getInteger("xianxia.expEliteFrom", 8);
    static final double ELITE_PER_DAY = Double.parseDouble(System.getProperty("xianxia.expElitePerDay", "0.03"));

    /** How an encounter's weight is tilted by the focus and the depth. */
    public static double weight(Expedition e, Encounters.Result r) {
        double w = switch (e.focus) {
            case HUNT -> r == Encounters.Result.FIGHT ? HUNT_FIGHTS : r == Encounters.Result.GATHER ? 0.6 : 1;
            case FORAGE -> r == Encounters.Result.GATHER ? 2.0 : r == Encounters.Result.FIGHT ? 0.6 : 1;
            case DELVE -> r == Encounters.Result.DISCOVERY ? 2.5 : r == Encounters.Result.FIGHT ? 0.8 : 1;
            case SEEK -> r == Encounters.Result.MEETING ? 2.5 : r == Encounters.Result.STORY ? 1.5 : r == Encounters.Result.FIGHT ? 0.7 : 1;
        };
        if (r == Encounters.Result.FIGHT) w *= 1 + FIGHT_PER_DAY * e.depth;
        return w;
    }

    /** The region's level range, deeper: its bottom rises toward its top, and past the deep wilds it holds one more. */
    public static RegionCatalog.LevelRange deeper(RegionCatalog.LevelRange r, int depth) {
        if (r == null) return null;
        int lo = Math.min(r.hi(), r.lo() + depth / RANGE_STEP);
        int hi = r.hi();
        if (depth >= DEEP_WILDS) hi = Math.min(Math.min(Realms.MAX_LEVEL, Realms.realm(r.hi()) * 10), hi + 1);
        return new RegionCatalog.LevelRange(Math.min(lo, hi), Math.max(hi, lo));
    }

    /** Whether a fight this deep is the region's elite instead (if it has one). */
    public static boolean eliteNow(int depth, Rng rng) {
        return depth >= ELITE_FROM && rng.chance(ELITE_PER_DAY * (depth - ELITE_FROM + 1));
    }

    /** A region's fight entry for this deep: now and then its elite, else the usual pick. */
    public static RegionCatalog.FightEntry pickFight(RegionCatalog.Region region, int depth, Rng rng) {
        if (eliteNow(depth, rng)) {
            List<RegionCatalog.FightEntry> elites = region.fights().stream().filter(RegionCatalog.FightEntry::elite).toList();
            if (!elites.isEmpty()) return elites.get(rng.nextInt(elites.size()));
        }
        return Encounters.pickFight(region, rng);
    }

    /** How many of a find are gathered: 1-2, +1 when foraging, +1 more now and then the deeper it goes. */
    public static int gatherCount(Expedition e, Rng rng) {
        int n = 1 + rng.nextInt(2);
        if (e.focus == Focus.FORAGE) n++;
        // A Wood root finds one more when foraging
        if (e.focus == Focus.FORAGE && e.wood) n++;
        if (rng.chance(Math.min(0.6, 0.05 * e.depth))) n++;
        return n;
    }

    /** A gathered material's grade, better the deeper it goes: Low 70 / Mid 25 / High 5, shifting 2 points a day to Mid and High. */
    public static String gather(RegionCatalog.Region region, Expedition e, Rng rng) {
        String found = Encounters.gather(region, rng);
        String item = found.substring(0, found.indexOf('@'));
        int shift = Math.min(40, 2 * e.depth + (e.focus == Focus.FORAGE ? 5 : 0));
        int roll = rng.nextInt(100);
        int low = 70 - shift, mid = 95 - shift / 2;
        return item + "@" + (roll < low ? "LOW" : roll < mid ? "MID" : roll < 99 || e.depth < DEEP_WILDS ? "HIGH" : "PEAK");
    }

    /** A site or a legacy is likelier when delving. */
    public static double discoveryChance(Expedition e, double base) {
        return Math.min(1, base * (e.focus == Focus.DELVE ? 2 : 1));
    }

    // ---- Losing ----

    /** A fight lost out there: half of every stack is gone (rounded up, so a single find is lost). Returns what was lost. */
    public static Map<String, Integer> loseHalf(Expedition e) {
        Map<String, Integer> lost = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> it : e.haul.entrySet()) {
            int n = (it.getValue() + 1) / 2;
            if (n > 0) lost.put(it.getKey(), n);
        }
        lost.forEach((k, n) -> e.haul.merge(k, -n, Integer::sum));
        e.haul.values().removeIf(n -> n <= 0);
        return lost;
    }
}
