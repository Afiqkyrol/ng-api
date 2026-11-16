package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * Beasts and undead (30-engine-switch.md, G8): five families on the v0.5 numbers, each with three or four skills and
 * one trait of its own, using the statuses the arts already have. Their stats come from the world's enemy builds
 * (pack beasts Strength/Agility, brutes Vitality/Physique, venomous Essence/Agility, flyers Agility, undead
 * Vitality/Divine Sense); the skills are fixed by family, not levelled.
 *
 * <ul>
 *   <li><b>Pack</b> (wolves): +10% damage for each other pack beast still standing; Howl gives the pack +25% for 2 turns.</li>
 *   <li><b>Brute</b> (boars, apes, bears): a thick hide (physical hits on it −10%); charges that knock down, a stomp that stuns.</li>
 *   <li><b>Venomous</b> (snakes, spiders, scorpions): poison fangs, webs that slow, a coil that leaves the prey Exposed.</li>
 *   <li><b>Flyer</b> (bats, cranes, monkeys): +15% dodge every turn; a screech that dazes, a diving strike.</li>
 *   <li><b>Undead</b> (corpses, guardians, ghosts, spirits): poison and Bleed barely touch them, Fire burns them (−25%);
 *   a grave-cold palm that chills.</li>
 *   <li><b>Heavenly Lightning</b> (a tribulation's bolts): pure Lightning, no Paralyze (several Thunder cultivators chained
 *   Paralyze on a lone cultivator, stage 4 part 2); each bolt gathers and strikes harder until the Judgment.</li>
 * </ul>
 */
public final class MonsterKit implements Kit {

    public enum Family { PACK, BRUTE, VENOMOUS, FLYER, UNDEAD, LIGHTNING }

    public static final MonsterKit PACK = new MonsterKit(Family.PACK);
    public static final MonsterKit BRUTE = new MonsterKit(Family.BRUTE);
    public static final MonsterKit VENOMOUS = new MonsterKit(Family.VENOMOUS);
    public static final MonsterKit FLYER = new MonsterKit(Family.FLYER);
    public static final MonsterKit UNDEAD = new MonsterKit(Family.UNDEAD);
    public static final MonsterKit LIGHTNING = new MonsterKit(Family.LIGHTNING);

    public static MonsterKit of(Family f) {
        return switch (f) {
            case PACK -> PACK;
            case BRUTE -> BRUTE;
            case VENOMOUS -> VENOMOUS;
            case FLYER -> FLYER;
            case UNDEAD -> UNDEAD;
            case LIGHTNING -> LIGHTNING;
        };
    }

    static final DamageType P = DamageType.PHYSICAL;

    // Pack
    static final Skill BITE = new Skill("m_bite", "Bite", "damage", 1, 0, 0, true);
    static final Skill REND = new Skill("m_rend", "Rend", "damage", 2, 1, 0, true);
    static final Skill HOWL = new Skill("m_howl", "Howl", "utility", 2, 4, 0, false);
    // Brute
    static final Skill GORE = new Skill("m_gore", "Gore", "damage", 1, 0, 0, true);
    static final Skill CHARGE = new Skill("m_charge", "Charge", "damage", 2, 2, 0, true);
    static final Skill STOMP = new Skill("m_stomp", "Stomp", "damage", 3, 3, 0, true);
    // Venomous
    static final Skill FANG = new Skill("m_fang", "Venom Fang", "damage", 1, 0, 0, true);
    static final Skill WEB = new Skill("m_web", "Web Spit", "utility", 2, 3, 0, true);
    static final Skill COIL = new Skill("m_coil", "Coil", "damage", 2, 2, 0, true);
    // Flyer
    static final Skill PECK = new Skill("m_peck", "Peck", "damage", 1, 0, 0, true);
    static final Skill SCREECH = new Skill("m_screech", "Screech", "utility", 2, 3, 0, true);
    static final Skill DIVE = new Skill("m_dive", "Dive", "damage", 2, 1, 0, true);
    // Undead
    static final Skill CLAW = new Skill("m_claw", "Grave Claw", "damage", 1, 0, 0, true);
    static final Skill PALM = new Skill("m_palm", "Crushing Palm", "damage", 2, 1, 0, true);
    static final Skill COLD = new Skill("m_cold", "Grave Cold", "damage", 2, 3, 0, true);
    // Heavenly Lightning
    static final Skill STRIKE = new Skill("m_strike", "Lightning Strike", "damage", 1, 0, 0, true);
    static final Skill GATHER = new Skill("m_gather", "Gathering Storm", "utility", 1, 2, 0, false);
    static final Skill JUDGMENT = new Skill("m_judgment", "Heaven's Judgment", "damage", 3, 3, 0, true);

    /** The undead's strikes (stage 4 part 2 tuning; knobs while tuning). */
    static final double UNDEAD_CLAW = Double.parseDouble(System.getProperty("xianxia.undeadClaw", "1.0"));
    static final double UNDEAD_PALM = Double.parseDouble(System.getProperty("xianxia.undeadPalm", "1.8"));

    private final Family family;

    private MonsterKit(Family family) {
        this.family = family;
    }

    public Family family() {
        return family;
    }

    @Override
    public String id() {
        return "monster_" + family.name().toLowerCase();
    }

    @Override
    public DamageType mainType() {
        return family == Family.VENOMOUS ? DamageType.POISON : family == Family.UNDEAD ? DamageType.SPELL
                : family == Family.LIGHTNING ? DamageType.LIGHTNING : P;
    }

