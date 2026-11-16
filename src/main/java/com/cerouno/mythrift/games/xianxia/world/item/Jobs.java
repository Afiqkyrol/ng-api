package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Jobs (docs/games/xianxia/10-crafting.md): Alchemy (pills) and Craft (gear, artifacts, talismans, formation flags).
 * A job is Lv 1–10 and grows only by crafting and by reading job books; it isn't an art and takes no art points. The
 * level sets the highest tier you can make and adds to the quality roll.
 */
public final class Jobs {

    private Jobs() {
    }

    public static final String ALCHEMY = "alchemy";
    public static final String CRAFT = "craft";
    public static final List<String> ALL = List.of(ALCHEMY, CRAFT);
    public static final int MAX = 10;

    /** The four crafting arts the jobs replaced (removed 17 November 2026), and the job each became. */
    public static final Map<String, String> OLD_ARTS = Map.of("alchemy", ALCHEMY, "artifact", CRAFT, "talisman", CRAFT, "formation", CRAFT);

    /**
     * Job XP needed to reach each level (index = level; Lv 1 is where everyone starts). Each step is about 40 crafts of
     * the tier that level makes: two levels per tier for tiers 1–4, one each for tiers 5 and 6.
     */
    private static final int[] AT = {0, 0, 400, 800, 1600, 2400, 4000, 5600, 8800, 12000, 18400};

    public static boolean isJob(String id) {
        return ALCHEMY.equals(id) || CRAFT.equals(id);
    }

    /** The job a recipe's craft belongs to: alchemy for pills, craft for the rest. */
    public static String of(String recipeArt) {
        return ALCHEMY.equals(recipeArt) ? ALCHEMY : CRAFT;
    }

    public static String label(String job) {
        return ALCHEMY.equals(job) ? "Alchemy" : "Craft";
    }

    /** The level for an amount of job XP (1–10). */
    public static int level(int xp) {
        int lv = 1;
        for (int l = 2; l <= MAX; l++) if (xp >= AT[l]) lv = l;
        return lv;
    }

    /** The XP a level starts at. */
    public static int xpAt(int level) {
        return AT[Math.max(1, Math.min(MAX, level))];
    }

    /** The XP the next level starts at, or -1 at Lv 10. */
    public static int nextAt(int level) {
        return level >= MAX ? -1 : AT[level + 1];
    }

    /** The highest tier a job level can make: Lv 1–2 tier 1, 3–4 tier 2, 5–6 tier 3, 7–8 tier 4, 9 tier 5, 10 tier 6. */
    public static int maxTier(int level) {
        if (level <= 0) return 0;
        if (level <= 8) return (level + 1) / 2;
        return level == 9 ? 5 : 6;
    }

    /** The top job level a tier's book can raise you to: tier 1 → Lv 2, 2 → 4, 3 → 6, 4 → 8, 5 → 9, 6 → 10. */
    public static int topLevel(int tier) {
        if (tier <= 4) return 2 * Math.max(1, tier);
        return tier == 5 ? 9 : MAX;
    }

    /**
     * The crafting skill a job level is worth, on the old art-level scale the quality roll was tuned on (an art level
     * in the middle of the matching tier): Lv 1 → 3, 2 → 8, 3 → 13 … 8 → 38, 9 → 45, 10 → 55.
     */
    public static int skill(int level) {
        if (level <= 0) return 0;
        if (level <= 8) return 5 * level - 2;
        return level == 9 ? 45 : 55;
    }

    /**
     * XP for one attempt: 10 × 2^(tier − 1), ×1 / 1.25 / 1.5 / 2 for a Low / Mid / High / Peak result, a fifth on a
     * failure, and half for each tier below the highest you can make (old recipes teach less).
     */
    public static int craftXp(int recipeTier, int topTier, ItemCatalog.Grade grade) {
        double base = 10 * Math.pow(2, Math.max(0, recipeTier - 1));
        double q = grade == null ? 0.2 : switch (grade) {
            case LOW -> 1;
            case MID -> 1.25;
            case HIGH -> 1.5;
            case PEAK -> 2;
        };
        double below = Math.pow(0.5, Math.max(0, topTier - recipeTier));
        return Math.max(1, (int) Math.round(base * q * below));
    }

    /** XP a book of a tier gives: 300 × 2^(tier − 1), up to its tier's top level. */
    public static int bookXp(int tier) {
        return 300 * (1 << Math.max(0, tier - 1));
    }

