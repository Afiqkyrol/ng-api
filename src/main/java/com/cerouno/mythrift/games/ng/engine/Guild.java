package com.cerouno.mythrift.games.ng.engine;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The Adventurers' Guild. Registering costs a small fee and starts everyone at rank F, however strong they are. Rank then rises by
 * Guild jobs done and level, and from C up also needs a promotion job: a Guild job of the new rank, finished.
 */
public final class Guild {

    public static final long FEE_CP = 10;
    public static final String FIRST_RANK = "F";

    private record Step(String rank, int jobs, int level, boolean promotion, int fame) {
    }

    private static final List<Step> STEPS = List.of(
            new Step("E", 5, 5, false, 0),
            new Step("D", 10, 12, false, 0),
            new Step("C", 15, 22, true, 0),
            new Step("B", 20, 35, true, 0),
            new Step("A", 30, 50, true, 0),
            // S is a deed a kingdom recognizes: an S-rank job done, by someone the whole region already knows.
            new Step("S", 30, 50, true, RulesHelper.FAME_FAMOUS));

    private Guild() {
    }

    /**
     * The rank someone reaches after finishing a Guild job, or empty if they stay where they are. One rank at a time.
     *
     * @param ranksDone the ranks of the Guild jobs they've finished
     */
    public static Optional<String> nextRank(String current, int jobsDone, int level, Set<String> ranksDone, int fame) {
        if (current == null) return Optional.empty();
        int at = Ranks.index(current);
        return STEPS.stream().filter(s -> Ranks.index(s.rank()) == at + 1).findFirst()
                .filter(s -> jobsDone >= s.jobs() && level >= s.level() && fame >= s.fame() && (!s.promotion() || ranksDone.contains(s.rank())))
                .map(Step::rank);
    }

    /** What it takes to reach the next rank, said plainly for the narrator and the player. */
    public static String nextStep(String current) {
        if (current == null) return "";
        int at = Ranks.index(current);
        return STEPS.stream().filter(s -> Ranks.index(s.rank()) == at + 1).findFirst()
                .map(s -> "Rank " + s.rank() + " needs " + s.jobs() + " Guild jobs done and level " + s.level()
                        + (s.promotion() ? ", and a rank " + s.rank() + " Guild job finished as a promotion test" : "")
                        + (s.fame() > 0 ? ", and fame of " + s.fame() : "") + ".")
                .orElse("This is the highest rank.");
    }
}
