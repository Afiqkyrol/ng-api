package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import com.cerouno.mythrift.games.xianxia.grid.legacy.model.AttackType;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.grid.legacy.model.Stat;

import java.util.Map;

/**
 * A root track or a branch (docs/games/xianxia/01-paths-and-branches.md). There are no fixed hybrids: arts combine freely.
 *
 * @param root      for a branch, the root track it grows from ({@code qi_refining} or {@code body_refining})
 * @param attack    the attack value its skills use
 * @param element   for element branches, their element
 * @param gains     stat gains per level (branches 4; roots none)
 * @param npcOnly   only monsters and NPCs use it (e.g. the {@code monster} branch for beasts and bosses)
 * @param role      what the art does in a fight, in a few words ("Control"), for a manual's description
 * @param about     its mechanic in a few words ("Sweeps, knockdowns, ripostes")
 */
public record BranchDef(String id, String name, Kind kind, String root, AttackType attack, Element element,
                        Map<Stat, Integer> gains, boolean npcOnly, String role, String about) {

    public enum Kind { ROOT, BRANCH }

    public BranchDef {
        gains = gains == null ? Map.of() : Map.copyOf(gains);
    }

    public static final int FORK_1 = 20;
    public static final int FORK_2 = 40;

    /** Level of Fork 1. */
    public int forkLevel() {
        return FORK_1;
    }
}
