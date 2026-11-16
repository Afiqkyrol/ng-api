package com.cerouno.mythrift.games.xianxia.grid.legacy.model;

/** The six character stats (docs/games/xianxia/02-stats.md). Fortune is hidden and not used in combat. */
public enum Stat {
    PHYSIQUE, ESSENCE, DIVINE_SENSE, AGILITY, COMPREHENSION, DAO_HEART;

    /** Free stat points can't buy Dao Heart: it comes from will branches and events. */
    public boolean buyable() {
        return this != DAO_HEART;
    }

    /** Free stat points per point of this stat: Comprehension costs 2. */
    public int cost() {
        return this == COMPREHENSION ? 2 : 1;
    }
}
