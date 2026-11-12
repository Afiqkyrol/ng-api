package com.cerouno.mythrift.games.xianxia.battle.content;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;

import java.util.List;
import java.util.Map;

/**
 * A root track, branch or hybrid (docs/games/xianxia/01-paths-and-branches.md).
 *
 * @param root      for a branch, the root track it grows from ({@code qi_refining} or {@code body_refining})
 * @param attack    the attack value its skills use
 * @param element   for element branches, their element
 * @param gains     stat gains per level (branches 4; roots and hybrids none)
 * @param parts     for a hybrid, its two branches; {@link #ANY_ELEMENT} means the character's highest element branch
 * @param crossSide for a hybrid, whether it joins a Qi branch with a Body branch (lower milestones)
 * @param npcOnly   only monsters and NPCs use it (e.g. the {@code monster} branch for beasts and bosses)
 */
public record BranchDef(String id, String name, Kind kind, String root, AttackType attack, Element element,
                        Map<Stat, Integer> gains, List<String> parts, boolean crossSide, boolean npcOnly) {

    public enum Kind { ROOT, BRANCH, HYBRID }

    public static final String ANY_ELEMENT = "ELEMENT";
    public static final int HYBRID_UNLOCK = 15;

    public BranchDef {
        gains = gains == null ? Map.of() : Map.copyOf(gains);
        parts = parts == null ? List.of() : List.copyOf(parts);
    }

    public static final int FORK_1 = 20;
    public static final int FORK_2 = 40;

    /** Level of Fork 1: 20 for branches, 25 for same-side hybrids, 20 for cross-side ones. */
    public int forkLevel() {
        return kind == Kind.HYBRID ? (crossSide ? 20 : 25) : FORK_1;
    }
}
