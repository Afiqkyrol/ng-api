package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.List;

/**
 * The player's controller in a fight played through the API (docs/games/xianxia/16-save-and-data.md, "Fights by replay").
 * It hands out the recorded moves in order; when they run out, it stops the battle with {@link AwaitingInput}, and
 * {@link Battle#play()} reports the fight as waiting for the player. To continue, the caller adds the player's next
 * move, rebuilds the battle from the same setup and seed, and plays it again: everything before comes out the same.
 */
public final class ReplayController implements Controller {

    /** Thrown when the recorded moves run out; caught by {@link Battle#play()}. */
    public static final class AwaitingInput extends RuntimeException {
        private final transient Fighter fighter;

        AwaitingInput(Fighter fighter) {
            super(null, null, false, false);
            this.fighter = fighter;
        }

        public Fighter fighter() {
            return fighter;
        }
    }

    private final List<Move> moves;
    private final Controller auto;
    private ReactionPlan plan;
    private int next;
    /** The turn ({@link Fighter#turns}) handed to the auto-battle AI, or 0. */
    private int autoTurn;

    /**
     * @param plan the reaction plan until a {@link Move.Type#PLAN} move changes it
     * @param auto plays a turn after a {@link Move.Type#AUTO} move
     */
    public ReplayController(List<Move> moves, ReactionPlan plan, Controller auto) {
        this.moves = List.copyOf(moves);
        this.plan = plan;
        this.auto = auto;
    }

    @Override
    public Action next(Battle battle, Fighter me) {
        if (autoTurn == me.turns) return auto.next(battle, me);
        while (true) {
            if (next >= moves.size()) throw new AwaitingInput(me);
            Move move = moves.get(next++);
            switch (move.type()) {
                case PLAN -> plan = move.plan();
                case AUTO -> {
                    autoTurn = me.turns;
                    return auto.next(battle, me);
                }
                default -> {
                    return move.toAction(battle);
                }
            }
        }
    }

    @Override
    public ReactionPlan reactionPlan(Battle battle, Fighter me) {
        return autoTurn == me.turns ? auto.reactionPlan(battle, me) : plan;
    }

    /** How many recorded moves were used: all of them, unless the fight ended first. */
    public int used() {
        return next;
    }
}
