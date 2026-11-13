package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;

import java.util.ArrayList;
import java.util.List;

/**
 * Rolls the starting options before a life (docs/games/xianxia/07-death-and-reincarnation.md, 08-origins-and-roots.md).
 * A world's first life gets the three designed starts plus one random option (28-first-hour.md).
 */
public final class StartingOptions {

    private static final List<Element> COMMON = List.of(Element.METAL, Element.WOOD, Element.WATER, Element.FIRE, Element.EARTH);
    private static final List<Element> RARE = List.of(Element.LIGHTNING, Element.ICE, Element.WIND);
    private static final List<Element> HEAVENLY = List.of(Element.LIGHT, Element.DARK);

    private StartingOptions() {
    }

    /** The first life's offer: the designed starts, then one random option. */
    public static List<StartingOption> firstLife(OriginCatalog catalog, Rng rng) {
        List<StartingOption> options = new ArrayList<>();
        for (OriginCatalog.FirstLifeStart start : catalog.firstLife()) {
            options.add(new StartingOption(start.key(), start.title(), start.line(), start.origin(), start.elements(),
                    start.constitution(), null));
        }
        options.add(random("random", catalog, rng));
        return options;
    }

    /** A later life's offer: 3 rolled options (past-life merit improves them later, milestone 8). */
    public static List<StartingOption> rolled(OriginCatalog catalog, Rng rng) {
        List<StartingOption> options = new ArrayList<>();
        for (int i = 1; i <= 3; i++) options.add(random("option_" + i, catalog, rng));
        return options;
    }

    static StartingOption random(String key, OriginCatalog catalog, Rng rng) {
        OriginCatalog.Origin origin = rng.pick(catalog.origins());
        List<Element> roots = rollRoots(rng);
        Constitution constitution = rollConstitution(rng, roots.isEmpty());
        String perk = constitution == Constitution.RARE ? Constitution.RARE_PERKS[rng.nextInt(Constitution.RARE_PERKS.length)] : null;
        return new StartingOption(key, "A life unwritten", origin.name() + ", " + RootGrade.of(roots.size()).label().toLowerCase(),
                origin.id(), roots, constitution, perk);
    }

    /** Root count by the birth chances: 1 root 3%, 2 roots 12%, 3 roots 30%, 4–5 roots 45%, none 10%. */
    static List<Element> rollRoots(Rng rng) {
        int roll = rng.nextInt(100);
        int count;
        if (roll < 3) count = 1;
        else if (roll < 15) count = 2;
        else if (roll < 45) count = 3;
        else if (roll < 90) count = 4 + rng.nextInt(2);
        else count = 0;
        List<Element> roots = new ArrayList<>();
        while (roots.size() < count) {
            int kind = rng.nextInt(100);
            List<Element> pool = kind < 85 ? COMMON : kind < 98 ? RARE : HEAVENLY;
            Element element = rng.pick(pool);
            if (!roots.contains(element)) roots.add(element);
        }
        return roots;
    }

    /** Ordinary 75%, Strong 20%, Rare 5%; with no spirit root, Strong 80%, Rare 20%. */
    static Constitution rollConstitution(Rng rng, boolean noSpiritRoot) {
        int roll = rng.nextInt(100);
        if (noSpiritRoot) return roll < 80 ? Constitution.STRONG : Constitution.RARE;
        return roll < 75 ? Constitution.ORDINARY : roll < 95 ? Constitution.STRONG : Constitution.RARE;
    }
}
