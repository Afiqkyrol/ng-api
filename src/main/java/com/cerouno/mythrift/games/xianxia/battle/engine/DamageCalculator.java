package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
import com.cerouno.mythrift.games.xianxia.battle.content.Passive;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;

import java.util.Locale;

/** The damage order from docs/games/xianxia/05-combat.md ("Damage"), before block, guards and shields. */
final class DamageCalculator {

    static final double CRIT = 1.5;
    static final double WEAKEN = -0.25;
    static final double MARK = 0.3;
    static final double GUARD = 0.5;
    /** Defense removes def ÷ (def + this × the hit's attack value) of a hit (05-combat.md). */
    static final double DEFENSE_SCALE = Double.parseDouble(System.getProperty("xianxia.defenseScale", "1.5"));

    /** The damage bonus counts in full up to this (+50%)... */
    static final double DEALT_SOFT_CAP = Double.parseDouble(System.getProperty("xianxia.dealtSoftCap", "0.5"));
    /** ...and at this rate past it, so stacked bonuses flatten out instead of running away (05-combat.md). */
    static final double DEALT_PAST_CAP = Double.parseDouble(System.getProperty("xianxia.dealtPastCap", "0.5"));

    /** Damage reduction counts in full up to this (50% less taken)... */
    static final double TAKEN_SOFT_CAP = Double.parseDouble(System.getProperty("xianxia.takenSoftCap", "0.5"));
    /** ...at this rate past it... */
    static final double TAKEN_PAST_CAP = Double.parseDouble(System.getProperty("xianxia.takenPastCap", "0.5"));
    /** ...and never past this (75% less taken), so stacked stances, skins and passives can't make a fighter unkillable. */
    static final double TAKEN_MAX_REDUCTION = 0.75;

    private DamageCalculator() {
    }

    /** The taken multiplier after diminishing returns on its reduction; increases (marks, low-HP penalties) are untouched. */
    static double diminishTaken(double taken) {
        double reduction = 1 - taken;
        if (reduction <= TAKEN_SOFT_CAP) return taken;
        reduction = TAKEN_SOFT_CAP + (reduction - TAKEN_SOFT_CAP) * TAKEN_PAST_CAP;
        return 1 - Math.min(TAKEN_MAX_REDUCTION, reduction);
    }

    /** The dealt multiplier after diminishing returns: 1 + the bonus, with the part past the soft cap counting at a rate. */
    static double diminish(double dealt) {
        double bonus = dealt - 1;
        if (bonus <= DEALT_SOFT_CAP) return dealt;
        return 1 + DEALT_SOFT_CAP + (bonus - DEALT_SOFT_CAP) * DEALT_PAST_CAP;
    }

    record Breakdown(double raw, double defense, double element, double root, double dealt, double dealtBefore, double crit,
                     double taken, double takenBefore, double fury, int total) {
        String explain() {
            String dealtText = Math.abs(dealt - dealtBefore) < 0.005 ? String.format(Locale.ROOT, "%.2f", dealt)
                    : String.format(Locale.ROOT, "%.2f (%.2f before diminishing)", dealt, dealtBefore);
            String takenText = Math.abs(taken - takenBefore) < 0.005 ? String.format(Locale.ROOT, "%.2f", taken)
                    : String.format(Locale.ROOT, "%.2f (%.2f before diminishing)", taken, takenBefore);
            return String.format(Locale.ROOT, "%.0f raw × def %.2f × element %.2f × root %.2f × dealt %s × crit %.1f × taken %s",
                    raw, defense, element, root, dealtText, crit, takenText)
                    + (fury > 1 ? String.format(Locale.ROOT, " × impatience %.2f", fury) : "");
        }
    }

    /**
     * @param vsBonus  damage bonus against this target from the attacker's passives (e.g. +10% against Burning targets)
     * @param critMult the crit multiplier, or 1 for a hit that didn't crit
     */
    static Breakdown compute(Fighter a, Fighter t, Battle.HitSpec s, double vsBonus, double critMult) {
        return compute(a, t, s, vsBonus, critMult, 1);
    }

