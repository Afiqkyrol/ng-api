package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The items a fighter can use in a fight (09-items-and-equipment.md, Consumables): 1 AP each, 3 a fight. Their power
 * comes from the item's grade, not the user's stats, so they matter most at low layers and as emergencies. An item is
 * named by its carried key ({@code blood_recovery_pill@MID}).
 */
public final class FightItems {

    private FightItems() {
    }

    /** How many items one fighter can use in a fight. */
    public static final int PER_FIGHT = 3;

    /** The item ids usable in a fight (the escape talisman works by itself, after a lost death fight). */
    public static final Set<String> USABLE = Set.of("blood_recovery_pill", "qi_restoring_pill", "iron_skin_pill", "berserk_pill",
            "antidote_pill", "fireball_talisman", "water_talisman", "earth_shield_talisman", "divine_wind_talisman",
            "minor_killing_array");

    /** Items aimed at an enemy; the rest work on the user. */
    public static final Set<String> AIMED = Set.of("fireball_talisman", "water_talisman");

    /** Low, Mid, High, Peak: what each grade multiplies an item's power by. */
    private static final double[] GRADE = {1, 1.5, 2, 3};

    public static String id(String key) {
        int at = key.indexOf('@');
        return at < 0 ? key : key.substring(0, at);
    }

    public static boolean usable(String key) {
        return USABLE.contains(id(key));
    }

    public static boolean aimed(String key) {
        return AIMED.contains(id(key));
    }

    /** 0 for Low to 3 for Peak (Low when the key has no grade). */
    static int grade(String key) {
        int at = key.indexOf('@');
        if (at < 0) return 0;
        return switch (key.substring(at + 1)) {
            case "MID" -> 1;
            case "HIGH" -> 2;
            case "PEAK" -> 3;
            default -> 0;
        };
    }

    static double scale(String key) {
        return GRADE[grade(key)];
    }

    /** "Blood Recovery Pill (Mid)", for the fight log. */
    public static String name(String key) {
        StringBuilder out = new StringBuilder();
        for (String word : id(key).split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        int at = key.indexOf('@');
        if (at >= 0) {
            String g = key.substring(at + 1).toLowerCase(Locale.ROOT);
            out.append(" (").append(Character.toUpperCase(g.charAt(0))).append(g.substring(1)).append(')');
        }
        return out.toString();
    }

    /** What an item does, in a line for the player (the item's grade sets the numbers). */
    public static String describe(String key) {
        double s = scale(key);
        return switch (id(key)) {
            case "blood_recovery_pill" -> "In a fight: heals " + pct(0.10 * s) + " of your HP. Outside: heals an injury faster";
            case "qi_restoring_pill" -> "In a fight: restores " + pct(0.20 * s) + " of your Qi";
            case "iron_skin_pill" -> "In a fight: +" + pct(0.20 * s) + " defense for 3 rounds";
            case "berserk_pill" -> "In a fight: +" + pct(0.20 * s) + " damage, −20% defense for 3 rounds";
            case "antidote_pill" -> "In a fight: ends Burn and Bleed on you";
            case "fireball_talisman" -> "In a fight: a Fire spell of " + Math.round(150 * s) + " power at your target";
            case "water_talisman" -> "In a fight: a Water spell of " + Math.round(100 * s) + " power that leaves your target Wet";
            case "earth_shield_talisman" -> "In a fight: a shield of " + pct(0.15 * s) + " of your HP for 2 rounds";
            case "divine_wind_talisman" -> "In a fight: +" + (s >= 2 ? 3 : 2) + " AP now";
            case "minor_killing_array" -> "In a fight: every enemy loses " + pct(0.06 * s) + " of its HP now and is Entangled";
            default -> null;
        };
    }

    private static String pct(double v) {
        return Math.round(v * 100) + "%";
    }

    /** A fighter's items for this fight: carried key → count. */
    static Map<String, Integer> copy(Map<String, Integer> pack) {
        return pack == null ? new java.util.HashMap<>() : new java.util.HashMap<>(pack);
    }
}
