package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import com.cerouno.mythrift.games.xianxia.grid.legacy.model.AttackType;
import com.cerouno.mythrift.games.xianxia.common.Element;

/**
 * An always-on effect from a branch reward (a perk stage, a passive or a fork). Most are numbers the engine reads by
 * kind; {@link Kind#SPECIAL} names logic written in the engine.
 *
 * @param branch      limits the passive to skills of this branch family (null: every skill)
 * @param status      the status it's about (DAMAGE_VS, RESIST, CHANCE, MAX_STACKS, THORNS)
 * @param element     the element it's about (ELEMENT_COUNTER, ELEMENT_TAKEN)
 * @param attack      the attack type it's about (TYPE_TAKEN)
 * @param resource    the resource it's about (START, RESOURCE_MAX)
 * @param area        DAMAGE: only area skills
 * @param single      DAMAGE: only single-target skills
 * @param whileIntent RESIST: only while holding at least this much Sword Intent
 * @param special     SPECIAL: the engine hook's id; RESIST: {@code ap_loss} for AP loss from any source
 */
public record Passive(Kind kind, double value, String branch, StatusType status, Element element, AttackType attack,
                      Resource resource, boolean area, boolean single, int whileIntent, String special) {

    public enum Kind {
        /** + value to damage dealt. */
        DAMAGE,
        /** + value to damage dealt against targets with {@code status} (PARALYZE: a target waiting to lose AP). */
        DAMAGE_VS,
        /** Ignores this fraction of the target's defense. */
        IGNORE_DEFENSE,
        /** Resistance to a status (chance or damage), added to the other sources; total capped at 75%. */
        RESIST,
        /** + value to the chance of applying {@code status}. */
        CHANCE,
        /** Statuses this fighter applies stack up to {@code value}. */
        MAX_STACKS,
        /** Starts every fight with {@code value} of a resource. */
        START,
        /** The resource's cap becomes {@code value}. */
        RESOURCE_MAX,
        /** Each Combo gives {@code value} damage instead of 10%. */
        COMBO_BONUS,
        DODGE, BLOCK,
        /**
         * An attack + value × Agility: physical unless {@code attack} says otherwise (the precision arts: Archery, Shadow,
         * Hidden Weapons; Wind's spells). For arts whose stat gains don't feed their own attack.
         */
        AGILE_ATTACK,
        /** An attack + value × Divine Sense: spell unless {@code attack} says otherwise (Dark). */
        SENSE_ATTACK,
        /**
         * Prepared talismans: the first {@code value} skills of {@code branch} each fight cost no AP at all (Talisman). The
         * art's talismans are drawn before the fight, so it opens with a burst.
         */
        PREPARED,
        /**
         * + value to damage dealt against a controlled target: one carrying a control data status (Fear, Charm, Sleep) or
         * stunned. With {@code special}, only that skill (Nightmare) (Illusion: the control is the setup, this the payoff).
         */
        DAMAGE_VS_CONTROLLED,
        /** Initiative + value × Agility. */
        INITIATIVE,
        PHYS_DEF_PCT,
        /** Spell defense + value × Physique. */
        SPELL_DEF_PHYSIQUE,
        MAX_HP_PCT,
        /** Regenerates this fraction of max HP at the start of every turn. */
        REGEN,
        HEALING,
        /** Qi costs × (1 + value) (negative = cheaper). */
        QI_COST,
        /** HP costs × (1 + value). */
        HP_COST,
        CRIT,
        /** Crits deal × value instead of ×1.5. */
        CRIT_MULT,
        /** Counters (reactions, ripostes, deflects) deal + value. */
        COUNTER,
        SUMMON_DAMAGE, SUMMON_HP, SUMMON_CAP,
        /** When {@code element} attacks are countered, they deal × value instead of ×0.75. */
        ELEMENT_COUNTER,
        /** Attacks of {@code element} against this fighter deal × value. */
        ELEMENT_TAKEN,
        /** Attacks of type {@code attack} against this fighter deal × value. */
        TYPE_TAKEN,
        /** Damage taken × (1 + value). */
        DAMAGE_TAKEN,
        /** Heals this fraction of the damage dealt. */
        LIFESTEAL,
        /** Blood Refining perk: + value damage per 100% of HP missing. */
        HP_MISSING_BONUS,
        /** Below 30% HP, damage taken × (1 + value). */
        LOW_HP_TAKEN,
        /** Overload deals {@code value} instead of 50%. */
        OVERLOAD,
        /** Extra Souls whenever a fighter dies. */
        SOULS_ON_DEATH,
        /** Souls gained at the start of each of your turns. */
        SOULS_PER_TURN,
        /** Stores this share of damage taken; the next skill of the branch or counter adds it as damage (max 50% of max HP). */
        VENGEANCE,
        /** Melee attackers get {@code status} with chance {@code value}, always on. */
        THORNS,
        SPECIAL
    }
}
