package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;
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
    public static final java.util.List<String> TRAITS = java.util.List.of("proud", "kind", "greedy", "cautious", "ruthless", "loyal",
            "ambitious", "vengeful", "curious", "lazy");
    private static final java.util.Map<String, java.util.List<String>> GOALS = java.util.Map.of(
            "mortal", java.util.List.of("find a herb for a sick mother", "marry into a sect family", "see the capital once", "pay off a debt to a clan"),
            "disciple", java.util.List.of("rise to inner disciple", "beat a senior brother in the contest", "find a master among the elders", "win a place in the next secret realm"),
            "cultivator", java.util.List.of("break into the next realm", "avenge a brother", "find a manual worth dying for", "found a sect of their own"),
            "merchant", java.util.List.of("open a shop in a city", "corner the market in spirit herbs", "buy a cultivator's protection"),
            "demonic", java.util.List.of("feed on a stronger cultivator", "steal a righteous sect's manual", "become an elder of the Blood River"),
            "monk", java.util.List.of("reach enlightenment", "rebuild a fallen temple", "carry a relic to the far west"));

    /** Two traits (not the same) and a goal by kind. Ambitious grow faster, lazy slower (yearly tick). */
    public static void personality(Npc npc, Rng rng) {
        if (!npc.traits.isEmpty()) return;
        java.util.List<String> pool = new java.util.ArrayList<>(TRAITS);
        npc.traits.add(pool.remove(rng.nextInt(pool.size())));
        npc.traits.add(pool.remove(rng.nextInt(pool.size())));
        java.util.List<String> goals = GOALS.getOrDefault(npc.kind, GOALS.get("cultivator"));
        npc.goal = goals.get(rng.nextInt(goals.size()));
    }

    /** Affinity toward the player, −100 to +100, read from what they hold about you and their traits. */
    public static int affinity(Npc npc) {
        int a = 0;
        for (String f : npc.facts) {
            a += switch (f) {
                case "friend" -> 40;
                // Sworn after ten fights won together (29-abodes-founding-and-lords.md, section 3: +15, not a jump to the top)
                case "sworn" -> 15;
                case "owes_you" -> 25;
                case "you_owe" -> 10;
                case "met" -> 5;
                case "hired" -> 10;
                case "your_disciple" -> 20;
                case "beaten_by_you" -> npc.traits.contains("proud") || npc.traits.contains("vengeful") ? -20 : 5;
                case "beat_you" -> 5;
                case "grudge" -> npc.traits.contains("vengeful") ? -60 : -40;
                case "sworn_enemy" -> -80;
                case "killed_you" -> -90;
                case "killed_by_you" -> -100;
                default -> 0;
            };
        }
        if (npc.traits.contains("kind")) a += 10;
        a += npc.mood;
        return Math.max(-100, Math.min(100, a));
    }

    /** The most named NPCs a world keeps; past it, the least important dead are forgotten (15-npcs.md, Cap). */
    public static final int CAP = 300;

    private static final java.util.Set<String> MATTERS = java.util.Set.of("friend", "sworn", "owes_you", "you_owe", "grudge",
            "sworn_enemy", "killed_you", "killed_by_you", "rival");

    /** Forgets the least important NPCs past the cap: the dead first, then those who hold nothing about you, oldest met first. */
    public static int forget(java.util.List<Npc> npcs, java.util.Set<Integer> keep) {
        int over = npcs.size() - CAP;
        if (over <= 0) return 0;
        java.util.List<Npc> order = new java.util.ArrayList<>(npcs.stream()
                .filter(n -> !keep.contains(n.id) && n.key == null && n.facts.stream().noneMatch(MATTERS::contains)).toList());
        order.sort(java.util.Comparator.comparing((Npc n) -> n.alive).thenComparingInt(n -> n.metDay));
        int gone = 0;
        for (Npc n : order) {
            if (gone >= over) break;
            npcs.remove(n);
            gone++;
        }
        return gone;
    }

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
    public static int lifespan(Npc npc) {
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
                double grow = Math.pow(0.5, Realms.realm(npc.level) - 1) * 0.8
                        * (npc.traits.contains("ambitious") ? 1.3 : npc.traits.contains("lazy") ? 0.6 : 1);
                if (npc.level > 0 && npc.level < 60 && rng.chance(Math.min(1, grow))) npc.level++;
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
