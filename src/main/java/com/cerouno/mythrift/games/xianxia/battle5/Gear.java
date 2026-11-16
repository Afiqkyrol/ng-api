package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.EnumMap;
import java.util.Map;

/**
 * Live play's gear and the profile it gives (09-items-and-equipment.md v0.2, 02-stats.md): one weapon (or focus) and one
 * armour piece, each of a tier and a grade. The values per tier are the Mid grade's; Low 75%, High 125%, Peak 150%.
 * {@link #profile} turns placed attributes and this gear into the fight's numbers, by the same formulas as the
 * simulation's {@link Build#profile()}.
 */
public final class Gear {

    private Gear() {
    }

    public enum Grade {
        LOW(0.75), MID(1.0), HIGH(1.25), PEAK(1.5);

        public final double share;

        Grade(double share) {
            this.share = share;
        }
    }

    /**
     * Weapon types (Piercing per weapon type): a spear pierces 75% at ×0.9 attack, a dagger 100% at ×0.7, a saber hits
     * ×1.1 with none; a focus adds to spell attack instead. Sword, blade, fist wraps and staff are plain. A bow and a
     * shield are plain too until their arts (Archery, Shield) are made; a shield hits ×0.8.
     */
    public enum WeaponType {
        SWORD(1, 0, false), BLADE(1, 0, false), SABER(Build.SABER_ATK, 0, false), SPEAR(0.9, 0.75, false),
        DAGGER(0.7, 1.0, false), FIST(1, 0, false), STAFF(1, 0, false), BOW(1, 0, false), SHIELD(0.8, 0, false),
        FOCUS(1, 0, true);

        public final double attackMult;
        public final double pierce;
        public final boolean focus;

        WeaponType(double attackMult, double pierce, boolean focus) {
            this.attackMult = attackMult;
            this.pierce = pierce;
            this.focus = focus;
        }
    }

    /** Armour types: the physical share of its total (the rest is spell armour). */
    public enum ArmourType {
        HEAVY(0.75), LIGHT(0.5), ROBE(0.25);

        public final double physShare;

        ArmourType(double physShare) {
            this.physShare = physShare;
        }
    }

    public record Weapon(WeaponType type, int tier, Grade grade) {
        /** The attack it adds: the tier's Mid value × the grade's share. */
        public double attack() {
            return Build.WEAPON[Math.max(1, Math.min(6, tier)) - 1] * grade.share;
        }
    }

    public record Armour(ArmourType type, int tier, Grade grade) {
        public double total() {
            return Build.ARMOUR[Math.max(1, Math.min(6, tier)) - 1] * grade.share;
        }
    }

    /**
     * The fight's numbers from a character's attributes (placed points and the root bonus already in) and its gear;
     * {@code weapon} or {@code armour} may be null (bare hands, no armour). {@code level} is the cultivation layer.
     */
    public static Profile profile(Map<Attr, Double> attributes, int level, Weapon weapon, Armour armour) {
        Map<Attr, Double> a = new EnumMap<>(Attr.class);
        for (Attr attr : Attr.values()) a.put(attr, Math.max(0, attributes.getOrDefault(attr, 0.0)));
        double sum = Math.max(1e-9, a.values().stream().mapToDouble(Double::doubleValue).sum());
        double armourTotal = armour == null ? 0 : armour.total();
        double physShare = armour == null ? 0.5 : armour.type().physShare;
        WeaponType wt = weapon == null ? WeaponType.FIST : weapon.type();
        double wAtk = weapon == null ? 0 : weapon.attack();
        double maxHp = 20 + a.get(Attr.VITALITY) * 20;
        double pa = a.get(Attr.PHYSIQUE) * 12 + armourTotal * physShare;
        double sa = a.get(Attr.DIVINE_SENSE) * 12 + armourTotal * (1 - physShare);
        double physAtk = (a.get(Attr.STRENGTH) + (wt.focus ? 0 : wAtk)) * wt.attackMult;
        double spellAtk = a.get(Attr.ESSENCE) + (wt.focus ? wAtk : 0);
        double agiShare = a.get(Attr.AGILITY) / sum;
        double compShare = a.get(Attr.COMPREHENSION) / sum;
        return new Profile(a, maxHp, pa, sa, physAtk, spellAtk, wt.pierce, Math.min(0.5, 0.05 + agiShare * 0.5),
                1.5 + compShare, agiShare, compShare, level * (1 + agiShare));
    }
}
