package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Shadow Arts v0.2 (docs/games/xianxia/branches/shadow.md): physical strikes through a dagger's 100% piercing, and
 * Hidden: no single-target attack can choose you, and your first attack from it is an Ambush (a certain crit, +50%).
 * Tuned against the baseline arts, never the other way (01-paths-and-branches.md, Balance baseline).
 */
public final class ShadowKit implements Kit {

    public static final ShadowKit INSTANCE = new ShadowKit();

    static final Skill BACKSTAB = new Skill("backstab", "Backstab", "damage", 1, 0, 1, true);
    static final Skill VANISH = new Skill("vanish", "Vanish", "movement", 2, 2, 3, false);
    static final Skill TWIN = new Skill("twin", "Twin Fangs", "damage", 2, 1, 8, true);
    static final Skill SMOKE = new Skill("smoke", "Smoke Bomb", "defense", 2, 4, 11, false);
    static final Skill EXECUTION = new Skill("execution", "Execution", "damage", 3, 3, 21, true);
    static final Skill STEP = new Skill("step", "Shadow Step", "movement", 1, 3, 31, true);
    static final Skill LOTUS = new Skill("lotus", "Death Lotus", "damage", 4, 4, 41, false);
    static final Skill NIGHT = new Skill("night", "Moonless Night", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(BACKSTAB, VANISH, TWIN, SMOKE, EXECUTION, STEP, LOTUS, NIGHT);

    static final DamageType P = DamageType.PHYSICAL;
    /** An Ambush: a certain crit, and +50% on top. */
    static final double AMBUSH = 1.5;
    /** Band Lv 1-5 tuning (sim, 17 November 2026). */
    static final double BACKSTAB_PCT = 1.1;
    /** Band Lv 16-25 tuning. */
    static final double PATIENT = 0.10;
    static final double EXEC_PCT = 3.0;
    /** Band Lv 26-35 tuning. */
    static final double STEP_DODGE = 0.15;
    static final double FLURRY_PCT = 0.5;
    /** Bloodletter: Bleeds +25% (band Lv 26-35; designed +50%). */
    static final double BLOODLETTER = 0.25;
    static final double LOW_BLOOD = 0.6;
    static final double BLINK_PCT = 0.4;

    @Override
    public String id() {
        return "shadow";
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
    public void setup(Fight fight, Fighter self) {
        self.res.put(DamageType.LIGHT, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
    }

    @Override
    public int ap(Fighter self, Skill skill) {
        return skill == VANISH && self.learned(6) ? 1 : skill.ap();
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == STEP) return self.learned(47) ? 3 : 4;
        return skill.cooldown();
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "vanish" -> !self.hidden;
            case "night" -> self.nightRounds == 0;
            case "step" -> !self.ambushReady;
            default -> true;
        };
    }

    void hide(Fight fight, Fighter self, boolean byVanish) {
        self.hidden = true;
        self.hiddenSince = fight.turnNo;
        self.hiddenByVanish = byVanish;
        fight.say(self + " vanishes");
    }

    boolean ambushing(Fighter self) {
        return self.hidden || self.ambushReady;
    }

    /** The Ambush's options: a certain crit, +50% (+30% after a Vanish with Patient Blade, +25% with Unseen Hand). */
    Fight.HitOpts ambush(Fighter self, Fight.HitOpts o) {
        o.crit = true;
        // Shadow Step's opening is a certain crit without the +50% (band Lv 26-35)
        if (self.hidden || !self.ambushReady) o.times(AMBUSH);
        if (self.patient && self.learned(18)) o.times(1 + PATIENT);
        if (self.learned(40)) o.times(1.25);
        return o;
    }

    /** After an attack: an Ambush is spent and you're revealed (unless it killed, with Lingering Shadow). */
    void struck(Fight fight, Fighter self, boolean wasAmbush, boolean killed) {
        if (!wasAmbush) return;
        self.ambushReady = false;
        self.patient = false;
        if (self.hidden && !(killed && self.learned(10))) {
            self.hidden = false;
            self.hiddenByVanish = false;
        }
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "backstab" -> {
                boolean amb = ambushing(self);
                Fight.HitOpts o = Fight.HitOpts.single();
                if (lv >= 13 && t.hp < 0.3 * t.maxHp) o.times(1.5);
                if (amb) ambush(self, o);
                Fight.Result r = fight.hit(self, t, BACKSTAB_PCT, P, o);
                if (amb && r.landed() && t.alive) {
                    if (lv >= 4) fight.bleed(self, t, 1);
                    if (lv >= 49) fight.knockdown(self, t, 1);
                }
                boolean killed = r.killed();
                // Shadow Flurry (Lv 28): an Ambush Backstab leaves the target Exposed (was: strikes twice, a copy of Twin Thrust)
                if (amb && lv >= 28 && t.alive) t.exposedTurns = Math.max(t.exposedTurns, 1);
                struck(fight, self, amb, killed);
            }
            case "vanish" -> {
                hide(fight, self, true);
                self.patient = true;
                // Fade (Lv 55): the enemies lose your trail: Charge on you ends, and a Spear that marked you loses its mark
                if (lv >= 55) {
                    self.charge = 0;
                    for (Fighter e : fight.enemiesOf(self)) {
                        if (e.mark == self.id) {
                            e.mark = -1;
                            e.momentum = 0;
                        }
                    }
                }
            }
            case "twin" -> {
                boolean amb = ambushing(self);
                int n = lv >= 53 ? 3 : 2;
                int landed = 0;
                boolean killed = false;
                for (int i = 0; i < n && t.alive; i++) {
                    Fight.HitOpts o = Fight.HitOpts.single();
                    if (amb && i == 0) ambush(self, o);
                    Fight.Result r = fight.hit(self, t, i == 2 ? 0.6 : 1.1, P, o);
                    if (r.landed()) {
                        landed++;
                        if (lv >= 16 && r.crit() && t.alive) fight.bleed(self, t, 1);
                    }
                    killed |= r.killed();
                }
                if (lv >= 9 && landed == n && t.alive) t.exposedTurns = lv >= 38 ? 2 : 1;
                if (lv >= 25 && t.alive && t.exposedTurns > 0) killed |= fight.hit(self, t, 0.6, P, Fight.HitOpts.single()).killed();
                struck(fight, self, amb, killed);
            }
            case "smoke" -> {
                self.smokeTurns = 1;
                // Choking Smoke (Lv 26): every enemy is Slowed while the smoke holds
                if (lv >= 26) for (Fighter e : fight.enemiesOf(self)) if (!e.summon) e.slowed = true;
                if (lv >= 15) hide(fight, self, false);
            }
            case "execution" -> {
                // Too heavy to strike from hiding: never an Ambush, and it doesn't spend one (band Lv 16-25)
                boolean amb = false;
                double threshold = lv >= 33 ? LOW_BLOOD : 0.5;
                double pct = EXEC_PCT + (t.hp < threshold * t.maxHp ? (lv >= 54 ? 1.25 : 1.0) : 0);
                Fight.HitOpts o = Fight.HitOpts.single();
                if (amb) ambush(self, o);
                else if (lv >= 45 && t.exposedTurns > 0) o.crit = true;
                Fight.Result r = fight.hit(self, t, pct, P, o);
                struck(fight, self, amb, r.killed());
                if (lv >= 23 && r.killed()) {
                    self.cd.put(EXECUTION.id(), 0);
                    hide(fight, self, false);
                }
            }
            case "step" -> {
                self.ambushReady = true;
                self.dodgeBonus += STEP_DODGE;
                if (lv >= 35) fight.hit(self, t, BLINK_PCT, P, Fight.HitOpts.single());
                // Behind You (Lv 58): the step leaves the enemy Exposed
                if (lv >= 58 && t.alive) t.exposedTurns = Math.max(t.exposedTurns, 1);
            }
            case "lotus" -> {
                boolean amb = ambushing(self);
                boolean allAmbush = amb && self.hidden && lv >= 48;
                int n = lv >= 43 ? 7 : 5;
                boolean killed = false;
                for (int i = 0; i < n; i++) {
                    List<Fighter> es = fight.enemiesOf(self);
                    if (es.isEmpty()) break;
                    Fighter e = es.get(fight.pick(i, es.size()));
                    Fight.HitOpts o = Fight.HitOpts.area();
                    // Lotus in the Dark (band Lv 46-55): from Hidden every strike is a certain crit; only the first is an Ambush
                    if (amb && i == 0) ambush(self, o);
                    else if (allAmbush) o.crit = true;
                    Fight.Result r = fight.hit(self, e, 1.0, P, o);
                    if (lv >= 56 && r.crit() && e.alive) fight.bleed(self, e, 1);
                    killed |= r.killed();
                }
                struck(fight, self, amb, killed);
            }
            case "night" -> {
                self.nightRounds = lv >= 52 ? 4 : 3;
                if (lv >= 59) for (Fighter a : fight.alliesOf(self)) if (a != self && !a.summon) hide(fight, a, false);
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (self.smokeTurns > 0) self.smokeTurns--;
        self.facesUsed = false;
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        if (self.nightRounds > 0) {
            self.nightRounds--;
            hide(fight, self, false);
        }
    }

    @Override
    public void dodged(Fight fight, Fighter self, Fighter attacker) {
        // Thousand Faces (band Lv 46-55): an enemy whose attack misses you is Exposed.
        // Designed: a miss hid you again, which chained, since Hidden makes misses likelier
        Fighter at = fight.owner(attacker);
        if (self.learned(50) && at != null && at.alive) at.exposedTurns = Math.max(at.exposedTurns, 1);
    }

    @Override
    public double critBonus(Fight fight, Fighter self, Fighter target) {
        return self.learned(20) && target.hp < 0.5 * target.maxHp ? 0.10 : 0;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return self.learned(60) ? 1.15 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double atk = self.p.physAtk();
        double cd = self.p.critDmg();
        double normal = 1 + self.p.crit() * (cd - 1);
        double amb = AMBUSH * cd * (self.learned(40) ? 1.25 : 1) * (self.patient && self.learned(18) ? 1 + PATIENT : 1);
        // What the coming Ambush adds over ordinary hits, on about 1.6 AP of attacks
        double extra = atk * 1.6 * Math.max(0, amb - normal);
        double value = 0;
        if (self.hidden || self.ambushReady) value += v.worthOnAverage(self, extra);
        if (self.nightRounds > 0) value += v.worthOnAverage(self, extra * self.nightRounds * 0.6);
        for (Fighter e : fight.enemiesOf(self)) if (e.exposedTurns > 0) value += v.worth(e, atk * 0.4);
        return value;
    }
}
