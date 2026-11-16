package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Fist Arts v0.2 (docs/games/xianxia/branches/fist-arts.md): cheap physical strikes; Combo builds inside one turn (+1 a
 * landed Fist skill, +2 when it differs from the one before), +8% a Combo on Fist hits, spent by Dragon Rising, gone at
 * the turn's end.
 */
public final class FistKit implements Kit {

    public static final FistKit INSTANCE = new FistKit();

    static final Skill JAB = new Skill("jab", "Jab", "damage", 1, 0, 1, true);
    static final Skill PALM = new Skill("palm", "Palm Strike", "damage", 1, 1, 3, true);
    static final Skill BLOCK = new Skill("block", "Flowing Block", "defense", 1, 2, 8, false);
    static final Skill WEAVE = new Skill("weave", "Weaving Step", "movement", 1, 3, 11, false);
    static final Skill HUNDRED = new Skill("hundred", "Hundred Fists", "damage", 2, 2, 21, true);
    static final Skill DRAGON = new Skill("dragon", "Dragon Rising", "damage", 3, 3, 31, true);
    static final Skill SEAL = new Skill("seal", "Meridian Seal", "control", 2, 4, 41, true);
    static final Skill ENDLESS = new Skill("endless", "Endless Combo", "utility", 3, 6, 51, false);
    static final List<Skill> SKILLS = List.of(JAB, PALM, BLOCK, WEAVE, HUNDRED, DRAGON, SEAL, ENDLESS);

    static final DamageType P = DamageType.PHYSICAL;

    static double d(String k, double v) {
        return Double.parseDouble(System.getProperty("fist." + k, String.valueOf(v)));
    }

    static final double JAB_PCT = d("jab", 0.85), SNAP = d("snap", 0.95), PALM_PCT = d("palm", 1.0), PER = d("per", 0.10),
            PER20 = d("per20", 0.11), HUNDRED_PCT = d("hundred", 0.35), DRAGON_PCT = d("dragon", 2.0),
            DRAGON_PER = d("dragonper", 0.4), SEAL_PCT = d("seal", 1.5), PARRY = d("parry", 0.4), DAZE = d("daze", 0.25),
            COUNTER = d("counter", 0.5);

    @Override
    public String id() {
        return "fist";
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
        self.knockdownRes = 0.05 * ThunderKit.count(self.level, 2, 7, 14, 19, 24, 29, 34, 39, 44);
        self.dazeRes = 0.05 * ThunderKit.count(self.level, 5, 12, 17, 22, 27, 32, 37, 42);
        self.res.put(DamageType.POISON, -d("weak", 0.05) * ThunderKit.count(self.level, 10, 20, 30, 40, 50, 60));
        self.combo = 0;
    }

    @Override
    public int cooldown(Fighter self, Skill skill) {
        if (skill == WEAVE && self.learned(26)) return (int) d("ghost", 2);
        if (skill == SEAL && self.learned(57)) return 3;
        return skill.cooldown();
    }

    @Override
    public int ap(Fighter self, Skill skill) {
        return skill.ap();
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return switch (skill.id()) {
            // A free Jab is used once a turn; then Jab costs 1
            case "dragon" -> self.combo >= 2;
            case "endless" -> self.endlessRounds == 0;
            case "block" -> self.parryLeft == 0;
            case "weave" -> self.weaveTurns == 0;
            default -> true;
        };
    }

    double cap(Fighter self) {
        if (self.endlessRounds > 0 && self.learned(59)) return d("limitless", 99);
        return self.learned(50) ? d("gm", 10) : self.learned(10) ? 8 : 6;
    }

    /** A Fist skill landed: +1 Combo, +2 if it differs from the one before. */
    void chain(Fighter self, Skill skill, double extra) {
        double add = (self.lastFist != null && !self.lastFist.equals(skill.id()) ? 2 : 1) + extra;
        self.combo = Math.min(cap(self), self.combo + add);
    }

    /** A single-target Fist hit; Severed Flow (Lv 48): +20% on a Sealed enemy. */
    Fight.HitOpts opts(Fighter self, Fighter t) {
        Fight.HitOpts o = Fight.HitOpts.single();
        if (self.learned(48) && t != null && t.sealedTurns > 0) o.times(d("severed", 1.2));
        return o;
    }

