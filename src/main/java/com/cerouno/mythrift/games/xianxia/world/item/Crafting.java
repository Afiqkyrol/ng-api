package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.world.life.SpiritRoots;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.life.Stats;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Grade;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.ItemDef;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Kind;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Crafting (docs/games/xianxia/10-crafting.md): a job (Alchemy for pills, Craft for the rest; {@link Jobs}), the recipe
 * family's tool, a recipe of a tier the job level reaches, materials of any grade and spirit stones for fuel. Each attempt rolls 1–100 plus a crafting score for the grade
 * of what comes out, or a failure that loses the materials.
 */
public final class Crafting {

    /** The recipe families (the old crafting arts' ids, kept in recipes.json) and what their tool is called. */
    public static final Map<String, String> TOOLS = Map.of("alchemy", "alchemy_furnace", "artifact", "artifact_forge",
            "talisman", "talisman_brush", "formation", "array_disc");

    /**
     * A recipe: {@code item} made by {@code art} at {@code tier}, from base materials (any grade) and their counts.
     *
     * @param rare needs its scroll ({@code recipe_<item>}) carried
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Recipe(String id, String art, String item, int tier, Map<String, Integer> materials, boolean rare) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Recipe> recipes) {
    }

    /** A recipe as the character stands: what it needs, what they have, their chances, and why it can't be made. */
    public record Option(Recipe recipe, String name, int batch, int days, long stones, Map<String, Integer> have,
                         Map<String, Integer> chances, String whyNot) {
    }

    /** What an attempt made: the item key and count (none on a failure), and what it cost. */
    public record Result(String recipe, String made, int count, int roll, int score, int days, long stones,
                         Map<String, Integer> used, Injury injury, String job, int xp, int jobLevel, boolean levelUp) {
    }

    private final Map<String, Recipe> recipes = new LinkedHashMap<>();
    private final Items items;

    private Crafting(File file, Items items) {
        this.items = items;
        for (Recipe r : file.recipes()) {
            items.catalog().item(r.item());
            r.materials().keySet().forEach(m -> items.catalog().item(m));
            if (!TOOLS.containsKey(r.art())) throw new IllegalStateException("Recipe " + r.id() + ": unknown crafting art " + r.art());
            recipes.put(r.id(), r);
        }
    }

