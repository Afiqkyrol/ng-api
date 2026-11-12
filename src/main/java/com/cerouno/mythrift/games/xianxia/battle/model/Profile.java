package com.cerouno.mythrift.games.xianxia.battle.model;

import java.util.Map;

/**
 * Everything combat needs from a build: stats and the values derived from them (docs/games/xianxia/02-stats.md).
 * Gear isn't in the game yet, so weapon, armour, robe and focus bonuses are 0.
 *
 * @param levels         root, branch and unlocked hybrid levels
 * @param hybridElements the element an element hybrid (e.g. Element Sword) currently uses
 */
public record Profile(Build build, Stats stats, int realm, int maxHp, int maxQi, int physDef, int spellDef,
                      Map<AttackType, Integer> attack, double block, int ap, int summonCap,
                      Map<String, Integer> levels, Map<String, Element> hybridElements) {

    public int level(String id) {
        return levels.getOrDefault(id, 0);
    }

    public int attack(AttackType type) {
        return attack.getOrDefault(type, 0);
    }
}
