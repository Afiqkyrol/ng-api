package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * A fight on the v0.5 rules (02-stats.md, 05-combat.md): 4 AP a turn, cooldowns, HP and two armours that regenerate
 * 15% a turn, piercing, element resistances, statuses. Two sides; a side loses when everyone on it who isn't a summon
 * is down.
 *
 * <p>The same code runs the planner's look-ahead: {@link #copyForPlanning()} makes a copy where every chance counts as
 * its expected value ({@link #weight}), so a plan's worth is its average outcome, with no dice.
 */
public final class Fight {

    public static final int AP = 4;
    public static final int MAX_ROUNDS = 30;
    public static final double REGEN = 0.15;
    /** Guard: a skill every fighter has, beside its art's. Until your next turn, hits on you deal x0.75. */
    public static final Skill GUARD = new Skill("guard", "Guard", "defense", 1, 0, 0, false);
    /** What a guarded fighter takes from a hit (0.75); Sim5 --guard changes it to compare. */
    public static volatile double GUARD_TAKEN = 0.75;

    public final List<Fighter> fs;
    public int round;
    /** Counts turns, so "once a turn" rules can tell one turn from the next. */
    public int turnNo;
    public final boolean planning;
    private final SplittableRandom rng;
    public int corpses;
    public int corpseCap = 5;
    /** From round 16, every hit lands 10% harder a round, so no fight stalls. */
    public double impatience = 1;
    public final List<String> log;
    /** kit:skill → {uses, damage}; real fights only. */
    public final Map<String, double[]> usage;
    public String skillInUse;
    public Fighter actor;
    /** What the last hit's shield absorbed if the hit broke it (Mirror Surface), else 0. */
    double lastShieldBreak;

    public Fight(List<Fighter> fighters, long seed, boolean keepLog) {
        this.fs = new ArrayList<>(fighters);
        for (int i = 0; i < fs.size(); i++) fs.get(i).id = i;
        this.planning = false;
        this.rng = new SplittableRandom(seed);
        this.log = keepLog ? new ArrayList<>() : null;
        this.usage = new LinkedHashMap<>();
    }

    private Fight(Fight o) {
        this.fs = new ArrayList<>(o.fs.size());
        for (Fighter f : o.fs) fs.add(f.copy());
        this.round = o.round;
        this.turnNo = o.turnNo;
        this.planning = true;
        this.rng = null;
        this.corpses = o.corpses;
        this.corpseCap = o.corpseCap;
        this.impatience = o.impatience;
        this.log = null;
        this.usage = null;
        this.skillInUse = o.skillInUse;
        this.actor = o.actor == null ? null : fs.get(o.actor.id);
    }

    public Fight copyForPlanning() {
        return new Fight(this);
    }

    // ---- Chance ----

    /** In a real fight 1 or 0 by a roll; while planning, the chance itself. */
    public double weight(double p) {
        p = Math.max(0, Math.min(1, p));
        if (planning) return p;
        return rng.nextDouble() < p ? 1 : 0;
    }

    public boolean happens(double w) {
        return w >= 0.5;
    }

    double random() {
        return planning ? 0.5 : rng.nextDouble();
    }

    // ---- Who's where ----

    public Fighter get(int id) {
        return id < 0 || id >= fs.size() ? null : fs.get(id);
    }

    public List<Fighter> enemiesOf(Fighter f) {
        List<Fighter> out = new ArrayList<>();
        for (Fighter g : fs) if (g.alive && g.side != f.side) out.add(g);
        return out;
    }

    public List<Fighter> targetableEnemies(Fighter f) {
        List<Fighter> out = new ArrayList<>();
        Fighter by = get(f.tauntBy);
        if (by != null && by.alive && by.side != f.side && !by.untargetable) return new ArrayList<>(List.of(by));
        for (Fighter g : fs) if (g.alive && g.side != f.side && !g.untargetable) out.add(g);
        return out;
    }

    /** Attacks on a Hidden fighter: −50% to hit (Shadow Arts, Hidden). */
    public static final double HIDDEN_PENALTY = 0.5;

    /** A pick among n while planning is spread evenly (i % n); in a real fight it's random. */
    public int pick(int i, int n) {
        return planning ? i % n : rng.nextInt(n);
    }

    public List<Fighter> alliesOf(Fighter f) {
        List<Fighter> out = new ArrayList<>();
        for (Fighter g : fs) if (g.alive && g.side == f.side) out.add(g);
        return out;
    }

    public List<Fighter> puppetsOf(Fighter f) {
        List<Fighter> out = new ArrayList<>();
        for (Fighter g : fs) if (g.alive && g.summon && g.ownerId == f.id) out.add(g);
        return out;
    }

    public Fighter owner(Fighter f) {
        return f.summon ? get(f.ownerId) : f;
    }

    /** The enemy holding the most Charge, other than those excluded; ties go to fighters over summons, then the first. */
    public Fighter mostCharged(Fighter of, List<Fighter> exclude) {
        Fighter best = null;
        for (Fighter g : enemiesOf(of)) {
            if (g.untargetable || exclude.contains(g)) continue;
            if (best == null || g.charge > best.charge || (g.charge == best.charge && best.summon && !g.summon)) best = g;
        }
        return best;
    }

    public boolean sideDown(int side) {
        for (Fighter f : fs) if (f.alive && !f.summon && f.side == side) return false;
        return true;
    }

    public boolean over() {
        return sideDown(0) || sideDown(1);
    }

    /** 0 or 1, or -1 for a draw (both down, or the round limit). */
    public int winner() {
        boolean a = sideDown(0), b = sideDown(1);
        if (a == b) return -1;
        return a ? 1 : 0;
    }

    public Fighter add(Fighter f) {
        f.id = fs.size();
        fs.add(f);
        return f;
    }

    public void say(String line) {
        if (log != null) log.add("R" + round + " " + line);
    }

    // ---- Hits ----

    /** How a hit is made. {@code attack}: a skill aimed at the target (dodge, walls, barriers and swaps apply). */
    public static final class HitOpts {
        public boolean attack = true;
        public boolean single = true;
        public boolean undodgeable;
        public boolean straightToHp;
        public Double pierce;
        public double mult = 1;
        /** A fixed amount instead of attack x %. */
        public double flat = -1;
        public double resIgnore;
        /** A certain crit (an Ambush). */
        public boolean crit;

        public static HitOpts single() {
            return new HitOpts();
        }

        public static HitOpts area() {
            HitOpts o = new HitOpts();
            o.single = false;
            return o;
        }

        /** Retaliation, splashes, ticks: no dodge, no walls, no swaps. */
        /** A tick of damage over time (Bleed, Corpse Poison): Guard doesn't lower it. */
        public boolean dot;

        public static HitOpts effect() {
            HitOpts o = new HitOpts();
            o.attack = false;
            o.single = false;
            return o;
        }

        public HitOpts times(double m) {
            mult *= m;
            return this;
        }

        public HitOpts sure() {
            undodgeable = true;
            return this;
        }
    }

    /** What a hit did. {@code dealt}: to armour and HP; {@code overflow}: what was left past 0 HP on a kill. */
    public record Result(boolean landed, boolean crit, double dealt, double toHp, boolean killed, Fighter target, double overflow) {
        static Result miss(Fighter t) {
            return new Result(false, false, 0, 0, false, t, 0);
        }
    }

    /** The attack a fighter's hit of this type starts from (a puppet strikes with its owner's spell attack). */
    public double attackOf(Fighter src, DamageType type) {
        if (src.summon) {
            Fighter o = get(src.ownerId);
            return o == null ? 0 : o.p.spellAtk() * o.kit.attackMult(this, o);
        }
        return (type.physical() ? src.p.physAtk() : src.p.spellAtk()) * src.kit.attackMult(this, src);
    }

    public double hitChance(Fighter src, Fighter tgt) {
        Profile sp = src.summon && get(src.ownerId) != null ? get(src.ownerId).p : src.p;
        // Smoke Bomb: hits on the smoker (and, with Shared Shroud, its allies) are less likely
        double smoke = 0;
        for (Fighter g : fs) {
            if (g.alive && g.side == tgt.side && g.smokeTurns > 0 && (g == tgt || g.learned(46))) smoke = 0.25;
        }
        // Smoke and Hidden both conceal: the bigger counts, they don't stack (sim, 17 November 2026)
        double hidden = Math.max(smoke, tgt.hidden ? HIDDEN_PENALTY : 0);
        // Wet −10% dodge, Slow −15% (Water Arts)
        hidden -= (tgt.wetTurns > 0 ? 0.10 : 0) + (tgt.slowed ? 0.15 : 0);
        // Dazed (Fist Arts): its hits land less
        Fighter dz = src.summon && get(src.ownerId) != null ? get(src.ownerId) : src;
        if (dz.dazedTurns > 0) hidden += 0.20;
        if (src.whiteout) hidden += 0.10;
        // Ashfall (Fire Lv 49): while a Fire cultivator's field burns, its enemies hit less
        for (Fighter g : fs) {
            if (g.alive && g.side != src.side && g.fieldRounds > 0 && g.learned(49) && g.kit.id().equals("fire")) {
                hidden += 0.10;
                break;
            }
        }
        return Math.max(0.25, Math.min(0.95, 0.90 + (sp.compShare() - tgt.p.agiShare()) * 0.6 - tgt.dodgeBonus - hidden));
    }

    /**
     * One hit, in the order of 02-stats.md: swaps and walls, dodge, crit, element resistance, then piercing, armour
     * and HP.
     */
    public Result hit(Fighter src, Fighter tgt, double pct, DamageType type, HitOpts o) {
        if (tgt == null || !tgt.alive || src == null) return Result.miss(tgt);
        // Sword Flight: riding its sword, the fighter is above every area attack
        if (o.attack && !o.single && tgt.swordFlight && tgt.side != src.side) return Result.miss(tgt);
        tgt.steamBlock = false;
        if (o.attack) {
            Fighter r = tgt.kit.redirect(this, tgt, src, o);
            if (r == tgt && o.single) {
                for (Fighter g : fs) {
                    if (g.alive && g != tgt && g.guardFor == tgt.id && g.side == tgt.side) {
                        g.guardFor = -1;
                        o.times(g.learned(53) ? 0.4 : 0.7);
                        if (g.learned(18)) {
                            Fighter at = owner(src);
                            if (at != null && at.alive) {
                                at.slowed = true;
                                at.wetTurns = Math.max(at.wetTurns, 2);
                            }
                        }
                        r = g;
                        break;
                    }
                }
            }
            if (r != tgt) {
                say(tgt + "'s puppet takes the hit");
                tgt = r;
            }
            if (tgt.untargetable) return Result.miss(tgt);
            if (tgt.vaulted && type.physical()) return Result.miss(tgt);
            tgt.kit.beforeAttacked(this, tgt, src, o);
            if (!src.alive || !tgt.alive) return Result.miss(tgt);
        }
        double mult = o.mult * impatience;
        // Deep Shadow: an area attack deals half to a fighter Hidden by Vanish, and doesn't reveal it
        boolean deepShadow = o.attack && !o.single && tgt.hidden && tgt.hiddenByVanish && tgt.learned(36) && tgt.kit.id().equals("shadow");
        if (deepShadow) mult *= 0.5;
        if (o.attack && !o.undodgeable && !tgt.knockedDown && tgt.exposedTurns <= 0 && tgt.frozenTurns <= 0) {
            double w = weight(hitChance(src, tgt));
            if (planning) mult *= w;
            else if (w == 0) {
                say(src + " misses " + tgt);
                tgt.kit.dodged(this, tgt, src);
                return Result.miss(tgt);
            }
        }
        // An attack that lands finds a Hidden fighter and reveals it
        if (o.attack && tgt.hidden && !deepShadow) {
            tgt.hidden = false;
            tgt.hiddenByVanish = false;
        }
        Fighter dealer = owner(src);
        if (dealer == null) dealer = src;
        Profile sp = dealer.p;
        boolean crit = false;
        if (o.flat < 0) {
            double cd = sp.critDmg() + (tgt.exposedTurns > 0 ? 0.2 : 0);
            double cc = o.crit ? 1 : Math.max(0, Math.min(0.75, sp.crit() + dealer.kit.critBonus(this, dealer, tgt)));
            // Ash Veil (Shadow Lv 57): no hit can crit a fighter in its own smoke
            if (tgt.smokeTurns > 0 && tgt.learned(57) && tgt.kit.id().equals("shadow")) cc = 0;
            // Dazed: no crits
            if (dealer.dazedTurns > 0) cc = 0;
            if (planning) mult *= 1 + cc * (cd - 1);
            else if (cc >= 1 || rng.nextDouble() < cc) {
                crit = true;
                mult *= cd;
            }
        }
        double base = o.flat >= 0 ? o.flat : attackOf(src, type) * pct;
        // Shatter (a physical hit) and Melt (a Fire hit) break a Frozen fighter
        if (!o.dot && tgt.frozenTurns > 0 && (type.physical() || type == DamageType.FIRE)) {
            Fighter by = get(tgt.frozenBy);
            double x = type == DamageType.FIRE ? 1.5 : by != null && by.learned(38) && by.kit.id().equals("ice") ? 2.5 : 2.0;
            base *= x;
            tgt.frozenTurns = 0;
            tgt.frozenAp = 0;
            say(type == DamageType.FIRE ? "Melt!" : "Shatter!");
        }
        double dmg = base * mult * dealer.kit.damageMult(this, dealer, type, src.summon);
        // Ignoring or lowering resistance takes it down to 0, never below: it doesn't make a weakness (sim, 16 November 2026)
        double res = tgt.res(type);
        if (res > 0) res = Math.max(0, res - o.resIgnore - dealer.kit.resIgnore(this, dealer, tgt, type));
        dmg *= 1 - Math.max(-0.5, Math.min(0.75, res));
        dmg *= tgt.kit.damageTakenMult(this, tgt, type);
        // Steam: Fire on a Wet fighter boils the Wet off, deals half and Burns nothing
        if (type == DamageType.FIRE && !o.dot && tgt.wetTurns > 0) {
            tgt.wetTurns = 0;
            tgt.steamBlock = true;
            dmg *= 0.5;
            say("Steam!");
        }
        Fighter taunter = dealer == null ? null : get(dealer.tauntBy);
        if (taunter != null && taunter.alive && taunter.learned(16) && taunter.kit.id().equals("iron")) dmg *= IronKit.CHALLENGE;
        for (Fighter g : fs) {
            if (g.alive && g != tgt && g.side == tgt.side && g.provoking && g.learned(46) && g.kit.id().equals("iron")) {
                dmg *= 0.9;
                break;
            }
        }
        // Iron Skin: no single hit takes more than its share of max HP; the rest is cut off
        if (tgt.ironSkinTurns > 0 && !o.dot) {
            Fighter skin = get(tgt.ironSkinBy);
            double cap = (skin != null && skin.learned(25) ? 0.10 : 0.15) * tgt.maxHp;
            if (dmg > cap) {
                double cut = dmg - cap;
                dmg = cap;
                if (skin != null) {
                    if (skin.learned(9)) skin.kit.taken(this, skin, src, cut);
                    if (skin.learned(18) && src.alive && src.side != tgt.side) {
                        HitOpts back = HitOpts.effect();
                        back.flat = cut;
                        hit(skin, owner(src), 0, DamageType.PHYSICAL, back);
                    }
                }
            }
        }
        if (tgt.wetTurns > 0) {
            for (Fighter g : fs) {
                if (g.alive && g.side != tgt.side && g.kit.id().equals("water") && g.learned(40)) {
                    dmg *= 1.10;
                    break;
                }
            }
        }
        if (tgt.guard && !o.dot) dmg *= GUARD_TAKEN;
        dmg = tgt.kit.divert(this, tgt, dmg);
        double pierce = o.straightToHp ? 1 : o.pierce != null ? o.pierce : type.physical() && !src.summon ? src.p.pierce() : 0;
        // An Iron Body is hard to pierce: piercing on it counts for less (not damage over time, nor what goes straight to HP)
        if (!o.straightToHp && pierce > 0) pierce *= tgt.kit.pierceTaken(tgt);
        Result r = apply(tgt, dmg, type, pierce, crit);
        if (log != null) say(src + " hits " + tgt + " for " + Math.round(r.dealt()) + (crit ? " (crit)" : "")
                + (r.killed() ? ", and " + tgt + " falls" : ""));
        if (usage != null && actor != null && skillInUse != null && owner(src) != null && owner(src).side == actor.side) {
            usage.computeIfAbsent(actor.kit.id() + ":" + skillInUse, k -> new double[3])[1] += r.dealt();
        }
        double broke = lastShieldBreak;
        if (!o.dot && r.dealt() > 0 && tgt.side != src.side) {
            tgt.hitSinceTurn = true;
            Fighter by = owner(src);
            if (by != null && r.dealt() > tgt.hardestHit) {
                tgt.hardestHit = r.dealt();
                tgt.hardestBy = by.id;
            }
            if (tgt.diamondTurns > 0 && by != null) tgt.diamondHitters |= 1L << (by.id & 63);
            tgt.kit.taken(this, tgt, src, r.dealt());
            // Immovable Mountain: an Iron Body ally tempers from what its allies take, at half
            for (Fighter g : fs) {
                if (g.alive && g != tgt && g.side == tgt.side && g.learned(50) && g.kit.id().equals("iron")) g.kit.taken(this, g, src, r.dealt() / 2);
            }
        }
        if (dealer != null && r.dealt() > 0) dealer.kit.dealt(this, dealer, tgt, type, r.dealt());
        // Phoenix Body: reborn from the ashes, which burst on every enemy
        if (tgt.justReborn) {
            tgt.justReborn = false;
            say(tgt + " is reborn from the ashes");
            for (Fighter e : List.copyOf(fs)) if (e.alive && e.side != tgt.side) hit(tgt, e, 1.5, DamageType.FIRE, HitOpts.effect());
        }
        if (r.killed()) die(tgt, src);
        else {
            if (o.attack) tgt.kit.afterAttacked(this, tgt, src, r);
            // Flash Freeze: an Ice hit on a Wet fighter: the Wet ends, +2 Chill
            if (type == DamageType.ICE && !o.dot && tgt.alive && tgt.wetTurns > 0 && r.landed()) {
                tgt.wetTurns = 0;
                say("Flash Freeze!");
                chill(owner(src), tgt, 2);
            }
            // Overload: a Lightning attack on a Burning fighter: 50% Lightning to every enemy, and the Burn ends
            if (type == DamageType.LIGHTNING && o.attack && tgt.alive && tgt.has("burn")) {
                tgt.dots.removeIf(d -> d.kind.equals("burn"));
                say("Overload!");
                for (Fighter e : List.copyOf(fs)) if (e.alive && e.side == tgt.side) hit(src, e, 0.5, DamageType.LIGHTNING, HitOpts.effect());
            }
            // Toxic Smoke: a Fire attack on Corpse Poison: 60% of the hit as Poison to every enemy, the Poison ends
            if (type == DamageType.FIRE && o.attack && tgt.alive && tgt.has("corpse_poison") && r.dealt() > 0) {
                tgt.dots.removeIf(d -> d.kind.equals("corpse_poison"));
                say("Toxic Smoke!");
                for (Fighter e : List.copyOf(fs)) {
                    if (!e.alive || e.side != tgt.side) continue;
                    HitOpts smoke = HitOpts.effect();
                    smoke.flat = 0.6 * r.dealt();
                    hit(src, e, 0, DamageType.POISON, smoke);
                }
            }
            // Shock: Lightning on a Wet fighter is a certain Paralyze, and the Wet ends
            if (type == DamageType.LIGHTNING && tgt.wetTurns > 0 && tgt.alive) {
                tgt.wetTurns = 0;
                say("Shock!");
                paralyze(src, tgt, 1, true);
            }
            // Mirror Surface: a broken shield strikes the attacker back for half of what it absorbed
            Fighter by = get(tgt.shieldBy);
            if (broke > 0 && o.attack && by != null && by.learned(23) && by.kit.id().equals("water") && src.alive && src.side != tgt.side) {
                HitOpts back = HitOpts.effect();
                back.flat = 0.5 * broke;
                hit(by, owner(src), 0, DamageType.WATER, back);
            }
        }
        return r;
    }

    /** Damage onto a fighter's bars: the pierced part to HP, the rest to the matching armour, any excess to HP. */
    Result apply(Fighter tgt, double dmg, DamageType type, double pierce, boolean crit) {
        double absorbed = 0;
        if (tgt.shield > 0) {
            absorbed = Math.min(tgt.shield, dmg);
            tgt.shield -= absorbed;
            dmg -= absorbed;
            lastShieldBreak = tgt.shield <= 0 ? absorbed : 0;
        } else lastShieldBreak = 0;
        double toHp = dmg * pierce;
        double toArm = dmg - toHp;
        if (type.physical()) {
            // Sundered (Saber): the cracked armour loses more for each point it stops
            double worse = tgt.sunderTurns > 0 ? 1 + tgt.sunder : 1;
            double a = Math.min(tgt.pa, toArm * worse);
            tgt.pa -= a;
            toHp += toArm - a / worse;
        } else {
            double a = Math.min(tgt.sa, toArm);
            tgt.sa -= a;
            toHp += toArm - a;
        }
        if (tgt.diamondTurns > 0 && toHp >= tgt.hp) {
            double over = toHp - (tgt.hp - 1);
            if (tgt.tempering >= over) {
                tgt.tempering -= over;
                toHp = tgt.hp - 1;
            }
        }
        tgt.hp -= toHp;
        if (tgt.deathless && tgt.hp < 1) tgt.hp = 1;
        if (tgt.hp <= 0 && tgt.phoenixRounds > 0 && !tgt.rebornUsed && tgt.kit.id().equals("fire")) {
            tgt.rebornUsed = true;
            tgt.hp = (tgt.learned(59) ? 0.6 : 0.3) * tgt.maxHp;
            tgt.justReborn = true;
        }
        boolean killed = tgt.hp <= 0;
        double overflow = killed ? -tgt.hp : 0;
        return new Result(true, crit, dmg + absorbed, toHp, killed, tgt, overflow);
    }

    /** Raw HP damage, no armour, no resistance (Corpse Qi Body sends part of a hit to the puppets this way). */
    public void rawHp(Fighter tgt, double amount, Fighter src) {
        if (!tgt.alive) return;
        tgt.hp -= amount;
        if (tgt.hp <= 0) die(tgt, src);
    }

    public void heal(Fighter f, double amount) {
        if (!f.alive) return;
        double healed = Math.min(f.maxHp - f.hp, Math.max(0, amount));
        f.hp += healed;
        // Healing done counts for the skill in use (usage[2]), real fights only
        if (usage != null && actor != null && skillInUse != null && healed > 0) {
            usage.computeIfAbsent(actor.kit.id() + ":" + skillInUse, k -> new double[3])[2] += healed;
        }
    }

    void die(Fighter f, Fighter killer) {
        if (!f.alive) return;
        f.alive = false;
        f.hp = 0;
        if (!f.summon) {
            int n = 1;
            // Grave Mark: an enemy that falls carrying Corpse Poison leaves 2 corpses
            for (Fighter.Dot d : f.dots) {
                Fighter src = get(d.sourceId);
                if (d.kind.equals("corpse_poison") && src != null && src.learned(4) && src.kit.id().equals("corpse")) n = 2;
            }
            corpses = Math.min(corpseCap, corpses + n);
            for (Fighter g : List.copyOf(fs)) if (g.alive && g != f) g.kit.anyDeath(this, g, f);
            for (Fighter g : fs) if (g.alive && g.summon && g.ownerId == f.id) g.alive = false;
        }
        f.dots.clear();
    }

    // ---- Statuses ----

    /** Paralyze: −2 AP next turn (at most 2 a turn). Certain ignores resistance. Returns its weight. */
    public double paralyze(Fighter src, Fighter tgt, double chance, boolean certain) {
        if (!tgt.alive || tgt.grounding) return 0;
        if (tgt.diamondTurns > 0 && tgt.learned(43) && tgt.kit.id().equals("iron")) {
            tgt.tempering += 0.1 * tgt.maxHp;
            return 0;
        }
        double p = certain ? 1 : chance * (1 - tgt.paralyzeRes);
        double w = weight(p);
        if (w <= 0) return 0;
        tgt.pendingAp = Math.min(2, tgt.pendingAp + 2 * w);
        if (happens(w)) {
            tgt.paralyzed = true;
            say(tgt + " is Paralyzed");
        }
        Fighter dealer = owner(src);
        if (dealer != null) dealer.kit.paralyzed(this, dealer, tgt, w);
        return w;
    }

    /** Stun: the target loses its whole next turn. Returns its weight. */
    public double stun(Fighter src, Fighter tgt, double chance, boolean certain) {
        if (!tgt.alive) return 0;
        double w = weight(certain ? 1 : chance * (1 - tgt.stunRes));
        if (w <= 0) return 0;
        // Vajra (Iron Body Lv 43): while Diamond Body lasts, a Stun becomes Tempering
        if (tgt.diamondTurns > 0 && tgt.learned(43) && tgt.kit.id().equals("iron")) {
            tgt.tempering += 0.1 * tgt.maxHp * w;
            return 0;
        }
        tgt.stunPending = Math.min(1, tgt.stunPending + w);
        if (happens(w)) {
            say(tgt + " is Stunned");
            tgt.kit.knockedDown(this, tgt);
        }
        return w;
    }

    /** Daze: −20% hit chance and no crits until the end of the target's next turn. Returns its weight. */
    public double daze(Fighter src, Fighter tgt, double chance) {
        if (!tgt.alive) return 0;
        double w = weight(chance * (1 - tgt.dazeRes));
        if (happens(w)) tgt.dazedTurns = Math.max(tgt.dazedTurns, 1);
        return w;
    }

    /** Knockdown: −1 AP next turn and no dodge until then. */
    public double knockdown(Fighter src, Fighter tgt, double chance) {
        // Bedrock (Iron Body Lv 40): a Knockdown costs no AP; it tempers instead
        if (tgt.alive && tgt.kit.id().equals("iron") && tgt.learned(IronKit.BEDROCK_LV)) {
            tgt.tempering += 0.1 * tgt.maxHp * weight(chance);
            return 0;
        }
        if (!tgt.alive || tgt.unstoppable || (tgt.wallTurns > 0 && tgt.learned(56) && tgt.kit.id().equals("spear"))) return 0;
        double w = weight(chance * (1 - tgt.knockdownRes));
        if (w <= 0) return 0;
        tgt.knockPending = Math.min(1, tgt.knockPending + w);
        if (happens(w)) {
            tgt.knockedDown = true;
            say(tgt + " is Knocked down");
            tgt.kit.knockedDown(this, tgt);
        }
        return w;
    }

    /** Bleed: 3 turns of 20% of the attacker's attack, physical, straight to HP. */
    public void bleed(Fighter src, Fighter tgt, double chance) {
        if (!tgt.alive) return;
        double w = weight(chance * (1 - tgt.bleedRes));
        if (w <= 0) return;
        Fighter.Dot d = new Fighter.Dot();
        d.kind = "bleed";
        d.type = DamageType.PHYSICAL;
        d.sourceId = src.id;
        d.turns = 3;
        Fighter by = owner(src);
        // Bloodletter (Shadow Lv 30): its Bleeds tick harder
        double letter = by != null && by.kit.id().equals("shadow") && by.learned(30) ? 1 + ShadowKit.BLOODLETTER : 1;
        d.amount = 0.2 * attackOf(src, DamageType.PHYSICAL) * w * letter;
        d.straight = true;
        tgt.dots.removeIf(x -> x.kind.equals("bleed"));
        tgt.dots.add(d);
    }

    /**
     * Burn: one stack is 20% of the burner's spell attack a turn (Fire; the burner's Heat counts when it ticks), lasting
     * {@code turns}; a new stack renews them all. At most {@code max} stacks: past it the oldest goes. Steam stops it.
     */
    public void burn(Fighter src, Fighter tgt, int stacks, int turns, int max, double mult, boolean ignoreRes) {
        if (!tgt.alive || stacks <= 0 || tgt.steamBlock) return;
        Fighter by = owner(src);
        for (int i = 0; i < stacks; i++) {
            Fighter.Dot d = new Fighter.Dot();
            d.kind = "burn";
            d.type = DamageType.FIRE;
            d.sourceId = by.id;
            d.turns = turns;
            d.amount = 0.2 * attackOf(by, DamageType.FIRE) * mult;
            d.ignoreRes = ignoreRes;
            long have = tgt.dots.stream().filter(x -> x.kind.equals("burn")).count();
            if (have >= max) {
                for (Fighter.Dot x : tgt.dots) if (x.kind.equals("burn")) {
                    tgt.dots.remove(x);
                    break;
                }
            }
            tgt.dots.add(d);
        }
        for (Fighter.Dot x : tgt.dots) if (x.kind.equals("burn")) x.turns = Math.max(x.turns, turns);
    }

    /** Chill from an Ice cultivator; at its threshold (5, Endless Winter 4) the target Freezes, lowered by Freeze resistance. */
    /** Turns a fighter stays Thawed after a Freeze (sim knob). */
    static final int THAWED = (int) IceKit.d("thawed", 1);

    public void chill(Fighter src, Fighter tgt, double n) {
        if (tgt == null || !tgt.alive || n <= 0 || src == null || tgt.thawedTurns > 0 || tgt.frozenTurns > 0) return;
        tgt.chill = Math.min(5, tgt.chill + n);
        double at = src.learned(50) && src.kit.id().equals("ice") ? 4 : 5;
        if (tgt.chill >= at) freeze(src, tgt, 1 - tgt.freezeRes);
    }

    /** Frozen: it loses 2 AP (Deep Freeze 3; Frozen Throne the whole turn) on its next turn and can't dodge. */
    public void freeze(Fighter src, Fighter tgt, double chance) {
        if (!tgt.alive) return;
        double w = weight(chance);
        tgt.chill = 0;
        if (!happens(w)) return;
        boolean ice = src.kit.id().equals("ice");
        tgt.frozenTurns = Math.max(tgt.frozenTurns, actor == tgt ? 2 : 1);
        tgt.frozenAp = ice && src.winterRounds > 0 && src.learned(59) ? AP : ice && src.learned(20) ? (int) IceKit.d("deep", 2) : (int) IceKit.d("frozenap", 1);
        tgt.frozenBy = src.id;
        say(tgt + " is Frozen");
    }

    public int burnStacks(Fighter f) {
        int n = 0;
        for (Fighter.Dot d : f.dots) if (d.kind.equals("burn")) n++;
        return n;
    }

    /** Corpse Poison: 2 turns of 20% of the caster's attack as Poison damage. */
    public void corpsePoison(Fighter src, Fighter tgt, double weight, int maxStacks, boolean straight) {
        if (!tgt.alive || weight <= 0) return;
        Fighter.Dot d = new Fighter.Dot();
        d.kind = "corpse_poison";
        d.type = DamageType.POISON;
        d.sourceId = owner(src).id;
        d.turns = 2;
        d.amount = 0.2 * attackOf(owner(src), DamageType.POISON) * weight;
        d.straight = straight;
        long have = tgt.dots.stream().filter(x -> x.kind.equals("corpse_poison")).count();
        if (have >= maxStacks) {
            for (Fighter.Dot x : tgt.dots) if (x.kind.equals("corpse_poison")) {
                tgt.dots.remove(x);
                break;
            }
        }
        tgt.dots.add(d);
    }

    public void addCharge(Fighter tgt, int n) {
        if (tgt != null && tgt.alive) tgt.charge = Math.max(0, Math.min(5, tgt.charge + n));
    }

    // ---- Turns ----

    public void setup() {
        for (Fighter f : List.copyOf(fs)) f.kit.setup(this, f);
    }

    /** Runs the fight; returns the winning side, or -1 for a draw. */
    public int run(Planner planner) {
        setup();
        while (round < MAX_ROUNDS && !over()) {
            round++;
            impatience = round >= 16 ? 1 + 0.1 * (round - 15) : 1;
            List<Fighter> order = new ArrayList<>();
            for (Fighter f : fs) if (f.alive && !f.summon) order.add(f);
            Map<Fighter, Double> init = new LinkedHashMap<>();
            for (Fighter f : order) init.put(f, (f.actFirst ? 1e9 : 0) - (f.slowed ? 1e8 : 0) + f.p.initiative() * (1 + 0.2 * random()));
            order.sort(Comparator.comparingDouble((Fighter f) -> init.get(f)).reversed());
            for (Fighter f : order) f.actFirst = false;
            for (Fighter f : order) {
                if (over()) break;
                if (f.alive) turn(f, planner);
            }
        }
        return winner();
    }

    void turn(Fighter f, Planner planner) {
        actor = f;
        turnNo++;
        // Taunts by this fighter and the Iron Skin it gave end as its turn starts (before its kit can renew them)
        for (Fighter g : fs) {
            if (g.tauntBy == f.id) g.tauntBy = -1;
            if (g.ironSkinBy == f.id) g.ironSkinTurns = 0;
        }
        f.kit.turnStart(this, f);
        if (!f.alive) return;
        f.dodgeBonus = 0;
        f.untargetable = false;
        f.vaulted = false;
        f.swap = false;
        f.deathless = false;
        f.guard = false;
        f.guardFor = -1;
        f.provoking = false;
        f.springWard = false;
        if (f.shieldTurns > 0 && --f.shieldTurns == 0) f.shield = 0;
        f.afterimage = false;
        for (Fighter g : enemiesOf(f)) if (!g.summon) g.kit.enemyTurnStart(this, g, f);
        double regen = f.frozenTurns > 0 ? 0 : Math.max(0, REGEN - 0.02 * f.chill);
        f.pa = Math.min(f.maxPa, f.pa + regen * f.maxPa);
        if (!f.noSpellRegen) f.sa = Math.min(f.maxSa, f.sa + regen * f.maxSa);
        f.noSpellRegen = false;
        for (Fighter.Dot d : List.copyOf(f.dots)) {
            Fighter src = get(d.sourceId);
            HitOpts o = HitOpts.effect();
            o.flat = d.amount;
            o.straightToHp = d.straight;
            o.dot = true;
            if (d.ignoreRes) o.resIgnore = 1;
            hit(src == null ? f : src, f, 0, d.type, o);
            d.turns--;
            if (!f.alive) return;
        }
        f.dots.removeIf(d -> d.turns <= 0);
        int ap = AP - (int) Math.round(Math.min(2, f.pendingAp)) - (int) Math.round(f.knockPending);
        boolean stunned = f.stunPending >= 0.5;
        if (stunned) {
            say(f + " is Stunned and loses the turn");
            ap = 0;
        }
        f.stunPending = 0;
        if (f.frozenTurns > 0) {
            say(f + " is Frozen");
            ap -= f.frozenAp;
        }
        f.pendingAp = stunned && f.aftershock ? 1 : 0;
        if (stunned) f.aftershock = false;
        f.knockPending = 0;
        f.knockedDown = false;
        ap = Math.max(0, ap);
        while (ap > 0 && f.alive && !over()) {
            Planner.Action a = planner.choose(this, f, ap);
            if (a == null) break;
            int cost = f.kit.ap(f, a.skill());
            execute(f, a);
            ap -= cost;
        }
        f.apLeft = f.alive ? Math.max(0, ap) : 0;
        endTurn(f);
        f.apLeft = 0;
    }

    /** The end of a turn: the kit's (puppets strike, Momentum fades), Charge fades, cooldowns count down. */
    public void endTurn(Fighter f) {
        if (f.alive) f.kit.turnEnd(this, f);
        boolean domain = false;
        for (Fighter g : enemiesOf(f)) if (g.domainRounds > 0) domain = true;
        if (f.charge > 0 && !domain) f.charge--;
        f.paralyzed = false;
        if (f.thawedTurns > 0) f.thawedTurns--;
        if (f.sunderTurns > 0 && --f.sunderTurns == 0) f.sunder = 0;
        if (f.disarmedTurns > 0) f.disarmedTurns--;
        if (f.frozenTurns > 0 && --f.frozenTurns == 0) {
            f.frozenAp = 0;
            f.thawedTurns = THAWED;
        }
        f.whiteout = false;
        if (f.chill > 0) {
            boolean winter = false, perma = false;
            for (Fighter g : enemiesOf(f)) {
                if (!g.kit.id().equals("ice")) continue;
                if (g.winterRounds > 0) winter = true;
                if (g.learned(25)) perma = true;
            }
            if (!winter) f.chill = Math.max(0, f.chill - (perma ? IceKit.d("perma", 0.75) : 1));
        }
        f.runningStart = false;
        f.hitSinceTurn = false;
        // Hidden lasts until the end of the fighter's next turn after it hid
        if (f.hidden && f.hiddenSince != turnNo) {
            f.hidden = false;
            f.hiddenByVanish = false;
        }
        f.ambushReady = false;
        if (f.exposedTurns > 0) f.exposedTurns--;
        if (f.wetTurns > 0) f.wetTurns--;
        if (f.dazedTurns > 0) f.dazedTurns--;
        if (f.sealedTurns > 0) f.sealedTurns--;
        f.slowed = false;
        f.cd.replaceAll((k, v) -> Math.max(0, v - 1));
    }

    public void execute(Fighter f, Planner.Action a) {
        Fighter target = get(a.targetId());
        Skill s = a.skill();
        actor = f;
        skillInUse = s.id();
        int cd = f.kit.cooldown(f, s);
        if (cd > 0) f.cd.put(s.id(), cd + 1);
        if (usage != null) usage.computeIfAbsent(f.kit.id() + ":" + s.id(), k -> new double[3])[0]++;
        say(f + " uses " + s.name() + (target != null && target != f ? " on " + target : ""));
        if (s == GUARD) f.guard = true;
        else f.kit.use(this, f, s, target);
        skillInUse = null;
    }
}
