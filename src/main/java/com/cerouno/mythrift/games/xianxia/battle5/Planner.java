package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The fight AI. It doesn't pick the biggest hit: it plans the turn.
 *
 * <p>A beam search over the turn's sequences of skills and targets (up to 4 AP), each tried on a look-ahead copy of
 * the fight where chances count as their expected value. A sequence is scored by the state it leaves, after the
 * fighter's end of turn (puppets strike, Charge fades):
 * <ul>
 *   <li><b>health</b> of both sides, every fighter weighted by how dangerous it is, so it focuses who matters and
 *   finishes who it can;</li>
 *   <li><b>the threat next round</b>: what the enemies would deal before this fighter acts again, given their AP after
 *   Paralyze and Knockdown, its dodge, untargetability, walls, swaps and resistances, so defense and movement skills
 *   are worth what they save, and a likely death costs the fighter;</li>
 *   <li><b>what each mechanic holds</b> ({@link Kit#resource}): Charge on enemies, Momentum on a mark, corpses and
 *   puppets, so building now to spend later can beat a bigger hit now;</li>
 *   <li>damage over time still to tick, and strikes back from walls and barriers.</li>
 * </ul>
 * It replans after every action, since the dice may have changed things.
 */
public final class Planner implements Fight.Brain {

    /** A skill on a target; in live play also a fight item ({@link Fight#ITEM} with the item's id) or fleeing. */
    public record Action(Skill skill, int targetId, String item) {
        public Action(Skill skill, int targetId) {
            this(skill, targetId, null);
        }
    }

    /** How much a stance leans (the target it favours, the leader it guards, the allies it supports). */
    static final double STANCE_FOLLOW = 1.6, STANCE_PROTECT = 2.0, STANCE_SUPPORT = 1.4;

    private final int beam;

    public Planner(int beam) {
        this.beam = beam;
    }

    private record Plan(List<Action> acts, Fight state, int ap, double value) {
    }

    /** The first action of the best plan for the AP left, or null to end the turn. */
    @Override
    public Action choose(Fight fight, Fighter me, int ap) {
        Fight base = fight.copyForPlanning();
        double baseValue = evaluate(base, me.id, ap);
        List<Plan> frontier = List.of(new Plan(List.of(), base, ap, baseValue));
        Plan best = frontier.getFirst();
        for (int depth = 0; depth < 4; depth++) {
            List<Plan> next = new ArrayList<>();
            for (Plan plan : frontier) {
                Fighter self = plan.state().get(me.id);
                if (!self.alive || plan.state().over()) continue;
                for (Action a : legal(plan.state(), self, plan.ap())) {
                    Fight s = plan.state().copyForPlanning();
                    // The AP in hand when it acts (a Guard under the Guard rule spends all of it)
                    s.get(me.id).apNow = plan.ap();
                    s.execute(s.get(me.id), a);
                    List<Action> acts = new ArrayList<>(plan.acts());
                    acts.add(a);
                    int left = a.skill() == Fight.GUARD && Fight.GUARD_PER_AP > 0 ? 0 : plan.ap() - self.kit.ap(self, a.skill());
                    next.add(new Plan(acts, s, left, evaluate(s, me.id, left)));
                }
            }
            if (next.isEmpty()) break;
            next.sort(Comparator.comparingDouble(Plan::value).reversed());
            frontier = next.subList(0, Math.min(beam, next.size()));
            if (frontier.getFirst().value() > best.value() + 1e-9) best = frontier.getFirst();
        }
        return best.acts().isEmpty() ? null : best.acts().getFirst();
    }

    /**
     * The damage a fighter mostly deals: its art's, or for an artless fighter its Strike's (spell with the higher spell
     * attack, else physical). The placeholder kit an artless fighter carries says nothing about its damage.
     */
    static DamageType mainType(Fighter f) {
        if (f.summon || knowsDamage(f)) return f.kit.mainType();
        // An artless fighter's Strike is always physical
        return DamageType.PHYSICAL;
    }

    /** Hits of 100% a fighter lands a turn: its art's, or an artless fighter's four Strikes. */
    static double perTurnPct(Fighter f) {
        if (f.summon || knowsDamage(f)) return f.kit.perTurnPct(f);
        return Fight.AP * Fight.STRIKE_PCT;
    }

    /** Whether the fighter knows a skill of its own aimed at an enemy (an art's strikes, a beast's bite). */
    static boolean knowsDamage(Fighter self) {
        for (Skill s : self.kit.skills()) if (self.knows(s) && s.targetsEnemy()) return true;
        return false;
    }

    public List<Action> legal(Fight fight, Fighter self, int ap) {
        List<Action> out = new ArrayList<>();
        // Guard: every fighter has it; once a turn (a second Guard would do nothing)
        if (!self.summon && !self.guard && Fight.GUARD.ap() <= ap) out.add(new Action(Fight.GUARD, self.id));
        // Strike: every fighter's plain blow. The AI reaches for it only when it knows no damage skill (an artless
        // fighter), so art fighters fight as they were balanced; the player always has it (LiveFight.options).
        if (!self.summon && Fight.STRIKE_OFFERED && Fight.STRIKE.ap() <= ap && (self.strikeAlways || !knowsDamage(self))) {
            for (Fighter t : fight.targetableEnemies(self)) out.add(new Action(Fight.STRIKE, t.id));
        }
        for (Skill s : self.kit.skills()) {
            if (!self.knows(s) || self.kit.ap(self, s) > ap || self.cd.getOrDefault(s.id(), 0) > 0) continue;
            // Sealed (Fist Arts): only 1-AP skills
            if (self.sealedTurns > 0 && s.ap() > 1) continue;
            for (Fighter t : self.kit.targets(fight, self, s)) {
                if (self.kit.usable(fight, self, s, t)) out.add(new Action(s, t.id));
            }
        }
        return out;
    }

    /** The state's worth to this fighter's side, after its end of turn. */
    double evaluate(Fight state, int meId, int apLeft) {
        Fight s = state.copyForPlanning();
        Fighter me = s.get(meId);
        me.apLeft = Math.max(0, apLeft);
        if (me.alive) s.endTurn(me);
        me.apLeft = 0;
        return new Valuer(s, me.side, me).value();
    }

    /**
     * Values a state for one side. Its units: a fighter at full health is worth 1 (0.3 of it just for standing,
     * 0.7 by its effective HP), a summon 0.3 of that; an enemy's worth is weighted by its threat.
     */
    public static final class Valuer {
        final Fight s;
        final int side;
        final Map<Fighter, Double> threat = new LinkedHashMap<>();
        double meanOut;

        /** The fighter whose choice this values (its stance leans the weights), or null. */
        final Fighter self;

        Valuer(Fight s, int side) {
            this(s, side, null);
        }

        Valuer(Fight s, int side, Fighter self) {
            this.s = s;
            this.side = side;
            this.self = self;
            double sum = 0;
            int n = 0;
            for (Fighter f : s.fs) {
                if (!f.alive || f.summon) continue;
                sum += output(f);
                n++;
            }
            meanOut = n == 0 ? 1 : Math.max(1e-9, sum / n);
            for (Fighter f : s.fs) threat.put(f, f.summon ? 0.3 : 0.5 + 0.5 * output(f) / meanOut);
        }

        double output(Fighter f) {
            DamageType t = mainType(f);
            return (t.physical() ? f.p.physAtk() : f.p.spellAtk()) * Math.max(1, perTurnPct(f));
        }

        /** The armour that stands between this fighter and its enemies' main damage. */
        double armourVs(Fighter x, boolean max) {
            double sum = 0;
            int n = 0;
            for (Fighter e : s.fs) {
                if (!e.alive || e.side == x.side || e.summon) continue;
                DamageType t = mainType(e);
                sum += t.physical() ? (max ? x.maxPa : x.pa) * (1 - e.p.pierce()) : (max ? x.maxSa : x.sa);
                n++;
            }
            return n == 0 ? 0 : sum / n;
        }

        double ehp(Fighter x) {
            return Math.max(0, x.hp) + armourVs(x, false) + x.shield;
        }

        double ehpMax(Fighter x) {
            return Math.max(1, x.maxHp + armourVs(x, true));
        }

        double weight(Fighter x) {
            double w = x.side == side ? (x.summon ? 0.3 : 1) : threat.getOrDefault(x, 1.0);
            return w * stanceLean(x);
        }

        /**
         * A companion's stance (11-sects-and-factions.md): FOLLOW leans on the enemy its leader last struck; PROTECT
         * values its leader's health twice and the enemy that last struck the leader more; SUPPORT values every ally's
         * health more and the enemies a little less; FREE (or no stance) leaves the weights alone.
         */
        double stanceLean(Fighter x) {
            if (self == null || self.stance == null || self.leaderId < 0) return 1;
            Fighter leader = s.get(self.leaderId);
            if (leader == null) return 1;
            return switch (self.stance) {
                case "FOLLOW" -> x.side != side && x.id == leader.lastTarget ? STANCE_FOLLOW : 1;
                case "PROTECT" -> x.id == leader.id ? STANCE_PROTECT
                        : x.side != side && x.id == leader.hardestBy ? STANCE_FOLLOW : 1;
                case "SUPPORT" -> x.side == side ? STANCE_SUPPORT : 0.9;
                default -> 1;
            };
        }

        /** What dealing this much damage to x is worth to the side x is the enemy of. */
        public double worth(Fighter x, double damage) {
            if (x == null || !x.alive) return 0;
            return weight(x) * 0.7 * Math.min(damage, ehp(x) + 1) / ehpMax(x);
        }

        /** What dealing this much damage to an average enemy of f is worth. */
        public double worthOnAverage(Fighter f, double damage) {
            double sum = 0;
            int n = 0;
            for (Fighter e : s.fs) {
                if (!e.alive || e.side == f.side || e.summon) continue;
                sum += worth(e, damage);
                n++;
            }
            return n == 0 ? 0 : sum / n;
        }

        /** What healing f by this much is worth to its side. */
        public double heal(Fighter f, double amount) {
            return weight(f) * 0.7 * Math.min(amount, f.maxHp - f.hp) / ehpMax(f);
        }

        double standing(Fighter x) {
            if (!x.alive) return 0;
            return weight(x) * (0.3 + 0.7 * ehp(x) / ehpMax(x));
        }

        /** Expected damage e deals x in e's next turn. */
        double expected(Fighter e, Fighter x) {
            if (!e.alive || !x.alive || x.untargetable) return 0;
            double reach = 1;
            DamageType t = mainType(e);
            double apFrac = Math.max(0, Fight.AP - Math.min(2, e.pendingAp) - e.knockPending - (e.frozenTurns > 0 ? e.frozenAp : 0)) / Fight.AP * (1 - e.stunPending);
            double hc = x.knockedDown || x.frozenTurns > 0 ? 1 : s.hitChance(e, x);
            double crit = 1 + e.p.crit() * (e.p.critDmg() - 1);
            double d = 0;
            if (!(x.vaulted && t.physical())) {
                double atk = t.physical() ? e.p.physAtk() : e.p.spellAtk();
                double res = Math.max(-0.5, Math.min(0.75, x.res(t)));
                d = atk * perTurnPct(e) * apFrac * hc * crit * (1 - res) * x.kit.damageTakenMult(s, x, t);
            }
            if (!x.vaulted) {
                for (Fighter pup : s.puppetsOf(e)) {
                    double res = Math.max(-0.5, Math.min(0.75, x.res(DamageType.PHYSICAL)));
                    d += e.p.spellAtk() * 0.6 * hc * crit * (1 - res) * x.kit.damageTakenMult(s, x, DamageType.PHYSICAL);
                }
            }
            // Iron Skin: no single hit over its cap, so a turn of hits takes at most about two caps
            if (x.ironSkinTurns > 0) {
                Fighter skin = s.get(x.ironSkinBy);
                d = Math.min(d, 2 * (skin != null && skin.learned("iron", 25) ? 0.10 : 0.15) * x.maxHp);
            }
            // Ice Mirror stops whole attacks: about one of a turn's three for each charge
            if (x.mirrorCharges > 0) d *= Math.max(0, 1 - 0.33 * x.mirrorCharges);
            // Guard lowers hits, not damage over time (counted apart, in value())
            return d * reach * s.impatience * (x.guard ? Fight.GUARD_TAKEN : 1);
        }

        double value() {
            if (s.sideDown(1 - side) && !s.sideDown(side)) return 100;
            if (s.sideDown(side)) return -100;
            double v = 0;
            for (Fighter x : s.fs) {
                if (!x.alive) continue;
                double st = standing(x);
                v += x.side == side ? st : -st;
                // Damage over time still to tick
                double dot = 0;
                for (Fighter.Dot d : x.dots) dot += d.amount * d.turns * (1 - Math.max(-0.5, Math.min(0.75, x.res(d.type))));
                if (dot > 0) v += (x.side == side ? -1 : 1) * worth(x, dot) * 0.8;
                // A Guard's armour that comes back next turn (about half of it stands against the foes' damage)
                if (x.guardBack > 0) {
                    double back = Math.min(x.guardBack * x.maxPa, x.maxPa - x.pa) + Math.min(x.guardBack * x.maxSa, x.maxSa - x.sa);
                    v += (x.side == side ? 1 : -1) * weight(x) * 0.7 * 0.5 * back / ehpMax(x);
                }
                double r = x.kit.resource(s, x, this);
                v += x.side == side ? r : -r;
            }
            // The threat next round, both ways: each fighter goes for the target it can hurt most
            v -= incoming(side) * 0.8;
            v += incoming(1 - side) * 0.4;
            return v;
        }

        /** What the enemies of {@code victimSide} would take from it next round, in standing lost. */
        double incoming(int victimSide) {
            Map<Fighter, Double> taken = new LinkedHashMap<>();
            double counter = 0;
            for (Fighter e : s.fs) {
                if (!e.alive || e.summon || e.side == victimSide) continue;
                Fighter target = null;
                double best = -1;
                // A Taunted enemy has to go for its taunter
                Fighter by = s.get(e.tauntBy);
                if (by != null && by.alive && by.side == victimSide) {
                    target = by;
                    best = 0;
                }
                for (Fighter x : s.fs) {
                    if (target != null && best == 0) break;
                    if (!x.alive || x.summon || x.side != victimSide) continue;
                    double share = expected(e, x) / Math.max(1, ehp(x));
                    if (share > best) {
                        best = share;
                        target = x;
                    }
                }
                if (target == null) continue;
                double d = expected(e, target);
                Fighter hitWho = target;
                if (target.swap && !s.puppetsOf(target).isEmpty()) {
                    hitWho = s.puppetsOf(target).getFirst();
                    if (target.learned("corpse", 15)) d *= 0.5;
                }
                taken.merge(hitWho, d, Double::sum);
                // Walls and barriers strike back
                if (target.wallTurns > 0) counter += worthTo(e, target.p.physAtk() * 0.8, victimSide);
                if (target.barrier) counter += worthTo(e, target.p.spellAtk() * (0.6 + 0.5), victimSide);
            }
            double lost = 0;
            for (Map.Entry<Fighter, Double> en : taken.entrySet()) {
                Fighter x = en.getKey();
                double d = en.getValue();
                double w = weight(x);
                double e = ehp(x);
                lost += w * 0.7 * Math.min(d, e) / ehpMax(x);
                if (d >= e) lost += w * 0.3;
            }
            return Math.max(0, lost - counter);
        }

        /** Damage onto an enemy of the victim side, valued for the victim side's sake. */
        double worthTo(Fighter attacker, double damage, int victimSide) {
            double w = attacker.side == side ? 1 : threat.getOrDefault(attacker, 1.0);
            return w * 0.7 * Math.min(damage, ehp(attacker)) / ehpMax(attacker);
        }
    }
}
