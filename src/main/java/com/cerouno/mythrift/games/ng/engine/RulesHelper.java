package com.cerouno.mythrift.games.ng.engine;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The game's formulas (design docs 01, 02, 07, 08, 12). Pure functions, no state.
 */
public final class RulesHelper {

    public static final List<String> ELEMENTS = List.of("dark", "light", "fire", "earth", "thunder", "water", "wind", "time", "space");

    /** Each element is strong against the one it maps to: Water > Fire > Wind > Earth > Thunder > Water. */
    private static final Map<String, String> STRONG_AGAINST = Map.of(
            "water", "fire", "fire", "wind", "wind", "earth", "earth", "thunder", "thunder", "water");

    public static final int MAX_LEVEL = 100;
    public static final int CREATION_POINTS = 30;
    public static final int BASE_STAT = 5;
    public static final int CREATION_STAT_CAP = 20;
    public static final int OVERWHELMING_LEVEL_GAP = 30;
    /** Character levels at which a starting skill or soul weapon reaches levels 1 to 5. */
    public static final int[] POWER_UNLOCK_LEVELS = {1, 10, 25, 45, 70};

    private RulesHelper() {
    }

    public record Attrs(int str, int dex, int vit, int intel, int agi, int luk) {
        public int total() {
            return str + dex + vit + intel + agi + luk;
        }

        public int get(String stat) {
            return switch (stat == null ? "" : stat.toUpperCase()) {
                case "STR" -> str;
                case "DEX" -> dex;
                case "VIT" -> vit;
                case "INT" -> intel;
                case "AGI" -> agi;
                case "LUK" -> luk;
                default -> 10;
            };
        }
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    // ----- Hunger and tiredness -----

    public static final int START_FED_HOURS = 24;
    public static final int MAX_FED_HOURS = 48;

    /** Where the avatar stands. Hours are whole hours past the point that matters. */
    public record Needs(String hunger, String tiredness, int hoursHungry, int hoursAwake, int hoursUntilHungry, double staminaMultiplier,
                        double restMultiplier, double accuracyPenalty, boolean starving, boolean collapsing) {
    }

    public static Needs needs(long nowMinute, Long awakeSinceMinute, Long fedUntilMinute) {
        int hoursAwake = awakeSinceMinute == null ? 0 : (int) Math.max(0, (nowMinute - awakeSinceMinute) / 60);
        long pastFed = fedUntilMinute == null ? -START_FED_HOURS * 60L : nowMinute - fedUntilMinute;
        int hoursHungry = pastFed >= 0 ? (int) (pastFed / 60) : 0;
        int untilHungry = pastFed >= 0 ? 0 : (int) Math.ceil(-pastFed / 60.0);

        String hunger = pastFed < 0 ? "Fine" : hoursHungry < 24 ? "Hungry" : hoursHungry < 48 ? "Very hungry" : "Starving";
        String tiredness = hoursAwake < 24 ? "Fine" : hoursAwake < 48 ? "Tired" : hoursAwake < 72 ? "Exhausted" : "Collapsing";

        double stamina = 1.0;
        if (tiredness.equals("Tired")) stamina -= 0.2;
        if (tiredness.equals("Exhausted") || tiredness.equals("Collapsing")) stamina -= 0.5;
        if (hunger.equals("Very hungry") || hunger.equals("Starving")) stamina -= 0.2;
        double rest = hunger.equals("Fine") ? 1.0 : hunger.equals("Hungry") ? 0.75 : 0.5;
        double accuracy = tiredness.equals("Exhausted") || tiredness.equals("Collapsing") ? 15.0 : 0.0;
        return new Needs(hunger, tiredness, hoursHungry, hoursAwake, untilHungry, stamina, rest, accuracy, hunger.equals("Starving"), tiredness.equals("Collapsing"));
    }

    private static final Pattern FOOD_NAME = Pattern.compile(
            "\\b(food|foods|ration|rations|bread|loaf|loaves|bun|buns|cake|cakes|biscuit|biscuits|hardtack|porridge|oats|rice|stew|soup|broth|meal|meals|meat|jerky|ham|bacon|sausage|sausages|"
                    + "chicken|fish|trout|beef|pork|mutton|roast|egg|eggs|cheese|apple|apples|pear|pears|plum|plums|berry|berries|fruit|fruits|nut|nuts|pie|pies|pastry|pastries|"
                    + "turnip|turnips|carrot|carrots|potato|potatoes|onion|onions|vegetable|vegetables|beans|honey|snack|snacks|sandwich|dumpling|dumplings)\\b",
            Pattern.CASE_INSENSITIVE);