    // ---- On the character ----

    public static int xp(CharacterSheet sheet, String job) {
        return sheet.jobs.getOrDefault(job, 0);
    }

    public static int level(CharacterSheet sheet, String job) {
        return level(xp(sheet, job));
    }

    /** Adds XP; returns the new level. */
    public static int gain(CharacterSheet sheet, String job, int xp) {
        sheet.jobs.merge(job, Math.max(0, xp), Integer::sum);
        return level(sheet, job);
    }

    /**
     * Reads a book: its XP, but never past its tier's top level. Returns the XP gained (0 when the book has nothing left
     * to teach this character).
     */
    public static int read(CharacterSheet sheet, String job, int tier) {
        int have = xp(sheet, job);
        int cap = nextAt(topLevel(tier));
        int ceiling = cap < 0 ? Integer.MAX_VALUE : cap - 1;
        if (have >= ceiling) return 0;
        int gained = Math.min(bookXp(tier), ceiling - have);
        sheet.jobs.put(job, have + gained);
        return gained;
    }

    /** The job level an old crafting art level becomes: its tier's two job levels, the lower for Lv 1–5 of the tier. */
    public static int fromArtLevel(int artLevel) {
        if (artLevel <= 0) return 1;
        int tier = (artLevel - 1) / 10 + 1;
        int within = (artLevel - 1) % 10;
        if (tier >= 6) return MAX;
        if (tier == 5) return 9;
        return 2 * tier - 1 + (within >= 5 ? 1 : 0);
    }

    /**
     * Brings an old save onto jobs: each removed crafting art's level becomes job XP (the best of the arts feeding a job),
     * and the art leaves the sheet with its manual volumes and fork choices. Its art points come back on their own,
     * because free points are counted from the levels held. Returns true if anything changed.
     */
    public static boolean migrate(CharacterSheet sheet) {
        boolean changed = false;
        for (var e : OLD_ARTS.entrySet()) {
            Integer lv = sheet.levels.remove(e.getKey());
            if (sheet.manuals.remove(e.getKey()) != null) changed = true;
            if (sheet.forks.remove(e.getKey()) != null) changed = true;
            if (lv == null) continue;
            changed = true;
            int xp = xpAt(fromArtLevel(lv));
            sheet.jobs.merge(e.getValue(), xp, Math::max);
            if (e.getKey().equals(sheet.insightBranch)) {
                sheet.insightBranch = null;
                sheet.insightBonus = 0;
            }
        }
        return changed;
    }

    // ---- NPCs ----

    /**
     * An NPC's job level, rolled once from its id, kind, traits and realm and kept: each leans to one job (an alchemist
     * kind or a careful one to Alchemy, a smith or a patient one to Craft, else by its id) and holds it near its realm's
     * levels; the other job stays low.
     */
    public static int npcLevel(Npc n, String job) {
        if (n.jobs == null) n.jobs = new LinkedHashMap<>();
        if (n.jobs.isEmpty()) {
            Rng rng = new Rng(n.id * 7919L + 13);
            String lean = lean(n, rng);
            int realm = Math.max(1, Math.min(6, (Math.max(1, n.level) - 1) / 10 + 1));
            int main = Math.max(1, Math.min(MAX, 2 * realm - 1 - rng.nextInt(3) + (n.traits.contains("ambitious") ? 1 : 0)));
            int other = Math.max(1, Math.min(main, 1 + rng.nextInt(2)));
            n.jobs.put(lean, xpAt(main));
            n.jobs.put(lean.equals(ALCHEMY) ? CRAFT : ALCHEMY, xpAt(other));
        }
        return level(n.jobs.getOrDefault(job, 0));
    }

    private static String lean(Npc n, Rng rng) {
        String kind = n.kind == null ? "" : n.kind;
        if (kind.contains("alchem") || kind.contains("herbal") || n.traits.contains("careful")) return ALCHEMY;
        if (kind.contains("smith") || kind.contains("crafts") || n.traits.contains("patient")) return CRAFT;
        return rng.nextInt(2) == 0 ? ALCHEMY : CRAFT;
    }

    /** Both of an NPC's job levels. */
    public static Map<String, Integer> npcLevels(Npc n) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String j : ALL) out.put(j, npcLevel(n, j));
        return out;
    }
}
