package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

/** Branch resources that skills build up and spend. */
public enum Resource {
    /** Sword Intent: max 3, 5 from Sword Lv 40. Only after Sword Lv 10 (the perk). */
    INTENT,
    /** Ghost souls: max 5. +1 whenever any non-summon fighter dies. */
    SOULS,
    /** Fist combo: +1 per Fist skill this turn, +10% damage each; resets every turn. */
    COMBO,
    /**
     * Shield Guard: max 5. +1 for each blow you block with Shield Arts, and from Raise Shield and Cover; Shield Bash and
     * Shield Charge spend it all, +15% power a point. The block is the setup, the bash the answer.
     */
    GUARD
}
