package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle5.Attr;

/**
 * A character's attributes on the v0.5 stats (docs/games/xianxia/02-stats.md): the seven that fights read
 * ({@link Attr}), and two that only events and cultivation read: Dao Heart (the will, grown by tribulations, breakthroughs
 * and events) and Fortune (luck, hidden). Free points buy the seven, one point each; Dao Heart and Fortune can't be bought.
 */
public enum Attribute {
    VITALITY(Attr.VITALITY), PHYSIQUE(Attr.PHYSIQUE), DIVINE_SENSE(Attr.DIVINE_SENSE), STRENGTH(Attr.STRENGTH),
    ESSENCE(Attr.ESSENCE), AGILITY(Attr.AGILITY), COMPREHENSION(Attr.COMPREHENSION), DAO_HEART(null), FORTUNE(null);

    /** The fight attribute, or null for Dao Heart and Fortune. */
    public final Attr attr;

    Attribute(Attr attr) {
        this.attr = attr;
    }

    /** Free points can buy it: the seven fight attributes. */
    public boolean buyable() {
        return attr != null;
    }

    public static Attribute of(Attr attr) {
        return valueOf(attr.name());
    }

    /**
     * The old engine's stat this one stands in for, while fights still run on the old engine (stage 4 of
     * 30-engine-switch.md removes this): Vitality and Strength fold into Physique; Fortune has none.
     */
    public com.cerouno.mythrift.games.xianxia.battle.model.Stat old() {
        return switch (this) {
            case VITALITY, PHYSIQUE, STRENGTH -> com.cerouno.mythrift.games.xianxia.battle.model.Stat.PHYSIQUE;
            case DIVINE_SENSE -> com.cerouno.mythrift.games.xianxia.battle.model.Stat.DIVINE_SENSE;
            case ESSENCE -> com.cerouno.mythrift.games.xianxia.battle.model.Stat.ESSENCE;
            case AGILITY -> com.cerouno.mythrift.games.xianxia.battle.model.Stat.AGILITY;
            case COMPREHENSION -> com.cerouno.mythrift.games.xianxia.battle.model.Stat.COMPREHENSION;
            case DAO_HEART -> com.cerouno.mythrift.games.xianxia.battle.model.Stat.DAO_HEART;
            case FORTUNE -> null;
        };
    }

    /** A map of these as the old engine's stats (summed where several fold into one), for the old fight code. */
    public static java.util.Map<com.cerouno.mythrift.games.xianxia.battle.model.Stat, Integer> toOld(java.util.Map<Attribute, Integer> map) {
        if (map == null) return null;
        java.util.Map<com.cerouno.mythrift.games.xianxia.battle.model.Stat, Integer> out =
                new java.util.EnumMap<>(com.cerouno.mythrift.games.xianxia.battle.model.Stat.class);
        map.forEach((a, n) -> {
            if (a.old() != null && n != null) out.merge(a.old(), n, Integer::sum);
        });
        return out;
    }
}
