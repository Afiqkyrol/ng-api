package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Ice Arts v0.2 (docs/games/xianxia/branches/ice.md): Ice spells that leave Chill on the enemies; at 5 Chill an enemy
 * Freezes (it loses AP on its next turn, can't dodge, its armour doesn't regenerate) and a physical hit shatters it.
 */
public final class IceKit implements Kit {

    public static final IceKit INSTANCE = new IceKit();

    static final Skill NEEDLE = new Skill("needle", "Frost Needle", "damage", 1, 0, 1, true);
    static final Skill HAIL = new Skill("hail", "Hailstorm", "damage", 2, 1, 3, true);
    static final Skill MIRROR = new Skill("mirror", "Ice Mirror", "defense", 2, 3, 8, false);
    static final Skill SLIDE = new Skill("slide", "Glacial Slide", "movement", 1, 3, 11, false);
    static final Skill SHATTER = new Skill("shatter", "Frost Shatter", "damage", 3, 3, 21, true);
    static final Skill BLIZZARD = new Skill("blizzard", "Blizzard", "damage", 3, 4, 31, true);
    static final Skill ZERO = new Skill("zero", "Absolute Zero", "damage", 4, 4, 41, true);
    static final Skill WINTER = new Skill("winter", "Eternal Winter", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(NEEDLE, HAIL, MIRROR, SLIDE, SHATTER, BLIZZARD, ZERO, WINTER);

    static final DamageType I = DamageType.ICE;

    /** Tuning knobs (sim); system properties ice.* override them while tuning. */
    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("ice." + k, String.valueOf(v)));
    }

    static final double NEEDLE_PCT = d("needle", 0.9), HAIL_PCT = d("hail", 0.7), HEAVY_HAIL = d("heavyhail", 0.75),
            HAILFALL = d("hailfall", 1.3), SHATTER_PCT = d("shatter", 1.6), BLIZZ_PCT = d("blizzard", 2.2),
            POLAR = d("polar", 3.4), ZERO_PCT = d("zero", 4.0), ZERO_PER = d("zeroper", 0.5), ZERO_POINT = d("zeropoint", 0.7),
            FROSTBITE = d("frostbite", 0.03), CORE = d("core", 0.2), SLIDE_DODGE = d("slide", 0.25), GLACIAL = d("glacial", 0.8);

    @Override
    public String id() {
        return "ice";
    }

    @Override
    public DamageType mainType() {
        return I;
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
        self.res.put(I, 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44));
        self.freezeRes = 0.05 * ThunderKit.count(self.level, 5, 12, 17, 22, 27, 32, 37, 42);
        self.res.put(DamageType.FIRE, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == SLIDE) return self.learned(57) ? 1 : self.learned(26) ? 2 : 3;
        if (skill == MIRROR && self.learned(36)) return 2;
        if (skill == SHATTER && self.learned(53)) return 2;
        if (skill == ZERO && self.learned(48)) return 3;
        return skill.cooldown();
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "mirror" -> self.mirrorCharges == 0;
            case "winter" -> self.winterRounds == 0;
            case "zero" -> target != null;
            default -> true;
        };
    }

    /** An Ice hit: Frostbite (+5% per Chill), Frozen Core (+20% on a Frozen enemy). */
    Fight.HitOpts opts(Fighter self, Fighter t, Fight.HitOpts o) {
        if (self.learned(10)) o.times(1 + FROSTBITE * t.chill);
        if (self.learned(30) && t.frozenTurns > 0) o.times(1 + CORE);
        return o;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "needle" -> {
                double pct = NEEDLE_PCT * (lv >= 13 && t.frozenTurns > 0 ? 1.5 : 1);
                double before = t.chill;
                Fight.Result r = fight.hit(self, t, pct, I, opts(self, t, Fight.HitOpts.single()));
                if (r.landed()) fight.chill(self, t, lv >= 47 ? 2 : lv >= 4 && before >= 3 ? 2 : 1);
            }
            case "hail" -> {
                double pct = lv >= 54 ? HAILFALL : lv >= 6 ? HEAVY_HAIL : HAIL_PCT;
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (!e.alive) continue;
                    Fight.Result r = fight.hit(self, e, pct, I, opts(self, e, Fight.HitOpts.area()));
                    if (!r.landed()) continue;
                    if (lv >= 16 && e.chill >= 3) e.whiteout = true;
                    fight.chill(self, e, lv >= 35 ? 2 : 1);
                }
            }
            case "mirror" -> self.mirrorCharges = lv >= 58 ? 2 : 1;
            case "slide" -> {
                self.dodgeBonus += SLIDE_DODGE;
                self.sliding = true;
                if (lv >= 46) for (Fighter e : fight.enemiesOf(self)) if (e.alive) fight.chill(self, e, 1);
            }
            case "shatter" -> {
                boolean frozen = t.frozenTurns > 0;
                Fight.HitOpts o = opts(self, t, Fight.HitOpts.single());
                if (frozen) o.times(2);
                Fight.Result r = fight.hit(self, t, SHATTER_PCT, I, o);
                if (frozen) {
                    t.frozenTurns = 0;
                    t.frozenAp = 0;
                }
                if (frozen && r.landed()) {
                    if (lv >= 28 && t.alive) t.chill = Math.max(t.chill, 3);
                    if (lv >= 23) {
                        for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                            if (e == t || !e.alive) continue;
                            if (fight.hit(self, e, 0.5, I, Fight.HitOpts.effect()).landed()) fight.chill(self, e, 1);
                        }
                    }
                } else if (r.landed()) fight.chill(self, t, 1);
            }
            case "blizzard" -> {
                double pct = lv >= 45 ? POLAR : BLIZZ_PCT;
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (!e.alive) continue;
                    if (fight.hit(self, e, pct, I, opts(self, e, Fight.HitOpts.area())).landed()) fight.chill(self, e, 1);
                }
                if (lv >= 33) self.snowRounds = 2;
            }
            case "zero" -> {
                double per = lv >= 55 ? ZERO_POINT : ZERO_PER;
                double c = t.chill;
                boolean frozen = t.frozenTurns > 0;
                Fight.HitOpts o = opts(self, t, Fight.HitOpts.single());
                t.chill = 0;
                fight.hit(self, t, ZERO_PCT + per * c, I, o);
                if (lv >= 43 && frozen && t.alive) t.frozenTurns++;
            }
            case "winter" -> self.winterRounds = lv >= 52 ? 4 : 3;
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        self.mirrorCharges = 0;
        self.sliding = false;
        if (self.snowRounds > 0) self.snowRounds--;
        if (self.winterRounds > 0) self.winterRounds--;
    }

    @Override
    public void enemyTurnStart(Fight fight, Fighter self, Fighter enemy) {
        if (!enemy.alive || enemy.summon) return;
        if (self.snowRounds > 0) {
            if (self.learned(56)) {
                Fight.HitOpts o = Fight.HitOpts.effect();
                fight.hit(self, enemy, 0.3, I, o);
            }
            fight.chill(self, enemy, 1);
        }
        if (self.winterRounds > 0) fight.chill(self, enemy, 1);
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        // Glacial Body (Lv 40): −15% from a Chilled enemy
        Fighter from = fight.owner(attacker);
        if (self.learned(40) && from != null && from.chill > 0) o.times(GLACIAL);
        if (self.mirrorCharges <= 0 || !o.single) return;
        self.mirrorCharges--;
        o.times(0);
        Fighter at = fight.owner(attacker);
        if (at == null || at.side == self.side) return;
        fight.say(self + "'s mirror freezes the blow");
        if (self.learned(49) || (self.learned(18) && at.chill >= 3)) fight.freeze(self, at, 1 - at.freezeRes);
        else fight.chill(self, at, self.learned(9) ? 3 : 2);
    }

    @Override
    public void dodged(Fight fight, Fighter self, Fighter attacker) {
        if (!self.sliding) return;
        Fighter at = fight.owner(attacker);
        if (at != null && at.side != self.side) fight.chill(self, at, self.learned(15) ? 3 : 2);
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        return 1;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return type == I && self.learned(60) ? 1.15 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double value = 0;
        double at = self.learned(50) ? 4 : 5;
        for (Fighter e : fight.enemiesOf(self)) {
            if (!e.alive || e.summon) continue;
            // Chill is worth the Freeze it builds toward, and the Frozen turn itself
            value += v.worth(e, self.p.spellAtk() * 0.35 * e.chill / at);
            if (e.frozenTurns > 0) value += v.worth(e, self.p.spellAtk() * 0.8 * e.frozenAp);
        }
        if (self.snowRounds > 0 || self.winterRounds > 0) value += v.worthOnAverage(self, self.p.spellAtk() * 0.3 * (self.snowRounds + self.winterRounds));
        return value;
    }
}
