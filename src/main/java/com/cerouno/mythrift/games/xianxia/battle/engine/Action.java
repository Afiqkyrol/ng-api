package com.cerouno.mythrift.games.xianxia.battle.engine;

/**
 * One thing a fighter does on its turn.
 *
 * @param subSkill  for Spell Blade, the element skill it casts
 * @param payWithHp Blood Sword: pay a Sword skill's Qi cost with HP instead
 */
public record Action(Kind kind, String skill, Fighter target, String subSkill, boolean payWithHp) {

    public enum Kind { SKILL, BASIC, GUARD, FLEE, END, ITEM }

    public static Action skill(String skill, Fighter target) {
        return new Action(Kind.SKILL, skill, target, null, false);
    }

    public static Action spellBlade(Fighter target, String elementSkill) {
        return new Action(Kind.SKILL, "spell_blade", target, elementSkill, false);
    }

    public static Action payingHp(String skill, Fighter target) {
        return new Action(Kind.SKILL, skill, target, null, true);
    }

    public static Action basic(Fighter target) {
        return new Action(Kind.BASIC, null, target, null, false);
    }

    public static Action guard() {
        return new Action(Kind.GUARD, null, null, null, false);
    }

    public static Action flee() {
        return new Action(Kind.FLEE, null, null, null, false);
    }

    /** Uses a fight item (its carried key, {@code blood_recovery_pill@MID}); an aimed one needs a target. */
    public static Action item(String key, Fighter target) {
        return new Action(Kind.ITEM, key, target, null, false);
    }

    public static Action end() {
        return new Action(Kind.END, null, null, null, false);
    }
}
