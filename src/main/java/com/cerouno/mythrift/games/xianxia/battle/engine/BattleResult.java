package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.List;
import java.util.Map;

/**
 * How a fight ended, with the round-by-round log (empty when logging is off) and what each fighter did.
 *
 * @param usage per fighter (summons count for their owner), per skill id or action: {@code basic}, {@code guard},
 *              {@code counter}, {@code riposte}, {@code thorns}, {@code reflect}, {@code overload}, {@code burn},
 *              {@code bleed}, {@code summons}, and reactions {@code dodge tried}, {@code dodge worked},
 *              {@code block}, {@code counter reaction}, {@code interrupt}
 */
public record BattleResult(Battle.Outcome outcome, int rounds, List<String> log, List<Fighter> fighters,
                           Map<Fighter, Map<String, SkillUse>> usage) {
}
