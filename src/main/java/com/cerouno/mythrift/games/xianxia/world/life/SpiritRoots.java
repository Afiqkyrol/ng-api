package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.common.Rng;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What spirit roots do besides the speed of Qi cultivation (08-origins-and-roots.md, Affinity; user, 18 November 2026):
 * they never forbid an art, they favour one. An art your roots favour hits harder; each element also helps a part of a
 * cultivator's life (alchemy, refining, foraging, a vein's yield, healing). NPCs and nameless cultivators have roots by
 * the same rules, rolled from who they are.
 */
public final class SpiritRoots {

    private SpiritRoots() {
    }

    /** Damage with an art one of your roots favours; a rare or heavenly root gives more. */
    public static final double AFFINITY = 0.15;
    public static final double RARE_AFFINITY = 0.20;

    /** The roots that favour each art. Metal, Wood and Earth stand in on today's arts until their own arts exist. */
    static final Map<String, Set<Element>> FAVOURED = Map.of(
            "thunder", EnumSet.of(Element.LIGHTNING),
            "fire", EnumSet.of(Element.FIRE),
            "water", EnumSet.of(Element.WATER),
            "ice", EnumSet.of(Element.ICE),
            "sword", EnumSet.of(Element.METAL),
            "saber", EnumSet.of(Element.METAL),
            "spear", EnumSet.of(Element.METAL),
            "iron", EnumSet.of(Element.EARTH),
            "corpse", EnumSet.of(Element.DARK),
            "shadow", EnumSet.of(Element.WIND, Element.DARK));

    public static boolean rare(Element e) {
        return e == Element.LIGHTNING || e == Element.ICE || e == Element.WIND || e == Element.LIGHT || e == Element.DARK;
    }

    /** The extra damage an art gets from these roots (0 when none favours it). */
    public static double affinity(Collection<Element> roots, String art) {
        Set<Element> fav = FAVOURED.get(art);
        if (fav == null || roots == null) return 0;
        double best = 0;
        for (Element e : roots) if (fav.contains(e)) best = Math.max(best, rare(e) ? RARE_AFFINITY : AFFINITY);
        return best;
    }

    /** Each art's affinity, for the arts a fighter fights with. */
    public static Map<String, Double> bonuses(Collection<Element> roots, Collection<String> arts) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String art : arts) {
            double a = affinity(roots, art);
            if (a > 0) out.put(art, a);
        }
        return out;
    }

    /** The roots that favour an art, by name ("Metal"), for the screens. */
    public static List<Element> favouring(String art) {
        Set<Element> fav = FAVOURED.get(art);
        return fav == null ? List.of() : List.copyOf(fav);
    }

    // ---- The life bonuses ----

    /** Wood: healing you receive. */
    public static double healTaken(Collection<Element> roots) {
        return roots != null && roots.contains(Element.WOOD) ? 1.15 : 1;
    }

    /** Water: an injury lasts this share of its days. */
    public static double injuryDays(Collection<Element> roots) {
        return roots != null && roots.contains(Element.WATER) ? 0.75 : 1;
    }

    /** Earth: a spirit vein's (and a mine's) yield. */
    public static double mineYield(Collection<Element> roots) {
        return roots != null && roots.contains(Element.EARTH) ? 1.2 : 1;
    }

    /** Fire for alchemy, Metal for artifact refining: points on the quality roll. */
    public static int craftScore(Collection<Element> roots, String job) {
        if (roots == null || job == null) return 0;
        if (job.contains("alchemy") && roots.contains(Element.FIRE)) return 10;
        if (job.contains("craft") && roots.contains(Element.METAL)) return 10;
        return 0;
    }

    /** Wood: one more of each find when foraging. */
    public static boolean forager(Collection<Element> roots) {
        return roots != null && roots.contains(Element.WOOD);
    }

    // ---- Everyone else's roots ----

    private static final Element[] COMMON = {Element.METAL, Element.WOOD, Element.WATER, Element.FIRE, Element.EARTH};
    private static final Element[] RARE = {Element.LIGHTNING, Element.ICE, Element.WIND};
    private static final Element[] HEAVENLY = {Element.LIGHT, Element.DARK};

    /**
     * An NPC's or a nameless cultivator's roots: rolled as a player's are at birth (1 root 3%, 2 12%, 3 30%, 4–5 45%,
     * none 10%; common elements 85%, rare 13%, heavenly 2%), from its name and art, so the same person always has the
     * same roots. Half the time one of them favours its art: people tend to cultivate what suits them.
     */
    public static List<Element> rollFor(String name, String art) {
        Rng rng = new Rng((name == null ? 0 : name.hashCode()) * 31L + (art == null ? 0 : art.hashCode()));
        int r = rng.nextInt(100);
        int count = r < 3 ? 1 : r < 15 ? 2 : r < 45 ? 3 : r < 90 ? 4 + rng.nextInt(2) : 0;
        List<Element> roots = new ArrayList<>();
        while (roots.size() < count) {
            int k = rng.nextInt(100);
            Element[] pool = k < 85 ? COMMON : k < 98 ? RARE : HEAVENLY;
            Element e = pool[rng.nextInt(pool.length)];
            if (!roots.contains(e)) roots.add(e);
        }
        List<Element> fav = favouring(art);
        if (count > 0 && !fav.isEmpty() && rng.chance(0.5) && roots.stream().noneMatch(fav::contains)) {
            roots.set(0, fav.get(rng.nextInt(fav.size())));
        }
        return roots;
    }
}
