package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.List;

/**
 * Iron Body Arts v0.3 (docs/games/xianxia/branches/iron-body.md): the tank. Physical blows; Taunt draws the enemies'
 * single-target attacks; every hit taken fills Tempering, which Rebound sends back.
 */
public final class IronKit implements Kit {

    public static final IronKit INSTANCE = new IronKit();

    static final Skill FIST = new Skill("fist", "Iron Fist", "damage", 1, 0, 1, true);
    static final Skill PROVOKE = new Skill("provoke", "Provoke", "tank", 1, 2, 3, false);
    static final Skill SKIN = new Skill("skin", "Iron Skin", "defense", 2, 3, 8, false);
    static final Skill CHARGE = new Skill("charge", "Mountain Charge", "movement", 1, 3, 11, true);
    static final Skill REBOUND = new Skill("rebound", "Rebound", "damage", 2, 2, 21, true);
    static final Skill STOMP = new Skill("stomp", "Quake Stomp", "damage", 3, 3, 31, true);
    static final Skill DIAMOND = new Skill("diamond", "Diamond Body", "defense", 3, 5, 41, false);
    static final Skill MOUNTAIN = new Skill("mountain", "Indestructible Mountain", "tank", 4, 6, 51, false);
    static final List<Skill> SKILLS = List.of(FIST, PROVOKE, SKIN, CHARGE, REBOUND, STOMP, DIAMOND, MOUNTAIN);

    static final DamageType P = DamageType.PHYSICAL;
    /** Iron Fist, and its bonuses (sim tuning, 17 November 2026). */
    static final double FIST_PCT = d("fist", 1.0), COUNTER = d("counter", 0.2), KNUCKLES = d("knuckles", 0.25), TEMPERED_FIST = d("tfist", 0.06);

