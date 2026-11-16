package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

/**
 * Statuses (docs/games/xianxia/04-skills.md, "Status effects"). Paralyze, Stun and Knockdown aren't kept on the fighter:
 * they become AP lost at the start of its next turn.
 */
public enum StatusType {
    // Damage over time.
    BURN(Kind.DOT, 5),
    BLEED(Kind.DOT, 5),
    // Control: resisted with Divine Sense, weaker each time it's reapplied in a fight.
    PARALYZE(Kind.CONTROL, 1),
    STUN(Kind.CONTROL, 1),
    KNOCKDOWN(Kind.CONTROL, 1),
    SEALED(Kind.CONTROL, 1),
    /** Water: −1 AP next turn. */
    SLOW(Kind.CONTROL, 1),
    // Debuffs and marks.
    WEAKEN,
    ARMOR_BREAK,
    MARK,
    STATIC,
    /** Water: −20% control resistance; Lightning on it triggers Shock, Fire removes it. */
    WET(Kind.OTHER, 1, 2),
    /** Wood: can't dodge or flee; Fire on it triggers Wildfire. */
    ENTANGLED(Kind.OTHER, 1, 2),
    // Self statuses.
    TAUNT,
    UNTARGETABLE,
    UNTARGETABLE_MELEE,
    NO_ATTACK,
    ACT_FIRST,
    REVIVE,
    SURVIVE,
    DAMAGE_IMMUNE,
    CONTROL_IMMUNE,
    STUN_IMMUNE,
    AP_LOSS_IMMUNE,
    SOUL_LINK,
    IRON_COUNTER,
    DEFLECT,
    BERSERK_HEART,
    /** Blood skills cost no HP (Asura Rampage). */
    HP_FREE,
    SWORD_DOMAIN;

    public enum Kind { DOT, CONTROL, OTHER }

    private final Kind kind;
    private final int maxStacks;
    private final int defaultRounds;

    StatusType() {
        this(Kind.OTHER, 1);
    }

    StatusType(Kind kind, int maxStacks) {
        this(kind, maxStacks, 0);
    }

    StatusType(Kind kind, int maxStacks, int defaultRounds) {
        this.kind = kind;
        this.maxStacks = maxStacks;
        this.defaultRounds = defaultRounds;
    }

    /** How long the status lasts when a skill doesn't say (0: until removed). */
    public int defaultRounds() {
        return defaultRounds;
    }

    public boolean dot() {
        return kind == Kind.DOT;
    }

    public boolean control() {
        return kind == Kind.CONTROL;
    }

    /** Control that turns into lost AP instead of staying on the fighter. */
    public boolean costsAp() {
        return this == PARALYZE || this == STUN || this == KNOCKDOWN || this == SLOW;
    }

    public int maxStacks() {
        return maxStacks;
    }
}
