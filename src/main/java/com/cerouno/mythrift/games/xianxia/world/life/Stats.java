package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle5.Attr;

import java.util.EnumMap;
import java.util.Map;

/**
 * A character's attributes now, rounded (02-stats.md v0.5): the seven fight attributes, Dao Heart and Fortune.
 * Event checks and the heart demon read a share of {@link #checkTotal()}: every attribute but Vitality, plus Dao Heart.
 * Vitality is left out because half of every root's bonus goes to it, so it would drown every other share.
 */
public record Stats(Map<Attribute, Integer> values) {

    public Stats {
        Map<Attribute, Integer> m = new EnumMap<>(Attribute.class);
        for (Attribute a : Attribute.values()) m.put(a, Math.max(0, values == null ? 0 : values.getOrDefault(a, 0)));
        values = java.util.Collections.unmodifiableMap(m);
    }

    public int get(Attribute a) {
        return values.get(a);
    }

    public int vitality() {
        return get(Attribute.VITALITY);
    }

    public int physique() {
        return get(Attribute.PHYSIQUE);
    }

    public int divineSense() {
        return get(Attribute.DIVINE_SENSE);
    }

    public int strength() {
        return get(Attribute.STRENGTH);
    }

    public int essence() {
        return get(Attribute.ESSENCE);
    }

    public int agility() {
        return get(Attribute.AGILITY);
    }

    public int comprehension() {
        return get(Attribute.COMPREHENSION);
    }

    public int daoHeart() {
        return get(Attribute.DAO_HEART);
    }

    public int fortune() {
        return get(Attribute.FORTUNE);
    }

    /** What event checks and the heart demon divide by: every attribute but Vitality, and Dao Heart (not Fortune). */
    public double checkTotal() {
        int t = 0;
        for (Attribute a : Attribute.values()) if (a != Attribute.VITALITY && a != Attribute.FORTUNE) t += get(a);
        return Math.max(1, t);
    }

    /** The seven fight attributes, for {@code battle5.Gear.profile}. */
    public Map<Attr, Double> fight() {
        Map<Attr, Double> out = new EnumMap<>(Attr.class);
        for (Attribute a : Attribute.values()) if (a.attr != null) out.put(a.attr, (double) get(a));
        return out;
    }
}
