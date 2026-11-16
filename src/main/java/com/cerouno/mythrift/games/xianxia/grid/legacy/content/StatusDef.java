package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import java.util.List;

/**
 * A status written as data (statuses.json, 04-skills.md, "Statuses as data"): what it changes on whoever carries it,
 * what it does each turn, what it blocks, how it stacks and how long it lasts. A skill puts one on with the
 * {@code condition} effect; reactions (reactions.json) fire when statuses and hits meet. Adding a status is a line of
 * data, not code, as long as it's built from these parts.
 *
 * @param kind      BUFF and DEBUFF change numbers; DOT also hurts each turn and is cleansed like Burn; CONTROL is
 *                  resisted with control resistance (and Divine Sense), weaker each time, and blocked by control immunity
 * @param maxStacks how many times it stacks (1: it doesn't)
 * @param rounds    how long it lasts by default, in the carrier's turns
 * @param mods      per stack: timed modifiers while it lasts (DEFENSE +0.3, DAMAGE_DEALT −0.2…)
 * @param tick      per stack, at the start of the carrier's turn: damage and healing as fractions of max HP
 * @param apLoss    AP the carrier loses on its next turn when it lands (control)
 * @param skipTurn  the carrier does nothing while it lasts (sleep)
 * @param breakOnHit any damage ends it (sleep)
 * @param flags     engine statuses it grants while it lasts: DAMAGE_IMMUNE, CONTROL_IMMUNE, STUN_IMMUNE, AP_LOSS_IMMUNE,
 *                  UNTARGETABLE, UNTARGETABLE_MELEE, TAUNT, NO_ATTACK, ACT_FIRST
 * @param hpOnApply when it lands, HP drops to this share of max HP (0: to 1 HP); null: no change
 * @param hpOnEnd   when it ends, HP drops to this share (0: to 1 HP); null: no change
 * @param about     one line for the player
 */
public record StatusDef(String id, String name, Kind kind, int maxStacks, int rounds, List<Mod> mods, Tick tick, int apLoss,
                        boolean skipTurn, boolean breakOnHit, List<StatusType> flags, Double hpOnApply, Double hpOnEnd,
                        String about) {

    public enum Kind { BUFF, DEBUFF, DOT, CONTROL }

    /** Flags a status may grant: engine statuses read only as on/off, so a data status can switch them on safely. */
    public static final java.util.Set<StatusType> GRANTABLE = java.util.EnumSet.of(StatusType.DAMAGE_IMMUNE,
            StatusType.CONTROL_IMMUNE, StatusType.STUN_IMMUNE, StatusType.AP_LOSS_IMMUNE, StatusType.UNTARGETABLE,
            StatusType.UNTARGETABLE_MELEE, StatusType.TAUNT, StatusType.NO_ATTACK, StatusType.ACT_FIRST);

    public record Mod(ModStat stat, double value) {
    }

    /** Per stack, at the start of the carrier's turn: {@code damage} and {@code heal} as fractions of max HP. */
    public record Tick(double damage, double heal) {
    }

    public StatusDef {
        if (maxStacks <= 0) maxStacks = 1;
        if (rounds <= 0) rounds = 2;
        mods = mods == null ? List.of() : List.copyOf(mods);
        flags = flags == null ? List.of() : List.copyOf(flags);
    }
}
