package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.List;

/** How a fight ended, with the full round-by-round log. */
public record BattleResult(Battle.Outcome outcome, int rounds, List<String> log, List<Fighter> fighters) {
}
