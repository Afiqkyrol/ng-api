package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle.model.Element;

import java.util.List;

/**
 * One of the starting options shown before a life begins (docs/games/xianxia/07-death-and-reincarnation.md).
 *
 * @param key           a stable id within the offer ("hard_road", "random")
 * @param title         a short heading for the card
 * @param line          one line of what the life will feel like
 * @param spiritRoots   the root elements; empty means no spirit root
 * @param perk          a Rare constitution's perk, or null
 */
public record StartingOption(String key, String title, String line, String origin, List<Element> spiritRoots,
                             Constitution constitution, String perk) {

    public StartingOption {
        spiritRoots = List.copyOf(spiritRoots);
    }

    public RootGrade rootGrade() {
        return RootGrade.of(spiritRoots.size());
    }
}
