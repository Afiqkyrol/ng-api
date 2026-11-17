package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Element;

import java.util.List;

/**
 * One of the starting options shown before a life begins (docs/games/xianxia/07-death-and-reincarnation.md).
 *
 * @param key           a stable id within the offer ("hard_road", "random")
 * @param title         a short heading for the card
 * @param line          one line of what the life will feel like
 * @param spiritRoots   the root elements; empty means no spirit root
 * @param perk          a Rare constitution's perk, or null
 * @param chooseRoots   the player chooses which elements its roots are (as many as it has, common elements only): the
 *                      first life's designed starts (user, 18 November 2026); a rolled life's roots are the Wheel's
 */
public record StartingOption(String key, String title, String line, String origin, List<Element> spiritRoots,
                             Constitution constitution, String perk, boolean chooseRoots) {

    public StartingOption {
        spiritRoots = List.copyOf(spiritRoots);
    }

    public StartingOption(String key, String title, String line, String origin, List<Element> spiritRoots,
                          Constitution constitution, String perk) {
        this(key, title, line, origin, spiritRoots, constitution, perk, false);
    }

    /** The elements a player may choose roots from. */
    public static final List<Element> CHOOSABLE = List.of(Element.METAL, Element.WOOD, Element.WATER, Element.FIRE, Element.EARTH);

    public RootGrade rootGrade() {
        return RootGrade.of(spiritRoots.size());
    }
}
