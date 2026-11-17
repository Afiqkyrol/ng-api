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
    public static final double REGEN = Double.parseDouble(System.getProperty("xianxia.regen", "0.15"));
    /**
     * The Guard rule (user, 18 November 2026; 0 turns it off for the old regrowth): armour doesn't regrow by itself;
     * Guard spends all the AP left (at least 1), ends the turn, and at the start of the next turn brings both armours
     * back by this share of their max per AP it spent. Chill shrinks it, Frozen stops it, Thunderclap stops its spell
     * half. A Guard right after a Guard brings back {@link #GUARD_CHAINED} of that, so guarding turn after turn fades.
     */
    public static final double GUARD_PER_AP = Double.parseDouble(System.getProperty("xianxia.guardPerAp", "0.10"));
    public static final double GUARD_CHAINED = Double.parseDouble(System.getProperty("xianxia.guardChained", "0.5"));
    /** Guard: a skill every fighter has, beside its art's. Until your next turn, hits on you deal x0.75. */
    public static final Skill GUARD = new Skill("guard", "Guard", "defense", 1, 0, 0, false);
    /**
     * Strike: a plain 1-AP blow every fighter has beside its arts (not one of the loadout 8): {@link #STRIKE_PCT} of its
     * physical attack, whatever the weapon, no extras. An artless fighter fights with it.
     */
    public static final Skill STRIKE = new Skill("strike", "Strike", "damage", 1, 0, 0, true);
    /** Off only to compare simulation reports with and without it. */
    public static volatile boolean STRIKE_OFFERED = !Boolean.getBoolean("xianxia.strike.off");
    public static volatile double STRIKE_PCT = Double.parseDouble(System.getProperty("xianxia.strike", "1.0"));
    /** Live play: use a fight item (a pill or a talisman), 1 AP (decided 17 November 2026). */
    public static final Skill ITEM = new Skill("item", "Use an item", "utility", 1, 0, 0, false);
    /** Live play: try to flee, 2 AP, by chance; not in a death fight or a killer's fight. */
    public static final Skill FLEE = new Skill("flee", "Flee", "movement", 2, 0, 0, false);
    /** What a guarded fighter takes from a hit (0.75); Sim5 --guard changes it to compare. */
    public static volatile double GUARD_TAKEN = 0.75;

    public final List<Fighter> fs;
    /** The art of the skill being used now (spirit roots' affinity reads it); null between skills. */
    String artInUse;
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
    /**
     * Beside each log line, every fighter's bars as that line is said (by fighter id: hp, physical armour, spell armour
     * and their maxima), so the fight screen plays the real numbers back instead of working them out.
     */
    public final List<int[][]> frames;
    /** kit:skill → {uses, damage}; real fights only. */
    public final Map<String, double[]> usage;
    public String skillInUse;
    public Fighter actor;
    /** What the last hit's shield absorbed if the hit broke it (Mirror Surface), else 0. */
    double lastShieldBreak;
    /** Live play: whether fleeing is allowed (not in a death fight or a killer's fight). */
    public boolean fleeAllowed = true;
    /** The side that fled, or -1. A fled fight is over, with no winner. */
    public int fled = -1;
    /** Live play: the fight items there are, by id. */
    public Map<String, FightItem> items = Map.of();

    /** Who chooses a fighter's actions: the {@link Planner} for the AI, a script of the player's moves in live play. */
    public interface Brain {
        /** The next action for {@code me} with this much AP, or null to end the turn. */
        Planner.Action choose(Fight fight, Fighter me, int ap);
    }

    public Fight(List<Fighter> fighters, long seed, boolean keepLog) {
        this.fs = new ArrayList<>(fighters);
        for (int i = 0; i < fs.size(); i++) fs.get(i).id = i;
        this.planning = false;
        this.rng = new SplittableRandom(seed);
        this.log = keepLog ? new ArrayList<>() : null;
        this.frames = keepLog ? new ArrayList<>() : null;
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
        this.frames = null;
        this.usage = null;
        this.skillInUse = o.skillInUse;
        this.actor = o.actor == null ? null : fs.get(o.actor.id);
        this.fleeAllowed = o.fleeAllowed;
        this.fled = o.fled;
        this.items = o.items;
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
        return fled >= 0 || sideDown(0) || sideDown(1);
    }

    /** 0 or 1, or -1 for a draw (both down, or the round limit). */
    public int winner() {
        if (fled >= 0) return -1;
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
        if (log != null) {
            log.add("R" + round + " " + line);
            if (frames != null) frames.add(snapshot());
        }
    }

    /** Every fighter's bars now, by id: hp, pa, sa, max hp, max pa, max sa (rounded). */
    public int[][] snapshot() {
        int[][] out = new int[fs.size()][];
        for (int i = 0; i < fs.size(); i++) {
            Fighter f = fs.get(i);
            out[i] = new int[]{(int) Math.round(Math.max(0, f.hp)), (int) Math.round(Math.max(0, f.pa)), (int) Math.round(Math.max(0, f.sa)),
                    (int) Math.round(f.maxHp), (int) Math.round(f.maxPa), (int) Math.round(f.maxSa)};
        }
        return out;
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
            if (g.alive && g.side == tgt.side && g.smokeTurns > 0 && (g == tgt || g.learned("shadow", 46))) smoke = 0.25;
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
            if (g.alive && g.side != src.side && g.fieldRounds > 0 && g.learned("fire", 49)) {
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
                        o.times(g.learned("water", 53) ? 0.4 : 0.7);
                        if (g.learned("water", 18)) {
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
        boolean deepShadow = o.attack && !o.single && tgt.hidden && tgt.hiddenByVanish && tgt.learned("shadow", 36);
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
            if (tgt.smokeTurns > 0 && tgt.learned("shadow", 57)) cc = 0;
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
            double x = type == DamageType.FIRE ? 1.5 : by != null && by.learned("ice", 38) ? 2.5 : 2.0;
            base *= x;
            tgt.frozenTurns = 0;
            tgt.frozenAp = 0;
            say(type == DamageType.FIRE ? "Melt!" : "Shatter!");
        }
        double dmg = base * mult * dealer.kit.damageMult(this, dealer, type, src.summon);
        // Spirit roots: the art in use, if the dealer's roots favour it
        if (artInUse != null && dealer == actor && !src.summon) dmg *= 1 + dealer.artBonus.getOrDefault(artInUse, 0.0);
        // Guardian instinct: a Bonded companion hits harder while the one it follows is below half HP
        if (dealer.guardian && dealer.leaderId >= 0) {
            Fighter lead = get(dealer.leaderId);
            if (lead != null && lead.alive && lead.hp < 0.5 * lead.maxHp) dmg *= 1 + com.cerouno.mythrift.games.xianxia.world.life.Bonds.GUARDIAN;
        }
        // A Berserk Pill: more damage dealt, and taken
        if (dealer.berserkRounds > 0) dmg *= 1 + dealer.berserkDealt;
        if (tgt.berserkRounds > 0) dmg *= 1 + tgt.berserkTaken;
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
        if (taunter != null && taunter.alive && taunter.learned("iron", 16)) dmg *= IronKit.CHALLENGE;
        for (Fighter g : fs) {
            if (g.alive && g != tgt && g.side == tgt.side && g.provoking && g.learned("iron", 46)) {
                dmg *= 0.9;
                break;
            }
        }
        // Iron Skin: no single hit takes more than its share of max HP; the rest is cut off
        if (tgt.ironSkinTurns > 0 && !o.dot) {
            Fighter skin = get(tgt.ironSkinBy);
            double cap = (skin != null && skin.learned("iron", 25) ? 0.10 : 0.15) * tgt.maxHp;
            if (dmg > cap) {
                double cut = dmg - cap;
                dmg = cap;
                if (skin != null) {
                    if (skin.learned("iron", 9)) skin.kit.taken(this, skin, src, cut);
                    if (skin.learned("iron", 18) && src.alive && src.side != tgt.side) {
                        HitOpts back = HitOpts.effect();
                        back.flat = cut;
                        hit(skin, owner(src), 0, DamageType.PHYSICAL, back);
                    }
                }
            }
        }
        if (tgt.wetTurns > 0) {
            for (Fighter g : fs) {
                if (g.alive && g.side != tgt.side && g.learned("water", 40)) {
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
        // The target's bars after the hit ride at the end of the line, in brackets the UI hides, so a turn's playback
        // can move them hit by hit
        if (log != null) say(src + " hits " + tgt + " for " + Math.round(r.dealt()) + (crit ? " (crit)" : "")
                + (r.killed() ? ", and " + tgt + " falls" : "") + " [hp " + Math.round(Math.max(0, tgt.hp)) + " pa "
                + Math.round(tgt.pa) + " sa " + Math.round(tgt.sa) + "]");
        if (usage != null && actor != null && skillInUse != null && owner(src) != null && owner(src).side == actor.side) {
            usage.computeIfAbsent(usageKey(actor, skillInUse), k -> new double[3])[1] += r.dealt();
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
                if (g.alive && g != tgt && g.side == tgt.side && g.learned("iron", 50)) g.kit.taken(this, g, src, r.dealt() / 2);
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
            if (broke > 0 && o.attack && by != null && by.learned("water", 23) && src.alive && src.side != tgt.side) {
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
        if (tgt.hp <= 0 && tgt.phoenixRounds > 0 && !tgt.rebornUsed && tgt.hasArt("fire")) {
            tgt.rebornUsed = true;
            tgt.hp = (tgt.learned("fire", 59) ? 0.6 : 0.3) * tgt.maxHp;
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
        // Drained (Blood Arts): healing it receives is halved; a Wood root takes it better
        if (f.drainedTurns > 0) amount *= 0.5;
        amount *= f.healTaken;
        double healed = Math.min(f.maxHp - f.hp, Math.max(0, amount));
        f.hp += healed;
        // Healing done counts for the skill in use (usage[2]), real fights only
        if (usage != null && actor != null && skillInUse != null && healed > 0) {
            usage.computeIfAbsent(usageKey(actor, skillInUse), k -> new double[3])[2] += healed;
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
                if (d.kind.equals("corpse_poison") && src != null && src.learned("corpse", 4)) n = 2;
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
        if (tgt.diamondTurns > 0 && tgt.learned("iron", 43)) {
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
        if (tgt.diamondTurns > 0 && tgt.learned("iron", 43)) {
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
        if (tgt.alive && tgt.learned("iron", IronKit.BEDROCK_LV)) {
            tgt.tempering += 0.1 * tgt.maxHp * weight(chance);
            return 0;
        }
        if (!tgt.alive || tgt.unstoppable || (tgt.wallTurns > 0 && tgt.learned("spear", 56))) return 0;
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
        bleed(src, tgt, chance, 1);
    }

    /** Bleed with its ticks scaled (Arterial: Blood Arts' Crimson Rend bleeds twice as hard). */
    public void bleed(Fighter src, Fighter tgt, double chance, double strength) {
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
        double letter = by != null && by.learned("shadow", 30) ? 1 + ShadowKit.BLOODLETTER : 1;
        d.amount = 0.2 * attackOf(src, DamageType.PHYSICAL) * w * letter * strength;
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
        double at = src.learned("ice", 50) ? 4 : 5;
        if (tgt.chill >= at) freeze(src, tgt, 1 - tgt.freezeRes);
    }

    /** Frozen: it loses 2 AP (Deep Freeze 3; Frozen Throne the whole turn) on its next turn and can't dodge. */
    public void freeze(Fighter src, Fighter tgt, double chance) {
        if (!tgt.alive) return;
        double w = weight(chance);
        tgt.chill = 0;
        if (!happens(w)) return;
        tgt.frozenTurns = Math.max(tgt.frozenTurns, actor == tgt ? 2 : 1);
        tgt.frozenAp = src.winterRounds > 0 && src.learned("ice", 59) ? AP : src.learned("ice", 20) ? (int) IceKit.d("deep", 2) : (int) IceKit.d("frozenap", 1);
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

    /** Runs the fight with the planner choosing for everyone; returns the winning side, or -1 for a draw. */
    public int run(Planner planner) {
        return run(f -> planner);
    }

    /**
     * Runs the fight, each fighter's actions chosen by its brain (live play: the player's moves for the player, the
     * planner for everyone else). Returns the winning side, or -1 for a draw or a flight.
     */
    public int run(java.util.function.Function<Fighter, Brain> brains) {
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
                if (f.alive) turn(f, brains.apply(f));
            }
        }
        return winner();
    }

    void turn(Fighter f, Brain brain) {
        actor = f;
        turnNo++;
        if (f.berserkRounds > 0) f.berserkRounds--;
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
        double regen;
        if (GUARD_PER_AP > 0) {
            // Nothing regrows by itself: only a Guard brings armour back (Chill shrinks it as it shrank the regrowth)
            regen = f.frozenTurns > 0 ? 0 : f.guardBack * Math.max(0, 1 - 0.02 * f.chill / REGEN);
        } else {
            regen = f.frozenTurns > 0 ? 0 : Math.max(0, REGEN - 0.02 * f.chill);
        }
        f.guardBack = 0;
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
            // Thick Blood (Blood Lv 40): Bleed on a Blood cultivator ticks at half
            if (d.kind.equals("bleed") && f.learned("blood", 40)) o.flat *= 0.5;
            Result tick = hit(src == null ? f : src, f, 0, d.type, o);
            // Blood Demon Form: the Bleeds a Blood cultivator caused heal it for what they deal
            if (d.kind.equals("bleed") && src != null && src != f && src.alive && src.demonRounds > 0) heal(src, tick.dealt());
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
        f.apNow = ap;
        boolean guarded = false;
        while (ap > 0 && f.alive && !over()) {
            f.apNow = ap;
            Planner.Action a = brain.choose(this, f, ap);
            if (a == null) break;
            int cost = cost(f, a);
            if (cost > ap) throw new IllegalArgumentException(a.skill().name() + " costs " + cost + " AP; " + f + " has " + ap);
            execute(f, a);
            ap -= cost;
            // Under the Guard rule, Guard spends the rest of the turn
            if (a.skill() == GUARD && GUARD_PER_AP > 0) ap = 0;
            if (a.skill() == GUARD) guarded = true;
        }
        f.guardedLastTurn = guarded;
        f.apNow = 0;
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
        if (f.drainedTurns > 0) f.drainedTurns--;
        if (f.frozenTurns > 0 && --f.frozenTurns == 0) {
            f.frozenAp = 0;
            f.thawedTurns = THAWED;
        }
        f.whiteout = false;
        if (f.chill > 0) {
            boolean winter = false, perma = false;
            for (Fighter g : enemiesOf(f)) {
                if (!g.hasArt("ice")) continue;
                if (g.winterRounds > 0) winter = true;
                if (g.learned("ice", 25)) perma = true;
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

    /** What an action costs: Guard 1, an item 1, fleeing 2, a skill what its art says now. */
    public int cost(Fighter f, Planner.Action a) {
        Skill s = a.skill();
        if (s == GUARD || s == ITEM || s == FLEE || s == STRIKE) return s.ap();
        return f.kit.ap(f, s);
    }

    /** The key a skill's use is counted under: its art and its id. */
    String usageKey(Fighter f, String skillId) {
        if (f == null) return "?:" + skillId;
        if (f.kit instanceof MultiKit m) {
            for (Skill s : m.skills()) if (s.id().equals(skillId)) return m.artOf(s) + ":" + skillId;
            return "?:" + skillId;
        }
        return f.kit.id() + ":" + skillId;
    }

    public void execute(Fighter f, Planner.Action a) {
        Fighter target = get(a.targetId());
        Skill s = a.skill();
        actor = f;
        if (s == ITEM) {
            useItem(f, a.item(), target);
            return;
        }
        if (s == FLEE) {
            flee(f);
            return;
        }
        skillInUse = s.id();
        artInUse = s == GUARD || s == STRIKE ? null : f.artOf(s);
        int cd = f.kit.cooldown(f, s);
        if (cd > 0) f.cd.put(s.id(), cd + 1);
        if (usage != null) usage.computeIfAbsent(s == GUARD ? f.kit.id() + ":guard" : usageKey(f, s.id()), k -> new double[3])[0]++;
        say(f + " uses " + s.name() + (target != null && target != f ? " on " + target : ""));
        if (s == GUARD) {
            f.guard = true;
            if (GUARD_PER_AP > 0) f.guardBack = GUARD_PER_AP * Math.max(1, f.apNow) * (f.guardedLastTurn ? GUARD_CHAINED : 1);
        }
        else if (s == STRIKE) strike(f, target);
        else f.kit.use(this, f, s, target);
        skillInUse = null;
        artInUse = null;
    }

    /** The plain Strike: always the fighter's physical attack (a focus adds nothing to it), physical damage. */
    void strike(Fighter f, Fighter target) {
        if (target == null || !target.alive) return;
        hit(f, target, STRIKE_PCT, DamageType.PHYSICAL, HitOpts.single());
    }

    // ---- Live play: items and fleeing ----

    /**
     * Uses a fight item from the fighter's pack on a target: a pill heals or restores armour (the target an ally or
     * yourself), a talisman strikes an enemy (or every enemy) and may put a status on it. Its power is the item's, not
     * the user's attack (09-items-and-equipment.md: talismans and pills are set by tier and grade).
     */
    public void useItem(Fighter f, String id, Fighter target) {
        FightItem it = items.get(id);
        if (it == null) throw new IllegalArgumentException("No such fight item: " + id);
        int have = f.pack.getOrDefault(id, 0);
        if (have <= 0) throw new IllegalArgumentException(f + " carries no " + it.name());
        if (have == 1) f.pack.remove(id);
        else f.pack.put(id, have - 1);
        if (usage != null) usage.computeIfAbsent("item:" + id, k -> new double[3])[0]++;
        Fighter t = target == null ? f : target;
        say(f + " uses " + it.name() + (t != f ? " on " + t : ""));
        if (it.heal() > 0) heal(t, it.heal() * t.maxHp);
        if (it.rounds() > 0) {
            t.berserkRounds = Math.max(t.berserkRounds, it.rounds());
            t.berserkDealt = Math.max(t.berserkDealt, it.dealtUp());
            t.berserkTaken = Math.max(t.berserkTaken, it.takenUp());
        }
        if (it.cleanse()) t.dots.removeIf(d -> d.type == DamageType.POISON || "corpse_poison".equals(d.kind));
        if (it.fleeUp() > 0) f.fleeBonus += it.fleeUp();
        if (it.armour() > 0) {
            t.pa = Math.min(t.maxPa, t.pa + it.armour() * t.maxPa);
            t.sa = Math.min(t.maxSa, t.sa + it.armour() * t.maxSa);
        }
        if (it.damage() > 0 || it.status() != null) {
            List<Fighter> hitThem = new ArrayList<>();
            if (it.area()) {
                for (Fighter e : enemiesOf(f)) if (e.alive) hitThem.add(e);
            } else if (t.side != f.side) hitThem.add(t);
            for (Fighter e : hitThem) {
                Result r = it.damage() > 0 ? hit(f, e, 0, it.type(), flatOpts(it)) : null;
                if ((r == null || r.landed()) && it.status() != null && e.alive) status(f, e, it.status(), it.chance());
            }
        }
    }

    private static HitOpts flatOpts(FightItem it) {
        HitOpts o = it.area() ? HitOpts.area() : HitOpts.single();
        o.flat = it.damage();
        return o;
    }

    /** Puts a status from an item on a fighter, through the status's own rule (and its resistance). */
    void status(Fighter src, Fighter tgt, String status, double chance) {
        switch (status) {
            case "paralyze" -> paralyze(src, tgt, chance, false);
            case "knockdown" -> knockdown(src, tgt, chance);
            case "stun" -> stun(src, tgt, chance, false);
            case "bleed" -> bleed(src, tgt, chance);
            case "burn" -> {
                if (happens(weight(chance))) burn(src, tgt, 1, 3, 3, 1, false);
            }
            case "chill" -> chill(src, tgt, 2 * chance);
            case "wet" -> {
                if (happens(weight(chance))) tgt.wetTurns = Math.max(tgt.wetTurns, 2);
            }
            case "slow" -> {
                if (happens(weight(chance * (1 - tgt.slowRes)))) tgt.slowed = true;
            }
            case "poison" -> corpsePoison(src, tgt, weight(chance), 1, false);
            default -> throw new IllegalArgumentException("No such status: " + status);
        }
    }

    /**
     * Flee: by chance, 50% to start, +100% of the Agility share over the enemies' best, +5% a layer over their highest,
     * between 10% and 90%. The whole side gets away; the fight ends with no winner. Not allowed in a death fight or a
     * killer's fight ({@link #fleeAllowed}).
     */
    public double fleeChance(Fighter f) {
        double agi = 0;
        int lvl = 0;
        for (Fighter e : enemiesOf(f)) {
            if (e.summon) continue;
            agi = Math.max(agi, e.p.agiShare());
            lvl = Math.max(lvl, e.level);
        }
        return Math.max(0.1, Math.min(0.95, 0.5 + (f.p.agiShare() - agi) + 0.05 * (f.level - lvl) + f.fleeBonus));
    }

    public void flee(Fighter f) {
        if (!fleeAllowed) throw new IllegalArgumentException("There's no fleeing this fight");
        if (usage != null) usage.computeIfAbsent("flee", k -> new double[3])[0]++;
        boolean away = happens(weight(fleeChance(f)));
        f.fleeBonus = 0;
        if (away) {
            fled = f.side;
            say(f + " flees, and gets away");
        } else say(f + " tries to flee, and is cut off");
    }
}
