package com.cerouno.mythrift.games.xianxia.common;

/**
 * Realms per cultivation base, branch points, free stat points and skill slots (docs/games/xianxia/03-realms-and-levels.md).
 * Qi Refining and Body Refining each have their own level (0–60) and so their own realm (0 = Mortal).
 */
public final class Realms {

    public static final int MAX_LEVEL = 60;
    public static final String QI = "qi_refining";
    public static final String BODY = "body_refining";

    private static final String[] QI_NAMES = {
            "Mortal", "Qi Condensation", "Foundation Establishment", "Core Formation", "Nascent Soul", "Soul Transformation", "Ascension"
    };
    private static final String[] BODY_NAMES = {
            "Mortal Body", "Skin Tempering", "Bone Forging", "Marrow Washing", "Dharma Body", "Saint Body", "Ascension"
    };

    private Realms() {
    }

    /** Realm 0–6 for a root level 0–60: every 10 levels are a realm. */
    public static int realm(int rootLevel) {
        if (rootLevel <= 0) return 0;
        return (Math.min(MAX_LEVEL, rootLevel) - 1) / 10 + 1;
    }

    /** A layer's stage within its realm: layers 1–3 Early, 4–6 Mid, 7–9 Late, 10 Peak. */
    public static String stageWord(int rootLevel) {
        int layer = (Math.max(1, Math.min(MAX_LEVEL, rootLevel)) - 1) % 10 + 1;
        return layer <= 3 ? "Early" : layer <= 6 ? "Mid" : layer <= 9 ? "Late" : "Peak";
    }

    /**
     * How another's cultivation reads, without its exact layer: "Late Stage Qi Condensation" (Body: "Mid Stage Bone
     * Forging"); "Mortal" at level 0. The player sees others only this way.
     */
    public static String stage(String root, int rootLevel) {
        if (rootLevel <= 0) return BODY.equals(root) ? BODY_NAMES[0] : QI_NAMES[0];
        int realm = realm(rootLevel);
        if (realm >= 6) return BODY.equals(root) ? BODY_NAMES[6] : QI_NAMES[6];
        return stageWord(rootLevel) + " Stage " + (BODY.equals(root) ? BODY_NAMES[realm] : QI_NAMES[realm]);
    }

    /** {@link #stage(String, int)} on the Qi names, which NPCs and beasts are read by. */
    public static String stage(int rootLevel) {
        return stage(QI, rootLevel);
    }

    /** A level range as stages: "Early–Mid Stage Qi Condensation", or "Late Stage Qi Condensation – Early Stage Foundation Establishment". */
    public static String stageRange(int lo, int hi) {
        if (stage(lo).equals(stage(hi))) return stage(lo);
        if (realm(lo) == realm(hi) && realm(lo) < 6) return stageWord(lo) + "–" + stageWord(hi) + " Stage " + QI_NAMES[realm(lo)];
        return stage(lo) + " – " + stage(hi);
    }

    /** Branch points a root has given: 1 per layer, +5 per major breakthrough. */
    public static int branchPoints(int rootLevel) {
        if (rootLevel <= 0) return 0;
        return Math.min(MAX_LEVEL, rootLevel) + 5 * (realm(rootLevel) - 1);
    }

    /** Stat points grow by this factor per layer (02-stats.md v0.4). */
    public static final double GROWTH = Double.parseDouble(System.getProperty("xianxia.growth", "1.15"));
    /** Points of the first layer. */
    public static final double FIRST_LAYER_POINTS = 7;

    /** Whether a layer is the first of a new realm (11, 21 … 51): its points are doubled. */
    public static boolean breakthroughLayer(int layer) {
        return layer > 10 && (layer - 1) % 10 == 0;
    }

    /** Stat points one layer gives: 7 × 1.15^(layer − 1), doubled on a breakthrough layer. */
    public static double statPoints(int layer) {
        if (layer <= 0) return 0;
        double points = FIRST_LAYER_POINTS * Math.pow(GROWTH, layer - 1);
        return breakthroughLayer(layer) ? points * 2 : points;
    }

    /** Stat points a root has given up to its level. */
    public static double totalStatPoints(int rootLevel) {
        double total = 0;
        for (int layer = 1; layer <= Math.min(MAX_LEVEL, rootLevel); layer++) total += statPoints(layer);
        return total;
    }

    /** Dao Heart from a root's major breakthroughs: each gives that layer's free points ÷ 3 (02-stats.md). */
    public static double breakthroughDaoHeart(int rootLevel) {
        double total = 0;
        for (int layer = 11; layer <= Math.min(MAX_LEVEL, rootLevel); layer += 10) total += statPoints(layer) * 3 / 7 / 3;
        return total;
    }

    /** Major breakthroughs a root has passed (into realms 2–6). */
    public static int breakthroughs(int rootLevel) {
        return Math.max(0, realm(rootLevel) - 1);
    }

    /** Skill slots by highest realm: 4 in realm 1, +1 per realm, 8 from realm 5. */
    public static int skillSlots(int highestRealm) {
        return Math.max(4, Math.min(8, 3 + highestRealm));
    }

    public static String qiName(int realm) {
        return QI_NAMES[Math.max(0, Math.min(6, realm))];
    }

    public static String bodyName(int realm) {
        return BODY_NAMES[Math.max(0, Math.min(6, realm))];
    }

    /** "Core Formation · Skin Tempering", the higher realm first; a Mortal side isn't shown. */
    public static String display(int qiLevel, int bodyLevel) {
        int qi = realm(qiLevel);
        int body = realm(bodyLevel);
        if (body == 0) return qiName(qi);
        if (qi == 0) return bodyName(body);
        return qi >= body ? qiName(qi) + " · " + bodyName(body) : bodyName(body) + " · " + qiName(qi);
    }
}
