package com.cerouno.mythrift.games.xianxia.battle.sim;

import com.cerouno.mythrift.games.xianxia.battle.content.BranchDef;
import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.content.Target;
import com.cerouno.mythrift.games.xianxia.battle.engine.Action;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.Controller;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighter;
import com.cerouno.mythrift.games.xianxia.battle.engine.ReactionPlan;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple AI for the simulation, used by both sides. Every possible action gets a value in "damage-equivalent"
 * points (expected damage, plus a rough worth for statuses, buffs, shields, heals and summons), minus its Qi and HP
 * costs, divided by its AP. It takes the best action until nothing is worth it, keeping 1 AP (2 when hurt) for
 * reactions unless the action is clearly worth more.
 *
 * <p>It's a baseline, not a strong player: a skill that looks weak in the report may only be one this AI uses badly.
 */
public final class ScoringAi implements Controller {

    private record Choice(Action action, double score, int ap) {
    }

    /** How a companion plays (25-player-choices.md, Companion orders); null: its own priorities. */
    public enum Stance { FOLLOW, PROTECT, SUPPORT, FREE }

    private final Stance stance;
    private final Fighter leader;

    public ScoringAi() {
        this(null, null);
    }

    /** A companion's AI: its choices lean by its stance toward the leader (the player). */
    public ScoringAi(Stance stance, Fighter leader) {
        this.stance = stance;
        this.leader = leader;
    }

    private double lean(Fighter me, SkillDef skill, Action action) {
        if (stance == null || stance == Stance.FREE || leader == null) return 1;
        Fighter target = action.target();
        boolean onAlly = target != null && target.side() == me.side();
        boolean deals = skill == null || skill.dealsDamage();
        return switch (stance) {
            case FOLLOW -> target != null && target == leader.lastTarget() ? 1.6 : 1;
            case PROTECT -> target == leader ? 2.0
                    : target != null && target == leader.lastAttacker() ? 1.4
                    : skill != null && skill.effects().stream().anyMatch(e -> e instanceof Effect.ApplyStatus st
                    && st.status() == com.cerouno.mythrift.games.xianxia.battle.content.StatusType.TAUNT) ? 1.5 : 1;
            case SUPPORT -> onAlly ? 1.8 : deals ? 0.7 : 1.2;
            default -> 1;
        };
    }

    @Override
    public Action next(Battle battle, Fighter me) {
        List<Choice> choices = new ArrayList<>();
        for (SkillDef skill : me.skills()) {
            for (Action action : actionsFor(battle, me, skill)) {
                if (battle.whyNot(me, action) != null) continue;
                int ap = battle.apCost(me, skill);
                double value = value(battle, me, skill, action) - cost(battle, me, skill);
                if (value > 0) value *= lean(me, skill, action);
                choices.add(new Choice(action, value / Math.max(0.5, ap), ap));
            }
        }
        boolean basicMelee = me.isSummon() || Battle.basicType(me).usesPhysicalDefense();
        for (Fighter t : battle.targetable(me, basicMelee)) {
            Action basic = Action.basic(t);
            if (battle.whyNot(me, basic) != null) continue;
            double damage = battle.estimateBasic(me, t);
            choices.add(new Choice(basic, (damage * targetWeight(t) + killBonus(damage, t)) * lean(me, null, basic), 1));
        }

        double basicScore = choices.stream().filter(c -> c.action().kind() == Action.Kind.BASIC)
                .mapToDouble(Choice::score).max().orElse(0);
        int reserve = me.hp() < me.maxHp() * 0.6 ? 2 : 1;
        // Keep AP for reactions, unless an action is clearly worth more than a basic strike.
        Choice best = choices.stream()
                .filter(c -> c.score() > 0)
                .filter(c -> me.ap() - c.ap() >= reserve || c.score() >= basicScore * 1.8)
                .max((a, b) -> Double.compare(a.score(), b.score()))
                .orElse(null);
        return best == null ? guardOrEnd(me) : best.action();
    }

    private static Action guardOrEnd(Fighter me) {
        return me.hp() < me.maxHp() * 0.35 && me.ap() >= 3 ? Action.guard() : Action.end();
    }

