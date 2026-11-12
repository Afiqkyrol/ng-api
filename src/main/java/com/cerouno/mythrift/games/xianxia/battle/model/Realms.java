package com.cerouno.mythrift.games.xianxia.battle.model;

/** Realms, level caps and points (docs/games/xianxia/03-realms-and-levels.md). */
public final class Realms {

    public static final int MAX_LEVEL = 60;
    private static final String[] NAMES = {
            "Qi Condensation", "Foundation Establishment", "Core Formation", "Nascent Soul", "Soul Transformation", "Ascension"
    };

    private Realms() {
    }

    /** Realm number 1–6 for a cultivation level 1–60. */
    public static int realm(int level) {
        return (Math.max(1, Math.min(MAX_LEVEL, level)) - 1) / 10 + 1;
    }

    /** No root or branch can go above realm × 10. */
    public static int cap(int level) {
        return realm(level) * 10;
    }

    /** Points to spend at a cultivation level: 5 at creation, 2 per level, 5 per major breakthrough (25 per realm). */
    public static int points(int level) {
        return 5 + 2 * level + 5 * (realm(level) - 1);
    }

    public static String name(int level) {
        return NAMES[realm(level) - 1];
    }
}