    @Override
    public List<Skill> skills() {
        return switch (family) {
            case PACK -> List.of(BITE, REND, HOWL);
            case BRUTE -> List.of(GORE, CHARGE, STOMP);
            case VENOMOUS -> List.of(FANG, WEB, COIL);
            case FLYER -> List.of(PECK, SCREECH, DIVE);
            case UNDEAD -> List.of(CLAW, PALM, COLD);
            case LIGHTNING -> List.of(STRIKE, GATHER, JUDGMENT);
        };
    }

    @Override
    public double areaShare(Fighter self) {
        return family == Family.BRUTE ? 0.3 : 0;
    }

    @Override
    public void setup(Fight fight, Fighter self) {
        if (family == Family.UNDEAD) {
            self.res.put(DamageType.POISON, 0.5);
            self.res.put(DamageType.FIRE, -0.25);
            self.bleedRes = 1.0;
        }
        if (family == Family.VENOMOUS) self.res.put(DamageType.POISON, 0.4);
        if (family == Family.BRUTE) self.knockdownRes = 0.25;
    }

    @Override
    public boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        if (skill == HOWL) return self.howlRounds == 0;
        return true;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter t) {
        switch (skill.id()) {
            case "m_bite" -> fight.hit(self, t, 1.0, P, Fight.HitOpts.single());
            case "m_rend" -> {
                if (fight.hit(self, t, 1.7, P, Fight.HitOpts.single()).landed()) fight.bleed(self, t, 0.3);
            }
            case "m_howl" -> {
                for (Fighter a : fight.alliesOf(self)) if (a.kit == self.kit) a.howlRounds = 2;
            }
            case "m_gore" -> fight.hit(self, t, 1.0, P, Fight.HitOpts.single());
            case "m_charge" -> {
                if (fight.hit(self, t, 1.6, P, Fight.HitOpts.single()).landed()) fight.knockdown(self, t, 0.4);
            }
            case "m_stomp" -> {
                for (Fighter e : List.copyOf(fight.enemiesOf(self))) {
                    if (fight.hit(self, e, 1.3, P, Fight.HitOpts.area()).landed() && e.alive) fight.stun(self, e, 0.2, false);
                }
            }
            case "m_fang" -> {
                if (fight.hit(self, t, 0.8, DamageType.POISON, Fight.HitOpts.single()).landed()) fight.corpsePoison(self, t, 1, 2, false);
            }
            case "m_web" -> {
                if (fight.hit(self, t, 0.6, P, Fight.HitOpts.single()).landed() && fight.happens(fight.weight(1 - t.slowRes))) t.slowed = true;
            }
            case "m_coil" -> {
                if (fight.hit(self, t, 1.5, P, Fight.HitOpts.single()).landed() && t.alive) t.exposedTurns = Math.max(t.exposedTurns, 1);
            }
            case "m_peck" -> fight.hit(self, t, 1.0, P, Fight.HitOpts.single());
            case "m_screech" -> {
                if (fight.happens(fight.weight(0.5 * (1 - t.dazeRes)))) t.dazedTurns = Math.max(t.dazedTurns, 1);
            }
            case "m_dive" -> fight.hit(self, t, 1.7, P, Fight.HitOpts.single());
            // The undead strike with grave qi: their build is Essence on a focus, so a physical claw hit with almost
            // nothing (stage 4: the War Puppet lost 100% of its fights)
            case "m_claw" -> fight.hit(self, t, UNDEAD_CLAW, DamageType.SPELL, Fight.HitOpts.single());
            case "m_palm" -> fight.hit(self, t, UNDEAD_PALM, DamageType.SPELL, Fight.HitOpts.single());
            case "m_cold" -> {
                if (fight.hit(self, t, 1.5, DamageType.SPELL, Fight.HitOpts.single()).landed()) fight.chill(self, t, 2);
            }
            case "m_strike" -> fight.hit(self, t, 1.0 + 0.25 * self.howlRounds, DamageType.LIGHTNING, Fight.HitOpts.single());
            // Gathering Storm: the next strikes +25% each gathered (up to 3), spent by the Judgment
            case "m_gather" -> self.howlRounds = Math.min(3, self.howlRounds + 1);
            case "m_judgment" -> {
                fight.hit(self, t, 2.4 + 0.4 * self.howlRounds, DamageType.LIGHTNING, Fight.HitOpts.single());
                self.howlRounds = 0;
            }
            default -> throw new IllegalArgumentException(skill.id());
        }
        if (t != null && t != self) self.lastTarget = t.id;
    }

    @Override
    public void turnStart(Fight fight, Fighter self) {
        if (family != Family.LIGHTNING && self.howlRounds > 0) self.howlRounds--;
    }

    /** Flyers dodge more: +15% from the end of their turn until their next (the fight clears dodge as a turn starts). */
    @Override
    public void turnEnd(Fight fight, Fighter self) {
        if (family == Family.FLYER) self.dodgeBonus = Math.max(self.dodgeBonus, 0.15);
    }

    @Override
    public double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        return family == Family.BRUTE && type.physical() ? 0.9 : 1;
    }

    @Override
    public double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        if (family != Family.PACK) return 1;
        int others = 0;
        for (Fighter a : fight.alliesOf(self)) if (a != self && a.kit == self.kit) others++;
        return (1 + 0.1 * others) * (self.howlRounds > 0 ? 1.25 : 1);
    }
}