    /** For items not marked as food, such as older purchases. */
    public static boolean looksLikeFood(String name) {
        return name != null && FOOD_NAME.matcher(name).find();
    }

    /** How long a food keeps the avatar full. Size decides this, not taste. */
    public static int foodHours(String tier) {
        return switch (tier == null ? "" : tier.toLowerCase().trim()) {
            case "snack" -> 8;
            case "light" -> 16;
            case "feast" -> 36;
            default -> 24;
        };
    }

    // ----- Resources -----

    public static int maxHp(int str, int vit) {
        return 100 + str * 5 + vit * 10;
    }

    public static int maxMp(int intel) {
        return 50 + intel * 5;
    }

    public static int maxStamina(int level) {
        return 100 + level * 5;
    }

    // ----- Combat values -----

    public static double physicalAttack(double weaponBase, String style, int str, int dex) {
        boolean finesse = "finesse".equalsIgnoreCase(style) || "ranged".equalsIgnoreCase(style);
        return finesse ? weaponBase + dex * 1.5 + str * 0.5 : weaponBase + str * 2;
    }

    public static double spellAttack(double spellBase, int intel, double affinityMultiplier) {
        return (spellBase + intel * 2) * affinityMultiplier;
    }

    public static double armorRating(double armorBase, int vit, int agi) {
        return armorBase + vit + agi;
    }

    /**
     * How much of a blow armor stops. The constant grows with the attacker's level, so a foe of your own level blocks about a third at
     * every level, a stronger attacker cuts through more, and armor never takes over at high levels. Capped at 75%.
     */
    public static double physicalMitigation(double armorRating, int attackerLevel) {
        return Math.min(0.75, armorRating / (armorRating + 40 + 4.0 * Math.max(1, attackerLevel)));
    }

    /** Ward is to spells what armor is to blows: gear, plus the mind and fate, INT and LUK. */
    public static double wardRating(double wardBase, int intel, int luk) {
        return wardBase + intel + luk;
    }

    /** The same curve as armor, against the caster's level. */
    public static double spellMitigation(double wardRating, int casterLevel) {
        return physicalMitigation(wardRating, casterLevel);
    }

    /** How a piece of armor splits between armor and ward, by its weight: {armor share, ward share}. */
    public static double[] armorWeightShares(String weight) {
        return switch (weight == null ? "" : weight.trim().toLowerCase()) {
            case "heavy" -> new double[]{1.0, 0.2};
            case "light" -> new double[]{0.5, 0.7};
            case "cloth" -> new double[]{0.2, 1.0};
            default -> new double[]{0.7, 0.5};
        };
    }

    /** The soft level gap: 3 to hit for each level between attacker and defender, at most 30 either way. */
    public static double levelGapHit(int attackerLevel, int defenderLevel) {
        return clamp(3.0 * (attackerLevel - defenderLevel), -30.0, 30.0);
    }

    /** And 2% damage for each level, from ×0.6 to ×1.4. */
    public static double levelGapDamage(int attackerLevel, int defenderLevel) {
        return clamp(1 + 0.02 * (attackerLevel - defenderLevel), 0.6, 1.4);
    }

    // ----- Standard weapons and armor -----

    /** A common weapon of this level. Every ordinary weapon is set from this, so the AI can't invent a 200-power sword. */
    public static int commonWeapon(int level) {
        return 50 + Math.max(1, level);
    }

    /** A full set of common armor of this level, all slots together. */
    public static int commonArmorSet(int level) {
        return 10 + 2 * Math.max(1, level);
    }

    public static double rarityMultiplier(String rarity) {
        return switch (rarity == null ? "" : rarity.toLowerCase()) {
            case "uncommon" -> 1.2;
            case "rare" -> 1.4;
            case "epic" -> 1.7;
            case "legendary" -> 2.0;
            default -> 1.0;
        };
    }

