package com.cerouno.mythrift.games.xianxia.battle.content;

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
    // Debuffs and marks.
    WEAKEN,
    ARMOR_BREAK,
    MARK,
    STATIC,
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

    StatusType() {
        this(Kind.OTHER, 1);
    }

    StatusType(Kind kind, int maxStacks) {
        this.kind = kind;
        this.maxStacks = maxStacks;
    }

    public boolean dot() {
        return kind == Kind.DOT;
    }

    public boolean control() {
        return kind == Kind.CONTROL;
    }

    /** Control that turns into lost AP instead of staying on the fighter. */
    public boolean costsAp() {
        return this == PARALYZE || this == STUN || this == KNOCKDOWN;
    }

    public int maxStacks() {
        return maxStacks;
    }
}
