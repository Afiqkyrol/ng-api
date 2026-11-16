package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.List;

/**
 * Corpse Arts v0.1 (docs/games/xianxia/branches/corpse.md): Poison damage from your skills, physical from your
 * puppets, and corpses (on the field, and in your coffin) spent to raise puppets, burst, devour or drown the field.
 * The coffin starts each simulated fight full: the realm's cap, as if the cultivator had hunted before.
 */
public final class CorpseKit implements Kit {

    public static final CorpseKit INSTANCE = new CorpseKit();

    static final Skill PALM = new Skill("palm", "Corpse Poison Palm", "damage", 1, 0, 1, true);
    static final Skill RAISE = new Skill("raise", "Raise Puppet", "defense", 2, 2, 3, false);
    static final Skill EXPLODE = new Skill("explode", "Corpse Explosion", "damage", 2, 2, 8, false);
    static final Skill SWAP = new Skill("swap", "Puppet Swap", "movement", 1, 3, 11, false);
    static final Skill REND = new Skill("rend", "Puppet Rend", "damage", 2, 1, 21, true);
    /** Grasping Dead (Lv 25): the Palm laid on a corpse raises it at half HP, for 1 AP. */
    static final Skill GRASP = new Skill("grasp", "Grasping Dead", "upgrade", 1, 0, 25, false);
    static final Skill DEVOUR = new Skill("devour", "Devour Corpse", "defense", 2, 4, 31, false);
    static final Skill SEA = new Skill("sea", "Corpse Sea", "damage", 4, 5, 41, false);
    static final Skill TRANSFER = new Skill("transfer", "Body Transfer", "movement", 2, 6, 51, false);
    static final List<Skill> SKILLS = List.of(PALM, RAISE, EXPLODE, SWAP, REND, GRASP, DEVOUR, SEA, TRANSFER);

    static final int[] COFFIN = {1, 1, 2, 2, 3, 3};
    /** Band Lv 1-5 tuning (sim, 16 November 2026): a puppet's share of your max HP, and the Palm's %. */
    static final double PUPPET_HP = 0.30;
    static final double PALM_PCT = 0.90;
    /** Band Lv 36-45: the share of damage Corpse Qi Body sends to the puppets. */
    static final double QI_BODY = 0.10;
    /** Band Lv 46-55: Refined Corpse's puppet HP. */
    static final double REFINED_HP = 0.40;
    /** How full the coffin is at the start of a simulated fight (1: full, 0: empty); set by Sim5 --coffin. */
    public static volatile double coffinFill = 1.0;
    static final DamageType POISON = DamageType.POISON;
    static final DamageType P = DamageType.PHYSICAL;

    @Override
    public String id() {
        return "corpse";
    }

    @Override
    public DamageType mainType() {
        return POISON;
    }

    @Override
    public List<Skill> skills() {
        return SKILLS;
    }

