package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.List;

/**
 * What a fighter does with the AP it kept, set at the end of its turn (docs/games/xianxia/05-combat.md, "Reaction
 * plan"). For each incoming hit the engine uses the first rule that fits while there's AP for it.
 */
public record ReactionPlan(List<Rule> rules) {

    public enum Reaction { BLOCK, DODGE, COUNTER, INTERRUPT }

    public enum When {
        ANY,
        /** Not an area attack. */
        SINGLE_TARGET,
        MELEE,
        /** An enemy starts charging a skill (only for INTERRUPT). */
        CHARGED
    }

    /** @param once used at most once until your next turn */
    public record Rule(Reaction reaction, When when, boolean once) {
    }

    public static final ReactionPlan NONE = new ReactionPlan(List.of());

    /** Dodge the first single-target attack, block the rest. */
    public static final ReactionPlan DEFAULT = new ReactionPlan(List.of(
            new Rule(Reaction.DODGE, When.SINGLE_TARGET, true),
            new Rule(Reaction.BLOCK, When.ANY, false)));

    public ReactionPlan {
        rules = List.copyOf(rules);
    }

    public static ReactionPlan of(Rule... rules) {
        return new ReactionPlan(List.of(rules));
    }
}
