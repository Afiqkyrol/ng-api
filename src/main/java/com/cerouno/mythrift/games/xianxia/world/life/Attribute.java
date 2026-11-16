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
}
