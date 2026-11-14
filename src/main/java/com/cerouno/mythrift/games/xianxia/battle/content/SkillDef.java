package com.cerouno.mythrift.games.xianxia.battle.content;

import java.util.List;
import java.util.Set;

/**
 * A skill (docs/games/xianxia/04-skills.md).
 *
 * @param branch  the branch or hybrid it belongs to
 * @param level   branch (or hybrid) level that unlocks it
 * @param fork    for capstones, the Fork 1 choice ("A" or "B") it needs
 * @param type    A attack, D defense, M mobility, U utility
 * @param apAll   uses all remaining AP, at least {@code ap}
 * @param qi      Qi cost as a fraction of max Qi
 * @param hp      HP cost as a fraction of max HP (can never take you to 0)
 * @param cd      cooldown in turns: usable again {@code cd} turns later
 * @param spend   resource spent when cast; amount −1 spends all of it
 * @param charged the skill goes off at the start of the caster's next turn and can be interrupted
 */
public record SkillDef(String id, String name, String branch, int level, String fork, String type, int ap,
                       boolean apAll, double qi, double hp, int cd, Limit limit, Spend spend, Set<Tag> tags,
                       boolean charged, List<Effect> effects) {

    public enum Limit { NONE, ONCE_PER_ROUND, ONCE_PER_FIGHT }

    public record Spend(Resource resource, int amount) {
        public boolean all() {
            return amount < 0;
        }
    }

    public SkillDef {
        if (limit == null) limit = Limit.NONE;
        tags = tags == null ? Set.of() : Set.copyOf(tags);
        effects = effects == null ? List.of() : List.copyOf(effects);
    }

    /**
     * Whether the forks taken allow this skill. The forks map is a build's: the branch id for Fork 1, {@code id + ":2"}
     * for Fork 2. {@code fork} "A" needs Fork 1 A; "AA" Fork 1 A and then Fork 2 A (Beast Merge).
     */
    public boolean forkAllows(java.util.Map<String, String> forks) {
        if (fork == null) return true;
        if (!fork.substring(0, 1).equals(forks.get(branch))) return false;
        return fork.length() < 2 || fork.substring(1, 2).equals(forks.get(branch + ":2"));
    }

    /** Skills costing 4 AP or more are heavy: −15% to dodge them. */
    public boolean heavy() {
        return ap >= 4;
    }

    public boolean dealsDamage() {
        return effects.stream().anyMatch(e -> e instanceof Effect.Damage || e instanceof Effect.Detonate
                || e instanceof Effect.Special s && s.id().equals("corpse_explosion"));
    }

    /** Whether the skill needs a chosen enemy. */
    public boolean needsEnemy() {
        return effects.stream().anyMatch(e -> switch (e) {
            case Effect.Damage d -> d.target() == Target.TARGET;
            case Effect.ApplyStatus s -> s.target() == Target.TARGET;
            case Effect.Modifier m -> m.target() == Target.TARGET;
            case Effect.Ap a -> a.target() == Target.TARGET;
            case Effect.Detonate d -> !d.all();
            // A data status put on the chosen enemy (Sleep, Terror, Charm): without this they had no target and did nothing.
            case Effect.Condition c -> c.target() == Target.TARGET;
            default -> false;
        });
    }

    /** Whether the skill needs a chosen ally (which can be the caster). */
    public boolean needsAlly() {
        return effects.stream().anyMatch(e -> switch (e) {
            case Effect.Heal h -> h.target() == Target.ALLY;
            case Effect.Cleanse c -> c.target() == Target.ALLY;
            case Effect.ApplyStatus s -> s.target() == Target.ALLY;
            case Effect.Modifier m -> m.target() == Target.ALLY;
            case Effect.Condition c -> c.target() == Target.ALLY;
            default -> false;
        });
    }

    public boolean spendsAllIntent() {
        return spend != null && spend.resource() == Resource.INTENT && spend.all();
    }
}
