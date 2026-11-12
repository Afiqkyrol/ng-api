package com.cerouno.mythrift.games.xianxia.battle.content;

/** Branch resources that skills build up and spend. */
public enum Resource {
    /** Sword Intent: max 3, 5 from Sword Lv 40. Only after Sword Lv 10 (the perk). */
    INTENT,
    /** Ghost souls: max 5. +1 whenever any non-summon fighter dies. */
    SOULS,
    /** Fist combo: +1 per Fist skill this turn, +10% damage each; resets every turn. */
    COMBO
}
