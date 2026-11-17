package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.List;

/**
 * What the fight screen shows on a fighter (30-engine-switch.md, G11): its statuses and its art's mechanic, read from
 * the {@link Fighter}'s fields, each with a line saying what it does. {@code kind}: "status" (harmful), "buff" (helpful)
 * or "mechanic" (an art's resource: Charge, Momentum, Heat …).
 *
 * @param value  a stack count or amount (Charge 3, Heat 6.0, Burn 2), or 0 when it's just on or off
 * @param turns  turns left where the rule counts them, else 0
 */
public record StatusView(String id, String name, String kind, double value, int turns, String about) {

    public static List<StatusView> of(Fight fight, Fighter f) {
        List<StatusView> out = new ArrayList<>();
        // ---- Harmful statuses ----
        if (f.pendingAp > 0) out.add(st("paralyze", "Paralyzed", round(f.pendingAp), 0, "Loses this much AP on its next turn (at most 2)"));
        if (f.knockedDown || f.knockPending >= 0.5) out.add(st("knockdown", "Knocked down", 0, 0, "−1 AP on its next turn, and can't dodge until then"));
        if (f.stunPending >= 0.5) out.add(st("stun", "Stunned", 0, 0, "Loses its whole next turn"));
        Fighter taunter = fight.get(f.tauntBy);
        if (taunter != null && taunter.alive) out.add(st("taunt", "Taunted by " + taunter, 0, 0, "Its single-target attacks must aim at " + taunter));
        int burns = 0, bleedT = 0, poisonN = 0;
        double burnAmt = 0, bleedAmt = 0, poisonAmt = 0;
        int burnT = 0, poisonT = 0;
        for (Fighter.Dot d : f.dots) {
            switch (d.kind) {
                case "burn" -> {
                    burns++;
                    burnAmt += d.amount;
                    burnT = Math.max(burnT, d.turns);
                }
                case "bleed" -> {
                    bleedAmt += d.amount;
                    bleedT = Math.max(bleedT, d.turns);
                }
                case "corpse_poison" -> {
                    poisonN++;
                    poisonAmt += d.amount;
                    poisonT = Math.max(poisonT, d.turns);
                }
                default -> {
                }
            }
        }
        if (burns > 0) out.add(st("burn", "Burning", burns, burnT, "Takes about " + Math.round(burnAmt) + " Fire each turn"));
        if (bleedAmt > 0) out.add(st("bleed", "Bleeding", 0, bleedT, "Takes about " + Math.round(bleedAmt) + " each turn, straight to HP"));
        if (poisonN > 0) out.add(st("corpse_poison", "Corpse Poison", poisonN, poisonT, "Takes about " + Math.round(poisonAmt) + " Poison each turn"));
        if (f.wetTurns > 0) out.add(st("wet", "Wet", 0, f.wetTurns, "−10% dodge; Lightning on it is a certain Paralyze (Shock); Fire on it boils off (Steam)"));
        if (f.slowed) out.add(st("slow", "Slowed", 0, 0, "Acts last in the next round, −15% dodge"));
        if (f.chill > 0) out.add(st("chill", "Chilled", round(f.chill), 0, "Armour regenerates 2% less a turn per Chill; at 5 it Freezes"));
        if (f.frozenTurns > 0) out.add(st("frozen", "Frozen", f.frozenAp, f.frozenTurns, "Loses " + f.frozenAp + " AP, can't dodge, no armour regeneration; a physical hit Shatters it"));
        if (f.thawedTurns > 0) out.add(st("thawed", "Thawed", 0, f.thawedTurns, "Just out of a Freeze: can't gain Chill"));
        if (f.exposedTurns > 0) out.add(st("exposed", "Exposed", 0, f.exposedTurns, "Can't dodge; crits on it deal +20%"));
        if (f.dazedTurns > 0) out.add(st("dazed", "Dazed", 0, f.dazedTurns, "−20% hit chance, and its hits can't crit"));
        if (f.sealedTurns > 0) out.add(st("sealed", "Sealed", 0, f.sealedTurns, "Only 1-AP skills"));
        if (f.sunderTurns > 0) out.add(st("sundered", "Sundered", round(f.sunder), f.sunderTurns, "Its armour stops less of every physical hit"));
        if (f.drainedTurns > 0) out.add(st("drained", "Drained", 0, f.drainedTurns, "Healing it receives is halved"));
        if (f.disarmedTurns > 0) out.add(st("disarmed", "Disarmed", 0, f.disarmedTurns, "Its weapon is out of its hands"));
        if (f.embedded > 0) out.add(st("swords_in", "Swords embedded", f.embedded, 0, "Flying swords in it: each makes their Sword hits on it +5%; Recall tears them out"));
        if (f.charge > 0) out.add(st("charge", "Charge", f.charge, 0, "Lightning builds on it; Thunder's big strikes spend it for more damage"));
        // ---- Helpful ----
        if (f.guard) out.add(buff("guard", "Guarding", 0, 0, "Hits on it deal ×0.75 until its next turn (damage over time isn't lowered)"
                + (f.guardBack > 0 ? "; " + Math.round(100 * f.guardBack) + "% of both armours come back at its next turn" : "")));
        if (f.shield > 0) out.add(buff("shield", "Water Shield", Math.round(f.shield), f.shieldTurns, "Absorbs damage before armour"));
        if (f.hidden) out.add(buff("hidden", "Hidden", 0, 0, "Attacks on it −50% to hit; its next attack from hiding is an Ambush"));
        if (f.smokeTurns > 0) out.add(buff("smoke", "Smoke", 0, f.smokeTurns, "Hits on it −25%"));
        if (f.untargetable) out.add(buff("untargetable", "Out of reach", 0, 0, "Can't be targeted until its next turn"));
        if (f.vaulted) out.add(buff("vaulted", "Vaulting", 0, 0, "Physical attacks on it miss"));
        if (f.ironSkinTurns > 0) out.add(buff("iron_skin", "Iron Skin", 0, f.ironSkinTurns, "No single hit takes more than a share of its max HP"));
        if (f.diamondTurns > 0) out.add(buff("diamond", "Diamond Body", 0, f.diamondTurns, "−40% damage; Tempering soaks a killing blow"));
        if (f.mountainRounds > 0) out.add(buff("mountain", "Indestructible Mountain", 0, f.mountainRounds, "Taunts every enemy, −50% damage, a free Rebound each turn"));
        if (f.wallTurns > 0) out.add(buff("spear_wall", "Spear Wall", 0, f.wallTurns, "Attackers are struck first"));
        if (f.barrier) out.add(buff("barrier", "Lightning Barrier", 0, 0, "Attackers are struck back and may be Paralyzed"));
        if (f.shroudTurns > 0) out.add(buff("ember_shroud", "Ember Shroud", 0, f.shroudTurns, "−30% damage; hits on it stoke Heat"));
        if (f.phoenixRounds > 0) out.add(buff("phoenix", "Phoenix Body", 0, f.phoenixRounds, "No Overheat; reborn once from the ashes"));
        if (f.howlRounds > 0) out.add(buff("howl", "Howling", 0, f.howlRounds, "The pack hits +25%"));
        // ---- Each art's mechanic ----
        if (f.hasArt("spear") && f.momentum > 0) {
            Fighter mark = fight.get(f.mark);
            out.add(mech("momentum", "Momentum", f.momentum, "Built by hitting one mark" + (mark != null ? " (" + mark + ")" : "") + "; the big thrusts spend it"));
        }
        if (f.hasArt("fire")) out.add(mech("heat", "Heat", round(f.heat), "+4% Fire damage each; above 6 it burns you at the end of your turn"));
        if (f.hasArt("iron")) out.add(mech("tempering", "Tempering", Math.round(f.tempering), "Filled by the hits you take; Rebound sends it back"));
        if (f.hasArt("water")) out.add(mech("spring", "Spring", Math.round(f.spring), "Filled by Water damage dealt; healing draws on it"));
        if (f.hasArt("fist") && f.combo > 0) out.add(mech("combo", "Combo", round(f.combo), "+10% Fist damage each; built this turn, gone at its end"));
        if (f.hasArt("saber") && f.heft > 0) out.add(mech("heft", "Heft", round(f.heft), "Unspent AP stored; the next heavy swing spends it for +25% each"));
        if (f.hasArt("blood")) {
            // Read in Blood's own context, so its level is the art's, not the layer's
            String prev = f.artCtx;
            f.artCtx = "blood";
            int lust = (int) Math.round(100 * (BloodKit.INSTANCE.damageMult(fight, f, DamageType.PHYSICAL, false) - 1));
            f.artCtx = prev;
            // Shown only while it gives something (before Lv 10, or whole and nothing paid, it's 0)
            if (lust > 0) out.add(mech("bloodlust", "Bloodlust", lust, "+" + lust + "% damage, from the HP you're missing and the HP you've paid"
                    + (f.demonRounds > 0 ? " (Blood Demon Form: at its full for " + f.demonRounds + " more rounds)" : "")));
        }
        if (f.hasArt("sword")) out.add(mech("swords", "Flying swords", f.swordsAloft, f.swordsAloft + " of " + f.swordsMax + " aloft, each cutting the damage you take"));
        if (f.hasArt("corpse")) {
            out.add(mech("corpses", "Corpses", fight.corpses, "On the field, to raise or burst"));
            if (f.coffin > 0) out.add(mech("coffin", "Coffin", f.coffin, "Corpses carried in"));
        }
        return out;
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static StatusView st(String id, String name, double value, int turns, String about) {
        return new StatusView(id, name, "status", value, turns, about);
    }

    private static StatusView buff(String id, String name, double value, int turns, String about) {
        return new StatusView(id, name, "buff", value, turns, about);
    }

    private static StatusView mech(String id, String name, double value, String about) {
        return new StatusView(id, name, "mechanic", value, 0, about);
    }
}
