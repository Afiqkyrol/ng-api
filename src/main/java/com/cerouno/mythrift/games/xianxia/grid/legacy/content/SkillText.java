package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A skill in one plain line for the player: its cost and what its effects do ("2 AP, 10% Qi, CD 3. 120% damage, +1 Bleed"). */
public final class SkillText {

    private SkillText() {
    }

    public static String cost(SkillDef s) {
        List<String> parts = new ArrayList<>();
        parts.add(s.apAll() ? "all AP (min " + s.ap() + ")" : s.ap() + " AP");
        if (s.qi() > 0) parts.add(pct(s.qi()) + " Qi");
        if (s.hp() > 0) parts.add(pct(s.hp()) + " HP");
        if (s.spend() != null) parts.add(s.spend().all() ? "all " + word(s.spend().resource().name()) : s.spend().amount() + " " + word(s.spend().resource().name()));
        if (s.cd() > 0) parts.add("CD " + s.cd());
        if (s.limit() == SkillDef.Limit.ONCE_PER_FIGHT) parts.add("once a fight");
        if (s.limit() == SkillDef.Limit.ONCE_PER_ROUND) parts.add("once a round");
        return String.join(", ", parts);
    }

    public static String effects(SkillDef s) {
        List<String> out = new ArrayList<>();
        for (Effect e : s.effects()) {
            String line = effect(e);
            if (line != null && !line.isBlank()) out.add(line);
        }
        if (s.charged()) out.add("goes off at the start of your next turn");
        if (s.tags().contains(Tag.SURE_HIT)) out.add("can't be dodged");
        if (s.tags().contains(Tag.UNBLOCKABLE)) out.add("can't be blocked");
        return String.join(", ", out);
    }

    public static String describe(SkillDef s) {
        return cost(s) + ". " + capital(effects(s)) + ".";
    }