    @Override
    public ReactionPlan reactionPlan(Battle battle, Fighter me) {
        List<ReactionPlan.Rule> rules = new ArrayList<>();
        List<Fighter> enemies = battle.enemiesOf(me);
        if (enemies.stream().anyMatch(e -> e.boss() || e.skills().stream().anyMatch(SkillDef::charged))) {
            rules.add(new ReactionPlan.Rule(ReactionPlan.Reaction.INTERRUPT, ReactionPlan.When.CHARGED, false));
        }
        double enemyAgility = enemies.stream().mapToInt(Fighter::agility).average().orElse(1);
        boolean counterBuild = me.level("iron_body") >= 8 || me.skills().stream().anyMatch(s -> s.id().equals("deflecting_palm"));
        if (counterBuild) {
            rules.add(new ReactionPlan.Rule(ReactionPlan.Reaction.COUNTER, ReactionPlan.When.MELEE, false));
        } else if (me.level("shield") >= 1) {
            // Shield Arts: the block is the art (it feeds Guard, and Raise Shield builds on it): block first, dodge never
            rules.add(new ReactionPlan.Rule(ReactionPlan.Reaction.BLOCK, ReactionPlan.When.ANY, false));
        } else if (me.agility() >= enemyAgility * 1.3) {
            rules.add(new ReactionPlan.Rule(ReactionPlan.Reaction.DODGE, ReactionPlan.When.SINGLE_TARGET, false));
        } else {
            rules.add(new ReactionPlan.Rule(ReactionPlan.Reaction.DODGE, ReactionPlan.When.SINGLE_TARGET, true));
        }
        rules.add(new ReactionPlan.Rule(ReactionPlan.Reaction.BLOCK, ReactionPlan.When.ANY, false));
        return new ReactionPlan(rules);
    }

    // ------------------------------------------------------------ Candidates

    private static List<Action> actionsFor(Battle battle, Fighter me, SkillDef skill) {
        List<Action> out = new ArrayList<>();
        if (skill.id().equals("spell_blade")) {
            for (SkillDef sub : me.skills()) {
                BranchDef branch = battle.content().branch(sub.branch());
                if (branch.element() == null || sub.ap() > 2 || sub.apAll()) continue;
                List<Fighter> targets = sub.needsEnemy() ? battle.targetable(me, battle.melee(sub)) : List.of(me);
                for (Fighter t : targets) out.add(Action.spellBlade(t, sub.id()));
            }
            return out;
        }
        if (skill.needsEnemy()) {
            for (Fighter t : battle.targetable(me, battle.melee(skill))) out.add(Action.skill(skill.id(), t));
        } else if (skill.needsAlly()) {
            for (Fighter t : battle.alliesOf(me)) {
                if (!t.isSummon()) out.add(Action.skill(skill.id(), t));
            }
        } else {
            out.add(Action.skill(skill.id(), null));
        }
        return out;
    }

    // ----------------------------------------------------------------- Value

    private double value(Battle battle, Fighter me, SkillDef skill, Action action) {
        Fighter target = action.target();
        double damage = battle.estimate(me, skill, target);
        boolean onEnemy = target != null && target.side() != me.side();
        double v = onEnemy ? damage * targetWeight(target) : damage;
        if (onEnemy) v += killBonus(damage, target);
        for (Effect e : skill.effects()) v += effectValue(battle, me, skill, target, e);
        // Corpse Explosion without a corpse sacrifices a summon: count what that summon would still have done.
        if (skill.effects().stream().anyMatch(e -> e instanceof Effect.Special sp && sp.id().equals("corpse_explosion"))
                && battle.corpses() == 0) {
            v -= me.summons().stream().mapToDouble(s -> myDpt(s) * 3).min().orElse(0);
        }
        if (action.subSkill() != null) {
            SkillDef sub = me.skill(action.subSkill());
            double subDamage = battle.estimate(me, sub, target);
            v += subDamage * targetWeight(target) + killBonus(subDamage, target);
            for (Effect e : sub.effects()) v += effectValue(battle, me, sub, target, e);
            v -= cost(battle, me, sub);
            v -= intentWorth(me) * 2;
        }
        return v;
    }

    /** Damage to a summon is worth this much: it can be raised again, and felling it doesn't end the fight. */
    static final double SUMMON_WEIGHT = 0.5;
    /** Damage to a summoner is worth this much more per summon it has up (strike the master, not the puppets)... */
    static final double SUMMONER_WEIGHT = 0.2;
    /** ...up to this much more. */
    static final double SUMMONER_WEIGHT_MAX = 0.6;

    /**
     * How much damage to this enemy is worth. A fight ends when every fighter on a side who isn't a summon is down, so the
     * summoner is the way to win: without this, the kill bonus pulled every attack onto low-HP summons that the Ghost raised
     * again, and summoners topped every realm.
     */
    public static double targetWeight(Fighter target) {
        if (target == null) return 1;
        if (target.isSummon()) return SUMMON_WEIGHT;
        long up = target.summons().stream().filter(Fighter::active).count();
        return 1 + Math.min(SUMMONER_WEIGHT_MAX, SUMMONER_WEIGHT * up);
    }

