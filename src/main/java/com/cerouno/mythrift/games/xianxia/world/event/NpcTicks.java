package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;
import com.cerouno.mythrift.games.xianxia.world.narrate.PlainText;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Named NPCs growing off-screen (docs/games/xianxia/15-npcs.md, Growth off-screen): one tick per world year. Cultivators
 * gain layers, everyone ages, and some die: of old age at their realm's lifespan, or by their kind's danger. Pure rules
 * over the world's state.
 */
public final class NpcTicks {

    private NpcTicks() {
    }

    /** Facts that make an NPC's death news worth telling. */
    private static final Set<String> NEWSWORTHY = Set.of("owes_you", "you_owe", "friend", "grudge", "sworn_enemy", "master", "disciple");

    /** A new NPC's age and level by kind: mortals 18–58 and no cultivation; cultivators 18–48 and Lv 2–14. */
    public static void born(Npc npc, int day, Rng rng) {
        boolean cultivates = cultivates(npc.kind);
        int age = 18 + rng.nextInt(cultivates ? 31 : 41);
        npc.bornDay = day - age * Cultivation.DAYS_PER_YEAR;
        npc.level = !cultivates ? 0 : switch (npc.kind) {
            case "demonic" -> 6 + rng.nextInt(9);
            case "disciple", "monk" -> 3 + rng.nextInt(10);
            default -> 2 + rng.nextInt(10);
        };
    }

    static boolean cultivates(String kind) {
        return !"mortal".equals(kind) && !"merchant".equals(kind);
    }

    public static int age(Npc npc, int day) {
        return (day - npc.bornDay) / Cultivation.DAYS_PER_YEAR;
    }

    /** Lifespan by realm: mortals 80, then the realm's (06-progression.md). */
    static int lifespan(Npc npc) {
        if (npc.level <= 0) return 80;
        return switch (Realms.realm(npc.level)) {
            case 1 -> 100;
            case 2 -> 150;
            case 3 -> 300;
            case 4 -> 600;
            case 5 -> 1500;
            default -> 4000;
        };
    }

    /** Yearly chance of a violent death by kind. */
    static double danger(String kind) {
        return switch (kind) {
            case "demonic" -> 0.04;
            case "cultivator" -> 0.03;
            case "disciple" -> 0.015;
            case "monk" -> 0.005;
            default -> 0.01;
        };
    }

    /**
     * Runs the ticks of every world year from the last one ticked up to {@code day}'s year. Returns the news: deaths of
     * NPCs who held something about a life (a debt, a grudge, a friendship).
     */
    public static List<String> tick(WorldState state, int day, Rng rng) {
        List<String> news = new ArrayList<>();
        int year = day / Cultivation.DAYS_PER_YEAR;
        while (state.tickedYear < year) {
            state.tickedYear++;
            int tickDay = state.tickedYear * Cultivation.DAYS_PER_YEAR;
            for (Npc npc : state.npcs) {
                if (!npc.alive || npc.metDay > tickDay) continue;
                // Growth: about a layer a year in realm 1, halving each realm after; the strong grow slower.
                if (npc.level > 0 && npc.level < 60 && rng.chance(Math.pow(0.5, Realms.realm(npc.level) - 1) * 0.8)) npc.level++;
                String cause = null;
                if (age(npc, tickDay) >= lifespan(npc)) cause = "of old age";
                else if (rng.chance(danger(npc.kind))) cause = npc.level > 0 ? "in a fight" : "of a fever";
                if (cause != null) {
                    npc.alive = false;
                    npc.diedDay = tickDay;
                    if (npc.facts.stream().anyMatch(NEWSWORTHY::contains)) {
                        news.add("News reaches you: " + npc.name + " died " + cause + ", in the " + PlainText.date(tickDay).replaceFirst(", day .*", "") + ".");
                    }
                }
            }
        }
        return news;
    }
}
