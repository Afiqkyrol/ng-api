package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.List;

/**
 * Sword Arts v0.2 (docs/games/xianxia/branches/sword.md): a fixed set of flying swords. Aloft, each guards you; sent
 * into an enemy, each stays embedded and makes your sword hits on it harder, until Recall tears them out and they fly
 * back. Sword qi meets spell armour (the SWORD damage type).
 */
public final class SwordKit implements Kit {

    public static final SwordKit INSTANCE = new SwordKit();

    static final Skill SLASH = new Skill("slash", "Sword Qi Slash", "damage", 1, 0, 1, true);
    static final Skill FLY = new Skill("fly", "Flying Sword", "damage", 1, 0, 3, true);
    static final Skill RECALL = new Skill("recall", "Sword Recall", "damage", 2, 1, 8, false);
    static final Skill FLIGHT = new Skill("flight", "Sword Flight", "movement", 1, 3, 11, false);
    static final Skill RAIN = new Skill("rain", "Sword Rain", "damage", 3, 3, 21, true);
    static final Skill LOTUS = new Skill("lotus", "Blade Lotus", "defense", 2, 4, 31, false);
    static final Skill MYRIAD = new Skill("myriad", "Ten Thousand Swords", "damage", 4, 4, 41, true);
    static final Skill HEART = new Skill("heart", "Sword Heart", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(SLASH, FLY, RECALL, FLIGHT, RAIN, LOTUS, MYRIAD, HEART);

    static final DamageType S = DamageType.SWORD;

    /** Tuning knobs (sim); system properties sword.* override them while tuning. */
    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("sword." + k, String.valueOf(v)));
    }

    static final double SLASH_PCT = d("slash", 0.875), FLY_PCT = d("fly", 0.9), SWIFT = d("swift", 1.0),
            EMBED = d("embed", 0.05), DEEP = d("deep", 0.07), GUARD = d("guard", 0.025), GUARD30 = d("guard30", 0.04),
            RECALL_PCT = d("recall", 0.5), NET = d("net", 0.55), RAIN_PCT = d("rain", 0.7), STORM = d("storm", 0.75),
            LOTUS_PER = d("lotus", 0.08), MYRIAD_PCT = d("myriad", 3.0), MYRIAD_PER = d("myriadper", 0.6);

    @Override
    public String id() {
        return "sword";
    }

    @Override
    public DamageType mainType() {
        return S;
    }

    @Override
    public List<Skill> skills() {
        return SKILLS;
    }

    @Override
    public double areaShare(Fighter self) {
        return self.learned(21) ? 0.2 : 0;
    }

    int held(Fighter self) {
        return self.learned(60) ? (int) d("seven", 5) : self.learned(10) ? 4 : 3;
    }

    /** Sword Heart: every sword counts twice. */
    double k(Fighter self) {
        return self.heartRounds > 0 ? d("heartk", 1.3) : 1;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        self.res.put(S, 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44));
        // Bleed resistance early, Poison resistance from Core Formation (sim, 17 November 2026: Corpse's poison won 86-98% at Lv 35 without it, and 96% at Lv 15-25 with it from the start)
        self.bleedRes = 0.05 * ThunderKit.count(self.level, 5, 12, 17);
        self.res.put(DamageType.POISON, d("poison", 0.05) * ThunderKit.count(self.level, 22, 27, 32, 37, 42) + (self.learned(40) ? 0.1 : 0));
        self.res.put(DamageType.FIRE, -0.05 * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        self.swordsMax = held(self);
        self.swordsAloft = self.swordsMax;
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == RECALL && self.learned(28)) return 0;
        if (skill == FLIGHT && self.learned(26)) return 2;
        return skill.cooldown();
    }

    @Override
    public int ap(Fighter self, Skill skill) {
        // Wind Rider (Lv 15): while riding, Flying Sword costs no AP (the first one)
        if (skill == FLY && self.swordFlight && self.learned(15) && self.afterburn) return 0;
        return skill.ap();
    }

    int embeddedTotal(Fight fight, Fighter self) {
        int n = 0;
        for (Fighter e : fight.fs) if (e.alive && e.embeddedBy == self.id) n += e.embedded;
        return n;
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            case "fly", "rain" -> self.swordsAloft > 0;
            case "recall" -> embeddedTotal(fight, self) > 0;
            case "flight" -> !self.swordFlight;
            case "lotus" -> self.lotusTurns == 0 && self.swordsAloft > 0;
            case "heart" -> self.heartRounds == 0 && d("heartoff", 0) == 0;
            default -> true;
        };
    }

    /** The bonus of your swords embedded in this host. */
    double embedBonus(Fighter self, Fighter t) {
        if (t.embeddedBy != self.id || t.embedded == 0) return 1;
        return 1 + (self.learned(16) ? DEEP : EMBED) * t.embedded * k(self);
    }

    void embed(Fighter self, Fighter t, int n) {
        if (!t.alive || n <= 0) return;
        if (t.embeddedBy != self.id) {
            t.embeddedBy = self.id;
            t.embedded = 0;
        }
        t.embedded += n;
        self.swordsAloft -= n;
    }

    /** Swords come back aloft from a host (no damage). */
    void free(Fighter self, Fighter t) {
        if (t.embeddedBy != self.id) return;
        self.swordsAloft = Math.min(self.swordsMax, self.swordsAloft + t.embedded);
        t.embedded = 0;
        t.embeddedBy = -1;
    }

    Fight.HitOpts on(Fighter self, Fighter t, Fight.HitOpts o) {
        return o.times(embedBonus(self, t) * (self.swordFlight && self.learned(47) ? d("sky", 1.2) : 1));
    }

    /** Sword bleed: 3 turns of 20% of your spell attack, straight to HP. */
    void bleed(Fight fight, Fighter self, Fighter t) {
        if (!t.alive) return;
        double w = fight.weight(1 - t.bleedRes);
        if (w <= 0) return;
        Fighter.Dot dd = new Fighter.Dot();
        dd.kind = "bleed";
        dd.type = DamageType.PHYSICAL;
        dd.sourceId = self.id;
        dd.turns = 3;
        dd.amount = 0.2 * self.p.spellAtk() * w;
        dd.straight = true;
        t.dots.removeIf(x -> x.kind.equals("bleed"));
        t.dots.add(dd);
    }

    /** Recall: every embedded sword tears out of its host and flies back aloft. */
    void recall(Fight fight, Fighter self, boolean hurt) {
        int lv = self.level;
        boolean any = false;
        for (Fighter e : List.copyOf(fight.fs)) {
            if (!e.alive || e.embeddedBy != self.id || e.embedded == 0) continue;
            int n = e.embedded;
            free(self, e);
            any = true;
            if (!hurt) continue;
            double pct = (lv >= 46 ? NET : RECALL_PCT) * n * k(self);
            fight.hit(self, e, pct, S, Fight.HitOpts.effect());
            if (lv >= 9 && n >= 2 && e.alive) bleed(fight, self, e);
            // Snaring Return (Lv 18): the torn host can't dodge until its next turn
            // Myriad Return (Lv 55): for 2 turns (sim, 17 November 2026: striking the host twice gave 95% power)
            if (lv >= 18 && e.alive) e.exposedTurns = Math.max(e.exposedTurns, lv >= 55 ? 2 : 1);
        }
    }

    List<Fighter> foes(Fight fight, Fighter self) {
        List<Fighter> out = new ArrayList<>();
        for (Fighter e : fight.enemiesOf(self)) if (e.alive && !e.untargetable) out.add(e);
        out.sort((a, b) -> Boolean.compare(a.summon, b.summon));
        return out;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "slash" -> {
                double pct = SLASH_PCT;
                if (lv >= 36 && self.swordsAloft >= self.swordsMax) pct += d("intent", 0.2);
                if (lv >= 53 && t.embeddedBy == self.id && t.embedded >= 3) pct += d("sever", 0.15);
                Fight.HitOpts o = on(self, t, Fight.HitOpts.single());
                // Sword Sense (Lv 4): the embedded swords guide the cut
                if (lv >= 4 && t.embeddedBy == self.id && t.embedded > 0) o.undodgeable = true;
                fight.hit(self, t, pct, S, o);
                if (lv >= 13) {
                    for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                        if (e != t && e.alive && e.embeddedBy == self.id && e.embedded > 0) fight.hit(self, e, 0.3, S, on(self, e, Fight.HitOpts.effect()));
                    }
                }
            }
            case "fly" -> {
                if (self.afterburn) self.afterburn = false;
                int n = lv >= 38 && self.swordsAloft >= 2 && d("split", 1) > 0 ? 2 : 1;
                double pct = lv >= 38 && n == 2 ? d("splitpct", 0.55) : lv >= 6 ? SWIFT : FLY_PCT;
                for (int i = 0; i < n && t.alive; i++) {
                    Fight.HitOpts o = on(self, t, Fight.HitOpts.single());
                    if (lv >= 25) o.pierce = d("pierce", 0.4);
                    Fight.Result r = fight.hit(self, t, pct, S, o);
                    if (r.landed() && t.alive) {
                        embed(self, t, 1);
                        // Flash (Lv 54): a sword joining 2 others in the host strikes again
                        if (lv >= 54 && t.embedded >= 3) fight.hit(self, t, d("flash", 0.5), S, on(self, t, Fight.HitOpts.effect()));
                    }
                }
            }
            case "recall" -> recall(fight, self, true);
            case "flight" -> {
                self.swordFlight = true;
                if (lv >= 15) self.afterburn = true;
            }
            case "rain" -> {
                List<Fighter> fs = foes(fight, self);
                int n = self.swordsAloft;
                if (lv >= 48) {
                    // Heaven Rain: the embedded swords rise and fall again too
                    n += embeddedTotal(fight, self);
                    for (Fighter e : fight.fs) if (e.embeddedBy == self.id) free(self, e);
                    n = self.swordsAloft;
                }
                double pct = lv >= 56 ? 1.2 : lv >= 23 ? STORM : RAIN_PCT;
                for (int i = 0; i < n && !fs.isEmpty(); i++) {
                    Fighter e = fs.get(i % fs.size());
                    if (!e.alive) continue;
                    // Endless Rain (Lv 35): each falling sword cuts through every enemy on its way to its host
                    if (lv >= 35 && d("endless", 1) > 0) {
                        for (Fighter o : fs) if (o != e && o.alive) fight.hit(self, o, pct * k(self), S, on(self, o, Fight.HitOpts.area()));
                    }
                    Fight.Result r = fight.hit(self, e, pct * k(self), S, on(self, e, Fight.HitOpts.area()));
                    if (r.landed() && e.alive) embed(self, e, 1);
                }
            }
            case "lotus" -> {
                self.lotusTurns = lv >= 57 ? 2 : 1;
                if (lv >= 33) recall(fight, self, true);
            }
            case "myriad" -> {
                int n = self.swordsAloft + embeddedTotal(fight, self);
                for (Fighter e : fight.fs) if (e.embeddedBy == self.id) free(self, e);
                double pct = MYRIAD_PCT + (lv >= 43 ? d("one", 0.8) : MYRIAD_PER) * n * k(self);
                Fight.HitOpts o = Fight.HitOpts.single();
                if (lv >= 49) o.sure();
                Fight.Result r = fight.hit(self, t, pct, S, o);
                if (lv >= 58 && r.dealt() > 0) {
                    for (Fighter e : List.copyOf(fight.enemiesOf(self))) if (e != t && e.alive) fight.hit(self, e, 0.5 * pct, S, Fight.HitOpts.area());
                }
                // The great sword breaks back into its swords, which stay in the target
                if (t.alive) embed(self, t, self.swordsAloft);
            }
            case "heart" -> {
                self.heartRounds = lv >= 52 ? 4 : 3;
                if (lv >= 59) self.cd.put("myriad", 0);
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        self.swordFlight = false;
        self.afterburn = false;
        self.returnedGuard = false;
        if (self.lotusTurns > 0) self.lotusTurns--;
        if (self.heartRounds > 0) self.heartRounds--;
    }

    @Override
    public void anyDeath(Fight fight, Fighter self, Fighter dead) {
        // A fallen host drops your swords: they fly back aloft
        if (dead.embeddedBy != self.id) return;
        int n = dead.embedded;
        free(self, dead);
        // Unbroken Edge (Lv 20): the freed swords strike another enemy on their way back
        if (self.learned(20)) {
            for (Fighter e : fight.enemiesOf(self)) {
                if (e.alive && e != dead) {
                    fight.hit(self, e, 0.5 * n * k(self), S, Fight.HitOpts.effect());
                    break;
                }
            }
        }
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        double per = self.learned(30) ? GUARD30 : GUARD;
        if (self.lotusTurns > 0) per += self.learned(45) ? d("tenpetal", 0.12) : LOTUS_PER;
        double n = self.swordsAloft * k(self) * (self.returnedGuard ? 2 : 1);
        return Math.max(0.4, 1 - per * n);
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return type == S && self.learned(50) ? d("body", 1.1) : 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        double value = 0;
        // Embedded swords: a Recall waiting to happen, and harder hits meanwhile
        for (Fighter e : fight.fs) {
            if (!e.alive || e.embeddedBy != self.id || e.embedded == 0) continue;
            value += v.worth(e, e.embedded * k(self) * (self.learned(8) ? RECALL_PCT : 0.1) * self.p.spellAtk() * 0.7);
        }
        // Sword Heart: every sword counts twice for the rounds it has left
        if (self.heartRounds > 0) value += v.worthOnAverage(self, self.heartRounds * self.swordsMax * d("heartval", 0.2) * self.p.spellAtk());
        // Aloft swords: ammunition and guard
        value += v.worthOnAverage(self, self.swordsAloft * FLY_PCT * self.p.spellAtk() * 0.3);
        return value;
    }
}
