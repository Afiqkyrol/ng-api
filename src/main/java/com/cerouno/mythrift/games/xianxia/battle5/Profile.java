package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.Map;

/**
 * A fighter's derived numbers (02-stats.md): HP = 20 + Vitality x 20; armour = Physique or Divine Sense x 12 + gear;
 * attack = Strength or Essence + weapon or focus; crit chance 5% + Agility share x 50% (max 50%); crit damage 150% +
 * Comprehension share x 100%; initiative = the root's level x (1 + Agility share).
 *
 * @param pierce the weapon's piercing (a spear's 75%), for physical hits
 */
public record Profile(Map<Attr, Double> attrs, double maxHp, double maxPa, double maxSa, double physAtk, double spellAtk,
                      double pierce, double crit, double critDmg, double agiShare, double compShare, double initiative) {
}
