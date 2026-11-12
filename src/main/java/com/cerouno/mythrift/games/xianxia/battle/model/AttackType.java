package com.cerouno.mythrift.games.xianxia.battle.model;

/** Which stat a branch attacks with (docs/games/xianxia/04-skills.md, "Attack value per branch"). */
public enum AttackType {
    /** Strength × 3. Against physical defense. */
    PHYSICAL,
    /** Essence × 3. Against spell defense. */
    SPELL,
    /** Sense × 3. Against spell defense. */
    SOUL,
    /** Body × 3. Against physical defense. */
    IMPACT,
    /** Comprehension × 3. Against spell defense. */
    CRAFT;

    public boolean usesPhysicalDefense() {
        return this == PHYSICAL || this == IMPACT;
    }
}