    private static double killBonus(double damage, Fighter target) {
        if (target == null || damage < target.hp()) return 0;
        // Felling a summon is worth what it would still do (two turns of it), not half its HP.
        return target.isSummon() ? myDpt(target) * 2 : target.hp() * 0.5;
    }

    private double cost(Battle battle, Fighter me, SkillDef skill) {
        double cost = 0;
        int qi = (int) Math.ceil(me.maxQi() * skill.qi());
        if (qi > 0) cost += qi / (double) Math.max(1, me.qi()) * dptPerAp(me) * 2;
        int hp = (int) Math.ceil(me.maxHp() * skill.hp());
        if (hp > 0) cost += hp * (1.5 - me.hp() / (double) me.maxHp());
        return cost;
    }

    private double effectValue(Battle battle, Fighter me, SkillDef skill, Fighter target, Effect effect) {
        double threat = threat(battle, me);
        double hpNeed = 0.5 + (1 - me.hp() / (double) me.maxHp());
        return switch (effect) {
            case Effect.Condition c -> {
                List<Fighter> on = switch (c.target()) {
                    case TARGET -> target == null ? List.of() : List.of(target);
                    case ALL_ENEMIES -> battle.enemiesOf(me);
                    case RANDOM_ENEMY, RANDOM_ENEMIES -> battle.enemiesOf(me).stream().limit(1).toList();
                    case ALL_ALLIES -> battle.alliesOf(me).stream().filter(f -> !f.isSummon()).toList();
                    case ALLY -> target == null ? List.of(me) : List.of(target);
                    default -> List.of(me);
                };
                double total = 0;
                for (Fighter f : on) total += conditionValue(battle, me, f, c, threat, hpNeed);
                yield total;
            }
            case Effect.ApplyStatus s -> {
                List<Fighter> on = switch (s.target()) {
                    case TARGET -> target == null ? List.of() : List.of(target);
                    case ALL_ENEMIES, RANDOM_ENEMY, RANDOM_ENEMIES -> s.target() == Target.ALL_ENEMIES ? battle.enemiesOf(me)
                            : battle.enemiesOf(me).stream().limit(1).toList();
                    default -> List.of(me);
                };
                double total = 0;
                for (Fighter f : on) total += statusValue(battle, me, f, s, threat);
                yield total;
            }
            case Effect.Modifier m -> {
                double count = m.target() == Target.ALL_ALLIES ? battle.alliesOf(me).stream().filter(f -> !f.isSummon()).count() : 1;
                yield count * modValue(me, m, threat, hpNeed);
            }
            case Effect.Shield sh -> Math.min(threat, sh.maxHp() * me.maxHp() + sh.hpPaid() * me.maxHp() * skill.hp()) * hpNeed * 0.6;
            case Effect.Heal h -> {
                Fighter who = h.target() == Target.ALLY && target != null ? target : me;
                if (h.ifKill()) yield 0;
                yield Math.min(who.maxHp() - who.hp(), who.maxHp() * (h.maxHp() + h.perAp() * Math.max(1, me.ap())));
            }
            case Effect.Gain g -> switch (g.resource()) {
                case INTENT -> me.level("sword") >= 10 && me.intent() < (me.level("sword") >= 30 ? 5 : 3) ? intentWorth(me) * g.amount() : 0;
                case SOULS -> g.ifKill() || g.ifTargetBelow() > 0 ? 0 : me.attack(AttackType.SOUL) * 0.4 * g.amount();
                case COMBO -> myDpt(me) * 0.05 * g.amount();
                // A point of Guard is +20% on the next bash: worth a fifth of a strike
                case GUARD -> me.guard() < 5 ? dptPerAp(me) * 0.2 * g.amount() : 0;
            };
            case Effect.Ap a -> {
                if (a.amount() > 0) yield a.amount() * dptPerAp(me) * (a.nextRound() ? 0.8 : 1);
                yield target == null ? 0 : -a.amount() * dptPerAp(target);
            }
            case Effect.Cleanse c -> {
                Fighter who = c.target() == Target.ALLY && target != null ? target : me;
                boolean needed = c.what() == Effect.CleanseKind.CONTROL ? who.controlled()
                        : who.has(StatusType.BURN) || who.has(StatusType.BLEED);
                yield needed ? threat * 0.5 : 0;
            }
            case Effect.Summon su -> {
                int count = su.fromCorpses() ? battle.corpses() : su.count();
                int turns = su.rounds() > 0 ? su.rounds() : 4;
                yield count * su.power() * me.attack(AttackType.SOUL) * su.ap() * turns * 0.35;
            }
            case Effect.MaxStacks ms -> battle.enemiesOf(me).stream()
                    .mapToDouble(e -> (ms.status().maxStacks() - e.stacks(ms.status())) * 0.2 * me.attack(AttackType.SPELL)).sum();
            case Effect.Zone z -> z.rounds() * battle.enemiesOf(me).size() * 0.15 * me.attack(AttackType.SPELL);
            case Effect.HitGuard g -> {
                int charges = g.chargesFromIntent() ? me.intent() : g.charges();
                double avgHit = threat / 3;
                yield charges * (g.reduction() * avgHit + g.counter() * me.attack(me.bestAttack()) * 0.5) * hpNeed;
            }
            case Effect.Thorns th -> th.rounds() * (th.power() * me.attack(me.bestAttack()) + th.reflect() * threat
                    + (th.status() != null ? 0.15 * threat : 0)) * 0.5;
            case Effect.Discount d -> d.amount() * (d.uses() > 0 ? Math.min(d.uses(), 2) : d.rounds()) * dptPerAp(me) * 0.6;
            default -> 0;
        };
    }