    /** How much of a full armor set one slot carries. A shield in the off hand counts too. */
    public static double armorSlotShare(String slot) {
        return switch (slot == null ? "" : slot.toLowerCase()) {
            case "body" -> 0.5;
            case "legs" -> 0.2;
            case "helmet", "arms" -> 0.15;
            case "secondary" -> 0.3;
            default -> 0.0;
        };
    }

    /** Resistance in percent from the defender's average affinity in the spell's elements. */
    public static double elementalResistance(double averageAffinity, double capPercent) {
        return Math.min(capPercent, averageAffinity / 2.0);
    }

    public static double accuracy(int agi) {
        return Math.min(99.0, 85.0 + agi * 0.3);
    }

    public static double evasion(int agi) {
        return Math.min(40.0, agi * 0.3);
    }

    public static double hitChance(int attackerAgi, int defenderAgi) {
        return Math.max(5.0, accuracy(attackerAgi) - evasion(defenderAgi));
    }

    /** Overwhelming power: an attack on a non-boss 30 or more levels below the attacker always hits and kills, with no roll. */
    public static boolean isOverwhelmed(int attackerLevel, int enemyLevel, String enemyRank) {
        return attackerLevel - enemyLevel >= OVERWHELMING_LEVEL_GAP && !"boss".equals(normalizeRank(enemyRank));
    }

    public static double critRate(int dex, int luk) {
        return Math.min(50.0, 5.0 + dex * 0.2 + luk * 0.3);
    }

    /** At most 300%, which DEX 50 reaches. Past that, a guaranteed crit would one-shot anything. Tuned in the fight simulator. */
    public static final double CRIT_DAMAGE_CAP = 3.0;

    public static final int FAME_LOCAL = 20;
    public static final int FAME_REGIONAL = 50;
    public static final int FAME_FAMOUS = 80;

    /**
     * What strangers may have heard of the avatar, by fame. It's always rumor about public deeds and titles, never private details
     * such as how long they traveled.
     */
    public static String fameReach(int fame) {
        if (fame >= FAME_FAMOUS) {
            return "famous. Most people anywhere know their titles and the deeds behind them, and many recognize them on sight. "
                    + "Still only what's public: nobody knows their private doings unless told.";
        }
        if (fame >= FAME_REGIONAL) {
            return "known across the region. Many strangers there know their titles and roughly what they did to earn them, "
                    + "but few know their face, so someone recognizes them only from a title, a name, or the soul weapon they carry.";
        }
        if (fame >= FAME_LOCAL) {
            return "known locally. In and near the places where their deeds happened, some strangers have heard a title or a rumor, "
                    + "often wrong in the details. Farther away, nobody has heard of them.";
        }
        return "unknown. No stranger has heard of them or of any title they've been called.";
    }

    /** Crit damage as a multiplier: DEX 25 gives 2.5, and DEX 50 or more gives the cap of 3.0. */
    public static double critDamage(int dex) {
        return Math.min(CRIT_DAMAGE_CAP, (200.0 + dex * 2.0) / 100.0);
    }

    // ----- Elements -----

    public static double affinityMultiplier(int affinity) {
        if (affinity <= 0) return 0.0;
        if (affinity <= 20) return 0.8;
        if (affinity <= 50) return 1.0;
        if (affinity <= 80) return 1.2;
        return 1.5;
    }

    public static double matchup(String attacker, String defender) {
        if (attacker == null || defender == null) return 1.0;
        String a = attacker.toLowerCase();
        String d = defender.toLowerCase();
        if ((a.equals("light") && d.equals("dark")) || (a.equals("dark") && d.equals("light"))) return 1.5;
        if (d.equals(STRONG_AGAINST.get(a))) return 1.5;
        if (a.equals(STRONG_AGAINST.get(d))) return 0.75;
        return 1.0;
    }

    // ----- Rolls -----

    public static double nonCombatChance(String difficulty, int relevantStat) {
        return clamp(difficultyBase(difficulty) + (relevantStat - 10), 5.0, 95.0);
    }

    public static double difficultyBase(String difficulty) {
        return switch (difficulty == null ? "" : difficulty.toLowerCase().replace(' ', '_')) {
            case "easy" -> 90;
            case "hard" -> 50;
            case "very_hard" -> 30;
            case "near_impossible" -> 10;
            default -> 70;
        };
    }

