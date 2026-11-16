package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

/** Who an effect applies to. */
public enum Target {
    /** The enemy chosen for the skill. */
    TARGET,
    ALL_ENEMIES,
    /** A new random enemy for every hit. */
    RANDOM_ENEMIES,
    /** One random enemy. */
    RANDOM_ENEMY,
    SELF,
    /** The ally chosen for the skill (yourself included). */
    ALLY,
    ALL_ALLIES
}
