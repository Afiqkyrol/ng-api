package com.cerouno.mythrift.games.xianxia.battle.engine;

/** Decides a fighter's actions: the player, a simulation AI, an enemy script. */
public interface Controller {

    /** The next action this turn, or {@link Action#end()} (or null) to end the turn. */
    Action next(Battle battle, Fighter me);

    /** Called at the end of each turn, for the AP the fighter kept. */
    default ReactionPlan reactionPlan(Battle battle, Fighter me) {
        return ReactionPlan.DEFAULT;
    }
}
