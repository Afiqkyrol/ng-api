package com.cerouno.mythrift.games.xianxia.battle.engine;

/**
 * One recorded choice of the player in a fight, in a form that can be stored and replayed (docs/games/xianxia/16-save-and-data.md,
 * "Fights by replay"). Fighters are named by their index in {@link Battle#fighters()}, which comes out the same on every
 * replay because the fight is rebuilt from the same setup and seed.
 *
 * @param target index of the target in {@link Battle#fighters()}, or null
 * @param plan   for {@link Type#PLAN}: the reaction plan from now on
 * @param payWithHp Blood Sword: pay the Qi cost with HP (optional; false when left out)
 */
public record Move(Type type, String skill, Integer target, String subSkill, Boolean payWithHp, ReactionPlan plan) {

    public Move {
        payWithHp = Boolean.TRUE.equals(payWithHp);
    }

    public enum Type {
        SKILL, BASIC, GUARD, FLEE,
        /** Uses a fight item: {@code skill} is its carried key. */
        ITEM,
        /** Ends the turn; the AP left is kept for reactions. */
        END,
        /** Sets the reaction plan used from the end of this turn on. Doesn't use the turn. */
        PLAN,
        /** The rest of this turn, and its reaction plan, are played by the auto-battle AI (25-player-choices.md). */
        AUTO
    }

    public static Move skill(String skill, int target) {
        return new Move(Type.SKILL, skill, target, null, false, null);
    }

    public static Move basic(int target) {
        return new Move(Type.BASIC, null, target, null, false, null);
    }

    public static Move guard() {
        return new Move(Type.GUARD, null, null, null, false, null);
    }

    public static Move flee() {
        return new Move(Type.FLEE, null, null, null, false, null);
    }

    public static Move item(String key, Integer target) {
        return new Move(Type.ITEM, key, target, null, false, null);
    }

    public static Move end() {
        return new Move(Type.END, null, null, null, false, null);
    }

    public static Move plan(ReactionPlan plan) {
        return new Move(Type.PLAN, null, null, null, false, plan);
    }

    public static Move auto() {
        return new Move(Type.AUTO, null, null, null, false, null);
    }

    /** The move for an action taken in this battle (null or END → {@link #end()}). */
    public static Move of(Battle battle, Action action) {
        if (action == null) return end();
        Integer target = action.target() == null ? null : battle.fighters().indexOf(action.target());
        return switch (action.kind()) {
            case SKILL -> new Move(Type.SKILL, action.skill(), target, action.subSkill(), action.payWithHp(), null);
            case BASIC -> basic(target);
            case GUARD -> guard();
            case FLEE -> flee();
            case END -> end();
            case ITEM -> item(action.skill(), target);
        };
    }

    /** The engine action for this move, for {@link Type#SKILL}, BASIC, GUARD, FLEE and END. */
    public Action toAction(Battle battle) {
        Fighter t = target == null || target < 0 || target >= battle.fighters().size() ? null : battle.fighters().get(target);
        return switch (type) {
            case SKILL -> new Action(Action.Kind.SKILL, skill, t, subSkill, payWithHp);
            case BASIC -> Action.basic(t);
            case GUARD -> Action.guard();
            case FLEE -> Action.flee();
            case END -> Action.end();
            case ITEM -> Action.item(skill, t);
            case PLAN, AUTO -> throw new IllegalStateException(type + " is not an action");
        };
    }
}
