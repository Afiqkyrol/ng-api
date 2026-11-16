package com.cerouno.mythrift.games.xianxia.battle5;

/**
 * A fight item (live play): a pill or a talisman, 1 AP to use (decided 17 November 2026). Its power is set by its tier
 * and grade, not by the user's stats (09-items-and-equipment.md), so the world code fills these numbers in.
 *
 * @param heal    a pill: share of the target's max HP healed
 * @param armour  a pill: share of the target's max physical and spell armour restored
 * @param damage  a talisman: flat damage of {@code type} (dodge applies; armour and resistance as any hit)
 * @param area    a talisman: every enemy, not one
 * @param status  a talisman's status: paralyze, knockdown, stun, bleed, burn, chill, wet, slow, poison; or null
 * @param chance  the status's chance (lowered by its resistance as usual)
 */
public record FightItem(String id, String name, double heal, double armour, double damage, DamageType type, boolean area,
                        String status, double chance) {

    public static FightItem pill(String id, String name, double heal, double armour) {
        return new FightItem(id, name, heal, armour, 0, DamageType.SPELL, false, null, 0);
    }

    public static FightItem talisman(String id, String name, double damage, DamageType type, boolean area, String status, double chance) {
        return new FightItem(id, name, 0, 0, damage, type, area, status, chance);
    }

    /** Whether it's used on your own side (a pill) or on an enemy (a talisman). */
    public boolean onAllies() {
        return damage <= 0 && status == null;
    }
}