    void daze(Fight fight, Fighter self, Fighter t, double chance) {
        double w = fight.daze(self, t, chance);
        // Dazed during its own turn: it lasts through its next one too
        if (fight.happens(w) && fight.actor == t) t.dazedTurns = Math.max(t.dazedTurns, 2);
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        int lv = self.level;
        switch (skill.id()) {
            case "jab" -> {
                boolean first = !self.firstJabDone;
                self.firstJabDone = true;
                boolean dazed = t.dazedTurns > 0;
                Fight.Result r = fight.hit(self, t, lv >= 13 ? SNAP : JAB_PCT, P, opts(self, t));
                if (r.landed()) chain(self, skill, (lv >= 4 && first ? 2 : 0) + (lv >= 28 && dazed ? 2 : 0) + (lv >= 47 ? d("blur", 1) : 0));
            }
            case "palm" -> {
                Fight.HitOpts o = opts(self, t);
                if (lv >= 6 && t.dazedTurns > 0) o.times(d("rattle", 1.3));
                if (lv >= 53) o.pierce = 1.0;
                else if (lv >= 16) o.pierce = d("inner", 0.5);
                Fight.Result r = fight.hit(self, t, PALM_PCT, P, o);
                if (r.landed()) {
                    chain(self, skill, 0);
                    if (t.alive) daze(fight, self, t, DAZE);
                    if (lv >= 25 && r.crit() && t.alive) fight.knockdown(self, t, 1);
                    // Echo Palm (Lv 38): the inner force strikes again at the target's next turn, half, straight to HP
                    if (lv >= 38 && t.alive) {
                        Fighter.Dot e = new Fighter.Dot();
                        e.kind = "echo";
                        e.type = P;
                        e.sourceId = self.id;
                        e.turns = 1;
                        e.amount = 0.5 * r.dealt() * (lv >= 53 ? 1 : 0.5);
                        e.straight = true;
                        t.dots.add(e);
                    }
                }
            }
            case "block" -> self.parryLeft = lv >= 18 ? 2 : 1;
            case "weave" -> {
                self.weaveTurns = 1;
                self.dodgeBonus += lv >= 58 ? 0.35 : d("weavedodge", 0.20);
            }
            case "hundred" -> {
                int n = lv >= 56 ? (int) d("tenk", 8) : lv >= 23 ? 6 : 4;
                for (int i = 0; i < n && t.alive; i++) {
                    Fight.HitOpts o = opts(self, t);
                    if (lv >= 35 && (t.knockedDown || t.knockPending >= 0.5)) o.times(1.25);
                    if (fight.hit(self, t, HUNDRED_PCT, P, o).landed()) self.combo = Math.min(cap(self), self.combo + 1);
                }
                if (lv >= 49 && self.combo >= cap(self) && t.alive) daze(fight, self, t, 1);
                self.lastFist = skill.id();
                return;
            }
            case "dragon" -> {
                double spent = self.combo;
                double pct = DRAGON_PCT + (lv >= 45 ? d("tide", 0.45) : DRAGON_PER) * spent;
                Fight.HitOpts o = opts(self, t);
                if (lv >= 33 && spent >= 6) o.crit = true;
                // The Combo is spent into the finisher's %, so its +8% a Combo doesn't count again
                self.combo = 0;
                Fight.Result r = fight.hit(self, t, pct, P, o);
                if (r.landed() && spent >= 5 && t.alive) fight.knockdown(self, t, 1);
                if (lv >= 55) self.combo = d("dreturn", 2);
            }
            case "seal" -> {
                Fight.Result r = fight.hit(self, t, SEAL_PCT, P, opts(self, t));
                if (r.landed() && t.alive) {
                    t.sealedTurns = Math.max(t.sealedTurns, (lv >= 43 ? (int) d("deep", 2) : 1) + (fight.actor == t ? 1 : 0));
                    chain(self, skill, 0);
                }
            }
            case "endless" -> self.endlessRounds = lv >= 52 ? 4 : 3;
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (skill != BLOCK && skill != WEAVE && skill != ENDLESS) self.lastFist = skill.id();
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        self.firstJabDone = false;
        self.lastFist = null;
        if (self.parried) self.combo = Math.min(cap(self), self.combo + 2);
        self.parried = false;
        self.parryLeft = 0;
        self.weaveTurns = 0;
        self.combo = Math.min(cap(self), self.combo + self.comboBank + (self.learned(30) ? d("seamless", 1) : 0));
        self.comboBank = 0;
        if (self.endlessRounds > 0) self.endlessRounds--;
    }

    @Override
    public void turnEnd(Fight fight, Fighter self) {
        if (self.endlessRounds > 0 && d("endlessoff", 0) == 0) return;
        self.combo = self.learned(40) ? Math.floor(self.combo * d("bodyflow", 0.25)) : 0;
    }

    @Override
    public void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        if (self.parryLeft <= 0 || attacker.side == self.side) return;
        self.parryLeft--;
        self.parried = true;
        o.times(self.learned(54) ? 0 : self.learned(36) ? d("yield", 0.2) : PARRY);
        Fighter at = fight.owner(attacker);
        if (self.learned(9) && at != null && at.alive) daze(fight, self, at, 1);
    }

    @Override
    public void dodged(Fight fight, Fighter self, Fighter attacker) {
        if (self.weaveTurns <= 0) return;
        self.comboBank += 1;
        if (self.learned(15) && attacker.alive && attacker.side != self.side) {
            fight.hit(self, attacker, self.learned(46) ? 1.0 : COUNTER, P, Fight.HitOpts.effect());
        }
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        double m = 1 + (self.learned(20) ? PER20 : PER) * self.combo;
        if (self.learned(60)) m *= d("saint", 1.15);
        return m;
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        return 1;
    }

    @Override
    public double resource(Fight fight, Fighter self, Planner.Valuer v) {
        // Combo is damage to come this turn (Dragon Rising), and banked Combo is next turn's start
        double atk = self.p.physAtk();
        double value = v.worthOnAverage(self, (self.learned(31) ? DRAGON_PER : PER * 3) * self.combo * atk);
        value += v.worthOnAverage(self, PER * 3 * self.comboBank * atk);
        if (self.parryLeft > 0 || self.weaveTurns > 0) value += v.worthOnAverage(self, 0.1 * atk);
        return value;
    }
}
