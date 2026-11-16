package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.List;

/**
 * Thunder Arts v0.4 (docs/games/xianxia/branches/lightning.md): Lightning damage that puts Charge on enemies (up to 5,
 * fading 1 a turn), and skills that spend it. Every upgrade is read from the fighter's level.
 */
public final class ThunderKit implements Kit {

    public static final ThunderKit INSTANCE = new ThunderKit();

    static final Skill SPARK = new Skill("spark", "Spark", "damage", 1, 0, 1, true);
    static final Skill ARC = new Skill("arc", "Arc", "damage", 2, 1, 3, true);
    static final Skill BOLT = new Skill("bolt", "Lightning Bolt", "damage", 3, 3, 8, true);
    static final Skill STEP = new Skill("step", "Thunder Step", "movement", 1, 3, 11, false);
    static final Skill BARRIER = new Skill("barrier", "Lightning Barrier", "defense", 2, 4, 21, false);
    static final Skill RIDE = new Skill("ride", "Storm Ride", "movement", 2, 5, 31, false);
    static final Skill JUDGMENT = new Skill("judgment", "Heaven's Judgment", "damage", 4, 4, 41, true);
    static final Skill DOMAIN = new Skill("domain", "Tribulation Domain", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(SPARK, ARC, BOLT, STEP, BARRIER, RIDE, JUDGMENT, DOMAIN);

    static final DamageType L = DamageType.LIGHTNING;
    /** Band Lv 6-15 tuning (sim, 16 November 2026): Lightning Bolt's %, Ionised's resistance per Charge. */
    static final double BOLT_PCT = 3.2;
    static final double IONISED = 0.02;
    static final double STEP_DODGE = 0.30;
    static final double BOLT_PARALYZE = 0.30;
    /** Band Lv 16-25: Full Discharge's %. */
    static final double DISCHARGE_PCT = 2.0;
    static final double BARRIER_RESTORE = 0.25;
    static final double BARRIER_PARALYZE = 0.15;
    static final int CONDUCTIVE = 1;
    static final int FORKED_LV = 16;
    static final double BOLT_PER_CHARGE = 0.15;

    @Override
    public String id() {
        return "thunder";
    }

    @Override
    public DamageType mainType() {
        return L;
    }

    @Override
    public List<Skill> skills() {
        return SKILLS;
    }

    @Override
    public double perTurnPct(Fighter self) {
        return 4.0;
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(3) ? 0.25 : 0;
    }

    static int count(int level, int... at) {
        int n = 0;
        for (int l : at) if (level >= l) n++;
        return n;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.res.put(L, 0.05 * count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44));
        self.paralyzeRes = 0.05 * count(self.level, 5, 12, 17, 22, 27, 32, 37, 42);
        self.res.put(DamageType.EARTH, -0.05 * count(self.level, 10, 20, 30, 40, 50, 60));
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "domain" -> self.domainRounds == 0;
            case "barrier" -> !self.barrier;
            default -> true;
        };
    }

    /** Tribulation Domain's +15% to every Paralyze chance while it lasts. */
    double domainBonus(Fighter self) {
        return self.domainRounds > 0 ? 0.15 : 0;
    }

    /** Capacitor: stored Charge spent by the next Lightning skill, +15% each. */
    double spendStored(Fighter self) {
        double m = 1 + 0.15 * self.stored;
        self.stored = 0;
        return m;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "spark" -> spark(fight, self, t, spendStored(self));
            case "arc" -> arc(fight, self, t, spendStored(self));
            case "bolt" -> bolt(fight, self, t, spendStored(self));
            case "step" -> {
                self.dodgeBonus += STEP_DODGE;
                self.actFirst = true;
                if (lv >= 15) self.afterimage = true;
                if (lv >= 36) {
                    Fighter e = fight.mostCharged(self, List.of());
                    if (e != null) spark(fight, self, e, 1);
                }
            }
            case "barrier" -> {
                self.sa = Math.min(self.maxSa, self.sa + BARRIER_RESTORE * self.maxSa);
                self.barrier = true;
                self.barrierStruck = 0;
                if (lv >= 46) self.grounding = true;
            }
            case "ride" -> {
                self.untargetable = true;
                self.riding = true;
            }
            case "judgment" -> judgment(fight, self, t, spendStored(self));
            case "domain" -> {
                self.domainRounds = lv >= 59 ? 4 : 3;
                // The heavens answer at once: a bolt on every enemy
                for (Fighter e : fight.enemiesOf(self)) {
                    if (fight.hit(self, e, 1.2, L, Fight.HitOpts.area()).landed()) fight.addCharge(e, 1);
                }
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    void spark(Fight fight, Fighter self, Fighter t, double mult) {
        int lv = self.level;
        int before = t.charge;
        if (lv >= 25 && before >= 5) {
            // Full Discharge
            t.charge = 0;
            Fight.Result r = fight.hit(self, t, DISCHARGE_PCT, L, Fight.HitOpts.single().times(mult));
            // Its Paralyze is certain, but it counts as the turn's Spark Paralyze on that enemy (band Lv 16-25)
            if (r.landed() && t.sparkTurn != fight.turnNo) {
                t.sparkTurn = fight.turnNo;
                fight.paralyze(self, t, 1, true);
            }
        } else {
            Fight.Result r = fight.hit(self, t, 1.0, L, Fight.HitOpts.single().times(mult));
            if (r.landed()) {
                fight.addCharge(t, 1);
                // Only the first Spark a turn on each enemy can Paralyze it (sim, 16 November 2026)
                if (t.sparkTurn != fight.turnNo) {
                    t.sparkTurn = fight.turnNo;
                    double pc = 0.10 + (lv >= 4 ? 0.05 * before : 0) + domainBonus(self);
                    fight.paralyze(self, t, pc, false);
                }
            }
            if (lv >= 13 && before >= 3) {
                Fighter e = fight.mostCharged(self, List.of(t));
                if (e != null && fight.hit(self, e, 0.5, L, Fight.HitOpts.area()).landed()) fight.addCharge(e, 1);
            }
        }
        if (lv >= 47) for (Fighter e : fight.enemiesOf(self)) if (e != t) fight.addCharge(e, 1);
    }

    void arc(Fight fight, Fighter self, Fighter t, double mult) {
        int lv = self.level;
        int before = t.charge;
        List<Fighter> hit = new ArrayList<>();
        Fight.Result r = fight.hit(self, t, 1.6, L, Fight.HitOpts.single().times(mult));
        if (r.landed()) fight.addCharge(t, 1);
        hit.add(t);
        int jumps = lv >= 33 ? 3 : 1;
        if (lv >= FORKED_LV && before >= 2) jumps = Math.max(jumps, 2);
        double pct = 0.8;
        boolean returned = false;
        for (int j = 0; j < jumps; j++) {
            Fighter next = fight.mostCharged(self, hit);
            if (next == null) {
                if (lv >= 57 && !returned) {
                    // Endless Chain: back once to one already hit
                    returned = true;
                    next = fight.mostCharged(self, List.of(t));
                    if (next == null) next = t.alive ? t : null;
                } else if (j == 0 && lv >= 26 && t.alive) {
                    // Return Arc: no second enemy, the jump comes back for half
                    fight.hit(self, t, pct / 2, L, Fight.HitOpts.area());
                    break;
                }
            }
            if (next == null) break;
            if (j > 0) pct *= 1 - (lv >= 45 && next.charge > 0 ? 0.10 : 0.20);
            if (lv >= 48) next.sa = Math.max(0, next.sa - 0.2 * next.maxSa);
            Fight.Result jr = fight.hit(self, next, pct, L, Fight.HitOpts.area());
            if (jr.landed()) fight.addCharge(next, lv >= 6 ? 2 : 1);
            hit.add(next);
        }
    }

    void bolt(Fight fight, Fighter self, Fighter t, double mult) {
        int lv = self.level;
        int consumed = t.charge;
        t.charge = 0;
        Fight.Result r = fight.hit(self, t, BOLT_PCT + BOLT_PER_CHARGE * consumed, L, Fight.HitOpts.single().times(mult));
        double w = r.landed() ? fight.paralyze(self, t, BOLT_PARALYZE + domainBonus(self), false) : 0;
        if (lv >= 9 && consumed >= 3) t.noSpellRegen = true;
        if (lv >= 18 && consumed > 0) {
            List<Fighter> others = new ArrayList<>(fight.enemiesOf(self));
            others.remove(t);
            for (int i = 0; i < consumed && !others.isEmpty(); i++) {
                fight.hit(self, others.get(i % others.size()), 0.25, L, Fight.HitOpts.area());
            }
        }
        if (lv >= 28 && fight.happens(w)) self.cd.put(BOLT.id(), 0);
        if (lv >= 38) for (Fighter e : fight.enemiesOf(self)) if (e != t && e.paralyzed) fight.hit(self, e, 0.5, L, Fight.HitOpts.area());
        if (lv >= 55) {
            Fighter second = t.alive ? t : fight.mostCharged(self, List.of());
            if (second != null) fight.hit(self, second, 0.5, L, Fight.HitOpts.single());
        }
    }

    void judgment(Fight fight, Fighter self, Fighter t, double mult) {
        int lv = self.level;
        boolean broken = t.sa <= 0;
        int consumed = lv >= 43 ? t.charge : 0;
        if (consumed > 0) t.charge = 0;
        Fight.HitOpts o = Fight.HitOpts.single().times(mult);
        if (lv >= 58) o.sure();
        Fight.Result r = fight.hit(self, t, 5.0 + 0.3 * consumed, L, o);
        if (r.landed() && broken && t.alive) fight.paralyze(self, t, 1, true);
        if (lv >= 49 && r.killed() && r.overflow() > 0) {
            Fighter e = fight.mostCharged(self, List.of(t));
            if (e != null) {
                Fight.HitOpts flat = Fight.HitOpts.effect();
                flat.flat = r.overflow();
                fight.hit(self, e, 0, L, flat);
            }
        }
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        int lv = self.level;
        if (self.barrier) {
            if (lv >= 56 && self.stored > 0) {
                Fighter e = fight.mostCharged(self, List.of());
                if (e != null) fight.hit(self, e, 0.4 * self.stored, L, Fight.HitOpts.effect());
                self.stored = 0;
            }
            self.barrier = false;
            self.grounding = false;
        }
        if (self.riding) {
            self.riding = false;
            if (lv >= 35) for (Fighter e : fight.enemiesOf(self)) fight.addCharge(e, 1);
            if (lv >= 54) {
                Fighter e = fight.mostCharged(self, List.of());
                if (e != null) fight.hit(self, e, 1.5, L, Fight.HitOpts.single());
            }
        }
        if (self.domainRounds > 0) {
            if (lv >= 52) {
                Fighter e = fight.mostCharged(self, List.of());
                if (e != null) {
                    boolean full = e.charge >= 5;
                    if (full) e.charge = 0;
                    Fight.Result r = fight.hit(self, e, full ? 2.2 : 1.2, L, Fight.HitOpts.area());
                    if (r.landed() && !full) fight.addCharge(e, 1);
                }
            }
            self.domainRounds--;
        }
    }

    @Override
    public void enemyTurnStart(Fight fight, Fighter self, Fighter enemy) {
        if (self.domainRounds > 0) fight.addCharge(enemy, 1);
    }

    @Override
    public void afterAttacked(Fight fight, Fighter self, Fighter attacker, Fight.Result r) {
        if (!self.barrier || !attacker.alive || attacker.side == self.side) return;
        // Once per attacker while it lasts (band Lv 16-25): it struck back at every hit, so many small hits fed it
        long bit = 1L << (attacker.id & 63);
        if ((self.barrierStruck & bit) != 0) return;
        self.barrierStruck |= bit;
        Fight.Result back = fight.hit(self, attacker, 0.6, L, Fight.HitOpts.effect());
        if (back.landed() && attacker.alive) fight.paralyze(self, attacker, BARRIER_PARALYZE + domainBonus(self), false);
        if (self.learned(23)) self.stored = Math.min(5, self.stored + 1);
        if (self.learned(46)) fight.addCharge(attacker, 1);
    }

    @Override
    public void dodged(Fight fight, Fighter self, Fighter attacker) {
        if (self.afterimage) {
            fight.addCharge(fight.owner(attacker), 2);
            self.afterimage = false;
        }
    }

    @Override
    public void paralyzed(Fight fight, Fighter self, Fighter target, double w) {
        if (self.learned(20) && fight.happens(w)) fight.addCharge(target, CONDUCTIVE);
        if (self.learned(40)) self.sa = Math.min(self.maxSa, self.sa + 0.1 * self.maxSa * w);
    }

    @Override
    public double critBonus(Fight fight, Fighter self, Fighter target) {
        return self.learned(50) && target.paralyzed ? 0.10 : 0;
    }

    @Override
    public double resIgnore(Fight fight, Fighter self, Fighter target, DamageType type) {
        if (type != L) return 0;
        return (self.learned(10) ? IONISED * target.charge : 0) + (self.learned(30) ? 0.15 : 0);
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return self.learned(60) && type == L ? 1.15 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double atk = self.p.spellAtk();
        double perCharge = 0.2 * (self.learned(43) ? 1.5 : 1) * (self.learned(10) ? 1.1 : 1);
        double value = 0;
        for (Fighter e : fight.enemiesOf(self)) value += v.worth(e, e.charge * perCharge * atk * 0.5);
        if (self.stored > 0) value += v.worthOnAverage(self, 0.15 * self.stored * atk * 3.0 * 0.7);
        if (self.domainRounds > 0) {
            int n = fight.enemiesOf(self).size();
            value += v.worthOnAverage(self, self.domainRounds * n * perCharge * atk * 0.6);
        }
        return value;
    }
}
