package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;

import java.util.Locale;

/** The damage order from docs/games/xianxia/05-combat.md ("Damage"), before block, guards and shields. */
final class DamageCalculator {

    static final double CRIT = 1.5;
    static final double WEAKEN = -0.25;
    static final double MARK = 1.3;
    static final double GUARD = 0.5;

    private DamageCalculator() {
    }

    record Breakdown(double raw, double defense, double element, double root, double realm, double dealt,
                     double crit, double taken, int total) {
        String explain() {
            return String.format(Locale.ROOT, "%.0f raw × def %.2f × element %.2f × root %.2f × realm %.2f × dealt %.2f × crit %.1f × taken %.2f",
                    raw, defense, element, root, realm, dealt, crit, taken);
        }
    }

    static Breakdown compute(Fighter a, Fighter t, Battle.HitSpec s, boolean crit) {
        double raw = s.power() * s.attackValue();

        boolean physical = s.type().usesPhysicalDefense();
        double def = (physical ? t.physDef : t.spellDef) * t.modProduct(ModStat.DEFENSE);
        if (physical && t.has(StatusType.ARMOR_BREAK)) def *= 0.7;
        def *= Math.max(0, 1 - s.ignoreDefense());
        double defense = def <= 0 ? 1 : 1 - def / (def + 100.0 * Math.max(1, a.level));

        double element = Element.multiplier(s.element(), t.element, t.undead);
        double root = s.element() != null && s.element() == a.element ? 1.2 : 1.0;
        double realm = s.ignoreRealm() ? 1.0 : realmGap(a.realm, t.realm);

        double dealt = Math.max(0, 1 + a.modSum(ModStat.DAMAGE_DEALT) + a.elementBonus(s.element())
                + (a.has(StatusType.WEAKEN) ? WEAKEN : 0) + s.dealtBonus());
        double critMultiplier = crit ? CRIT : 1.0;

        double taken = t.modProduct(ModStat.DAMAGE_TAKEN)
                * (physical ? t.modProduct(ModStat.PHYSICAL_TAKEN) : 1)
                * (t.guarding ? GUARD : 1)
                * (t.has(StatusType.MARK) && s.element() == Element.LIGHTNING ? MARK : 1)
                * swordWard(t);

        int total = (int) Math.round(raw * defense * element * root * realm * dealt * critMultiplier * taken);
        return new Breakdown(raw, defense, element, root, realm, dealt, critMultiplier, taken, total);
    }

    /** Per realm the attacker is below the target ×0.6, per realm above ×1.4, at most 3 realms. */
    static double realmGap(int attackerRealm, int targetRealm) {
        int gap = Math.max(-3, Math.min(3, attackerRealm - targetRealm));
        return gap >= 0 ? Math.pow(1.4, gap) : Math.pow(0.6, -gap);
    }

    /** Sword Fork 2 B (Sword Ward): unused Intent blocks 10% damage per stack. */
    private static double swordWard(Fighter t) {
        if (!"B".equals(t.fork2("sword")) || t.level("sword") < 50) return 1;
        return Math.max(0.5, 1 - 0.1 * t.intent);
    }
}
