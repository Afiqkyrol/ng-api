package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

/**
 * Attack tags that limit reactions (docs/games/xianxia/05-combat.md, "Attack tags"). Heavy (4+ AP) and Area (hits all
 * enemies) are worked out from the skill, so they aren't listed. A skill with neither MELEE nor RANGED is melee when
 * its attack value is Physical or Impact, and ranged otherwise.
 */
public enum Tag {
    MELEE, RANGED, UNBLOCKABLE, SURE_HIT
}
