package com.cerouno.mythrift.games.xianxia.battle.model;

import java.util.List;
import java.util.Map;

/**
 * A character build: cultivation level, root element, root and branch levels, fork choices and equipped skills.
 *
 * @param levels root tracks and branches by id (e.g. {@code qi_refining}, {@code sword}); hybrids are never listed,
 *               their level follows from their two branches
 * @param forks  fork choices, "A" or "B": the branch or hybrid id for Fork 1, {@code id + ":2"} for Fork 2
 * @param skills equipped skill ids, at most {@link #SKILL_SLOTS}
 */
public record Build(String name, int level, Element root, Map<String, Integer> levels, Map<String, String> forks,
                    List<String> skills) {

    public static final int SKILL_SLOTS = 8;

    public Build {
        levels = Map.copyOf(levels);
        forks = forks == null ? Map.of() : Map.copyOf(forks);
        skills = List.copyOf(skills);
    }

    public int levelOf(String id) {
        return levels.getOrDefault(id, 0);
    }
}
