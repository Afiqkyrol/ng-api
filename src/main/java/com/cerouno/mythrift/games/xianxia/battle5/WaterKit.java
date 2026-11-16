package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.List;

/**
 * Water Arts v0.2 (docs/games/xianxia/branches/water.md): Water damage that Wets and Slows, and the Spring, a pool of
 * healing on you filled by the Water damage you deal and poured out by Healing Stream and Water Shield. Tuned
 * against the baseline arts, never the other way (01-paths-and-branches.md, Balance baseline).
 */
public final class WaterKit implements Kit {

    public static final WaterKit INSTANCE = new WaterKit();

    static final Skill BULLET = new Skill("bullet", "Water Bullet", "damage", 1, 0, 1, true);
    static final Skill STREAM = new Skill("stream", "Healing Stream", "healing", 2, 1, 3, false);
    static final Skill WAVE = new Skill("wave", "Tidal Wave", "damage", 3, 3, 8, false);
    static final Skill STEP = new Skill("undertow", "Undertow Step", "movement", 1, 3, 11, false);
    static final Skill SHIELD = new Skill("shield", "Water Shield", "defense", 2, 3, 21, false);
    static final Skill WHIRL = new Skill("whirlpool", "Whirlpool", "control", 3, 4, 31, true);
    static final Skill TORRENT = new Skill("torrent", "Dragon Torrent", "damage", 4, 4, 41, true);
    static final Skill LIFE = new Skill("life", "Spring of Life", "healing", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(BULLET, STREAM, WAVE, STEP, SHIELD, WHIRL, TORRENT, LIFE);

    static final DamageType W = DamageType.WATER;
    /** Band Lv 1-5 tuning (sim, 17 November 2026): the Spring at the start of a fight, and Healing Stream's heal. */
    static final double SPRING_START = 0.15;
    static final double STREAM_HEAL = 0.15;
    static final double BULLET_PCT = 0.92;
    /** Band Lv 6-15 tuning. */
    static final double LIVING_FILL = 0.45;
    static final double TWIN_SAME = 0.1;
    static final double TWIN_SECOND = 0.5;
    /** Band Lv 16-25 tuning. */
    static final double STILL_WATER = 0.05;
    static final double SHIELD_PCT = 0.25;

    @Override
    public String id() {
        return "water";
    }

    @Override
    public DamageType mainType() {
        return W;
    }

    @Override
    public List<Skill> skills() {
        return SKILLS;
    }

    @Override
    public double perTurnPct(Fighter self) {
        return 3.6;
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(8) ? 0.3 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.res.put(W, 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44));
        // Its weakness: −3% a realm peak (sim, 17 November 2026; designed −5%, and Thunder won 75–83% from Lv 25)
        self.res.put(DamageType.LIGHTNING, -0.03 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        self.spring = SPRING_START * self.maxHp;
    }

    double springMax(Fighter self) {
        return self.maxHp * (self.learned(50) ? 1.0 : self.learned(10) ? 0.8 : 0.6);
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == WAVE && self.learned(28)) return 2;
        if (skill == STEP && self.learned(36)) return 2;
        if (skill == WHIRL && self.learned(56)) return 3;
        return skill.cooldown();
    }