    /** @param fury the battle's escalation multiplier (1 until the heavens grow impatient) */
    static Breakdown compute(Fighter a, Fighter t, Battle.HitSpec s, double vsBonus, double critMult, double fury) {
        double raw = s.power() * s.attackValue() + s.extraRaw();

        double def = switch (s.type().defense()) {
            case PHYSICAL -> t.physDef;
            case SPELL -> t.spellDef;
            case SOUL -> t.soulDef;
        };
        def *= t.modProduct(ModStat.DEFENSE);
        if (s.type().usesPhysicalDefense() && t.has(StatusType.ARMOR_BREAK)) def *= 0.7;
        def *= Math.max(0, 1 - s.ignoreDefense());
        double defense = def <= 0 ? 1 : 1 - def / (def + DEFENSE_SCALE * Math.max(1, s.attackValue()));

        double element = Element.multiplier(s.element(), t.element, t.undead);
        if (element == Element.COUNTERED) {
            element = a.passiveMax(Passive.Kind.ELEMENT_COUNTER, p -> p.element() == s.element(), element);
        }
        double root = s.element() != null && s.element() == a.element ? 1.2 : 1.0;

        double dealtBefore = Math.max(0, 1 + a.modSum(ModStat.DAMAGE_DEALT) + a.elementBonus(s.element())
                + (a.has(StatusType.WEAKEN) ? WEAKEN : 0) + s.dealtBonus() + vsBonus + wetPenalty(a) + frostPenalty(a));
        double dealt = diminish(dealtBefore);

        Fighter.StatusState mark = t.statuses.get(StatusType.MARK);
        double takenBefore = t.modProduct(ModStat.DAMAGE_TAKEN)
                * (1 + t.passiveSum(Passive.Kind.DAMAGE_TAKEN))
                * (s.type().usesPhysicalDefense() ? t.modProduct(ModStat.PHYSICAL_TAKEN) : 1)
                * (t.guarding ? GUARD : 1)
                * (mark != null && s.element() == Element.LIGHTNING ? 1 + (mark.value > 0 ? mark.value : MARK) : 1)
                * t.passiveMax(Passive.Kind.ELEMENT_TAKEN, p -> p.element() != null && p.element() == s.element(), 1)
                * t.passiveMax(Passive.Kind.TYPE_TAKEN, p -> p.attack() == s.type(), 1)
                * (t.hp < t.maxHp * 0.3 ? 1 + t.passiveSum(Passive.Kind.LOW_HP_TAKEN) : 1)
                * swordWard(t);
        double taken = diminishTaken(takenBefore);

        long total = Math.round(raw * defense * element * root * dealt * critMult * taken * fury);
        return new Breakdown(raw, defense, element, root, dealt, dealtBefore, critMult, taken, takenBefore, fury,
                (int) Math.min(Integer.MAX_VALUE, total));
    }

    /** Ice Fork A (Frost): each Chill stack put on by a Frost caster, −5% damage dealt. */
    private static double frostPenalty(Fighter a) {
        Fighter.Condition chill = a.conditions.get("chill");
        return chill != null && chill.by != null && chill.by != a && chill.by.special("frost") ? -0.05 * chill.stacks : 0;
    }

    /** Water Lv 50 (Water Monarch): Wet enemies deal −10%. */
    private static double wetPenalty(Fighter a) {
        Fighter.StatusState wet = a.statuses.get(StatusType.WET);
        return wet != null && wet.by != null && wet.by != a && wet.by.special("water_monarch") ? -0.10 : 0;
    }

    /** Sword Heart Fork 2 B (Sword Ward): Intent held reduces damage taken by 6% per stack. */
    private static double swordWard(Fighter t) {
        if (!"A".equals(t.fork("sword")) || !"B".equals(t.fork2("sword")) || t.level("sword") < 40) return 1;
        return Math.max(0.7, 1 - 0.06 * t.intent);
    }
}
