package com.cerouno.mythrift.games.ng.engine;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Ranks F to S, which follow from level for everyone: the avatar, NPCs, enemies and quests alike. An NPC's job sets the levels they can
 * have, and how strong the people of one place can be is limited, so a guild hall is never suddenly full of S-rank adventurers.
 */
public final class Ranks {

    public static final List<String> ORDER = List.of("F", "E", "D", "C", "B", "A", "S");
    /** The lowest level of each rank, in the order above. */
    private static final int[] FLOOR = {1, 10, 20, 35, 50, 65, 80};

    private record Band(Pattern words, int levelMin, int levelMax) {
    }

    /** Checked from the strongest down, so "guild master" is never read as a plain guild clerk. */
    private static final List<Band> OCCUPATIONS = List.of(
            band("legend|hero|saint|archmage|sword saint|demon lord", 80, 100),
            band("guild ?master|commander|general|high priest|high priestess|grandmaster", 50, 79),
            band("knight|paladin|court mage|captain|templar", 35, 64),
            band("veteran|mercenary|sellsword|bounty hunter|assassin|knight-errant", 20, 49),
            band("vendor|merchant|shopkeeper|shop ?keeper|trader|peddler|farmer|servant|maid|butler|cook|baker|innkeeper|barkeep|bartender|waitress|waiter"
                    + "|child|beggar|clerk|receptionist|scribe|scholar|tailor|weaver|fisherman|fisher|miner|carpenter|stablehand|stable boy|noble|courtier", 1, 5));
    private static final int DEFAULT_MIN = 1;
    private static final int DEFAULT_MAX = 19;

    private Ranks() {
    }

    private static Band band(String words, int min, int max) {
        return new Band(Pattern.compile("\\b(" + words + ")s?\\b", Pattern.CASE_INSENSITIVE), min, max);
    }

    public static String of(int level) {
        for (int i = FLOOR.length - 1; i >= 0; i--) {
            if (level >= FLOOR[i]) return ORDER.get(i);
        }
        return "F";
    }

    public static int index(String rank) {
        int i = rank == null ? -1 : ORDER.indexOf(rank.trim().toUpperCase());
        return Math.max(i, 0);
    }

    public static int floor(String rank) {
        return FLOOR[index(rank)];
    }

    /** The levels someone in this job can have: {min, max}. Fighters and anyone else default to F and E. */
    public static int[] forOccupation(String occupation) {
        if (occupation != null) {
            for (Band band : OCCUPATIONS) {
                if (band.words().matcher(occupation).find()) return new int[]{band.levelMin(), band.levelMax()};
            }
        }
        return new int[]{DEFAULT_MIN, DEFAULT_MAX};
    }

    /**
     * How many people at or above each rank one place can hold: for C, B, A and S. A village is small; a city has a few strong people.
     * Anyone not here counts toward nobody's limit.
     */
    public static int[] limitsFor(String locationType) {
        String type = locationType == null ? "" : locationType.toLowerCase();
        if (type.contains("village")) return new int[]{1, 0, 0, 0};
        if (type.contains("city")) return new int[]{Integer.MAX_VALUE, 3, 1, 0};
        return new int[]{Integer.MAX_VALUE, 2, 1, 0};
    }

    /** At most this many S-rank people in the whole world, and only by their job or a hidden past. */
    public static final int WORLD_S_LIMIT = 3;
    public static final int C = 3, B = 4, A = 5, S = 6;
}
