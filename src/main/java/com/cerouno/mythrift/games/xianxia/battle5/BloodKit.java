package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Blood Arts v0.2 (docs/games/xianxia/branches/blood-refining.md): a berserker's physical art. Its skills cost HP as
 * well as AP (the Blood Price) and hit above the damage budget for it; the more HP it's missing, the harder it hits
 * (Bloodlust). It heals by drinking the Bleeds it opened, its Drained status halves the healing its enemies receive,
 * and Coagulate puts off part of a hit until later.
 */
public final class BloodKit implements Kit {

    public static final BloodKit INSTANCE = new BloodKit();

    static final Skill STRIKE = new Skill("strike", "Blood Strike", "damage", 1, 0, 1, true);
    static final Skill REND = new Skill("rend", "Crimson Rend", "damage", 2, 1, 3, true);
    static final Skill COAG = new Skill("coagulate", "Coagulate", "defense", 1, 2, 8, false);
    static final Skill RUSH = new Skill("rush", "Blood Rush", "movement", 1, 3, 11, false);
    static final Skill HARVEST = new Skill("harvest", "Sanguine Harvest", "damage", 2, 2, 21, true);
    static final Skill TIDE = new Skill("tide", "Crimson Tide", "damage", 3, 3, 31, true);
    static final Skill RUPTURE = new Skill("rupture", "Heart Rupture", "damage", 4, 4, 41, true);
    static final Skill DEMON = new Skill("demon", "Blood Demon Form", "utility", 2, 6, 51, false);
    static final List<Skill> SKILLS = List.of(STRIKE, REND, COAG, RUSH, HARVEST, TIDE, RUPTURE, DEMON);

    static final DamageType P = DamageType.PHYSICAL;

