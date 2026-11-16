package com.cerouno.mythrift.games.xianxia.grid.legacy.model;

import com.cerouno.mythrift.games.xianxia.common.Element;

import com.cerouno.mythrift.games.xianxia.common.Realms;

import java.util.List;
import java.util.Map;

/**
 * A character build: spiritual root, the two cultivation bases and branch levels, fork choices, how free stat points
 * are spent, and equipped skills.
 *
 * @param root   the spiritual root's element (root match bonus, the defender's element)
 * @param levels {@code qi_refining} and {@code body_refining} (the cultivation bases) and branches by id
 * @param forks  fork choices, "A" or "B": the branch id for Fork 1, {@code id + ":2"} for Fork 2
 * @param focus  how free stat points are split, as weights per stat (e.g. 3 Essence : 1 Physique); empty = evenly
 *               over Physique, Essence, Divine Sense and Agility
 * @param skills equipped skill ids, at most the slots of the highest realm
 */
public record Build(String name, Element root, Map<String, Integer> levels, Map<String, String> forks,
                    Map<Stat, Integer> focus, List<String> skills) {

    public Build {
        levels = Map.copyOf(levels);
        forks = forks == null ? Map.of() : Map.copyOf(forks);
        focus = focus == null ? Map.of() : Map.copyOf(focus);
        skills = List.copyOf(skills);
    }

    public int levelOf(String id) {
        return levels.getOrDefault(id, 0);
    }

    public int qi() {
        return levelOf(Realms.QI);
    }

    public int body() {
        return levelOf(Realms.BODY);
    }

    public int highestRealm() {
        return Math.max(Realms.realm(qi()), Realms.realm(body()));
    }

    public Build named(String newName) {
        return new Build(newName, root, levels, forks, focus, skills);
    }
}
