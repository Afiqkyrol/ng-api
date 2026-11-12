package com.cerouno.mythrift.games.xianxia.battle.model;

import com.cerouno.mythrift.games.xianxia.battle.content.Passive;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;

import java.util.List;
import java.util.Map;

/**
 * Everything combat needs from a build: stats, the values derived from them (02-stats.md), root modifiers
 * (roots/*.md), branch passives and the build's skills with their upgrades. Gear isn't in the game yet, so weapon,
 * armour, robe and focus bonuses are 0.
 *
 * @param realm          highest realm
 * @param barrier        Protective Qi: the barrier a Qi cultivator starts with (0 without Qi Refining)
 * @param crit           crit chance before the 40% cap
 * @param controlResist  resistance to control from Divine Sense and Body Refining (before branch passives)
 * @param bleedResist    resistance to Bleed and Poison from Body Refining
 * @param qiRegen        fraction of max Qi regained per turn
 * @param regen          fraction of max HP regained per turn
 * @param healing        bonus to healing received
 * @param qiCost         multiplier on Qi costs
 * @param qiDamage       damage bonus for Qi-side skills (added to branch bonuses)
 * @param bodyDamage     damage bonus for Body-side skills
 * @param levels         root, branch and unlocked hybrid levels
 * @param hybridElements the element an element hybrid (e.g. Spirit Sword) currently uses
 * @param skills         equipped skills with their upgrades, plus root skills that don't use a slot
 * @param notSimulated   names of rewards this build has that the engine doesn't simulate yet
 */
public record Profile(Build build, Stats stats, int qiRealm, int bodyRealm, int realm, int maxHp, int maxQi,
                      int barrier, int physDef, int spellDef, int soulDef, Map<AttackType, Integer> attack, double block, int ap,
                      int summonCap, double crit, double controlResist, double bleedResist, double qiRegen,
                      double regen, double healing, double qiCost, double qiDamage, double bodyDamage,
                      Map<String, Integer> levels, Map<String, Element> hybridElements, List<Passive> passives,
                      List<SkillDef> skills, List<String> notSimulated) {

    public int level(String id) {
        return levels.getOrDefault(id, 0);
    }

    public int attack(AttackType type) {
        return attack.getOrDefault(type, 0);
    }
}
