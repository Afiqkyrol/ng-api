package com.cerouno.mythrift.games.xianxia.grid.legacy.model;

/** Which value a branch attacks with (docs/games/xianxia/04-skills.md, "Attack value per branch"). */
public enum AttackType {
    /** Physique × 3. Against physical defense. */
    PHYSICAL(Defense.PHYSICAL),
    /** (Physique + Essence) × 1.5. Sword skills; against physical defense. */
    SWORD_QI(Defense.PHYSICAL),
    /** Essence × 3. Against spell defense. */
    SPELL(Defense.SPELL),
    /** Divine Sense × 3. Against soul defense. */
    SOUL(Defense.SOUL),
    /** Physique × 3. Against physical defense. */
    IMPACT(Defense.PHYSICAL),
    /** Comprehension × 3. Against spell defense. */
    CRAFT(Defense.SPELL);

    public enum Defense { PHYSICAL, SPELL, SOUL }

    private final Defense defense;

    AttackType(Defense defense) {
        this.defense = defense;
    }

    public Defense defense() {
        return defense;
    }

    public boolean usesPhysicalDefense() {
        return defense == Defense.PHYSICAL;
    }
}
