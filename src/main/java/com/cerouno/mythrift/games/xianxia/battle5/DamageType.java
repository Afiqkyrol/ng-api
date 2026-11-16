package com.cerouno.mythrift.games.xianxia.battle5;

/**
 * A hit's damage type (02-stats.md, Damage types and resistances). Physical meets physical armour; everything else is
 * spell damage and meets spell armour. Each has its own resistance. SPELL is the plain spell of the baseline caster.
 */
public enum DamageType {
    PHYSICAL, LIGHTNING, POISON, EARTH, LIGHT, WATER, FIRE, ICE, SWORD, SPELL;

    public boolean physical() {
        return this == PHYSICAL;
    }
}