    /** Failure-tier odds in percent as {minor, normal, major}; LUK shifts them toward minor. */
    public static double[] failureOdds(int luk) {
        double major = Math.max(5.0, 15.0 - luk * 0.5);
        double normal = Math.max(10.0, 35.0 - Math.max(0, luk - 20) * 0.5);
        return new double[]{100.0 - major - normal, normal, major};
    }

    public static int persuasionFriendshipModifier(int friendship) {
        return switch (friendshipTier(friendship)) {
            case "Nemesis" -> -40;
            case "Hostile" -> -25;
            case "Wary" -> -10;
            case "Friend" -> 10;
            case "Close Friend" -> 20;
            case "Sworn Ally" -> 30;
            default -> 0;
        };
    }

    public static int argumentModifier(String quality) {
        return switch (quality == null ? "" : quality.toLowerCase()) {
            case "weak" -> -10;
            case "strong" -> 10;
            case "excellent" -> 20;
            default -> 0;
        };
    }

    public static double fleeChance(String method, int avatarAgi, int strongestEnemyAgi, int enemyCount) {
        double base = switch (method == null ? "" : method.toLowerCase()) {
            case "spell" -> 80.0;
            case "item" -> 70.0;
            default -> 50.0 + (avatarAgi - strongestEnemyAgi) * 2.0;
        };
        return clamp(base - Math.max(0, enemyCount - 1) * 5.0, 5.0, 95.0);
    }

    // ----- Progression -----

    public static int xpToNext(int level) {
        return (int) Math.round(100 * Math.pow(level, 1.5));
    }

    /** Level of a starting OP skill from the avatar's level (doc 10). */
    public static int skillLevel(int avatarLevel) {
        if (avatarLevel >= 70) return 5;
        if (avatarLevel >= 45) return 4;
        if (avatarLevel >= 25) return 3;
        if (avatarLevel >= 10) return 2;
        return 1;
    }

    public static int monsterXp(String rank, int level) {
        return switch (normalizeRank(rank)) {
            case "weak" -> 5 * level;
            case "elite" -> 30 * level;
            case "boss" -> 100 * level;
            default -> 10 * level;
        };
    }

    /** What a monster's corpse sells for, in copper. */
    public static long monsterMaterialValueCp(String rank, int level) {
        double multiplier = switch (normalizeRank(rank)) {
            case "weak" -> 0.5;
            case "elite" -> 2.0;
            case "boss" -> 5.0;
            default -> 1.0;
        };
        return Math.max(1L, Math.round(level * 20 * multiplier));
    }

    /** The most an AI-created item can be worth, in copper, so a "common rock" can't be priced at a fortune. */
    public static long itemPriceCapCp(String rarity, String type) {
        if ("material".equalsIgnoreCase(type)) return 100L;
        return switch (rarity == null ? "" : rarity.toLowerCase()) {
            case "uncommon" -> 50_000L;
            case "rare" -> 500_000L;
            case "epic" -> 5_000_000L;
            case "legendary" -> 50_000_000L;
            default -> 5_000L;
        };
    }

    public static double monsterHpMultiplier(String rank) {
        return switch (normalizeRank(rank)) {
            case "weak" -> 0.7;
            case "elite" -> 1.5;
            case "boss" -> 3.0;
            default -> 1.0;
        };
    }

    public static int attributeBudget(String rank, int level) {
        double multiplier = switch (normalizeRank(rank)) {
            case "weak" -> 0.7;
            case "elite" -> 1.3;
            case "boss" -> 1.6;
            default -> 1.0;
        };
        return (int) Math.round((60 + (Math.max(1, level) - 1) * 3) * multiplier);
    }

    public static String normalizeRank(String rank) {
        String r = rank == null ? "" : rank.toLowerCase();
        return List.of("weak", "normal", "elite", "boss").contains(r) ? r : "normal";
    }

    /** Fits proposed attributes to the budget: no stat above 40% of it, total at most the budget, each at least 1. */
    public static Attrs fitBudget(Attrs proposed, int budget) {
        int cap = Math.max(1, (int) Math.floor(budget * 0.4));
        int[] v = {proposed.str(), proposed.dex(), proposed.vit(), proposed.intel(), proposed.agi(), proposed.luk()};
        int sum = 0;
        for (int i = 0; i < v.length; i++) {
            v[i] = clamp(v[i], 1, cap);
            sum += v[i];
        }
        if (sum > budget) {
            double scale = (double) budget / sum;
            for (int i = 0; i < v.length; i++) {
                v[i] = Math.max(1, (int) Math.floor(v[i] * scale));
            }
        }
        return new Attrs(v[0], v[1], v[2], v[3], v[4], v[5]);
    }

