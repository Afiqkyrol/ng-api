package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import java.util.Locale;

/**
 * What a status does, in one line, for the fight screen (docs/games/xianxia/04-skills.md, Status effects). Data statuses
 * (statuses.json) carry their own {@code about}; these are the engine's.
 */
public final class StatusText {

    private StatusText() {
    }

    /** A status's name as the player reads it ("Armour Break"). */
    public static String name(StatusType type) {
        return switch (type) {
            case ARMOR_BREAK -> "Armour Break";
            case SEALED -> "Sealed Meridians";
            case UNTARGETABLE_MELEE -> "Untargetable (melee)";
            case AP_LOSS_IMMUNE -> "AP-loss Immune";
            case HP_FREE -> "HP Free";
            default -> {
                String s = type.name().toLowerCase(Locale.ROOT).replace('_', ' ');
                StringBuilder out = new StringBuilder();
                for (String word : s.split(" ")) {
                    if (!out.isEmpty()) out.append(' ');
                    out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                }
                yield out.toString();
            }
        };
    }

    /** What the status does. */
    public static String about(StatusType type) {
        return switch (type) {
            case BURN -> "Burns at the start of its turn: 10% of the caster's spell attack a stack (up to 5).";
            case BLEED -> "Bleeds at the start of its turn: 5% of the attacker's physical attack a stack (up to 5), doubled if it spent 3+ AP last turn.";
            case PARALYZE -> "−2 AP next turn.";
            case STUN -> "No AP next turn (a boss loses 3), then immune to Stun for 2 rounds.";
            case KNOCKDOWN -> "−1 AP next turn.";
            case SLOW -> "−1 AP next turn.";
            case SEALED -> "Can't use skills that cost Qi.";
            case WEAKEN -> "−25% damage dealt.";
            case ARMOR_BREAK -> "−30% physical defense.";
            case MARK -> "Lightning hits on it deal more (+30% unless the skill says otherwise) and chain on from it.";
            case STATIC -> "Its reactions and interrupts cost +1 AP.";
            case WET -> "−20% control resistance. Lightning on it: Shock (Paralyze, Wet ends). Fire dries it.";
            case ENTANGLED -> "Can't dodge or flee. Fire on it: Wildfire (its Burn spreads to every other enemy).";
            case TAUNT -> "Enemies' single-target attacks must aim at it.";
            case UNTARGETABLE -> "Can't be chosen as a target; area attacks still hit.";
            case UNTARGETABLE_MELEE -> "Melee attacks can't target it.";
            case NO_ATTACK -> "Can't use damage skills.";
            case ACT_FIRST -> "Acts first next round.";
            case REVIVE -> "When defeated, rises again with part of its HP (once).";
            case SURVIVE -> "The next killing blow leaves it standing with part of its HP (once).";
            case DAMAGE_IMMUNE -> "Takes no damage.";
            case CONTROL_IMMUNE -> "Control (Paralyze, Stun, Knockdown, Slow, Sealed…) doesn't land.";
            case STUN_IMMUNE -> "Stun doesn't land.";
            case AP_LOSS_IMMUNE -> "Effects that take AP don't land.";
            case SOUL_LINK -> "The next single-target hit goes to its summon instead.";
            case IRON_COUNTER -> "Its counters are cheaper and hit at 120%.";
            case DEFLECT -> "A successful block hits back.";
            case BERSERK_HEART -> "Paying HP gives +10% damage dealt.";
            case HP_FREE -> "Blood skills cost no HP.";
            case SWORD_DOMAIN -> "+1 extra Intent whenever Intent is gained.";
        };
    }

    /** The art resources shown beside the statuses. */
    public static String aboutResource(String resource) {
        return switch (resource) {
            case "Intent" -> "Sword Intent (max 3, 5 from Sword Lv 40): built up by sword skills, released by some of them for more damage.";
            case "Souls" -> "Souls (max 5): +1 whenever a fighter that isn't a summon dies; Ghost skills spend them.";
            case "Combo" -> "Combo: +1 for each Fist skill this turn, +10% damage each; it resets every turn.";
            case "Guard" -> "Guard (max 5): +1 for each blow blocked with Shield Arts; Shield Bash and Shield Charge spend it all, +15% power a point.";
            default -> null;
        };
    }
}