    private static String effect(Effect e) {
        return switch (e) {
            case Effect.Damage d -> {
                StringBuilder b = new StringBuilder();
                b.append(d.hits() > 1 ? d.hits() + " hits of " : "").append(pct(d.power()));
                b.append(switch (d.target()) {
                    case ALL_ENEMIES -> " to all enemies";
                    case RANDOM_ENEMIES -> d.hits() > 1 ? " on random enemies" : " to a random enemy";
                    case RANDOM_ENEMY -> " to a random enemy";
                    default -> " damage";
                });
                if (d.ignoreDefense() >= 1) b.append(", ignores defense");
                else if (d.ignoreDefense() > 0) b.append(", ignores ").append(pct(d.ignoreDefense())).append(" defense");
                if (d.splash() > 0) b.append(", ").append(pct(d.splash())).append(" to every other enemy");
                if (d.chain() != null) b.append(", jumps to ").append(d.chain().jumps()).append(d.chain().jumps() == 1 ? " more enemy" : " more enemies");
                if (d.lifesteal() > 0) b.append(", heals you for ").append(pct(d.lifesteal())).append(" of the damage");
                if (d.bonus() != null) b.append(", +").append(pct(d.bonus().powerPer())).append(" per ").append(word(d.bonus().resource().name()));
                if (d.applyElement() != Effect.ElementApply.NONE) b.append(", applies your element");
                yield b.toString();
            }
            case Effect.ApplyStatus st -> (st.chance() < 1 ? pct(st.chance()) + " chance of " : "")
                    + (st.stacks() > 1 ? "+" + st.stacks() + " " : "") + word(st.status().name())
                    + who(st.target()) + (st.rounds() > 0 ? " for " + st.rounds() + (st.rounds() == 1 ? " round" : " rounds") : "");
            case Effect.Modifier m -> (m.value() >= 0 ? "+" : "−") + pct(Math.abs(m.value())) + " " + word(m.stat().name())
                    + who(m.target()) + (m.rounds() > 0 ? " for " + m.rounds() + (m.rounds() == 1 ? " round" : " rounds") : "");
            case Effect.Shield sh -> "a shield of " + pct(sh.maxHp()) + " of max HP" + (sh.rounds() > 0 ? " for " + sh.rounds() + " rounds" : "");
            case Effect.Heal h -> "heals " + pct(h.maxHp()) + " of max HP" + who(h.target()) + (h.ifKill() ? " if it kills" : "");
            case Effect.Gain g -> "+" + g.amount() + " " + word(g.resource().name()) + (g.ifKill() ? " if it kills" : "");
            case Effect.Ap a -> (a.amount() >= 0 ? "+" : "") + a.amount() + " AP" + who(a.target()) + (a.nextRound() ? " next turn" : "");
            case Effect.Cleanse c -> "removes " + (c.what() == Effect.CleanseKind.DOT ? "burns, bleeds and poisons" : "control effects") + who(c.target());
            case Effect.Summon su -> "summons " + (su.count() > 1 ? su.count() + " " : "a ") + su.name()
                    + (su.rounds() > 0 ? " for " + su.rounds() + " turns" : "");
            case Effect.Detonate d -> "detonates " + word(d.status().name()) + " for " + pct(d.powerPerStack()) + " a stack";
            case Effect.MaxStacks m -> "sets " + word(m.status().name()) + " to its most stacks" + who(m.target());
            case Effect.Zone z -> "a zone for " + z.rounds() + " rounds: " + (z.power() > 0 ? pct(z.power()) + " to every enemy each round" : "")
                    + (z.status() != null ? (z.power() > 0 ? " and " : "every enemy gets ") + word(z.status().name()) : "")
                    + (z.condition() != null ? (z.power() > 0 || z.status() != null ? " and " : "every enemy gets ") + z.condition().replace('_', ' ') : "");
            case Effect.HitGuard g -> "the next " + (g.chargesFromIntent() ? "Intent-many" : String.valueOf(g.charges())) + " hits on you deal −"
                    + pct(g.reduction()) + (g.counter() > 0 ? ", countered for " + pct(g.counter()) : "");
            case Effect.Thorns t -> "attackers " + (t.power() > 0 ? "take " + pct(t.power()) : t.reflect() > 0 ? "take back " + pct(t.reflect()) + " of their hit" : "")
                    + (t.status() != null ? (t.power() > 0 || t.reflect() > 0 ? " and " : "get ") + word(t.status().name()) : "")
                    + (t.rounds() > 0 ? " for " + t.rounds() + (t.rounds() == 1 ? " round" : " rounds") : "");
            case Effect.Discount d -> "your " + word(d.branch()) + " skills cost " + d.amount() + " AP less" + (d.uses() > 0 ? " for " + d.uses() + " skill" + (d.uses() > 1 ? "s" : "") : "");
            case Effect.Special sp -> switch (sp.id()) {
                case "merge" -> "merge with your beast for 3 rounds: its HP is added to yours (it needs a beast out)";
                case "corpse_explosion" -> "a corpse (or your weakest summon) explodes for " + pct(sp.power()) + " to every enemy";
                case "whirlpool" -> pct(sp.power()) + " to every other Wet enemy";
                default -> word(sp.id());
            };
            case Effect.Condition co -> (co.chance() < 1 ? pct(co.chance()) + " chance of " : "")
                    + (co.stacks() > 1 ? "+" + co.stacks() + " " : "") + co.id().replace('_', ' ') + who(co.target())
                    + (co.rounds() > 0 ? " for " + co.rounds() + (co.rounds() == 1 ? " round" : " rounds") : "");
        };
    }

    private static String who(Target t) {
        if (t == null) return "";
        return switch (t) {
            case TARGET -> " on the target";
            case ALL_ENEMIES -> " on all enemies";
            case RANDOM_ENEMY, RANDOM_ENEMIES -> " on a random enemy";
            case ALLY -> " on an ally (or you)";
            case ALL_ALLIES -> " on you and your allies";
            case SELF -> "";
        };
    }

    private static String pct(double v) {
        return Math.round(v * 100) + "%";
    }

    private static String word(String id) {
        return id.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
