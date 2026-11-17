package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A live character's arts in one fight (docs/games/xianxia/30-engine-switch.md, G3 and G4): several kits on one
 * fighter, each at its own level ({@link Fighter#arts}), with a loadout of at most {@link #LOADOUT} battle skills chosen
 * from all of them.
 *
 * <p>Every hook runs in each art with {@link Fighter#artCtx} set to that art, so the kit's {@code self.learned(n)} reads
 * its own level. Hooks combine: events run in every art; damage and taken multipliers multiply; crit bonus, resistance
 * ignored and the planner's resource add up; a skill's own hooks (use, cost, cooldown, targets) go to the art it
 * belongs to. Resistances that an art's setup assigns are added across arts, not overwritten. Kits keep their state
 * on their own {@link Fighter} fields, so two arts never share a field.
 */
public final class MultiKit implements Kit {

    /** The most battle skills a character takes into a fight (decided 17 November 2026). */
    public static final int LOADOUT = 8;

    private final List<Kit> kits;
    /** Skill → the kit it belongs to (by the skill itself: several arts share skill ids, e.g. Fire and Corpse both have "palm"). */
    private final Map<Skill, Kit> owner = new java.util.IdentityHashMap<>();
    /** The skills chosen for the fight, in order; empty = every known skill (enemies and NPCs). */
    private final List<Skill> loadout;

    /**
     * @param kits     the arts, the main one first (its damage type is the fighter's for the planner's threat estimate)
     * @param loadout  skills chosen for the fight (at most 8) as {@code art:skill} (a bare skill id means the first art that
     *                 has it), or empty for every skill the fighter knows
     */
    public MultiKit(List<Kit> kits, List<String> loadout) {
        if (kits.isEmpty()) throw new IllegalArgumentException("A fighter needs an art");
        this.kits = List.copyOf(kits);
        for (Kit k : kits) for (Skill s : k.skills()) owner.putIfAbsent(s, k);
        if (loadout.size() > LOADOUT) throw new IllegalArgumentException("A loadout holds at most " + LOADOUT + " skills");
        List<Skill> chosen = new ArrayList<>();
        for (String key : loadout) {
            int colon = key.indexOf(':');
            String art = colon < 0 ? null : key.substring(0, colon);
            String id = colon < 0 ? key : key.substring(colon + 1);
            Skill found = null;
            for (Kit k : kits) {
                if (art != null && !k.id().equals(art)) continue;
                for (Skill s : k.skills()) if (s.id().equals(id)) found = s;
                if (found != null) break;
            }
            if (found == null) throw new IllegalArgumentException("No art here has the skill " + key);
            if (!chosen.contains(found)) chosen.add(found);
        }
        this.loadout = List.copyOf(chosen);
    }

    public List<Kit> kits() {
        return kits;
    }

    /** The skills chosen for the fight, in the player's order (empty: every learned skill). */
    public List<Skill> loadout() {
        return loadout;
    }

    public String artOf(Skill s) {
        Kit k = owner.get(s);
        return k == null ? "?" : k.id();
    }

    /** Learned at its art's level, and in the loadout if there is one. */
    public boolean knows(Fighter self, Skill s) {
        Kit k = owner.get(s);
        if (k == null) return false;
        // An upgrade's action (Corpse's Grasping Dead) takes no loadout slot
        if (!loadout.isEmpty() && !loadout.contains(s) && !"upgrade".equals(s.kind())) return false;
        return self.arts.getOrDefault(k.id(), 0) >= s.level();
    }

    // ---- Running a hook in one art ----

    private interface Call<T> {
        T in(Kit k);
    }

    private static <T> T in(Fighter self, Kit k, Call<T> c) {
        String prev = self.artCtx;
        self.artCtx = k.id();
        try {
            return c.in(k);
        } finally {
            self.artCtx = prev;
        }
    }

    private void each(Fighter self, java.util.function.Consumer<Kit> c) {
        for (Kit k : kits) {
            in(self, k, kk -> {
                c.accept(kk);
                return null;
            });
        }
    }

    private Kit kitOf(Skill s) {
        Kit k = owner.get(s);
        if (k == null) throw new IllegalArgumentException("No art here has the skill " + s.id());
        return k;
    }

    // ---- Identity ----

    @Override
    public String id() {
        return kits.getFirst().id();
    }

    @Override
    public DamageType mainType() {
        return kits.getFirst().mainType();
    }

    @Override
    public List<Skill> skills() {
        if (!loadout.isEmpty()) return loadout;
        List<Skill> all = new ArrayList<>();
        for (Kit k : kits) all.addAll(k.skills());
        return all;
    }

    @Override
    public double perTurnPct(Fighter self) {
        double best = 0;
        for (Kit k : kits) best = Math.max(best, in(self, k, kk -> kk.perTurnPct(self)));
        return best;
    }

    @Override
    public double areaShare(Fighter self) {
        double best = 0;
        for (Kit k : kits) best = Math.max(best, in(self, k, kk -> kk.areaShare(self)));
        return best;
    }

    // ---- Setup: resistances add across arts ----

    @Override
    public void setup(Fight fight, Fighter self) {
        Map<DamageType, Double> res = new EnumMap<>(DamageType.class);
        res.putAll(self.res);
        double[] sum = scalars(self);
        for (Kit k : kits) {
            self.res.clear();
            zero(self);
            in(self, k, kk -> {
                kk.setup(fight, self);
                return null;
            });
            for (Map.Entry<DamageType, Double> e : self.res.entrySet()) res.merge(e.getKey(), e.getValue(), Double::sum);
            double[] got = scalars(self);
            for (int i = 0; i < sum.length; i++) sum[i] += got[i];
        }
        self.res.clear();
        self.res.putAll(res);
        set(self, sum);
    }

    private static double[] scalars(Fighter f) {
        return new double[]{f.paralyzeRes, f.stunRes, f.slowRes, f.freezeRes, f.dazeRes, f.knockdownRes, f.bleedRes};
    }

    private static void zero(Fighter f) {
        set(f, new double[7]);
    }

    private static void set(Fighter f, double[] v) {
        f.paralyzeRes = v[0];
        f.stunRes = v[1];
        f.slowRes = v[2];
        f.freezeRes = v[3];
        f.dazeRes = v[4];
        f.knockdownRes = v[5];
        f.bleedRes = v[6];
    }

    // ---- A skill's own hooks: its art ----

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (!owner.containsKey(skill)) return skill.cooldown();
        return in(self, kitOf(skill), k -> k.cooldown(self, skill));
    }

    @Override
    public int ap(Fighter self, Skill skill) {
        if (!owner.containsKey(skill)) return skill.ap();
        return in(self, kitOf(skill), k -> k.ap(self, skill));
    }

    @Override
    public List<Fighter> targets(Fight fight, Fighter self, Skill skill) {
        return in(self, kitOf(skill), k -> k.targets(fight, self, skill));
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return in(self, kitOf(skill), k -> k.usable(fight, self, skill, target));
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter target) {
        in(self, kitOf(skill), k -> {
            k.use(fight, self, skill, target);
            return null;
        });
    }

    // ---- Events: every art ----

    @Override
    public void turnStart(Fight fight, Fighter self) {
        each(self, k -> k.turnStart(fight, self));
    }

    @Override
    public void enemyTurnStart(Fight fight, Fighter self, Fighter enemy) {
        each(self, k -> k.enemyTurnStart(fight, self, enemy));
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        each(self, k -> k.turnEnd(fight, self));
    }

    @Override
    public Fighter redirect(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        for (Kit k : kits) {
            Fighter r = in(self, k, kk -> kk.redirect(fight, self, attacker, o));
            if (r != self) return r;
        }
        return self;
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        each(self, k -> k.beforeAttacked(fight, self, attacker, o));
    }

    @Override
    public void afterAttacked(Fight fight, Fighter self, Fighter attacker, Fight.Result r) {
        each(self, k -> k.afterAttacked(fight, self, attacker, r));
    }

    @Override
    public void dodged(Fight fight, Fighter self, Fighter attacker) {
        each(self, k -> k.dodged(fight, self, attacker));
    }

    @Override
    public void paralyzed(Fight fight, Fighter self, Fighter target, double w) {
        each(self, k -> k.paralyzed(fight, self, target, w));
    }

    @Override
    public void knockedDown(Fight fight, Fighter self) {
        each(self, k -> k.knockedDown(fight, self));
    }

    @Override
    public void anyDeath(Fight fight, Fighter self, Fighter dead) {
        each(self, k -> k.anyDeath(fight, self, dead));
    }

    @Override
    public void taken(Fight fight, Fighter self, Fighter attacker, double damage) {
        each(self, k -> k.taken(fight, self, attacker, damage));
    }

    @Override
    public void dealt(Fight fight, Fighter self, Fighter target, DamageType type, double damage) {
        each(self, k -> k.dealt(fight, self, target, type, damage));
    }

    // ---- Numbers: multipliers multiply, bonuses add ----

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        double m = 1;
        for (Kit k : kits) m *= in(self, k, kk -> kk.damageTakenMult(fight, self, type));
        return m;
    }

    @Override
    public double divert(Fight fight, Fighter self, double damage) {
        double d = damage;
        for (Kit k : kits) {
            double cur = d;
            d = in(self, k, kk -> kk.divert(fight, self, cur));
        }
        return d;
    }

    @Override
    public double critBonus(Fight fight, Fighter self, Fighter target) {
        double b = 0;
        for (Kit k : kits) b += in(self, k, kk -> kk.critBonus(fight, self, target));
        return b;
    }

    @Override
    public double resIgnore(Fight fight, Fighter self, Fighter target, DamageType type) {
        double b = 0;
        for (Kit k : kits) b += in(self, k, kk -> kk.resIgnore(fight, self, target, type));
        return b;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        double m = 1;
        for (Kit k : kits) m *= in(self, k, kk -> kk.damageMult(fight, self, type, puppet));
        return m;
    }

    @Override
    public double attackMult(Fight fight, Fighter self) {
        double m = 1;
        for (Kit k : kits) m *= in(self, k, kk -> kk.attackMult(fight, self));
        return m;
    }

    @Override
    public double pierceTaken(Fighter self) {
        double m = 1;
        for (Kit k : kits) m *= in(self, k, kk -> kk.pierceTaken(self));
        return m;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double r = 0;
        for (Kit k : kits) r += in(self, k, kk -> kk.resource(fight, self, v));
        return r;
    }
}