    /** Tuning knobs (sim); system properties blood.* override them while tuning. */
    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("blood." + k, String.valueOf(v)));
    }

    // Damage (share of physical attack)
    static final double STRIKE_PCT = d("strike", 1.2), REND_PCT = d("rend", 2.5), HARVEST_PCT = d("harvest", 1.6),
            TIDE_PCT = d("tide", 1.6), RUPTURE_PCT = d("rupture", 5.5), RUPTURE_BONUS = d("rupturebonus", 1.0);
    // The Blood Price (share of max HP)
    static final double C_STRIKE = d("cstrike", 0.01), C_REND = d("crend", 0.025), C_RUSH = d("crush", 0.02),
            C_HARVEST = d("charvest", 0.02), C_TIDE = d("ctide", 0.04), C_RUPTURE = d("crupture", 0.05), C_DEMON = d("cdemon", 0.08);
    // Coagulate: the share of a hit it holds back, and how much of that comes back as a Clot
    static final double COAG_CUT = d("coag", 0.6), CLOT_BACK = d("clot", 1.0 / 3);

    @Override
    public String id() {
        return "blood";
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
    public double perTurnPct(Fighter self) {
        return d("perturn", 5.0);
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(31) ? 0.25 : 0;
    }

    /** This art's own level: the layer for a simulated fighter, the art's level in live play. */
    static int lv(Fighter self) {
        return self.arts.isEmpty() ? self.level : self.arts.getOrDefault("blood", 0);
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        int lv = lv(self);
        self.bleedRes = 0.05 * ThunderKit.count(lv, 2, 7, 14, 19, 24, 29, 34, 39, 44);
        double second = 0.05 * ThunderKit.count(lv, 5, 12, 17, 22, 27, 32, 37, 42);
        // Planted in its own blood: Knockdown resistance (sim, 17 November 2026: it was Poison resistance)
        self.knockdownRes = second;
        // Poison in the blood is its weakness (sim, 17 November 2026: it was Fire, and Corpse won too little)
        self.res.put(DamageType.POISON, self.res(DamageType.POISON) - 0.05 * ThunderKit.count(lv, 10, 20, 30, 40, 50, 60));
        self.bloodPaid = 0;
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == REND && self.learned(54)) return 0;
        if (skill == HARVEST && self.learned(35)) return 1;
        if (skill == TIDE && self.learned(48)) return 2;
        if (skill == RUSH && self.learned(49)) return 2;
        return skill.cooldown();
    }

    /** What a skill's Blood Price is now, in HP. */
    double price(Fighter self, Skill skill) {
        if (self.demonRounds > 0 && skill != DEMON) return 0;
        if (self.rushFree && skill != RUSH && skill != COAG) return 0;
        double pct = switch (skill.id()) {
            case "strike" -> self.learned(25) && self.hp < 0.5 * self.maxHp ? 0 : C_STRIKE;
            case "rend" -> C_REND;
            case "rush" -> C_RUSH;
            case "harvest" -> C_HARVEST;
            case "tide" -> C_TIDE;
            case "rupture" -> C_RUPTURE;
            case "demon" -> C_DEMON;
            default -> 0;
        };
        return pct * self.maxHp;
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        // A price can't take you below 1 HP: a skill you can't pay for can't be used
        if (self.hp - price(self, skill) < 1) return false;
        return switch (skill.id()) {
            case "coagulate" -> self.coagTurns == 0;
            case "rush" -> !self.rushFree;
            case "demon" -> self.demonRounds == 0;
            default -> true;
        };
    }

    /** Pays a skill's price: the HP goes, and counts toward Blood Debt. */
    void pay(Fight fight, Fighter self, Skill skill) {
        double cost = price(self, skill);
        if (self.rushFree && skill != RUSH && skill != COAG && self.demonRounds == 0) self.rushFree = false;
        if (cost <= 0) return;
        self.hp = Math.max(1, self.hp - cost);
        self.bloodPaid += cost / self.maxHp;
    }

    void drain(Fighter t) {
        if (t != null && t.alive) t.drainedTurns = Math.max(t.drainedTurns, 2);
    }

    /** Drinks a Bleed: the rest of its ticks land at once, and the drinker heals that much (times its draught). */
    void drink(Fight fight, Fighter self, Fighter t, double draught) {
        Fighter.Dot b = null;
        for (Fighter.Dot x : t.dots) if (x.kind.equals("bleed")) b = x;
        if (b == null || !t.alive) return;
        double rest = b.amount * b.turns;
        t.dots.remove(b);
        Fight.HitOpts o = Fight.HitOpts.effect();
        o.flat = rest;
        o.straightToHp = true;
        o.dot = true;
        Fight.Result r = fight.hit(self, t, 0, P, o);
        fight.heal(self, r.dealt() * draught);
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = lv(self);
        pay(fight, self, skill);
        switch (skill.id()) {
            case "strike" -> {
                double pct = STRIKE_PCT;
                if (lv >= 46 && t.drainedTurns > 0) pct += d("thirst", 0.5);
                Fight.Result r = fight.hit(self, t, pct, P, Fight.HitOpts.single());
                // Opened Vein (Lv 4): a chance to Bleed; Second Cut (Lv 15): a better one; Blood Rain (Lv 58): certain
                if (r.landed() && t.alive && lv >= 4) fight.bleed(self, t, lv >= 58 ? 1 : lv >= 15 ? d("secondcut", 0.4) : d("vein", 0.3));
            }
            case "rend" -> {
                boolean bleeding = t.has("bleed");
                double pct = REND_PCT + (lv >= 6 && bleeding ? d("deeprend", 0.15) : 0);
                Fight.Result r = fight.hit(self, t, pct, P, Fight.HitOpts.single());
                if (r.landed() && t.alive) {
                    fight.bleed(self, t, 1, lv >= 28 ? d("arterial", 1.5) : 1);
                    if (lv >= 13) drain(t);
                }
            }
            case "coagulate" -> {
                self.coagTurns = 1;
                if (lv >= 18) self.dots.removeIf(x -> x.kind.equals("bleed") || x.kind.equals("corpse_poison"));
                if (lv >= 53) self.deathless = true;
            }
            case "rush" -> {
                self.actFirst = true;
                self.rushFree = true;
                if (lv >= 16) self.dodgeBonus += d("frenzied", 0.2);
                if (lv >= 26) self.wakeTurns = 1;
            }
            case "harvest" -> {
                Fight.Result r = fight.hit(self, t, HARVEST_PCT, P, Fight.HitOpts.single());
                double draught = lv >= 57 ? 2 : lv >= 23 ? d("gorge", 1.2) : 1;
                if (r.landed()) drink(fight, self, t, draught);
                // Feast (Lv 45): every other Bleeding enemy is drunk too
                if (lv >= 45) for (Fighter e : List.copyOf(fight.enemiesOf(self))) if (e != t) drink(fight, self, e, draught);
            }
            case "tide" -> {
                double pct = lv >= 56 ? d("redflood", 2.6) : lv >= 33 ? d("rising", 1.8) : TIDE_PCT;
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (!e.alive) continue;
                    Fight.Result r = fight.hit(self, e, pct, P, Fight.HitOpts.area());
                    if (r.landed() && e.alive) {
                        fight.bleed(self, e, 1);
                        if (lv >= 38) drain(e);
                    }
                }
            }
            case "rupture" -> {
                boolean bleeding = t.has("bleed");
                double pct = (lv >= 55 ? d("burst", 6.5) : RUPTURE_PCT) + (bleeding ? (lv >= 47 ? d("ruptured", 2.0) : RUPTURE_BONUS) : 0);
                Fight.Result r = fight.hit(self, t, pct, P, Fight.HitOpts.single());
                if (r.landed() && t.alive) drain(t);
                if (r.killed() && lv >= 43) fight.heal(self, d("burstheart", 0.2) * self.maxHp);
            }
            case "demon" -> self.demonRounds = lv >= 52 ? 4 : 3;
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        self.coagTurns = 0;
        self.wakeTurns = 0;
        if (self.demonRounds > 0) self.demonRounds--;
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        Fighter at = fight.owner(attacker);
        // Red Wake (Lv 26): an enemy that attacks you while you rush Bleeds
        if (self.wakeTurns > 0 && at != null && at.side != self.side && at.alive) fight.bleed(self, at, 1);
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        if (self.coagTurns <= 0) return 1;
        // A clot stops wounds: a spell is held back less (coagspell of the cut)
        double cut = (self.learned(36) ? d("ironclot", 0.8) : COAG_CUT) * (type.physical() ? 1 : d("coagspell", 0.5));
        self.coagCutNow = cut;
        return 1 - cut;
    }

    /** Coagulate: what it held back comes back in part, a Clot over the next 2 turns, straight to HP. */
    @Override
    public void taken(Fight fight, Fighter self, Fighter attacker, double damage) {
        if (self.coagTurns <= 0 || damage <= 0) return;
        double cut = self.coagCutNow;
        if (cut <= 0 || cut >= 1) return;
        double held = damage / (1 - cut) * cut;
        double back = held * (self.learned(9) ? d("scab", 0.25) : CLOT_BACK);
        Fighter.Dot clot = null;
        for (Fighter.Dot x : self.dots) if (x.kind.equals("clot")) clot = x;
        if (clot == null) {
            clot = new Fighter.Dot();
            clot.kind = "clot";
            clot.type = P;
            clot.sourceId = self.id;
            clot.turns = 2;
            clot.straight = true;
            self.dots.add(clot);
        }
        clot.amount += back / 2;
    }

    /** Bloodlust (Lv 10): more damage the more HP you're missing; Blood Debt (Lv 20): more for the HP you've paid. */
    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        if (puppet) return 1;
        double m = 1;
        if (self.learned(10)) {
            double missing = Math.max(0, 1 - self.hp / self.maxHp);
            double per = self.learned(30) ? d("frenzy", 1 / 3.0) : d("lust", 0.25);
            double cap = self.learned(30) ? d("frenzycap", 0.25) : d("lustcap", 0.2);
            // Blood Monarch (Lv 50): Bloodlust rises higher; Sea of Blood (Lv 59): higher still in the form
            if (self.learned(50)) cap += d("monarchcap", 0.15);
            if (self.demonRounds > 0 && self.learned(59)) cap += 0.2;
            // Blood Demon Form: Bloodlust at its full, however whole you are
            m += self.demonRounds > 0 ? cap : Math.min(cap, missing * per);
        }
        if (self.learned(20)) m += Math.min(d("debtcap", 0.1), self.bloodPaid * d("debt", 0.3));
        if (self.learned(60)) m *= 1.15;
        return m;
    }

    /**
     * What Blood Demon Form and Blood Rush hold for later, in the planner's units: the prices they'll waive and the
     * Bleeds the form will drink. The planner sees a price paid now but not the prices saved after.
     */
    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double hp = 0;
        if (self.demonRounds > 0) hp += self.demonRounds * (d("demonsave", 0.05) * self.maxHp + d("demonheal", 0.25) * self.p.physAtk());
        if (self.rushFree) hp += d("rushsave", 0.03) * self.maxHp;
        double value = hp <= 0 ? 0 : d("hpvalue", 1.0) * 0.7 * hp / Math.max(1, self.maxHp + self.maxPa);
        // The form's full Bloodlust: about this much more damage each round it has left
        if (self.demonRounds > 0 && self.learned(10)) {
            double cap = (self.learned(30) ? d("frenzycap", 0.25) : d("lustcap", 0.2)) + (self.learned(50) ? d("monarchcap", 0.15) : 0);
            value += v.worthOnAverage(self, self.demonRounds * cap * self.p.physAtk() * perTurnPct(self) * d("demondmg", 0.5));
        }
        return value;
    }
}
