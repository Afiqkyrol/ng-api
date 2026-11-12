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
    /** Defense removes def ÷ (def + this × the attacker's level) of a hit (05-combat.md). */
    static final double DEFENSE_SCALE = Double.parseDouble(System.getProperty("xianxia.defenseScale", "20"));

    private DamageCalculator() {
    }

    /** Per level the attacker is above the target: damage × LAYER_UP; per level below: × LAYER_DOWN (05-combat.md). */
    static final double LAYER_UP = Double.parseDouble(System.getProperty("xianxia.layerUp", "1.15"));
    static final double LAYER_DOWN = Double.parseDouble(System.getProperty("xianxia.layerDown", "0.87"));
    static final int LAYER_CAP = Integer.getInteger("xianxia.layerCap", 15);
    /** Per realm above the target ×REALM_UP, per realm below ×REALM_DOWN, at most 3 realms. */
    static final double REALM_UP = Double.parseDouble(System.getProperty("xianxia.realmUp", "1.4"));
    static final double REALM_DOWN = Double.parseDouble(System.getProperty("xianxia.realmDown", "0.6"));

    record Breakdown(double raw, double defense, double element, double root, double realm, double layer, double dealt,
                     double crit, double taken, int total) {
        String explain() {
            return String.format(Locale.ROOT, "%.0f raw × def %.2f × element %.2f × root %.2f × realm %.2f × layer %.2f × dealt %.2f × crit %.1f × taken %.2f",
                    raw, defense, element, root, realm, layer, dealt, crit, taken);
        }
    }

    /**
     * @param vsBonus  damage bonus against this target from the attacker's passives (e.g. +10% against Burning targets)
     * @param critMult the crit multiplier, or 1 for a hit that didn't crit
     */
    static Breakdown compute(Fighter a, Fighter t, Battle.HitSpec s, double vsBonus, double critMult) {
        double raw = s.power() * s.attackValue() + s.extraRaw();

        double def = switch (s.type().defense()) {
            case PHYSICAL -> t.physDef;
            case SPELL -> t.spellDef;
            case SOUL -> t.soulDef;
        };
        def *= t.modProduct(ModStat.DEFENSE);
        if (s.type().usesPhysicalDefense() && t.has(StatusType.ARMOR_BREAK)) def *= 0.7;
        def *= Math.max(0, 1 - s.ignoreDefense());
        double defense = def <= 0 ? 1 : 1 - def / (def + DEFENSE_SCALE * Math.max(1, s.level()));

        double element = Element.multiplier(s.element(), t.element, t.undead);
        if (element == Element.COUNTERED) {
            element = a.passiveMax(Passive.Kind.ELEMENT_COUNTER, p -> p.element() == s.element(), element);
        }
        double root = s.element() != null && s.element() == a.element ? 1.2 : 1.0;
        double realm = s.ignoreRealm() ? 1.0 : realmGap(s.realm(), t.realm);
        // Layers compare overall cultivation depth (each side's highest root); the weaker side of a dual cultivator
        // is already handled by realm suppression on the skill's root.
        double layer = s.ignoreRealm() ? 1.0 : layerGap(Math.max(a.qiLevel, a.bodyLevel), Math.max(t.qiLevel, t.bodyLevel));

        double dealt = Math.max(0, 1 + a.modSum(ModStat.DAMAGE_DEALT) + a.elementBonus(s.element())
                + (a.has(StatusType.WEAKEN) ? WEAKEN : 0) + s.dealtBonus() + vsBonus);

        Fighter.StatusState mark = t.statuses.get(StatusType.MARK);
        double taken = t.modProduct(ModStat.DAMAGE_TAKEN)
                * (1 + t.passiveSum(Passive.Kind.DAMAGE_TAKEN))
                * (s.type().usesPhysicalDefense() ? t.modProduct(ModStat.PHYSICAL_TAKEN) : 1)
                * (t.guarding ? GUARD : 1)
                * (mark != null && s.element() == Element.LIGHTNING ? 1 + (mark.value > 0 ? mark.value : MARK) : 1)
                * t.passiveMax(Passive.Kind.ELEMENT_TAKEN, p -> p.element() != null && p.element() == s.element(), 1)
                * t.passiveMax(Passive.Kind.TYPE_TAKEN, p -> p.attack() == s.type(), 1)
                * (t.hp < t.maxHp * 0.3 ? 1 + t.passiveSum(Passive.Kind.LOW_HP_TAKEN) : 1)
                * swordWard(t);

        int total = (int) Math.round(raw * defense * element * root * realm * layer * dealt * critMult * taken);
        return new Breakdown(raw, defense, element, root, realm, layer, dealt, critMult, taken, total);
    }

    /** Realm suppression: per realm the attacker is above the target ×1.4, below ×0.6, at most 3 realms. */
    static double realmGap(int attackerRealm, int targetRealm) {
        int gap = Math.max(-3, Math.min(3, attackerRealm - targetRealm));
        return gap >= 0 ? Math.pow(REALM_UP, gap) : Math.pow(REALM_DOWN, -gap);
    }

    /**
     * Layer suppression: the attacker's highest root level against the target's, so a few layers matter the same
     * in every realm. Capped at {@link #LAYER_CAP} levels.
     */
    static double layerGap(int attackerLevel, int targetLevel) {
        int gap = Math.max(-LAYER_CAP, Math.min(LAYER_CAP, attackerLevel - targetLevel));
        return gap >= 0 ? Math.pow(LAYER_UP, gap) : Math.pow(LAYER_DOWN, -gap);
    }

    /** Sword Heart Fork 2 B (Sword Ward): Intent held reduces damage taken by 6% per stack. */
    private static double swordWard(Fighter t) {
        if (!"A".equals(t.fork("sword")) || !"B".equals(t.fork2("sword")) || t.level("sword") < 40) return 1;
        return Math.max(0.7, 1 - 0.06 * t.intent);
    }
}