    static final double CHALLENGE = d("challenge", 0.95);
    static final int BEDROCK_LV = (int) d("bedrock", 40), AFTERSHOCK_LV = (int) d("aftershock", 33);

    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("iron." + k, String.valueOf(v)));
    }

    @Override
    public String id() {
        return "iron";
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
        return self.learned(31) ? 0.3 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.stunRes = 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44);
        self.res.put(DamageType.EARTH, d("earth", 0.05) * ThunderKit.count(self.level, 5, 12, 17, 22, 27, 32, 37, 42));
        self.res.put(DamageType.FIRE, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        self.tempering = 0;
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == SKIN && self.learned(48)) return 2;
        if (skill == CHARGE && self.learned(54)) return (int) d("split", 2);
        return skill.cooldown();
    }

    @Override
    public List<Fighter> targets(Fight fight, Fighter self, Skill skill) {
        // Adamant (Lv 57): Iron Skin covers you and one ally of your choice
        if (skill == SKIN && self.learned(57)) {
            List<Fighter> out = new ArrayList<>();
            for (Fighter a : fight.alliesOf(self)) if (a.alive && !a.summon) out.add(a);
            if (!out.contains(self)) out.add(self);
            return out;
        }
        return Kit.super.targets(fight, self, skill);
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "rebound" -> self.tempering > 0.05 * self.maxHp;
            case "diamond" -> self.diamondTurns == 0;
            case "mountain" -> self.mountainRounds == 0;
            default -> true;
        };
    }

    double cap(Fighter self) {
        if (self.mountainRounds > 0 && self.learned(52)) return Double.MAX_VALUE;
        return (self.learned(30) ? d("bones", 0.6) : 0.4) * self.maxHp;
    }

    void temper(Fighter self, double amount) {
        self.tempering = Math.min(cap(self), self.tempering + amount);
    }

    void taunt(Fight fight, Fighter self, Fighter e) {
        if (!e.alive || e.summon) return;
        e.tauntBy = self.id;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "fist" -> {
                boolean down = t.knockedDown || t.knockPending >= 0.5;
                double pct = FIST_PCT;
                if (self.hitSinceTurn) pct += COUNTER;
                if (lv >= 4 && t.tauntBy == self.id) pct += KNUCKLES;
                if (lv >= 13) pct += TEMPERED_FIST * Math.floor(self.tempering / (0.1 * self.maxHp));
                Fight.Result r = fight.hit(self, t, pct, P, Fight.HitOpts.single());
                if (r.landed() && t.alive) {
                    // Crushing Fist (Lv 36): on a Knocked-down enemy, a certain Stun
                    if (lv >= 36 && down) fight.stun(self, t, 1, true);
                    else if (lv >= 53) fight.stun(self, t, d("hsfist", 0.05), false);
                }
            }
            case "provoke" -> {
                self.provoking = true;
                for (Fighter e : fight.enemiesOf(self)) {
                    if (!e.alive || e.summon) continue;
                    taunt(fight, self, e);
                    if (lv >= 6) temper(self, 0.05 * self.maxHp);
                }
            }
            case "skin" -> {
                self.ironSkinTurns = 1;
                self.ironSkinBy = self.id;
                if (t != null && t != self) {
                    t.ironSkinTurns = 1;
                    t.ironSkinBy = self.id;
                }
            }
            case "charge" -> {
                Fight.Result r = fight.hit(self, t, 0.8, P, Fight.HitOpts.single());
                if (lv >= 26) for (Fighter e : fight.enemiesOf(self)) taunt(fight, self, e);
                else taunt(fight, self, t);
                if (r.landed() && lv >= 15 && t.alive) fight.knockdown(self, t, d("bash", 0.5));
                // Collision (Lv 38): driven into another enemy, which takes the 80% too
                if (lv >= 38) {
                    for (Fighter e : fight.enemiesOf(self)) {
                        if (e == t || e.summon || !e.alive) continue;
                        fight.hit(self, e, 0.8, P, Fight.HitOpts.effect());
                        break;
                    }
                }
            }
            case "rebound" -> rebound(fight, self, t, lv >= 47);
            case "stomp" -> {
                double pct = lv >= 56 ? d("shaker", 2.0) : d("stomp", 1.5);
                double chance = lv >= 45 ? d("fault", 0.35) : d("stun", 0.2);
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (!e.alive) continue;
                    Fight.Result r = fight.hit(self, e, pct, P, Fight.HitOpts.area());
                    if (r.landed() && e.alive) {
                        double w = fight.stun(self, e, chance, false);
                        // Aftershock (Lv 33): a Stunned enemy also loses 1 AP on the turn after
                        if (lv >= AFTERSHOCK_LV && fight.happens(w)) e.aftershock = true;
                    }
                }
            }
            case "diamond" -> {
                self.diamondTurns = 2;
                self.diamondHitters = 0;
            }
            case "mountain" -> {
                self.mountainRounds = (int) d("mrounds", 3);
                for (Fighter e : fight.enemiesOf(self)) taunt(fight, self, e);
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    /** Spend the Tempering: 100% plus the Tempering spent, at one enemy or split between all of them. */
    void rebound(Fight fight, Fighter self, Fighter t, boolean all) {
        int lv = self.level;
        double spent = self.tempering;
        self.tempering = lv >= 35 ? d("echo", 0.3) * spent : 0;
        double extra = spent * d("rebound", 0.4) * (lv >= 55 ? d("thou", 1.25) : 1);
        List<Fighter> hit = new ArrayList<>();
        if (all) {
            for (Fighter e : fight.enemiesOf(self)) if (e.alive && !e.summon) hit.add(e);
        }
        if (hit.isEmpty() && t != null) hit.add(t);
        for (Fighter e : hit) {
            Fight.HitOpts o = all && hit.size() > 1 ? Fight.HitOpts.area() : Fight.HitOpts.single();
            Fight.Result r = fight.hit(self, e, 1.0, P, o);
            if (r.landed() && e.alive) {
                Fight.HitOpts flat = Fight.HitOpts.effect();
                flat.flat = extra / hit.size();
                fight.hit(self, e, 0, P, flat);
                // Full Return (Lv 23): it also Knocks down the target
                if (lv >= 23 && e.alive) fight.knockdown(self, e, d("fullret", 0.3));
            }
        }
    }

    @Override
    public void taken(Fight fight, Fighter self, Fighter attacker, double damage) {
        double share = self.learned(10) ? d("tbody", 0.4) : 0.3;
        Fighter by = fight.owner(attacker);
        // Grudge (Lv 28): a Taunted enemy's hits fill Tempering twice as much
        if (self.learned(28) && by != null && by.tauntBy == self.id) share *= 2;
        temper(self, share * damage);
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (self.diamondTurns > 0 && --self.diamondTurns == 0) {
            // Golden Body (Lv 49): every enemy that hit you during it is Knocked down
            if (self.learned(49)) {
                for (Fighter e : fight.enemiesOf(self)) {
                    if (e.alive && (self.diamondHitters & (1L << (e.id & 63))) != 0) fight.knockdown(self, e, 1);
                }
            }
            // Undying (Lv 58): half your Tempering becomes HP
            if (self.learned(58)) {
                double half = self.tempering / 2;
                self.tempering -= half;
                fight.heal(self, half);
            }
            self.diamondHitters = 0;
        }
        if (self.mountainRounds > 0) {
            for (Fighter e : fight.enemiesOf(self)) taunt(fight, self, e);
        }
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        if (self.mountainRounds > 0) {
            // The free Rebound at the enemy that hit hardest (Peak, Lv 59: at every enemy)
            Fighter t = fight.get(self.hardestBy);
            if (t == null || !t.alive || t.side == self.side) {
                t = fight.targetableEnemies(self).stream().filter(e -> !e.summon).findFirst().orElse(null);
            }
            if (t != null && self.tempering > 0) rebound(fight, self, t, self.learned(59) || self.learned(47));
            self.mountainRounds--;
        }
        self.hardestBy = -1;
        self.hardestHit = 0;
    }

    @Override
    public double pierceTaken(Fighter self) {
        return self.learned(20) ? d("pierce2", 0.62) : d("pierce", 0.85);
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        double m = 1;
        if (self.diamondTurns > 0) m *= 0.6;
        if (self.mountainRounds > 0) m *= d("mountain", 0.5);
        if (self.learned(60)) m *= d("ibody", 0.85);
        return m;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        if (self.tempering <= 0) return 0;
        // Tempering is damage to come through Rebound, a little discounted
        double best = 0;
        for (Fighter e : fight.enemiesOf(self)) if (e.alive && !e.summon) best = Math.max(best, v.worth(e, self.tempering));
        double value = best * (self.learned(21) ? 0.6 : 0.15);
        // and the killing blow it soaks under Diamond Body
        if (self.diamondTurns > 0) value += v.heal(self, Math.min(self.tempering, self.maxHp)) * 0.3;
        return value;
    }
}
