package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

/** What a timed modifier changes. Values are fractions: 0.3 is +30%, -0.3 is −30%. */
public enum ModStat {
    /** Added to the damage-dealt multiplier. */
    DAMAGE_DEALT,
    /** Added to the damage-dealt multiplier, for skills of the modifier's element only. */
    ELEMENT_DAMAGE,
    /** Multiplies damage taken by (1 + value). */
    DAMAGE_TAKEN,
    /** Multiplies physical and impact damage taken by (1 + value). */
    PHYSICAL_TAKEN,
    DODGE,
    BLOCK,
    /** Multiplies both defenses by (1 + value). */
    DEFENSE,
    /** Raises max HP (and current HP) by this fraction for the rest of the fight. */
    MAX_HP,
    /** Extra AP at the start of each of your turns. */
    AP_BONUS
}
