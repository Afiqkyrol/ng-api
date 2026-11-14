package com.cerouno.mythrift.games.xianxia.battle.content;

import com.cerouno.mythrift.games.xianxia.world.life.ForkCatalog;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Lv 20 fork the game gives is the one the fork screen shows (forks.json): its reward is named after that path and
 * isn't a generic "Fork A". Nineteen arts once gave "area +15%" or "single +15%" whatever the screen promised.
 */
class ForkRewardsTest {

    @Test
    void everyFirstForkRewardIsThePathTheScreenShows() {
        Content content = Content.load();
        ForkCatalog forks = ForkCatalog.load();
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (BranchDef b : content.branches()) {
            if (b.kind() != BranchDef.Kind.BRANCH || b.npcOnly()) continue;
            ForkCatalog.Entry entry = forks.of(b.id());
            if (entry == null || entry.fork1() == null) continue;
            for (var path : entry.fork1().entrySet()) {
                Reward r = content.rewards(b.id()).stream()
                        .filter(x -> x.level() == BranchDef.FORK_1 && path.getKey().equals(x.fork())).findFirst().orElse(null);
                String shown = path.getValue().name();
                if (r == null) wrong.add(b.id() + " " + path.getKey() + ": no Lv " + BranchDef.FORK_1 + " reward for " + shown);
                else if (r.name().matches("Fork [AB]") || !r.name().startsWith(shown)) {
                    wrong.add(b.id() + " " + path.getKey() + ": the screen shows " + shown + ", the game gives \"" + r.name() + "\"");
                }
                checked++;
            }
        }
        assertTrue(checked >= 50, "checked " + checked + " forks");
        assertEquals(List.of(), wrong, "fork rewards that aren't the path the fork screen shows");
    }

    /** The same for the Lv 40 fork: every path the screen offers, after either first fork, is one the game gives. */
    @Test
    void everySecondForkRewardIsThePathTheScreenShows() {
        Content content = Content.load();
        ForkCatalog forks = ForkCatalog.load();
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (BranchDef b : content.branches()) {
            if (b.kind() != BranchDef.Kind.BRANCH || b.npcOnly()) continue;
            ForkCatalog.Entry entry = forks.of(b.id());
            if (entry == null || entry.fork2() == null) continue;
            for (var first : entry.fork2().entrySet()) {
                for (var path : first.getValue().entrySet()) {
                    String shown = path.getValue().name();
                    boolean given = content.rewards(b.id()).stream().anyMatch(x -> x.level() == BranchDef.FORK_2
                            && first.getKey().equals(x.fork()) && path.getKey().equals(x.fork2()) && x.name().startsWith(shown));
                    if (!given) wrong.add(b.id() + " " + first.getKey() + path.getKey() + ": no Lv " + BranchDef.FORK_2 + " reward for " + shown);
                    checked++;
                }
            }
        }
        assertTrue(checked >= 100, "checked " + checked + " forks");
        assertEquals(List.of(), wrong, "second-fork rewards that aren't the path the fork screen shows");
    }
}
