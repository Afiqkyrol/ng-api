package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Saber Arts v0.2 (docs/games/xianxia/branches/saber.md): heavy physical cuts with a saber (no piercing, more
 * attack). AP left unspent at the end of a turn becomes Heft, which the next heavy swing spends for more damage; its
 * blows leave the enemy Sundered, so its armour soaks physical hits worse.
 */
public final class SaberKit implements Kit {

    public static final SaberKit INSTANCE = new SaberKit();

    static final Skill HEAVY = new Skill("heavy", "Heavy Cut", "damage", 2, 0, 1, true);
    static final Skill POMMEL = new Skill("pommel", "Pommel Strike", "damage", 1, 1, 3, true);
    static final Skill BRACE = new Skill("brace", "Brace", "defense", 1, 2, 8, false);
    static final Skill DRAW = new Skill("draw", "Retreating Draw", "movement", 1, 3, 11, false);
    static final Skill SUNDER = new Skill("sunder", "Sunder Blow", "damage", 3, 2, 21, true);
    static final Skill WHIRL = new Skill("whirl", "Whirlwind Slash", "damage", 3, 3, 31, true);
    static final Skill MOUNTAIN = new Skill("mountain", "Mountain-Splitting Saber", "damage", 4, 4, 41, true);
    static final Skill HEAVEN = new Skill("heaven", "Unsheathed Heaven", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(HEAVY, POMMEL, BRACE, DRAW, SUNDER, WHIRL, MOUNTAIN, HEAVEN);

    static final DamageType P = DamageType.PHYSICAL;

    /** Tuning knobs (sim); system properties saber.* override them while tuning. */
    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("saber." + k, String.valueOf(v)));
    }

    static final double HEAVY_PCT = d("heavy", 2.1), POMMEL_PCT = d("pommel", 0.7), HEFT_PER = d("heft", 0.25),
            SUNDER_X = d("sunder", 0.45), BRACE_DR = d("brace", 0.65), DRAW_DR = d("draw", 0.5), SUNDER_PCT = d("sunderpct", 2.3),
            SUNDER_BONUS = d("sunderbonus", 0.5), WHIRL_PCT = d("whirl", 1.5), MOUNTAIN_PCT = d("mountain", 4.5),
            MOUNTAIN_PER = d("mountainper", 0.35), SPLITTER = d("splitter", 0.3);

    @Override
    public String id() {
        return "saber";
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
        return self.learned(31) ? 0.25 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.knockdownRes = d("kdres", 0.05) * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44);
        self.bleedRes = 0.05 * ThunderKit.count(self.level, 5, 12, 17, 22, 27, 32, 37, 42);
        self.res.put(DamageType.ICE, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        self.heft = 0;
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == BRACE && self.learned(36)) return 1;
        if (skill == DRAW && self.learned(57)) return 2;
        if (skill == WHIRL && self.learned(48)) return 2;
        if (skill == SUNDER && self.learned(54)) return 1;
        return skill.cooldown();
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "heaven" -> self.unsheathedRounds == 0;
            case "brace" -> self.braceTurns == 0;
            case "draw" -> self.drawTurns == 0;
            default -> true;
        };
    }

    double cap(Fighter self) {
        if (self.unsheathedRounds > 0 && self.learned(59)) return 8;
        return self.learned(50) ? 6 : self.learned(10) ? d("hand", 5) : 4;
    }

    void gain(Fighter self, double n) {
        self.heft = Math.min(cap(self), self.heft + n);
    }

    double per(Fighter self) {
        return self.learned(25) ? d("measured", 0.27) : HEFT_PER;
    }

    /** A heavy swing spends all Heft: the multiplier it gives. */
    double spend(Fighter self, double per) {
        double m = 1 + per * self.heft;
        self.heft = 0;
        return m;
    }

    void sunder(Fight fight, Fighter self, Fighter t) {
        if (t == null || !t.alive) return;
        t.sunderTurns = Math.max(t.sunderTurns, 2);
        t.sunder = Math.max(t.sunder, self.learned(40) ? d("broken", 0.5) : SUNDER_X);
    }

    /** No bonus on Sundered enemies of its own: the Sunder is the bonus, for every physical hit (sim, 17 November 2026). */
    double weight(Fighter self, Fighter t) {
        return 1;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "heavy" -> {
                boolean loaded = self.heft >= 3;
                double pct = HEAVY_PCT + (lv >= 4 && t.sunderTurns > 0 ? d("bone", 0.3) : 0);
                Fight.HitOpts o = Fight.HitOpts.single().times(spend(self, per(self)) * weight(self, t));
                Fight.Result r = fight.hit(self, t, pct, P, o);
                if (r.landed()) {
                    if (lv >= 13 && d("cleave", 1) > 0) sunder(fight, self, t);
                    // Overhead Chop (Lv 47): at 3+ Heft it Knocks down
                    if (lv >= 47 && loaded && t.alive) fight.knockdown(self, t, 1);
                }
            }
            case "pommel" -> {
                Fight.Result r = fight.hit(self, t, POMMEL_PCT, P, Fight.HitOpts.single().times(weight(self, t)));
                if (r.landed()) {
                    sunder(fight, self, t);
                    if (lv >= 6 && t.alive) fight.knockdown(self, t, d("rattle", 0.15));
                    if (lv >= 53 && t.alive) t.disarmedTurns = Math.max(t.disarmedTurns, 1);
                }
                // Hilt Rhythm (Lv 16): +0.5 Heft; Pommel Rhythm (Lv 35): +1
                if (lv >= 35) gain(self, d("rhythm", 1));
                else if (lv >= 16) gain(self, d("hilt", 0.25));
            }
            case "brace" -> {
                self.braceTurns = 1;
                if (lv >= 58) gain(self, 1);
            }
            case "draw" -> {
                self.drawTurns = 1;
                gain(self, lv >= 15 ? d("coiled", 1.5) : d("drawheft", 1));
            }
            case "sunder" -> {
                boolean was = t.sunderTurns > 0;
                double pct = SUNDER_PCT + (was ? (lv >= 45 ? d("exec", 1.0) : SUNDER_BONUS) : 0);
                Fight.HitOpts o = Fight.HitOpts.single().times(spend(self, per(self)) * weight(self, t));
                Fight.Result r = fight.hit(self, t, pct, P, o);
                if (r.landed() && t.alive) {
                    if (lv >= 28) t.pa = Math.max(0, t.pa * (1 - d("split", 0.25)));
                    if (lv >= 23 && was && d("deepwound", 1) > 0) fight.bleed(self, t, 1);
                    sunder(fight, self, t);
                }
            }
            case "whirl" -> {
                double pct = lv >= 56 ? d("typhoon", 3.0) : lv >= 33 ? d("cyclone", 1.7) : WHIRL_PCT;
                double m = spend(self, per(self));
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (!e.alive) continue;
                    boolean was = e.sunderTurns > 0;
                    Fight.Result r = fight.hit(self, e, pct, P, Fight.HitOpts.area().times(m * weight(self, e)));
                    if (r.landed() && e.alive) {
                        if (lv >= 38 && was) fight.bleed(self, e, 1);
                        sunder(fight, self, e);
                    }
                }
            }
            case "mountain" -> {
                boolean was = t.sunderTurns > 0;
                // Splitting a Sundered enemy's armour open first
                if (was) t.pa = Math.max(0, t.pa * (1 - d("open", 1.0)));
                double per = lv >= 55 ? d("heavens", 0.5) : MOUNTAIN_PER;
                Fight.HitOpts o = Fight.HitOpts.single().times(spend(self, per) * weight(self, t));
                Fight.Result r = fight.hit(self, t, MOUNTAIN_PCT, P, o);
                if (r.killed() && lv >= 43) gain(self, 2);
                if (lv >= 49) for (Fighter e : fight.enemiesOf(self)) sunder(fight, self, e);
                else if (r.landed()) sunder(fight, self, t);
            }
            case "heaven" -> {
                self.unsheathedRounds = lv >= 52 ? 4 : 3;
                gain(self, d("heavengain", 1.5));
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        self.braceTurns = 0;
        self.drawTurns = 0;
        if (self.unsheathedRounds > 0) {
            self.unsheathedRounds--;
            gain(self, d("heavengain", 1.5));
        }
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        // The AP you didn't spend is the swing you held back
        if (self.apLeft > 0) gain(self, self.apLeft);
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        Fighter at = fight.owner(attacker);
        if (at == null || at.side == self.side) return;
        boolean physical = attacker.summon || at.kit.mainType().physical();
        if (self.drawTurns > 0 && o.single && physical) {
            o.times(self.learned(46) ? d("longdraw", 0.3) : DRAW_DR);
            if (self.learned(26) && d("bait", 1) > 0) sunder(fight, self, at);
        }
        if (at.disarmedTurns > 0) o.times(0.8);
    }

    @Override
    public void afterAttacked(Fight fight, Fighter self, Fighter attacker, Fight.Result r) {
        // Loaded Guard (Lv 9): each hit taken while Braced loads the swing
        if (self.braceTurns > 0 && self.learned(9) && r.landed()) gain(self, d("loaded", 0.5));
    }

    /** Unbowed (Lv 20): a Knockdown or Stun on you loads 1 Heft. */
    @Override
    public void knockedDown(Fight fight, Fighter self) {
        if (self.learned(20)) gain(self, d("unbowed", 0.5));
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        if (self.braceTurns > 0) return self.learned(18) ? d("weathered", 0.6) : BRACE_DR;
        return 1;
    }

    @Override
    public double critBonus(Fight fight, Fighter self, Fighter target) {
        return self.learned(30) ? 0.02 * self.heft : 0;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return self.learned(60) ? 1.15 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        // Heft is damage to come on the next heavy swing; Unsheathed Heaven brings 2 more each round it has left
        double heft = self.heft + d("heavenvalue", 0.6) * d("heavengain", 1.5) * self.unsheathedRounds;
        if (heft <= 0) return 0;
        return v.worthOnAverage(self, heft * per(self) * self.p.physAtk() * d("heftvalue", 2.4));
    }
}
