package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Fire Arts v0.2 (docs/games/xianxia/branches/fire.md): Fire spells that leave Burn on the enemies, and Heat on you,
 * stoked by every Fire skill, +4% Fire damage each, burning you past the line.
 */
public final class FireKit implements Kit {

    public static final FireKit INSTANCE = new FireKit();

    static final Skill PALM = new Skill("palm", "Fire Palm", "damage", 1, 0, 1, true);
    static final Skill BALL = new Skill("ball", "Fireball", "damage", 2, 1, 3, true);
    static final Skill SHROUD = new Skill("shroud", "Ember Shroud", "defense", 2, 3, 8, false);
    static final Skill STEP = new Skill("step", "Blazing Step", "movement", 1, 3, 11, false);
    static final Skill IGNITE = new Skill("ignite", "Ignite", "damage", 2, 2, 21, true);
    static final Skill SEA = new Skill("sea", "Sea of Flames", "damage", 3, 4, 31, true);
    static final Skill NOVA = new Skill("nova", "Supernova", "damage", 4, 4, 41, true);
    static final Skill PHOENIX = new Skill("phoenix", "Phoenix Body", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(PALM, BALL, SHROUD, STEP, IGNITE, SEA, NOVA, PHOENIX);

    static final DamageType F = DamageType.FIRE;

    /** Tuning knobs (sim); system properties fire.* override them while tuning. */
    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("fire." + k, String.valueOf(v)));
    }

    static final double PALM_PCT = d("palm", 0.9), BALL_PCT = d("ball", 1.5), BALL_GREATER = d("greater", 1.8),
            SPLASH = d("splash", 0.5), HEAT_PER = d("heat", 0.04), OVERHEAT = d("overheat", 0.03),
            BURN = d("burn", 0.6), IGNITE_X = d("ignite", 0.8), SEA_PCT = d("sea", 1.4), NOVA_PCT = d("nova", 4.5),
            NOVA_PER = d("novaper", 0.6), SHROUD_DR = d("shroud", 0.7), SEARING = d("searing", 0.035), COOL = d("cool", 3);

    @Override
    public String id() {
        return "fire";
    }

    @Override
    public DamageType mainType() {
        return F;
    }

    @Override
    public List<Skill> skills() {
        return SKILLS;
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(3) ? 0.25 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.res.put(F, 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44));
        self.slowRes = 0.05 * ThunderKit.count(self.level, 5, 12, 17, 22, 27, 32, 37, 42);
        self.res.put(DamageType.WATER, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        self.heat = 0;
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == BALL && self.learned(55)) return (int) d("twinsuns", 0);
        if (skill == STEP && self.learned(57)) return 2;
        if (skill == NOVA && self.learned(48)) return 3;
        return skill.cooldown();
    }

    @Override
    public int ap(Fighter self, Skill skill) {
        boolean fire = skill == PALM || skill == BALL || skill == IGNITE || skill == SEA || skill == NOVA;
        if (self.afterburn && fire) return Math.max(1, skill.ap() - 1);
        return skill.ap();
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "ignite" -> target != null && fight.burnStacks(target) > 0;
            case "nova" -> self.heat >= 3;
            case "step" -> self.heat >= 1 || self.learned(15);
            case "phoenix" -> self.phoenixRounds == 0;
            case "shroud" -> self.shroudTurns == 0;
            default -> true;
        };
    }

    double cap(Fighter self) {
        return self.phoenixRounds > 0 ? 15 : 10;
    }

    void stoke(Fighter self, double n) {
        self.heat = Math.min(cap(self), self.heat + n);
    }

    int maxStacks(Fighter self) {
        return 3;
    }

    int turns(Fighter self) {
        return self.learned(25) ? 4 : 3;
    }

    void burn(Fight fight, Fighter self, Fighter t, int stacks) {
        fight.burn(self, t, stacks, turns(self), maxStacks(self), BURN * (self.learned(30) ? d("searheat", 2.0) : 1), false);
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        boolean cheap = self.afterburn;
        switch (skill.id()) {
            case "palm" -> {
                int stacks = fight.burnStacks(t);
                // Melting Palm (Lv 47): on 3+ Burn it strips 10% of the target's max spell armour first
                if (lv >= 47 && stacks >= 3) t.sa = Math.max(0, t.sa - d("melt", 0.1) * t.maxSa);
                double pct = PALM_PCT + (lv >= 13 ? SEARING * stacks : 0);
                Fight.Result r = fight.hit(self, t, pct, F, Fight.HitOpts.single());
                if (r.landed()) burn(fight, self, t, lv >= 4 && stacks > 0 ? (int) d("kindling", 2) : 1);
                stoke(self, 1);
            }
            case "ball" -> {
                double main = lv >= 16 ? BALL_GREATER : BALL_PCT;
                double splash = lv >= 35 && self.heat >= 7 && d("meteor", 1) > 0 ? main : SPLASH;
                Fight.Result r = fight.hit(self, t, main, F, Fight.HitOpts.single());
                if (r.landed()) burn(fight, self, t, 1);
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (e == t || !e.alive) continue;
                    Fight.Result s = fight.hit(self, e, splash, F, Fight.HitOpts.area());
                    if (lv >= 6 && s.landed() && d("spread", 1) > 0) burn(fight, self, e, 1);
                }
                stoke(self, 2);
            }
            case "shroud" -> {
                self.shroudTurns = 1;
                if (lv >= 9) self.banked = true;
                // Purifying Fire (Lv 53): the damage over time on you burns away
                if (lv >= 53) self.dots.clear();
            }
            case "step" -> {
                double vent = Math.min(3, self.heat);
                self.heat -= vent;
                if (lv >= 26) fight.heal(self, 0.03 * self.maxHp * vent);
                self.actFirst = true;
                for (Fighter e : fight.enemiesOf(self)) if (e.alive) burn(fight, self, e, lv >= 46 ? 2 : 1);
                if (lv >= 15 && d("afterburn", 1) > 0) self.afterburn = true;
            }
            case "ignite" -> {
                int stacks = fight.burnStacks(t);
                double left = 0;
                for (Fighter.Dot dd : t.dots) if (dd.kind.equals("burn")) left += dd.amount * dd.turns;
                Fight.Result r = fight.hit(self, t, 1.0, F, Fight.HitOpts.single());
                boolean killed = r.killed();
                if (r.landed() && t.alive) {
                    t.dots.removeIf(dd -> dd.kind.equals("burn"));
                    Fight.HitOpts burst = Fight.HitOpts.effect();
                    burst.flat = left * (lv >= 54 ? d("deton", 1.3) : IGNITE_X);
                    burst.times(d("igniteall", 1));
                    killed |= fight.hit(self, t, 0, F, burst).killed();
                    if (lv >= 28 && t.alive) burn(fight, self, t, 1);
                    if (lv >= 23 && stacks >= 3) for (Fighter e : fight.enemiesOf(self)) if (e != t && e.alive) burn(fight, self, e, 1);
                }
                if (lv >= 38 && killed) for (Fighter e : fight.enemiesOf(self)) if (e.alive) burn(fight, self, e, 2);
                stoke(self, 2);
            }
            case "sea" -> {
                double pct = lv >= 45 ? d("firestorm", 3.2) : SEA_PCT;
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (!e.alive) continue;
                    if (fight.hit(self, e, pct, F, Fight.HitOpts.area()).landed()) burn(fight, self, e, 1);
                }
                self.fieldRounds = lv >= 33 ? (int) d("rain", 3) : 2;
                stoke(self, 3);
            }
            case "nova" -> {
                double pct = NOVA_PCT + NOVA_PER * self.heat;
                if (d("novaoff", 0) > 0) pct = 0;
                if (lv >= 43) {
                    pct += 0.2 * fight.burnStacks(t);
                    t.dots.removeIf(dd -> dd.kind.equals("burn"));
                }
                // The bonus from Heat counts on this blow, then the furnace is empty
                double mult = damageMult(fight, self, F, false);
                self.heat = 0;
                Fight.HitOpts o = Fight.HitOpts.single();
                o.times(mult / damageMult(fight, self, F, false));
                Fight.Result r = fight.hit(self, t, pct, F, o);
                if (lv >= 56 && r.dealt() > 0 && d("hyper", 1) > 0) {
                    for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                        if (e == t || !e.alive) continue;
                        Fight.HitOpts h = Fight.HitOpts.effect();
                        h.flat = 0.5 * r.dealt() / damageMult(fight, self, F, false);
                        fight.hit(self, e, 0, F, h);
                    }
                }
            }
            case "phoenix" -> self.phoenixRounds = lv >= 52 ? 4 : 3;
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (cheap && skill != STEP && ap(self, skill) < skill.ap()) self.afterburn = false;
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (self.banked) self.banked = false;
        else self.heat = Math.max(0, self.heat - COOL);
        self.shroudTurns = 0;
        if (self.fieldRounds > 0) self.fieldRounds--;
        if (self.phoenixRounds > 0) {
            self.phoenixRounds--;
            if (self.phoenixRounds == 0) self.heat = Math.min(10, self.heat);
        }
    }

    @Override
    public void enemyTurnStart(Fight fight, Fighter self, Fighter enemy) {
        // Sea of Flames: the field Burns each enemy as its turn starts (Eternal Pyre, Lv 58: through Fire resistance)
        if (self.fieldRounds > 0 && enemy.alive && !enemy.summon) {
            fight.burn(self, enemy, 1, turns(self), maxStacks(self), BURN * (self.learned(30) ? d("searheat", 2.0) : 1), self.learned(58));
        }
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        self.afterburn = false;
        double line = self.learned(10) ? d("furnace", 6) : 6;
        if (self.phoenixRounds > 0 || self.heat <= line) return;
        double amount = (self.heat - line) * OVERHEAT * self.maxHp * (self.learned(40) ? 0.5 : 1) * (self.learned(10) ? d("ofurnace", 2.0 / 3) : 1);
        Fight.HitOpts o = Fight.HitOpts.effect();
        o.dot = true;
        o.flat = amount / damageMult(fight, self, F, false);
        fight.say(self + " overheats");
        // Burning Heart (Lv 20): Overheat never takes you below 1 HP
        if (self.learned(20)) o.flat = Math.min(o.flat, Math.max(0, self.hp - 1) / damageMult(fight, self, F, false));
        fight.hit(self, self, 0, F, o);
    }

    @Override
    public void afterAttacked(Fight fight, Fighter self, Fighter attacker, Fight.Result r) {
        if (self.shroudTurns <= 0 || !r.landed()) return;
        stoke(self, 1);
        Fighter at = fight.owner(attacker);
        if (at == null || !attacker.alive || at.side == self.side) return;
        boolean physical = attacker.summon || at.kit.mainType().physical();
        if (self.learned(18)) burn(fight, self, attacker, (int) d("aura", 2));
        else if (physical) burn(fight, self, attacker, 1);
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        if (self.shroudTurns > 0) return self.learned(36) ? d("firebody", 0.6) : SHROUD_DR;
        return 1;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        if (type != F) return 1;
        double m = 1 + (self.learned(50) ? 0.05 : HEAT_PER) * self.heat;
        if (self.learned(60)) m *= 1.15;
        return m;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double value = 0;
        // Heat is damage to come, until it burns you
        value += v.worthOnAverage(self, (self.learned(50) ? 0.05 : HEAT_PER) * self.heat * self.p.spellAtk() * 3);
        double line = self.learned(10) ? d("furnace", 6) : 6;
        if (self.phoenixRounds == 0 && self.heat - 1 > line) {
            value -= v.heal(self, (self.heat - 1 - line) * OVERHEAT * self.maxHp * (self.learned(40) ? 0.5 : 1)) * 1.5;
        }
        if (self.fieldRounds > 0) {
            for (Fighter e : fight.enemiesOf(self)) if (e.alive) value += v.worth(e, 0.2 * self.p.spellAtk() * self.fieldRounds * 2);
        }
        return value;
    }
}