    /** Healing and shielding go to you or an ally (a fighter, not a summon); Rebirth Water can reach a fallen one. */
    @Override
    public List<Fighter> targets(Fight fight, Fighter self, Skill skill) {
        if (skill == STREAM || skill == SHIELD || skill == STEP) {
            List<Fighter> out = new ArrayList<>();
            for (Fighter a : fight.alliesOf(self)) if (!a.summon) out.add(a);
            if (skill == STREAM && self.learned(54) && !self.reviveUsed) {
                for (Fighter a : fight.fs) if (!a.alive && !a.summon && a.side == self.side) out.add(a);
            }
            return out;
        }
        return Kit.super.targets(fight, self, skill);
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "stream" -> !target.alive || (self.spring > 1 && (target.hp < target.maxHp || !target.dots.isEmpty()));
            case "shield" -> self.spring > 1 && target.shield <= 0;
            case "life" -> self.springRounds == 0;
            default -> true;
        };
    }

    void wet(Fighter t) {
        if (t.alive) t.wetTurns = Math.max(t.wetTurns, 2);
    }

    void slow(Fight fight, Fighter t, double chance) {
        if (t.alive && fight.happens(fight.weight(chance * (1 - t.slowRes)))) t.slowed = true;
    }

    /** Ends harmful statuses: one, or all. */
    void cleanse(Fighter a, boolean all) {
        if (all) {
            a.dots.clear();
            a.pendingAp = 0;
            a.knockPending = 0;
            a.slowed = false;
        } else if (!a.dots.isEmpty()) a.dots.removeFirst();
        else if (a.pendingAp > 0) a.pendingAp = 0;
        else a.slowed = false;
    }

    /** Pours up to {@code amount} of healing from the Spring into a (Deep Well: it costs half). */
    double pour(Fight fight, Fighter self, Fighter a, double amount) {
        amount *= self.learned(60) ? 1.15 : 1;
        boolean free = self.springRounds > 0 && self.learned(59);
        double cost = self.learned(38) ? 0.5 : 1;
        double give = free ? amount : Math.min(amount, self.spring / cost);
        double missing = a.maxHp - a.hp;
        double healed = Math.min(give, missing);
        fight.heal(a, healed);
        if (self.learned(15) && give > healed) a.sa = Math.min(a.maxSa, a.sa + (give - healed));
        if (!free) self.spring = Math.max(0, self.spring - give * cost);
        if (self.learned(30)) self.endlessFlow = true;
        return give;
    }

    Fighter mostHurt(Fight fight, Fighter self) {
        Fighter best = null;
        for (Fighter a : fight.alliesOf(self)) {
            if (a.summon) continue;
            if (best == null || a.hp / a.maxHp < best.hp / best.maxHp) best = a;
        }
        return best;
    }

    Fight.HitOpts flow(Fighter self, Fight.HitOpts o) {
        if (self.endlessFlow) {
            o.times(1.2);
            self.endlessFlow = false;
        }
        return o;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "bullet" -> {
                Fight.HitOpts o = flow(self, Fight.HitOpts.single());
                boolean wasWet = t.wetTurns > 0;
                // Soaking Shot (band Lv 1-5): +25% on a Wet enemy, and it spends the Wet, so the next Bullet Wets again
                boolean soak = lv >= 4 && wasWet;
                if (soak) o.times(1.25);
                if (lv >= 26 && wasWet) o.pierce = 0.75;
                Fight.Result r = fight.hit(self, t, BULLET_PCT, W, o);
                if (r.landed()) {
                    if (soak) t.wetTurns = 0;
                    else wet(t);
                }
                if (lv >= 13) {
                    Fighter second = null;
                    // The second bullet goes to another fighter, not a summon (band Lv 6-15: against Corpse's puppets it was a free 50% on every Bullet)
                    for (Fighter e : fight.enemiesOf(self)) if (e != t && !e.summon && !t.summon) {
                        second = e;
                        break;
                    }
                    if (second != null) {
                        if (fight.hit(self, second, TWIN_SECOND, W, Fight.HitOpts.area()).landed()) wet(second);
                    } else if (t.alive) {
                        // With no second enemy, the second bullet strikes the same one (band Lv 6-15)
                        fight.hit(self, t, TWIN_SAME, W, Fight.HitOpts.area());
                    }
                }
                if (lv >= 48) for (Fighter e : fight.enemiesOf(self)) if (e != t && e.wetTurns > 0) fight.hit(self, e, 0.5, W, Fight.HitOpts.area());
            }
            case "stream" -> {
                if (!t.alive) {
                    // Rebirth Water: a fallen ally rises at 20%
                    self.reviveUsed = true;
                    t.alive = true;
                    t.hp = 0.2 * t.maxHp;
                    fight.say(t + " rises again");
                    break;
                }
                pour(fight, self, t, STREAM_HEAL * t.maxHp);
                wash(self, t, lv >= 6);
                if (lv >= 25) for (Fighter a : fight.alliesOf(self)) if (a != t && !a.summon) pour(fight, self, a, 0.125 * a.maxHp);
            }
            case "wave" -> {
                wave(fight, self, 1.8, true);
                if (lv >= 46) for (Fighter a : fight.alliesOf(self)) if (!a.summon) wash(self, a, false);
            }
            case "undertow" -> {
                // On yourself: the next single-target attack on you this round flows into the Spring (was +30% dodge, a copy of Thunder Step)
                if (t == self) self.springWard = true;
                else self.guardFor = t.id;
            }
            case "shield" -> {
                shield(fight, self, t);
                if (lv >= 47) {
                    Fighter other = null;
                    for (Fighter a : fight.alliesOf(self)) if (a != t && !a.summon && a.shield <= 0 && (other == null || a.hp / a.maxHp < other.hp / other.maxHp)) other = a;
                    if (other != null) shield(fight, self, other);
                }
            }
            case "whirlpool" -> {
                whirl(fight, self, t);
                if (lv >= 33) for (Fighter e : fight.enemiesOf(self)) if (e != t) {
                    whirl(fight, self, e);
                    break;
                }
            }
            case "torrent" -> {
                boolean wasWet = t.wetTurns > 0;
                Fight.Result r = fight.hit(self, t, 4.8, W, flow(self, Fight.HitOpts.single()));
                if (r.landed() && wasWet) {
                    Fighter a = mostHurt(fight, self);
                    if (lv >= 57) {
                        // Dragon's Gift (Lv 57): the torrent's healing goes to every ally (was Twin Dragons, a copy of Pierce Through)
                        for (Fighter x : fight.alliesOf(self)) if (!x.summon) fight.heal(x, 0.25 * r.dealt());
                    } else if (a != null) fight.heal(a, 0.25 * r.dealt());
                }
                if (lv >= 43) self.spring = Math.min(springMax(self), self.spring + 0.3 * r.dealt());
                if (lv >= 49) for (Fighter e : fight.enemiesOf(self)) {
                    wet(e);
                    e.slowed = true;
                }
            }
            case "life" -> self.springRounds = lv >= 52 ? 4 : 3;
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self && t.side != self.side) self.lastTarget = t.id;
    }

    void wave(Fight fight, Fighter self, double pct, boolean effects) {
        Fight.HitOpts base = flow(self, Fight.HitOpts.area());
        for (Fighter e : fight.enemiesOf(self)) {
            boolean wasWet = e.wetTurns > 0;
            boolean wasSlow = e.slowed;
            Fight.HitOpts o = Fight.HitOpts.area();
            o.mult = base.mult;
            Fight.Result r = fight.hit(self, e, pct, W, o);
            if (!r.landed() || !e.alive || !effects) continue;
            wet(e);
            if (self.learned(16) && wasSlow) e.pendingAp = Math.min(2, e.pendingAp + 1);
            else slow(fight, e, self.learned(9) && wasWet ? 1 : 0.3);
        }
    }

    void shield(Fight fight, Fighter self, Fighter a) {
        double amount = (self.learned(58) ? 0.45 : SHIELD_PCT) * a.maxHp * (self.learned(60) ? 1.15 : 1);
        boolean free = self.springRounds > 0 && self.learned(59);
        double give = free ? amount : Math.min(amount, self.spring);
        if (give <= 0) return;
        a.shield = give;
        a.shieldTurns = self.learned(35) ? 2 : 1;
        a.shieldBy = self.id;
        if (!free) self.spring -= give;
        if (self.learned(30)) self.endlessFlow = true;
    }

    void whirl(Fight fight, Fighter self, Fighter t) {
        boolean wasWet = t.wetTurns > 0;
        Fight.Result r = fight.hit(self, t, 2.0, W, flow(self, Fight.HitOpts.single()));
        if (r.landed() && t.alive) {
            t.pendingAp = Math.min(2, t.pendingAp + (self.learned(45) && wasWet ? 2 : 1));
            wet(t);
        }
    }

    /**
     * Healing water washes damage over time off a fighter into your Spring (its remaining damage fills the Spring by
     * 30%); with Cleansing Water it also ends Paralyze, Knockdown and Slow waiting on it. (Not "end one harmful
     * status": that's Corpse's Devour Corpse.)
     */
    void wash(Fighter self, Fighter a, boolean all) {
        double left = 0;
        for (Fighter.Dot d : a.dots) left += d.amount * d.turns;
        a.dots.clear();
        self.spring = Math.min(springMax(self), self.spring + 0.3 * left);
        if (all) {
            a.pendingAp = 0;
            a.knockPending = 0;
            a.slowed = false;
        }
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        if (self.springWard && o.single) {
            self.springWard = false;
            Fighter at = fight.owner(attacker);
            double would = at == null ? 0 : fight.attackOf(at, at.kit.mainType());
            o.times(0);
            self.spring = Math.min(springMax(self), self.spring + 0.3 * would);
            fight.say(self + " turns the blow aside into the Spring");
        }
    }

    @Override
    public void dealt(Fight fight, Fighter self, Fighter target, DamageType type, double damage) {
        // Undertow Current (Lv 55): Tidal Wave's damage fills the Spring in full (was Second Wave, a copy of Twin Bolts)
        if (type == W && "wave".equals(fight.skillInUse) && self.learned(55) && target.side != self.side && !target.summon) {
            self.spring = Math.min(springMax(self), self.spring + damage);
            return;
        }
        // Only damage to fighters fills it, not to summons (band Lv 16-25: Corpse's puppets fed it)
        if (type == W && target.side != self.side && !target.summon) {
            self.spring = Math.min(springMax(self), self.spring + (self.learned(10) ? LIVING_FILL : 0.3) * damage);
        }
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (self.springRounds > 0) {
            self.springRounds--;
            for (Fighter a : fight.alliesOf(self)) {
                if (a.summon) continue;
                fight.heal(a, 0.1 * a.maxHp * (self.learned(60) ? 1.15 : 1));
                wash(self, a, false);
            }
        }
        if (self.learned(50)) {
            Fighter a = mostHurt(fight, self);
            if (a != null && a.hp < a.maxHp) {
                double give = Math.min(0.05 * self.maxHp, self.spring);
                fight.heal(a, give);
                self.spring -= give;
            }
        }
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        return self.learned(20) && self.spring > springMax(self) / 2 ? 1 - STILL_WATER : 1;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return self.learned(60) && type == W ? 1.15 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        // The Spring is HP to come: worth what it could heal on the most hurt of your side, a little discounted
        double value = 0;
        Fighter a = mostHurt(fight, self);
        if (a != null) value += v.heal(a, Math.min(self.spring, a.maxHp - a.hp)) * 0.6;
        value += v.worthOnAverage(self, 0.05 * self.spring);
        if (self.springRounds > 0) {
            for (Fighter x : fight.alliesOf(self)) if (!x.summon) value += v.heal(x, 0.1 * x.maxHp) * self.springRounds * 0.6;
        }
        for (Fighter e : fight.enemiesOf(self)) if (e.wetTurns > 0) value += v.worth(e, self.p.spellAtk() * 0.2);
        return value;
    }
}