    @Override
    public double perTurnPct(Fighter self) {
        return self.learned(8) ? 3.0 : 2.5;
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(8) ? 0.35 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.res.put(POISON, 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44));
        self.res.put(DamageType.LIGHT, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        int realm = Math.max(1, Math.min(6, (self.level + 9) / 10));
        self.coffin = (int) Math.round((COFFIN[realm - 1] + (self.learned(10) ? 1 : 0)) * coffinFill);
        if (self.learned(50)) fight.corpseCap = Math.max(fight.corpseCap, 8);
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == DEVOUR && self.learned(56)) return 2;
        if (skill == TRANSFER && self.learned(52)) return 4;
        return skill.cooldown();
    }

    int puppetCap(Fighter self) {
        return self.learned(38) ? 3 : self.learned(16) ? 2 : 1;
    }

    int corpsesFor(Fight fight, Fighter self) {
        return fight.corpses + self.coffin;
    }

    /** Spends a corpse, the field's first; returns whether it came from the field (fresh), or null if there's none. */
    Boolean spend(Fight fight, Fighter self) {
        if (fight.corpses > 0) {
            fight.corpses--;
            return true;
        }
        if (self.coffin > 0) {
            self.coffin--;
            return false;
        }
        return null;
    }

    @Override
    public List<Fighter> targets(Fight fight, Fighter self, Skill skill) {
        List<Fighter> out = new ArrayList<>();
        switch (skill.id()) {
            case "explode" -> {
                if (corpsesFor(fight, self) > 0) out.add(self);
                if (self.learned(45)) out.addAll(fight.puppetsOf(self));
            }
            case "devour" -> {
                if (corpsesFor(fight, self) > 0) out.add(self);
                if (self.learned(46)) out.addAll(fight.puppetsOf(self));
            }
            default -> {
                return Kit.super.targets(fight, self, skill);
            }
        }
        return out;
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        int pups = fight.puppetsOf(self).size();
        return switch (skill.id()) {
            case "raise", "grasp" -> corpsesFor(fight, self) > 0 && pups < puppetCap(self);
            case "swap" -> pups > 0;
            case "rend" -> true;
            case "sea" -> fight.corpses > 0;
            case "transfer" -> pups > 0;
            default -> true;
        };
    }

    /** A corpse rises as a puppet: 40% of your max HP (60% at Lv 54), no armour (Hardened Flesh: 30% of yours). */
    Fighter raise(Fight fight, Fighter self, boolean fresh, double scale) {
        Fighter pup = new Fighter();
        pup.side = self.side;
        pup.name = self.name + "'s puppet";
        pup.kit = PuppetKit.INSTANCE;
        pup.level = self.level;
        pup.p = self.p;
        pup.summon = true;
        pup.ownerId = self.id;
        double hp = self.maxHp * (self.learned(54) ? REFINED_HP : PUPPET_HP) * scale * (fresh && self.learned(6) ? 1.5 : 1);
        pup.maxHp = hp;
        pup.hp = hp;
        pup.maxPa = self.learned(26) ? 0.3 * self.maxPa : 0;
        pup.pa = pup.maxPa;
        // Hardened Flesh covers spell armour too (band Lv 26-35): against spells the puppets were bare
        pup.maxSa = self.learned(26) ? 0.3 * self.maxSa : 0;
        pup.sa = pup.maxSa;
        fight.add(pup);
        fight.say(self + " raises a puppet");
        if (self.learned(30)) strike(fight, self, pup, 0.6);
        return pup;
    }

    Fighter strikeTarget(Fight fight, Fighter self) {
        Fighter t = fight.get(self.lastTarget);
        if (t != null && t.alive && t.side != self.side && !t.untargetable && !t.hidden) return t;
        List<Fighter> es = fight.targetableEnemies(self);
        for (Fighter e : es) if (!e.summon) return e;
        return es.isEmpty() ? null : es.getFirst();
    }

    void strike(Fight fight, Fighter self, Fighter pup, double pct) {
        Fighter t = strikeTarget(fight, self);
        if (t != null && pup.alive) fight.hit(pup, t, pct, P, Fight.HitOpts.single());
    }

    void poison(Fight fight, Fighter self, Fighter t) {
        fight.corpsePoison(self, t, 1, self.learned(59) ? 3 : 1, self.learned(13));
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "palm" -> {
                Fight.Result r = fight.hit(self, t, PALM_PCT, POISON, Fight.HitOpts.single());
                if (r.landed() && t.alive) poison(fight, self, t);
                self.lastTarget = t.id;
            }
            case "raise" -> {
                Boolean fresh = spend(fight, self);
                if (fresh != null) raise(fight, self, fresh, 1);
            }
            case "grasp" -> {
                Boolean fresh = spend(fight, self);
                if (fresh != null) raise(fight, self, fresh, 0.5);
            }
            case "explode" -> {
                double extra = 0;
                if (t != self && t.summon) {
                    extra = t.hp;
                    t.alive = false;
                } else if (spend(fight, self) == null) return;
                burst(fight, self, 1.8, extra, lv >= 18);
            }
            case "swap" -> {
                self.swap = true;
                self.actFirst = true;
                if (lv >= 53) {
                    Fighter pup = fight.puppetsOf(self).getFirst();
                    pup.dots.addAll(self.dots);
                    self.dots.clear();
                }
            }
            case "rend" -> {
                List<Fighter> pups = fight.puppetsOf(self);
                int n = pups.size();
                if (n == 0) {
                    // No puppet: your own hand rends (sim, 16 November 2026)
                    Fight.Result r = fight.hit(self, t, 1.6, POISON, Fight.HitOpts.single());
                    if (r.landed() && t.alive && t.has("corpse_poison") && lv >= 23) fight.heal(self, 0.05 * self.maxHp);
                }
                for (Fighter pup : pups) {
                    if (!t.alive) break;
                    double pct = 1.3 * (lv >= 33 ? 1 + 0.2 * (n - 1) : 1);
                    Fight.Result r = fight.hit(pup, t, pct, P, Fight.HitOpts.single());
                    if (r.landed()) {
                        if (lv >= 23 && t.has("corpse_poison")) fight.heal(pup, 0.2 * pup.maxHp);
                        if (lv >= 48 && t.alive) fight.bleed(pup, t, 1);
                    }
                    if (lv >= 55 && pup.alive && pup.hp < 0.25 * pup.maxHp) {
                        pup.alive = false;
                        burst(fight, self, 1.8, 0, false);
                    }
                }
                self.lastTarget = t.id;
            }
            case "devour" -> {
                if (t != self && t.summon) {
                    fight.heal(self, t.hp);
                    t.alive = false;
                } else {
                    if (spend(fight, self) == null) return;
                    fight.heal(self, 0.2 * self.maxHp);
                }
                if (!self.dots.isEmpty()) self.dots.removeFirst();
                if (lv >= 35) self.vigourTurns = 2;
            }
            case "sea" -> {
                // Only the corpses on the field: the coffin isn't emptied into it (sim, 16 November 2026)
                int n = Math.min(fight.corpseCap, fight.corpses);
                fight.corpses -= n;
                double pct = 1.5 + (lv >= 57 ? 0.9 : 0.6) * n;
                for (Fighter e : fight.enemiesOf(self)) {
                    Fight.Result r = fight.hit(self, e, pct, POISON, Fight.HitOpts.area());
                    if (r.landed() && e.alive) {
                        poison(fight, self, e);
                        if (lv >= 49) e.pendingAp = Math.min(2, e.pendingAp + Math.min(2, n / 2));
                    }
                }
                if (lv >= 43) fight.corpses = Math.min(fight.corpseCap, fight.corpses + 2);
            }
            case "transfer" -> {
                Fighter best = null;
                for (Fighter pup : fight.puppetsOf(self)) if (best == null || pup.hp > best.hp) best = pup;
                if (best == null) return;
                self.hp = Math.min(self.maxHp, Math.max(self.hp, best.hp));
                best.alive = false;
                fight.corpses = Math.min(fight.corpseCap, fight.corpses + 1);
                if (lv >= 58) self.deathless = true;
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
    }

    /** Corpse Explosion: pct to every enemy (half physical with Bone Shrapnel), plus any extra split between them. */
    void burst(Fight fight, Fighter self, double pct, double extra, boolean chain) {
        List<Fighter> es = fight.enemiesOf(self);
        boolean killed = false;
        for (Fighter e : es) {
            Fight.Result r;
            if (self.learned(28)) {
                r = fight.hit(self, e, pct / 2, POISON, Fight.HitOpts.area());
                Fight.Result r2 = fight.hit(self, e, pct / 2, P, Fight.HitOpts.area());
                killed |= r2.killed();
            } else r = fight.hit(self, e, pct, POISON, Fight.HitOpts.area());
            killed |= r.killed();
            if (extra > 0 && e.alive) {
                Fight.HitOpts flat = Fight.HitOpts.effect();
                flat.flat = extra / es.size();
                killed |= fight.hit(self, e, 0, POISON, flat).killed();
            }
            if (self.learned(9) && e.alive) poison(fight, self, e);
        }
        if (chain && killed && fight.corpses > 0) {
            fight.corpses--;
            burst(fight, self, pct / 2, 0, false);
        }
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (self.vigourTurns > 0) self.vigourTurns--;
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        for (Fighter pup : fight.puppetsOf(self)) strike(fight, self, pup, 0.6);
    }

    @Override
    public Fighter redirect(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        if (!self.swap || !o.single) return self;
        List<Fighter> pups = fight.puppetsOf(self);
        if (pups.isEmpty()) return self;
        if (self.learned(15)) o.times(0.5);
        if (self.learned(36)) poison(fight, self, fight.owner(attacker));
        return pups.getFirst();
    }

    @Override
    public double divert(Fight fight, Fighter self, double damage) {
        if (!self.learned(40) || self.summon) return damage;
        List<Fighter> pups = fight.puppetsOf(self);
        if (pups.isEmpty()) return damage;
        double part = damage * QI_BODY;
        for (Fighter pup : pups) fight.rawHp(pup, part / pups.size(), self);
        return damage - part;
    }

    @Override
    public void anyDeath(Fight fight, Fighter self, Fighter dead) {
        if (self.learned(20)) fight.heal(self, 0.05 * self.maxHp);
        if (self.learned(47) && dead.side != self.side && fight.corpses > 0
                && fight.puppetsOf(self).size() < puppetCap(self)) {
            for (Fighter.Dot d : dead.dots) {
                if (d.kind.equals("corpse_poison") && d.sourceId == self.id) {
                    fight.corpses--;
                    raise(fight, self, true, 1);
                    break;
                }
            }
        }
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return self.learned(60) && (type == POISON || puppet) ? 1.15 : 1;
    }

    @Override
    public double attackMult(Fight fight, Fighter self) {
        return self.vigourTurns > 0 ? 1.2 : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double atk = self.p.spellAtk();
        List<Fighter> es = fight.enemiesOf(self);
        double explosion = 0;
        if (self.learned(8)) for (Fighter e : es) explosion += v.worth(e, 1.8 * atk);
        int pups = fight.puppetsOf(self).size();
        double raiseValue = pups < puppetCap(self) ? v.worthOnAverage(self, 0.6 * atk * 3) + 0.15 : 0;
        double devour = self.learned(31) ? v.heal(self, 0.2 * self.maxHp) : 0;
        double perCorpse = Math.max(explosion, Math.max(raiseValue, devour)) * 0.5;
        int corpses = Math.min(corpsesFor(fight, self), 6);
        double value = corpses * perCorpse;
        for (Fighter pup : fight.puppetsOf(self)) value += v.worthOnAverage(self, 0.6 * atk * 1.5);
        return value;
    }
}
