package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.EnumMap;
import java.util.Map;

/**
 * A character to put in a fight: its kit (the art), its level (the art and its root at the same level), which root,
 * how free points are split, and its gear: one weapon and one armour piece of its realm's tier at Mid grade
 * (09-items-and-equipment.md).
 *
 * @param weights  how free points are split (any scale; normalised)
 * @param armour   HEAVY (75% physical / 25% spell), LIGHT (50/50) or ROBE (25/75)
 * @param weapon   SPEAR (75% piercing, x0.9 attack), BLADE (no piercing), SABER (no piercing, x1.1 attack) or FOCUS (adds to spell attack)
 * @param hpMult   a boss's extra HP (1 for everyone else)
 */
public record Build(String name, String kit, int level, boolean qiRoot, Map<Attr, Double> weights, String armour,
                    String weapon, double hpMult) {

    /** Mid-grade weapon or focus attack, and armour total, by tier 1-6. */
    static final double[] WEAPON = {8, 40, 160, 660, 2700, 11000};
    /** A saber: a heavier blade, more attack and no piercing. */
    static final double SABER_ATK = Double.parseDouble(System.getProperty("saber.weapon", "1.1"));
    static final double[] ARMOUR = {40, 200, 840, 3400, 14000, 57000};

    public static Map<Attr, Double> split(Object... pairs) {
        Map<Attr, Double> m = new EnumMap<>(Attr.class);
        for (int i = 0; i < pairs.length; i += 2) m.put((Attr) pairs[i], ((Number) pairs[i + 1]).doubleValue());
        return m;
    }

    public int realm() {
        return Math.max(1, Math.min(6, (level + 9) / 10));
    }

    /** Free points from layer L: 1.15^(L-1) (02-stats.md, Gaining attributes). */
    static double layerPoints(int layer) {
        return Math.pow(1.15, layer - 1);
    }

    /** The derived numbers: attributes, HP, armour, attack, crit, shares, initiative. */
    public Profile profile() {
        double free = 10;
        for (int l = 1; l <= level; l++) free += layerPoints(l);
        double root = 0;
        for (int l = 1; l <= level; l++) root += layerPoints(l);
        for (int l = 11; l <= level; l += 10) root += 4 * layerPoints(l);
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        Map<Attr, Double> a = new EnumMap<>(Attr.class);
        for (Attr attr : Attr.values()) a.put(attr, free * weights.getOrDefault(attr, 0.0) / total);
        a.merge(Attr.VITALITY, root / 2, Double::sum);
        if (qiRoot) {
            a.merge(Attr.DIVINE_SENSE, root / 4, Double::sum);
            a.merge(Attr.ESSENCE, root / 4, Double::sum);
        } else {
            a.merge(Attr.PHYSIQUE, root / 4, Double::sum);
            a.merge(Attr.STRENGTH, root / 4, Double::sum);
        }
        int tier = realm() - 1;
        double armourTotal = ARMOUR[tier];
        double physShare = switch (armour) {
            case "HEAVY" -> 0.75;
            case "ROBE" -> 0.25;
            default -> 0.5;
        };
        boolean spear = weapon.equals("SPEAR");
        boolean dagger = weapon.equals("DAGGER");
        boolean focus = weapon.equals("FOCUS");
        boolean saber = weapon.equals("SABER");
        double sum = a.values().stream().mapToDouble(Double::doubleValue).sum();
        double maxHp = (20 + a.get(Attr.VITALITY) * 20) * hpMult;
        double pa = a.get(Attr.PHYSIQUE) * 12 + armourTotal * physShare;
        double sa = a.get(Attr.DIVINE_SENSE) * 12 + armourTotal * (1 - physShare);
        double physAtk = (a.get(Attr.STRENGTH) + (focus ? 0 : WEAPON[tier])) * (spear ? 0.9 : dagger ? 0.7 : saber ? SABER_ATK : 1);
        double spellAtk = a.get(Attr.ESSENCE) + (focus ? WEAPON[tier] : 0);
        double agiShare = a.get(Attr.AGILITY) / sum;
        double compShare = a.get(Attr.COMPREHENSION) / sum;
        return new Profile(a, maxHp, pa, sa, physAtk, spellAtk, spear ? 0.75 : dagger ? 1.0 : 0, Math.min(0.5, 0.05 + agiShare * 0.5),
                1.5 + compShare, agiShare, compShare, level * (1 + agiShare));
    }
}
