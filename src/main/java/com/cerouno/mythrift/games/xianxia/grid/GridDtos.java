package com.cerouno.mythrift.games.xianxia.grid;

import java.util.List;
import java.util.Map;

/** What the grid simulator's endpoints take and return (/xianxia/grid). */
public final class GridDtos {

    private GridDtos() {
    }

    public record NewRequest(Integer qi, Integer body, Integer water, Integer spear, Integer lightning, String weapon,
                             List<String> allies, List<String> enemies, Integer enemyLevel, Long seed, Integer obstacles) {
    }

    /** @param type MOVE, SKILL or END_TURN; x and y the tile; skill the skill id for SKILL */
    public record ActRequest(String type, Integer x, Integer y, String skill) {
    }

    public record XY(int x, int y) {
        static XY of(Pos p) {
            return new XY(p.x(), p.y());
        }
    }

    public record TileView(int x, int y, String obstacle, String ground, int groundRounds, boolean charged, String cloud,
                           int cloudRounds, boolean cloudCharged) {
    }

    /** A fighter; one the player's side can't see has no x and y, only where it was last seen. */
    public record FighterView(int id, String name, int side, Integer x, Integer y, boolean visible, Integer lastX, Integer lastY,
                              int hp, int maxHp, int barrier, int maxBarrier, int ap, int apPerTurn, int reactionAp,
                              Map<String, Integer> statuses, String weapon, Map<String, Integer> arts, boolean player,
                              boolean current, String ai) {
    }

    public record SkillView(String id, String name, int ap, int cooldown, int cooldownLeft, String target, int minRange,
                            int maxRange, int bandMin, int bandMax, boolean projectile, String about, String blocked) {
    }

    public record GridView(int round, Integer winner, int currentId, boolean playerTurn, List<Integer> order,
                           List<TileView> tiles, List<FighterView> fighters, List<SkillView> skills, List<String> log,
                           Options options, List<GridFight.Event> events, List<ReachTile> reach) {
    }

    /** A tile you can walk to this turn, and the AP it costs. */
    public record ReachTile(int x, int y, int cost) {
    }

    public record Options(List<String> enemies, List<String> allies, List<String> weapons) {
    }

    /** A hover preview: a move's path and cost, or a skill's area, hit chance, damage and where a miss could land. */
    public record Preview(String blocked, List<XY> path, Integer cost, Double hitChance, List<XY> area, List<XY> stray,
                          Integer damage) {
    }
}