    private double statusValue(Battle battle, Fighter me, Fighter on, Effect.ApplyStatus s, double threat) {
        StatusType type = s.status();
        boolean enemy = on.side() != me.side();
        if (!type.dot() && on.has(type)) return 0;
        return switch (type) {
            case BURN -> enemy ? s.stacks() * 0.10 * me.attack(AttackType.SPELL) * 2.5 : 0;
            case BLEED -> enemy ? s.stacks() * 0.05 * me.attack(AttackType.PHYSICAL) * 2.5 : 0;
            case PARALYZE -> enemy ? s.chance() * 2 * dptPerAp(on) : 0;
            case KNOCKDOWN -> enemy ? s.chance() * dptPerAp(on) : 0;
            case STUN -> enemy && !on.has(StatusType.STUN_IMMUNE) ? s.chance() * myDpt(on) * (on.boss() ? 0.4 : 1) : 0;
            case SEALED -> enemy ? 0.5 * myDpt(on) : 0;
            case WEAKEN -> enemy ? 0.25 * myDpt(on) * Math.max(1, s.rounds()) * 0.7 : 0;
            case ARMOR_BREAK -> enemy ? 0.15 * myDpt(me) * Math.max(1, s.rounds()) : 0;
            case MARK -> enemy ? 0.3 * myDpt(me) * 1.5 : 0;
            case STATIC -> 0.15 * threat;
            case SLOW -> enemy ? s.chance() * dptPerAp(on) : 0;
            case WET -> enemy ? 0.1 * myDpt(me) + (me.level("lightning") > 0 ? 0.6 * dptPerAp(on) : 0) : 0;
            case ENTANGLED -> enemy ? s.chance() * (0.15 * myDpt(me) + (me.level("fire") > 0 ? 0.2 * myDpt(me) : 0)) : 0;
            case TAUNT -> battle.alliesOf(me).stream().anyMatch(a -> a != me && !a.isSummon()) ? 0.5 * threat * me.hp() / me.maxHp() : 0;
            case UNTARGETABLE -> threat * (1.2 * (1 - me.hp() / (double) me.maxHp()) + 0.1);
            case UNTARGETABLE_MELEE -> threat * 0.6 * (1.2 * (1 - me.hp() / (double) me.maxHp()) + 0.1);
            case NO_ATTACK -> -myDpt(me) * 0.5;
            case ACT_FIRST -> 0.15 * myDpt(me);
            case REVIVE -> 0.3 * me.maxHp();
            case SURVIVE -> me.hp() < me.maxHp() * 0.5 ? 0.4 * me.maxHp() : 0.05 * me.maxHp();
            case DAMAGE_IMMUNE -> threat * (me.hp() < me.maxHp() * 0.6 ? 1 : 0.3);
            case CONTROL_IMMUNE, AP_LOSS_IMMUNE -> 0.1 * threat;
            case SOUL_LINK -> me.summons().isEmpty() ? 0 : 0.4 * threat;
            case IRON_COUNTER, DEFLECT -> 0.2 * myDpt(me);
            case SWORD_DOMAIN -> 0.4 * myDpt(me);
            case BERSERK_HEART -> 0.3 * myDpt(me);
            default -> 0;
        };
    }

