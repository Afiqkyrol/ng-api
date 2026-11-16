package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import tools.jackson.databind.JsonNode;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One branch reward that isn't a new skill (docs/games/xianxia/branches/*.md): a skill upgrade, a passive or a perk stage.
 *
 * @param level  branch level that unlocks it
 * @param fork   only with this Fork 1 choice ("A" or "B"), or null for both
 * @param fork2  only with this Fork 2 choice, or null
 * @param sim    false when the battle engine doesn't simulate it yet (listed in the simulation report)
 */
public record Reward(int level, String fork, String fork2, String name, Boolean sim, List<Upgrade> upgrades,
                     List<Passive> passives) {

    public Reward {
        if (sim == null) sim = true;
        upgrades = upgrades == null ? List.of() : List.copyOf(upgrades);
        passives = passives == null ? List.of() : List.copyOf(passives);
    }

    /**
     * Changes to one skill: {@code set} maps paths such as {@code cd} or {@code effects[0].power} to new values
     * (null removes the value); {@code add} appends effects.
     */
    public record Upgrade(String skill, Map<String, JsonNode> set, List<Effect> add) {
        public Upgrade {
            set = set == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(set));
            add = add == null ? List.of() : List.copyOf(add);
        }
    }

    public boolean appliesTo(int branchLevel, String fork1Choice, String fork2Choice) {
        return branchLevel >= level
                && (fork == null || fork.equals(fork1Choice))
                && (fork2 == null || fork2.equals(fork2Choice));
    }
}
