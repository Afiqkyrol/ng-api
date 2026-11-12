package com.cerouno.mythrift.games.xianxia.battle.model;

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

    /** Branch points a root has given: 1 per layer, +5 per major breakthrough. */
    public static int branchPoints(int rootLevel) {
        if (rootLevel <= 0) return 0;
        return Math.min(MAX_LEVEL, rootLevel) + 5 * (realm(rootLevel) - 1);
    }

    /** Free stat points a root has given: each layer gives its realm number. */
    public static int freeStatPoints(int rootLevel) {
        int total = 0;
        for (int layer = 1; layer <= Math.min(MAX_LEVEL, rootLevel); layer++) total += realm(layer);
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
