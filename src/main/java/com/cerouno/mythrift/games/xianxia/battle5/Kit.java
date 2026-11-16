package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * An art in a fight: its skills, what they do, and the hooks its mechanic and upgrades need. Kits are stateless; all
 * state lives on the {@link Fighter}. Every hook gets the fight, so the same code runs in a real fight and in the
 * planner's look-ahead (where chances count as expected values, {@link Fight#weight}).
 */
public interface Kit {

    String id();

    /** The damage type of most of what it deals (the planner's threat estimate). */
    DamageType mainType();

    List<Skill> skills();

    /** About how much of its attack a turn of 4 AP deals, for the threat estimate (a 1/2/3 AP skill is 100/220/350%). */
    default double perTurnPct(Fighter self) {
        return 4.4;
    }

    /** Sets up the fight: resistances from the art's levels, a coffin's corpses. */
    default void setup(Fight fight, Fighter self) {
    }

    default int cooldown(Fighter self, Skill skill) {
        return skill.cooldown();
    }

    /** A skill's AP cost now (an upgrade may lower it: Vanish's Light Feet). */
    default int ap(Fighter self, Skill skill) {
        return skill.ap();
    }

    /** How much of its damage can reach a Hidden fighter (area attacks), for the threat estimate. */
    default double areaShare(Fighter self) {
        return 0;
    }

    /** Where a skill can be aimed: enemies for an attack, else yourself (an art may offer more: its puppets). */
    default List<Fighter> targets(Fight fight, Fighter self, Skill skill) {
        return skill.targetsEnemy() ? fight.targetableEnemies(self) : List.of(self);
    }

    default boolean usable(Fight fight, Fighter self, Skill skill, Fighter target) {
        return true;
    }

    void use(Fight fight, Fighter self, Skill skill, Fighter target);

    /** At the start of the fighter's turn, before "until your next turn" effects end. */
    default void turnStart(Fight fight, Fighter self) {
    }

    /** At the start of an enemy's turn (Tribulation Domain charges it). */
    default void enemyTurnStart(Fight fight, Fighter self, Fighter enemy) {
    }

    default void turnEnd(Fight fight, Fighter self) {
    }

    /** An attack aimed at this fighter may land on someone else (Puppet Swap). */
    default Fighter redirect(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
        return self;
    }

    /** Before an attack on this fighter lands (Spear Wall strikes first). */
    default void beforeAttacked(Fight fight, Fighter self, Fighter attacker, Fight.HitOpts o) {
    }

    /** After an attack on this fighter landed (Lightning Barrier strikes back). */
    default void afterAttacked(Fight fight, Fighter self, Fighter attacker, Fight.Result r) {
    }

    /** This fighter dodged an attack (Afterimage). */
    default void dodged(Fight fight, Fighter self, Fighter attacker) {
    }

    /** This fighter's Paralyze landed (w: 1, or its chance while planning). */
    default void paralyzed(Fight fight, Fighter self, Fighter target, double w) {
    }

    /** This fighter was knocked down (Spear loses its Momentum). */
    default void knockedDown(Fight fight, Fighter self) {
    }

    default void anyDeath(Fight fight, Fighter self, Fighter dead) {
    }

    default double damageTakenMult(Fight fight, Fighter self, DamageType type) {
        return 1;
    }

    /** What reaches this fighter after part of it goes elsewhere (Corpse Qi Body). */
    default double divert(Fight fight, Fighter self, double damage) {
        return damage;
    }

    default double critBonus(Fight fight, Fighter self, Fighter target) {
        return 0;
    }

    /** Resistance of the target's this hit ignores (Ionised, Piercing Thunder). */
    default double resIgnore(Fight fight, Fighter self, Fighter target, DamageType type) {
        return 0;
    }

    /** Damage dealt multiplier (titles at Lv 60); {@code puppet}: the hit is the fighter's puppet's. */
    default double damageMult(Fight fight, Fighter self, DamageType type, boolean puppet) {
        return 1;
    }

    /** Attack multiplier (Borrowed Vigour). */
    default double attackMult(Fight fight, Fighter self) {
        return 1;
    }

    /** How much of a hit's piercing counts on this fighter (an Iron Body's skin turns some of it onto armour). */
    default double pierceTaken(Fighter self) {
        return 1;
    }

    /** This fighter took a hit of this much (not damage over time): Tempering fills from it. */
    default void taken(Fight fight, Fighter self, Fighter attacker, double damage) {
    }

    /** This fighter's hit dealt damage (the Spring fills from Water damage). */
    default void dealt(Fight fight, Fighter self, Fighter target, DamageType type, double damage) {
    }

    /** What the art's mechanic holds for later (Charge, Momentum, corpses), in the planner's units. */
    default double resource(Fight fight, Fighter self, Planner.Valuer v) {
        return 0;
    }
}
