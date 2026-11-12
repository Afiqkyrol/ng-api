package com.cerouno.mythrift.games.xianxia.battle.model;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The ten elements and their matchups (docs/games/xianxia/05-combat.md, "Elements"). */
public enum Element {
    FIRE, WATER, WOOD, METAL, EARTH, LIGHTNING, ICE, WIND, LIGHT, DARK;

    public static final double COUNTERING = 1.3;
    public static final double COUNTERED = 0.75;
    public static final double SAME = 0.8;

    private static final Map<Element, Set<Element>> COUNTERS = new EnumMap<>(Element.class);

    static {
        // Five-element cycle: Wood → Earth → Water → Fire → Metal → Wood.
        counters(WOOD, EARTH);
        counters(EARTH, WATER, LIGHTNING);
        counters(WATER, FIRE);
        counters(FIRE, METAL, ICE);
        counters(METAL, WOOD);
        // Rare and heavenly elements.
        counters(LIGHTNING, WATER, METAL);
        counters(ICE, WOOD, WIND);
        counters(WIND, EARTH);
        counters(LIGHT, DARK);
        counters(DARK, LIGHT);
    }

    private static void counters(Element attacker, Element... defenders) {
        COUNTERS.computeIfAbsent(attacker, e -> EnumSet.noneOf(Element.class)).addAll(Set.of(defenders));
    }

    public boolean counters(Element other) {
        return COUNTERS.getOrDefault(this, Set.of()).contains(other);
    }

    /**
     * Damage multiplier for an attack of element {@code attack} against a defender of element {@code defender}.
     * A null attack element is neutral. Light also counters anything undead, whatever its element.
     */
    public static double multiplier(Element attack, Element defender, boolean defenderUndead) {
        if (attack == null) return 1.0;
        if (attack == LIGHT && defenderUndead) return COUNTERING;
        if (defender == null) return 1.0;
        if (attack.counters(defender)) return COUNTERING;
        if (defender.counters(attack)) return COUNTERED;
        if (attack == defender) return SAME;
        return 1.0;
    }
}