    /**
     * A data status's worth (statuses.json), read from what it's made of, in the same units as damage: what it takes from
     * an enemy (lost AP and turns, weaker hits, softer defense, damage each turn) or gives an ally. Without it every skill
     * that only put on a data status scored nothing, and Illusion, Dark and others never cast their kits.
     */
    private double conditionValue(Battle battle, Fighter me, Fighter on, Effect.Condition c, double threat, double hpNeed) {
        com.cerouno.mythrift.games.xianxia.battle.content.StatusDef d = battle.content().condition(c.id());
        if (d == null || !on.active()) return 0;
        boolean enemy = on.side() != me.side();
        int have = on.stacksNamed(c.id());
        int stacks = Math.min(c.stacks(), d.maxStacks() - have);
        // Already on at full stacks: refreshing it is worth little.
        if (stacks <= 0) return d.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.CONTROL ? 0 : 0.1 * myDpt(me);
        int rounds = Math.max(1, c.rounds() > 0 ? c.rounds() : d.rounds());
        double chance = c.chance();
        if (d.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.CONTROL && enemy) {
            if (on.has(StatusType.CONTROL_IMMUNE)) return 0;
            chance *= 0.8 * (on.boss() ? 0.5 : 1);
        }
        double v = 0;
        double theirDpt = myDpt(on);
        if (enemy) {
            if (d.skipTurn()) v += theirDpt * rounds * (d.breakOnHit() ? 0.6 : 1);
            v += d.apLoss() * dptPerAp(on);
            if (d.flags().contains(StatusType.NO_ATTACK)) v += theirDpt * rounds * 0.8;
            for (var m : d.mods()) {
                double x = m.value() * stacks * rounds;
                v += switch (m.stat()) {
                    case DAMAGE_DEALT -> -x * theirDpt * 0.8;
                    case DEFENSE -> -x * myDpt(me) * 0.5;
                    case DODGE -> -x * myDpt(me) * 0.6;
                    case DAMAGE_TAKEN, PHYSICAL_TAKEN -> x * myDpt(me) * 0.5;
                    default -> 0;
                };
            }
            if (d.tick() != null && d.tick().damage() > 0) v += d.tick().damage() * stacks * rounds * on.hpUnit();
            // A control status opens the caster's payoff (Illusion: +30% on a broken mind) for as long as it holds
            if (d.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.CONTROL) {
                double payoff = me.controlPayoff();
                v += payoff * myDpt(me) * Math.min(rounds, 2);
            }
        } else {
            if (d.hpOnApply() != null || d.hpOnEnd() != null) return 0;
            for (var m : d.mods()) v += modValue(on, new Effect.Modifier(m.stat(), m.value() * stacks, rounds, Target.SELF, null), threat, hpNeed);
            if (d.tick() != null && d.tick().heal() > 0) {
                v += Math.min(on.maxHp() - on.hp(), d.tick().heal() * stacks * rounds * on.hpUnit()) * hpNeed;
            }
            if (d.flags().contains(StatusType.UNTARGETABLE) || d.flags().contains(StatusType.DAMAGE_IMMUNE)) v += threat * rounds * hpNeed;
        }
        return Math.max(0, v * chance);
    }

    private double modValue(Fighter me, Effect.Modifier m, double threat, double hpNeed) {
        int rounds = Math.max(1, m.rounds());
        double v = m.value();
        return switch (m.stat()) {
            case DAMAGE_DEALT -> v * myDpt(me) * rounds * 0.8;
            case ELEMENT_DAMAGE -> v * myDpt(me) * rounds * 0.6;
            case DAMAGE_TAKEN -> -v * threat * rounds * hpNeed * 0.5;
            case PHYSICAL_TAKEN -> -v * threat * rounds * hpNeed * 0.3;
            case DODGE -> v * threat * 0.6;
            case BLOCK -> v * threat * 0.4;
            case DEFENSE -> v * threat * rounds * 0.3;
            case MAX_HP -> v * me.maxHp();
            case AP_BONUS -> v * rounds * dptPerAp(me);
        };
    }

    // --------------------------------------------------------------- Helpers

    /** Rough damage a fighter deals per turn. */
    private static double myDpt(Fighter f) {
        return f.attack(f.bestAttack()) * Math.max(1, f.baseAp()) * 0.6;
    }

    private static double dptPerAp(Fighter f) {
        return myDpt(f) / Math.max(1, f.baseAp());
    }

    /** Rough damage all enemies deal per turn. */
    private static double threat(Battle battle, Fighter me) {
        return battle.enemiesOf(me).stream().mapToDouble(ScoringAi::myDpt).sum() * 0.5;
    }

    /** Each Intent adds 60% to Intent Release. */
    private static double intentWorth(Fighter me) {
        return 0.6 * me.attack(AttackType.SWORD_QI) * 0.6;
    }
}
