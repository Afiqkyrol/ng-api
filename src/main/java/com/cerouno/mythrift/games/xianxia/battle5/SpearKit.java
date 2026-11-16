package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Spear Arts v0.2 (docs/games/xianxia/branches/spear.md): physical thrusts through a spear's 75% piercing, and
 * Momentum on you that builds against one mark (striking another drops it to 1) and is spent by the big thrusts.
 */
public final class SpearKit implements Kit {

    public static final SpearKit INSTANCE = new SpearKit();

    static final Skill THRUST = new Skill("thrust", "Thrust", "damage", 1, 0, 1, true);
    static final Skill SWEEP = new Skill("sweep", "Sweeping Spear", "damage", 2, 1, 3, true);
    static final Skill WALL = new Skill("wall", "Spear Wall", "defense", 2, 3, 8, false);
    static final Skill DASH = new Skill("dash", "Spear Dash", "movement", 1, 3, 11, true);
    static final Skill PIERCER = new Skill("piercer", "Dragon Piercer", "damage", 3, 3, 21, true);
    static final Skill VAULT = new Skill("vault", "Pole Vault", "movement", 2, 4, 31, false);
    static final Skill HEAVEN = new Skill("heaven", "Heaven-Splitting Spear", "damage", 4, 4, 41, true);
    static final Skill INTENT = new Skill("intent", "Spear Intent", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(THRUST, SWEEP, WALL, DASH, PIERCER, VAULT, HEAVEN, INTENT);

    static final DamageType P = DamageType.PHYSICAL;
    /** Band Lv 1-5 tuning (sim, 16 November 2026): Sweeping Spear on its main target, and Momentum's Edge per Momentum. */
    static final double SWEEP_MAIN = 1.6;
    static final double EDGE = 0.05;
    /** Band Lv 6-15: Twin Thrust's second strike. */
    static final double TWIN_PCT = 0.6;
    /** Band Lv 26-35: Weak Point's crit chance per Momentum. */
    static final double WEAK_POINT = 0.02;

    /** Momentum's Edge (Lv 5): +5% damage per Momentum on hits on your mark. */
    Fight.HitOpts edge(Fighter self, Fighter t, Fight.HitOpts o) {
        if (self.learned(5) && t != null && t.id == self.mark) o.times(1 + EDGE * self.momentum);
        return o;
    }

    @Override
    public String id() {
        return "spear";
    }

    @Override
    public DamageType mainType() {
        return P;
    }

    @Override
    public List<Skill> skills() {
        return SKILLS;
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(3) ? 0.2 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.knockdownRes = 0.05 * ThunderKit.count(self.level, 4, 7, 14, 19, 24, 29, 34, 39);
        self.bleedRes = 0.05 * ThunderKit.count(self.level, 12, 17, 22, 27, 32, 37, 42, 44);
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == PIERCER && self.learned(48)) return 2;
        if (skill == VAULT && self.learned(54)) return 3;
        return skill.cooldown();
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "wall" -> self.wallTurns == 0;
            case "intent" -> self.intentRounds == 0;
            default -> true;
        };
    }

    int cap(Fighter self) {
        return self.learned(50) ? 6 : 5;
    }

    /** A spear hit landed on t: +n Momentum if it's the mark, else t becomes the mark at 1. */
    void gain(Fight fight, Fighter self, Fighter t, int n) {
        if (t.summon && fight.owner(t) != null && fight.get(self.mark) != null && fight.get(self.mark).alive) {
            // Striking a puppet doesn't change your mark
            return;
        }
        if (t.id != self.mark) {
            self.mark = t.id;
            self.momentum = 1;
        } else {
            int add = n + (self.intentRounds > 0 ? 1 : 0);
            int next = self.momentum + add;
            if (next > cap(self)) {
                if (self.intentRounds > 0 && self.learned(52)) self.overflowBonus += 0.3 * (next - cap(self));
                next = cap(self);
            }
            self.momentum = next;
        }
        self.hitMark = true;
    }

    /** Running Start and Vault Strike, used up by the next spear skill. */
    Fight.HitOpts opener(Fighter self, Fight.HitOpts o) {
        if (self.runningStart) {
            o.sure();
            self.runningStart = false;
        }
        if (self.vaultStrike) {
            o.times(1.4);
            self.vaultStrike = false;
        }
        if (self.overflowBonus > 0) {
            o.times(1 + self.overflowBonus);
            self.overflowBonus = 0;
        }
        return o;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        Fighter mark = fight.get(self.mark);
        if (mark != null && !mark.alive) {
            self.mark = -1;
            self.momentum = 0;
            mark = null;
        }
        switch (skill.id()) {
            case "thrust" -> thrust(fight, self, t);
            case "sweep" -> {
                Fighter main = lv >= 6 && mark != null && !mark.untargetable ? mark : t;
                Fight.Result r = fight.hit(self, main, SWEEP_MAIN, P, edge(self, main, opener(self, Fight.HitOpts.area())));
                if (r.landed()) {
                    gain(fight, self, main, 1);
                    sweepKnock(fight, self, main, 0.2);
                }
                for (Fighter e : fight.enemiesOf(self)) {
                    if (e == main) continue;
                    Fight.Result o = fight.hit(self, e, lv >= 33 ? 1.2 : 0.7, P, Fight.HitOpts.area());
                    if (o.landed()) sweepKnock(fight, self, e, lv >= 16 ? 0.35 : 0.2);
                }
                t = main;
            }
            case "wall" -> self.wallTurns = lv >= 45 ? 2 : 1;
            case "dash" -> {
                if (t.id != self.mark) {
                    self.mark = t.id;
                    self.momentum = Math.min(cap(self), 2);
                } else self.momentum = Math.min(cap(self), self.momentum + 2);
                self.hitMark = true;
                self.actFirst = true;
                if (lv >= 15) self.runningStart = true;
                if (lv >= 26) {
                    fight.hit(self, t, 0.8, P, Fight.HitOpts.single());
                    if (t.alive) t.knockedDown = true;
                }
                if (lv >= 47) {
                    self.knockPending = 0;
                    self.knockedDown = false;
                    self.unstoppable = true;
                }
            }
            case "piercer" -> {
                int consumed = t.id == self.mark ? self.momentum : 0;
                boolean full = consumed >= cap(self);
                self.momentum = 0;
                Fight.HitOpts o = opener(self, Fight.HitOpts.single());
                if (lv >= 23 && full) o.pierce = 1.0;
                Fight.Result r = fight.hit(self, t, 3.3 + 0.25 * consumed, P, o);
                if (r.landed()) {
                    self.mark = t.id;
                    self.momentum = Math.min(cap(self), 1);
                    self.hitMark = true;
                }
                if (lv >= 36 && r.dealt() > 0) {
                    for (Fighter e : fight.enemiesOf(self)) {
                        if (e == t) continue;
                        Fight.HitOpts flat = Fight.HitOpts.effect();
                        flat.flat = 0.5 * r.dealt();
                        fight.hit(self, e, 0, P, flat);
                        break;
                    }
                }
                if (lv >= 57 && full) for (Fighter e : fight.enemiesOf(self)) if (e != t) fight.hit(self, e, 0.6, P, Fight.HitOpts.area());
            }
            case "vault" -> {
                self.vaulted = true;
                self.landing = true;
                if (lv >= 54) self.actFirst = true;
            }
            case "heaven" -> {
                int before = self.momentum;
                int consumed = lv >= 43 && t.id == self.mark ? self.momentum : 0;
                if (consumed > 0) self.momentum = 0;
                Fight.HitOpts o = opener(self, Fight.HitOpts.single());
                if (lv >= 58 || before >= 3) o.sure();
                Fight.Result r = fight.hit(self, t, 4.8 + 0.3 * consumed, P, o);
                if (r.landed()) gain(fight, self, t, 1);
                for (Fighter e : fight.enemiesOf(self)) {
                    if (e == t) continue;
                    Fight.Result s = fight.hit(self, e, lv >= 49 ? 1.0 : 0.5, P, Fight.HitOpts.area());
                    if (lv >= 49 && s.landed()) fight.knockdown(self, e, 0.3);
                }
            }
            case "intent" -> {
                self.intentRounds = lv >= 59 ? 4 : 3;
                // A thrust of intent on the mark at once
                Fighter target = mark != null && !mark.untargetable ? mark : fight.targetableEnemies(self).stream().findFirst().orElse(null);
                if (target != null && fight.hit(self, target, 2.0, P, opener(self, Fight.HitOpts.single())).landed()) {
                    gain(fight, self, target, 2);
                }
                t = target;
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    void sweepKnock(Fight fight, Fighter self, Fighter e, double chance) {
        double w = fight.knockdown(self, e, chance);
        if (self.learned(55) && fight.happens(w)) fight.bleed(self, e, 1);
    }

    void thrust(Fight fight, Fighter self, Fighter t) {
        int lv = self.level;
        boolean onMark = t.id == self.mark;
        int m = self.momentum;
        boolean full = onMark && m >= cap(self);
        Fight.HitOpts o = edge(self, t, opener(self, Fight.HitOpts.single()));
        if (lv >= 38 && full) o.sure();
        if (lv >= 53) {
            for (int i = 0; i < 3 && t.alive; i++) {
                Fight.HitOpts each = Fight.HitOpts.single();
                each.mult = o.mult;
                each.undodgeable = o.undodgeable;
                if (fight.hit(self, t, 0.4, P, each).landed()) gain(fight, self, t, 1);
            }
        } else {
            Fight.Result r = fight.hit(self, t, 1.0, P, o);
            if (r.landed()) gain(fight, self, t, lv >= 2 && onMark && m >= 3 ? 2 : 1);
            // Twin Thrust: only the first Thrust a turn strikes twice (sim, 16 November 2026)
            if (lv >= 13 && full && t.alive && self.twinTurn != fight.turnNo) {
                self.twinTurn = fight.turnNo;
                if (fight.hit(self, t, TWIN_PCT, P, Fight.HitOpts.single()).landed()) gain(fight, self, t, 1);
            }
        }
        if (lv >= 25 && onMark && m >= 3 && t.alive) fight.bleed(self, t, 1);
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (self.wallTurns > 0) self.wallTurns--;
        if (self.intentRounds > 0) self.intentRounds--;
        self.unstoppable = false;
        if (self.landing) {
            self.landing = false;
            Fighter mark = fight.get(self.mark);
            if (self.learned(35) && mark != null && mark.alive && !mark.untargetable && !mark.hidden) {
                if (fight.hit(self, mark, 1.5, P, Fight.HitOpts.single()).landed()) gain(fight, self, mark, 2);
            }
            if (self.learned(46)) self.vaultStrike = true;
        }
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        Fighter mark = fight.get(self.mark);
        if (mark == null || !mark.alive) {
            self.mark = -1;
            self.momentum = 0;
        } else if (!self.hitMark && self.intentRounds == 0) {
            self.momentum = Math.max(0, self.momentum - (self.learned(20) ? 1 : 2));
        }
        self.hitMark = false;
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        if (self.wallTurns <= 0 || !attacker.alive || attacker.side == self.side) return;
        Fight.Result r = fight.hit(self, attacker, 0.8, P, Fight.HitOpts.effect());
        if (r.landed() && self.learned(9) && attacker.id == self.mark) {
            self.momentum = Math.min(cap(self), self.momentum + 1);
        }
        if (self.learned(18)) o.times(0.7);
    }

    @Override
    public void knockedDown(Fight fight, Fighter self) {
        self.momentum = 0;
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        double m = 1;
        if (type.physical() && self.wallTurns > 0) m *= 0.75;
        if (type.physical() && self.learned(40) && self.momentum >= cap(self)) m *= 0.85;
        return m;
    }

    @Override
    public double critBonus(Fight fight, Fighter self, Fighter target) {
        return self.learned(30) ? WEAK_POINT * self.momentum : 0;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return self.learned(60) ? 1.15 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        Fighter mark = fight.get(self.mark);
        if (mark == null || !mark.alive || self.momentum == 0) return 0;
        double per = (self.learned(21) ? 0.25 : self.learned(4) ? 0.12 : 0.05) * (self.learned(43) ? 1.2 : 1);
        return v.worth(mark, self.momentum * per * self.p.physAtk() * 0.6);
    }
}