    // ----- Tiers -----

    public static String friendshipTier(int v) {
        if (v <= -61) return "Nemesis";
        if (v <= -21) return "Hostile";
        if (v <= -1) return "Wary";
        if (v <= 20) return "Acquaintance";
        if (v <= 50) return "Friend";
        if (v <= 80) return "Close Friend";
        return "Sworn Ally";
    }

    public static final int RESCUE_FRIENDSHIP = 15;
    public static final int SHARED_WIN_FRIENDSHIP = 5;

    /**
     * How likely an ally is to follow an order in a fight: their bond with the avatar, the situation they're in, and how they feel.
     * Falling back when badly hurt is easy to accept and charging is not; being afraid or grateful helps some orders and hurts others.
     */
    public static int obedienceChance(int friendship, boolean companion, boolean traveling, int hpPercent, String moodTag, boolean holdBack, int timesAwed) {
        int chance = 35 + friendship / 2;
        if (companion) chance += 25;
        if (traveling) chance += 5;
        if (hpPercent <= 30) chance += holdBack ? 20 : -20;
        switch (moodTag == null ? "" : moodTag.toLowerCase()) {
            case "afraid" -> chance += holdBack ? 15 : -15;
            case "shaken" -> chance += holdBack ? 10 : -10;
            case "angry" -> chance += holdBack ? -15 : 10;
            case "proud" -> chance -= 15;
            case "suspicious" -> chance -= 10;
            case "grateful" -> chance += 10;
            default -> {
            }
        }
        if (timesAwed >= 2) chance += 10;
        return clamp(chance, 5, 95);
    }

    public static String affectionTier(int v) {
        if (v <= -61) return "Loathing";
        if (v <= -21) return "Disgust";
        if (v <= -1) return "Put Off";
        if (v <= 19) return "Neutral";
        if (v <= 39) return "Interested";
        if (v <= 59) return "Attracted";
        if (v <= 79) return "Smitten";
        return "In Love";
    }

    public static String reputationTier(int v) {
        if (v <= -61) return "Hated";
        if (v <= -21) return "Hostile";
        if (v <= -1) return "Disliked";
        if (v <= 20) return "Neutral";
        if (v <= 50) return "Liked";
        if (v <= 80) return "Honored";
        return "Revered";
    }

    public static int startingFriendship(String personality) {
        String p = personality == null ? "" : personality.toLowerCase();
        if (p.contains("hostile") || p.contains("rival")) return -40;
        if (p.contains("suspicious") || p.contains("distrust")) return -25;
        if (p.contains("proud") || p.contains("arrogant")) return -20;
        if (p.contains("reserved") || p.contains("shy")) return -10;
        return 0;
    }

    /** Largest allowed relationship or reputation change for an event of this size. */
    public static int eventCap(String eventSize) {
        return switch (eventSize == null ? "" : eventSize.toLowerCase()) {
            case "moderate" -> 10;
            case "major" -> 20;
            case "story" -> 30;
            default -> 5;
        };
    }

    /** Most a quest of this rank may pay, in copper (doc 09). S has no stated top, so 50 gp is assumed. */
    /** What a job of this rank pays at the least, used when the scene names no pay. */
    public static long questRewardFloorCp(String rank) {
        return switch (rank == null ? "" : rank.toUpperCase()) {
            case "E" -> 100L;
            case "D" -> 500L;
            case "C" -> 2_000L;
            case "B" -> 10_000L;
            case "A" -> 50_000L;
            case "S" -> 200_000L;
            default -> 20L;
        };
    }

    public static long questRewardCapCp(String rank) {
        return switch (rank == null ? "" : rank.toUpperCase()) {
            case "E" -> 500L;
            case "D" -> 2_000L;
            case "C" -> 10_000L;
            case "B" -> 50_000L;
            case "A" -> 200_000L;
            case "S" -> 500_000L;
            default -> 80L;
        };
    }
}