    public static Crafting load(Items items) {
        return new Crafting(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "recipes.json", new TypeReference<File>() {
        }), items);
    }

    /** The recipe that makes an item (by id), or null. */
    public Recipe recipeFor(String itemId) {
        return recipes.values().stream().filter(r -> r.item().equals(itemId)).findFirst().orElse(null);
    }

    public List<Recipe> recipes() {
        return List.copyOf(recipes.values());
    }

    public Recipe recipe(String id) {
        Recipe r = recipes.get(id);
        if (r == null) throw new IllegalArgumentException("Unknown recipe " + id);
        return r;
    }

    // ---- The numbers (10-crafting.md, The quality roll)

    private static final int[] TOOL_BONUS = {0, 5, 10, 20};
    private static final int[] MATERIAL_BONUS = {0, 5, 10, 15};

    /** The highest tier a job level can make (Jobs.maxTier). */
    public static int maxTier(int jobLevel) {
        return Jobs.maxTier(jobLevel);
    }

    /** The job a recipe trains and uses. */
    public static String job(Recipe r) {
        return Jobs.of(r.art());
    }

    /** The lowest job level that makes a tier. */
    static int levelFor(int tier) {
        return tier <= 4 ? 2 * tier - 1 : tier == 5 ? 9 : 10;
    }

    /** How many come out of one attempt: pills 3, talismans 5; breakthrough pills, the escape talisman and gear 1. */
    public int batch(ItemDef def) {
        if (def.kind() == Kind.BREAKTHROUGH || def.id().equals("escape_talisman")) return 1;
        return switch (def.kind()) {
            case CULT_PILL, HEAL_PILL, CLEANSE_PILL -> 3;
            case FIGHT_ITEM -> def.id().endsWith("_talisman") ? 5 : 3;
            default -> 1;
        };
    }

    /** Days an attempt takes: pills and talismans 1, gear 2 + tier. */
    int days(ItemDef def) {
        return switch (def.kind()) {
            case WEAPON, FOCUS, ARMOUR -> 2 + def.tierOrOne();
            case FLAG -> 2;
            default -> 1;
        };
    }

    /** Spirit stones burnt as fuel: half a day's income at the recipe's tier, at least 1. */
    static long fuel(int tier) {
        return Math.max(1, Math.round(Items.tierD(tier) * 0.5));
    }

    /** The carried tool for an art: the best grade, or null. */
    String tool(CharacterSheet sheet, String art) {
        String id = TOOLS.get(art);
        for (int g = 3; g >= 0; g--) {
            String key = id + "@" + Grade.values()[g].name();
            if (sheet.itemCount(key) > 0) return key;
        }
        return null;
    }

    /** For each material: the carried keys to use, best grade first, or null when there aren't enough. */
    Map<String, Integer> pick(CharacterSheet sheet, Recipe r) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (var m : r.materials().entrySet()) {
            int need = m.getValue();
            for (int g = 3; g >= 0 && need > 0; g--) {
                String key = m.getKey() + "@" + Grade.values()[g].name();
                int take = Math.min(need, sheet.itemCount(key));
                if (take > 0) {
                    out.put(key, take);
                    need -= take;
                }
            }
            if (need > 0) return null;
        }
        return out;
    }

    /** The crafting score for a recipe with these materials and this tool (the roll adds 1–100). */
    int score(CharacterSheet sheet, Recipe r, Map<String, Integer> materials, String tool, int day) {
        int jobLevel = Jobs.level(sheet, job(r));
        int top = maxTier(jobLevel);
        // The job level counts on the art-level scale the roll was tuned on (Jobs.skill)
        int level = Jobs.skill(jobLevel);
        int withinTier = Math.max(0, Math.min(10, level - (r.tier() - 1) * 10));
        int score = 5 * (r.tier() < top ? 10 : withinTier) + 20 * Math.max(0, top - r.tier());
        Stats st = Cultivation.stats(sheet, day);
        double total = st.checkTotal();
        score += (int) Math.round(100 * st.comprehension() / total);
        if (tool != null) score += TOOL_BONUS[ItemCatalog.gradeOf(tool).ordinal()];
        // Fire root for alchemy, Metal for artifact refining
        score += SpiritRoots.craftScore(sheet.spiritRoots, job(r));
        int lowest = materials.keySet().stream().mapToInt(k -> ItemCatalog.gradeOf(k).ordinal()).min().orElse(0);
        return score + MATERIAL_BONUS[lowest];
    }

    /**
     * A crafter who isn't the character (a sect's disciple in its Pill Hall or Forge): the job part of the score as
     * {@link #score} counts it, plus {@code bonus} (the hall's furnace or forge, an Elder heading it, the materials).
     */
    public static int npcScore(int jobLevel, int recipeTier, int bonus) {
        int top = maxTier(jobLevel);
        int level = Jobs.skill(jobLevel);
        int withinTier = Math.max(0, Math.min(10, level - (recipeTier - 1) * 10));
        return 5 * (recipeTier < top ? 10 : withinTier) + 20 * Math.max(0, top - recipeTier) + bonus;
    }

    /** The grade a total makes, or null for a failure. */
    public static Grade gradeFor(int total) {
        if (total < 50) return null;
        if (total < 90) return Grade.LOW;
        if (total < 120) return Grade.MID;
        if (total < 150) return Grade.HIGH;
        return Grade.PEAK;
    }

    /** Percent chances of failure and of each grade, for a score (the roll is 1–100). */
    static Map<String, Integer> chances(int score) {
        Map<String, Integer> out = new LinkedHashMap<>();
        out.put("FAIL", 0);
        for (Grade g : Grade.values()) out.put(g.name(), 0);
        for (int roll = 1; roll <= 100; roll++) {
            Grade g = gradeFor(roll + score);
            out.merge(g == null ? "FAIL" : g.name(), 1, Integer::sum);
        }
        return out;
    }

    /** Why the character can't craft a recipe now, or null. */
    String whyNot(CharacterSheet sheet, Recipe r, Map<String, Integer> materials, String tool, long stones) {
        String job = job(r);
        if (maxTier(Jobs.level(sheet, job)) < r.tier()) return "Needs " + Jobs.label(job) + " Lv " + levelFor(r.tier());
        if (r.rare() && sheet.itemCount("recipe_" + r.item()) <= 0) return "Needs its recipe scroll";
        if (tool == null) {
            String name = items.catalog().item(TOOLS.get(r.art())).name();
            return "Needs " + com.cerouno.mythrift.games.xianxia.world.narrate.PlainText.article(name) + " " + name;
        }
        if (materials == null) return "Not enough materials";
        if (sheet.stones < stones) return "Needs " + stones + " spirit stones of fuel";
        return null;
    }

    /**
     * Every recipe up to one tier past what the character's job level makes (a rare one only once its scroll is carried),
     * with its state.
     */
    public List<Option> options(CharacterSheet sheet, int day) {
        List<Option> out = new ArrayList<>();
        for (Recipe r : recipes.values()) {
            if (r.tier() > maxTier(Jobs.level(sheet, job(r))) + 1) continue;
            if (r.rare() && sheet.itemCount("recipe_" + r.item()) <= 0) continue;
            ItemDef def = items.catalog().item(r.item());
            Map<String, Integer> materials = pick(sheet, r);
            String tool = tool(sheet, r.art());
            long stones = fuel(r.tier());
            Map<String, Integer> have = new LinkedHashMap<>();
            r.materials().keySet().forEach(m -> {
                int n = 0;
                for (Grade g : Grade.values()) n += sheet.itemCount(m + "@" + g.name());
                have.put(m, n);
            });
            Map<String, Integer> chances = chances(score(sheet, r, materials == null ? Map.of() : materials, tool, day));
            out.add(new Option(r, def.name(), batch(def), days(def), stones, have, chances,
                    whyNot(sheet, r, materials, tool, stones)));
        }
        return out;
    }

    /** One attempt: spends the materials and fuel, rolls, and puts what was made in the pack. */
    public Result craft(CharacterSheet sheet, String recipeId, Rng rng, int day) {
        return craft(sheet, recipeId, rng, day, null);
    }

    /** As above; {@code bonus}: the bonus a piece of gear is made with, from its pool (10-crafting.md, Crafted against loot). */
    public Result craft(CharacterSheet sheet, String recipeId, Rng rng, int day, String bonus) {
        return craft(sheet, recipeId, rng, day, bonus, 0, 1);
    }

    /**
     * As above, in a room that helps (an abode's Alchemy or Refining Room, 29-abodes-founding-and-lords.md):
     * {@code roomScore} added to the skill, the days × {@code timeMult}.
     */
    public Result craft(CharacterSheet sheet, String recipeId, Rng rng, int day, String bonus, int roomScore,
                        double timeMult) {
        Recipe r = recipe(recipeId);
        ItemDef def = items.catalog().item(r.item());
        if (bonus != null && !items.bonusPool(def).contains(bonus)) throw new IllegalArgumentException("That piece can't have that bonus.");
        Map<String, Integer> materials = pick(sheet, r);
        String tool = tool(sheet, r.art());
        long stones = fuel(r.tier());
        String problem = whyNot(sheet, r, materials, tool, stones);
        if (problem != null) throw new IllegalStateException(problem + ".");
        int score = score(sheet, r, materials, tool, day) + roomScore;
        materials.forEach((key, n) -> sheet.addItem(key, -n));
        sheet.stones -= stones;
        int roll = rng.nextInt(100) + 1;
        Grade grade = gradeFor(roll + score);
        int days = Math.max(1, (int) Math.round(days(def) * timeMult));
        // Every attempt teaches the job something, a success more (Jobs.craftXp)
        String job = job(r);
        int before = Jobs.level(sheet, job);
        int xp = Jobs.craftXp(r.tier(), maxTier(before), grade);
        int after = Jobs.gain(sheet, job, xp);
        if (grade == null) {
            // A failure on 1–5 is a furnace explosion, a cracked forge, a backlash
            Injury injury = roll <= 5 ? Cultivation.injure(sheet, Injury.LIGHT, day + days) : null;
            return new Result(recipeId, null, 0, roll, score, days, stones, materials, injury, job, xp, after, after > before);
        }
        String key = def.id() + "@" + grade.name() + (bonus != null ? "~" + bonus : "");
        int count = batch(def);
        sheet.addItem(key, count);
        sheet.made.merge(key, count, Integer::sum);
        return new Result(recipeId, key, count, roll, score, days, stones, materials, null, job, xp, after, after > before);
    }
}
