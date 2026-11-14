package com.cerouno.mythrift.games.xianxia.battle.content;

import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * One thing a skill does. A skill is a list of effects, applied in order, so new skills are data, not code.
 * Powers are fractions of the attack value (1.2 = 120%); costs and amounts of HP are fractions of max HP.
 * Rounds count down at the start of the affected fighter's turns; 0 rounds means "until used up".
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Effect.Damage.class, name = "damage"),
        @JsonSubTypes.Type(value = Effect.ApplyStatus.class, name = "status"),
        @JsonSubTypes.Type(value = Effect.Modifier.class, name = "modifier"),
        @JsonSubTypes.Type(value = Effect.Shield.class, name = "shield"),
        @JsonSubTypes.Type(value = Effect.Heal.class, name = "heal"),
        @JsonSubTypes.Type(value = Effect.Gain.class, name = "gain"),
        @JsonSubTypes.Type(value = Effect.Ap.class, name = "ap"),
        @JsonSubTypes.Type(value = Effect.Cleanse.class, name = "cleanse"),
        @JsonSubTypes.Type(value = Effect.Summon.class, name = "summon"),
        @JsonSubTypes.Type(value = Effect.Detonate.class, name = "detonate"),
        @JsonSubTypes.Type(value = Effect.MaxStacks.class, name = "maxStacks"),
        @JsonSubTypes.Type(value = Effect.Zone.class, name = "zone"),
        @JsonSubTypes.Type(value = Effect.HitGuard.class, name = "hitGuard"),
        @JsonSubTypes.Type(value = Effect.Thorns.class, name = "thorns"),
        @JsonSubTypes.Type(value = Effect.Discount.class, name = "discount"),
        @JsonSubTypes.Type(value = Effect.Special.class, name = "special"),
        @JsonSubTypes.Type(value = Effect.Condition.class, name = "condition")
})
public sealed interface Effect {

    /**
     * Deals damage.
     *
     * @param hits          number of hits; with RANDOM_ENEMIES each hit picks a new enemy
     * @param ignoreDefense fraction of the target's defense ignored (1.0 = all)
     * @param bonus         extra power per unit of a resource (Intent spent by the skill, or the current Combo)
     * @param chain         jumps to further enemies after each hit on the main target
     * @param splash        power dealt to every other enemy as well (Meteor)
     * @param lifesteal     fraction of the damage dealt that heals the attacker
     * @param hitsAddCombo  every hit adds a Combo (Flurry), instead of the skill adding one
     * @param applyElement  element hybrids: apply the element's status on every hit, or once per Combo
     * @param hpScaling     extra raw damage as a fraction of the caster's max HP (Mountain Crush)
     * @param missingHpBonus extra power per 100% of the caster's HP missing (Rampage Strike: 1.0 = +1% per 1%)
     */
    record Damage(double power, int hits, Target target, double ignoreDefense, Bonus bonus, Chain chain,
                  double splash, double lifesteal, boolean hitsAddCombo,
                  ElementApply applyElement, double hpScaling, double missingHpBonus) implements Effect {
        public Damage {
            if (hits <= 0) hits = 1;
            if (target == null) target = Target.TARGET;
            if (applyElement == null) applyElement = ElementApply.NONE;
        }
    }

    enum ElementApply { NONE, EACH_HIT, PER_COMBO }

    record Bonus(Resource resource, double powerPer) {
    }

    /**
     * @param jumpPower if above 0, every jump deals power × jumpPower; otherwise each jump loses {@code falloff}
     */
    record Chain(int jumps, double falloff, double jumpPower) {
    }

    /** Applies a status. Paralyze, Stun and Knockdown become lost AP next turn. */
    record ApplyStatus(StatusType status, int stacks, int rounds, double chance, Target target,
                       double value) implements Effect {
        public ApplyStatus {
            if (stacks <= 0) stacks = 1;
            if (chance <= 0) chance = 1;
            if (target == null) target = Target.SELF;
        }
    }

    record Modifier(ModStat stat, double value, int rounds, Target target, Element element) implements Effect {
        public Modifier {
            if (target == null) target = Target.SELF;
        }
    }

    /**
     * @param maxHp   shield worth this fraction of max HP
     * @param hpPaid  or worth this multiple of the HP the skill cost
     * @param onBreak status given to the attacker that breaks it
     * @param burst   when it breaks, deals this power (Impact) to the attacker (Golden Bell)
     * @param expireBurst if it expires unbroken, deals this power to every enemy
     */
    record Shield(double maxHp, double hpPaid, int rounds, StatusType onBreak, int onBreakStacks, double burst,
                  double expireBurst) implements Effect {
    }

    /**
     * @param perAp  extra fraction of max HP healed per AP the skill used (Stone Stance)
     * @param ifKill only if this skill defeated someone
     */
    record Heal(double maxHp, double perAp, Target target, boolean ifKill) implements Effect {
        public Heal {
            if (target == null) target = Target.SELF;
        }
    }

    /**
     * @param ifTargetBelow only if the target ends below this fraction of its max HP
     * @param ifKill        only if this skill defeated someone
     */
    record Gain(Resource resource, int amount, double ifTargetBelow, boolean ifKill) implements Effect {
    }

    /** Changes AP: now, or (nextRound) at the start of the target's next turn. Losses respect AP immunity. */
    record Ap(int amount, boolean nextRound, Target target) implements Effect {
        public Ap {
            if (target == null) target = Target.SELF;
        }
    }

    /** @param count how many to remove; 0 means all */
    record Cleanse(CleanseKind what, int count, Target target) implements Effect {
        public Cleanse {
            if (target == null) target = Target.SELF;
        }
    }

    enum CleanseKind { CONTROL, DOT }

    /**
     * @param hp          fraction of the owner's max HP
     * @param ap          AP per turn
     * @param power       attack power as a fraction of the owner's Soul value
     * @param rounds      lasts this many of its turns; 0 = the rest of the fight
     * @param fromCorpses one summon per corpse in the fight, using them up
     */
    record Summon(String name, int count, double hp, int ap, double power, int rounds, boolean fromCorpses,
                  boolean ignoreCap) implements Effect {
        public Summon {
            if (count <= 0) count = 1;
        }
    }

    /** Removes all stacks of a status from the target (or every enemy: {@code all}), dealing power per stack. */
    record Detonate(StatusType status, double powerPerStack, boolean all) implements Effect {
    }

    /** Sets a status to its max stacks. */
    record MaxStacks(StatusType status, Target target) implements Effect {
    }

    /** A zone that applies a status (and optionally damage, as Spell power) to every enemy at the start of each of the caster's turns. */
    record Zone(int rounds, StatusType status, int stacks, double power, String condition) implements Effect {
    }

    /** Puts a data status (statuses.json) on: {@code stacks}, {@code rounds} (0: its own), a {@code chance}. */
    record Condition(String id, int stacks, int rounds, double chance, Target target) implements Effect {
        public Condition {
            if (stacks <= 0) stacks = 1;
            if (chance <= 0) chance = 1;
            if (target == null) target = Target.TARGET;
        }
    }

    /**
     * Protection that is used up by incoming hits, before any reaction.
     *
     * @param chargesFromIntent charges equal the Intent held when cast (Sword Barrier)
     * @param reduction         fraction of each hit's damage removed (1.0 = fully blocked)
     * @param counter           counter-attack power after each guarded hit (Riposte Stance)
     * @param intent            Intent gained each time it's used
     */
    record HitGuard(int charges, boolean chargesFromIntent, double reduction, double counter, StatusType retaliate,
                    double retaliateChance, boolean meleeOnly, int rounds, int intent) implements Effect {
    }

    /**
     * Hits on the owner hurt the attacker.
     *
     * @param power   damage as a fraction of the owner's best attack value
     * @param reflect fraction of the damage taken sent back
     */
    record Thorns(double power, double reflect, StatusType status, int stacks, double chance, boolean meleeOnly,
                  int rounds) implements Effect {
        public Thorns {
            if (chance <= 0) chance = 1;
            if (stacks <= 0) stacks = 1;
        }
    }

    /** The branch's skills cost {@code amount} AP less (min 1), for {@code uses} skills or {@code rounds} turns. */
    record Discount(String branch, int amount, int uses, int rounds) implements Effect {
    }

    /** Logic too specific for data: {@code spell_blade}, {@code corpse_explosion}. */
    record Special(String id, double power) implements Effect {
    }
}
