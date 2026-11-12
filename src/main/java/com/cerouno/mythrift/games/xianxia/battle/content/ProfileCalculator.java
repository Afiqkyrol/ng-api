package com.cerouno.mythrift.games.xianxia.battle.content;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.battle.model.Stats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns a build into stats and combat values, and checks the build follows the rules. */
public final class ProfileCalculator {

    private static final int BRANCH_UNLOCK = 10;
    private static final int FORK_2_LEVEL = 50;

    private ProfileCalculator() {
    }

    public static Profile compute(Build build, Content content) {
        Stats s = Stats.base();
        for (var entry : build.levels().entrySet()) {
            BranchDef b = content.branch(entry.getKey());
            int level = entry.getValue();
            for (var gain : b.gains().entrySet()) s = s.plus(gain.getKey(), gain.getValue() * level);
            if (b.kind() == BranchDef.Kind.ROOT) s = s.plus(Stat.COMPREHENSION, level / 5);
        }

        Map<String, Integer> levels = new HashMap<>(build.levels());
        Map<String, Element> hybridElements = new HashMap<>();
        for (BranchDef hybrid : content.hybrids()) {
            BranchDef element = hybrid.parts().contains(BranchDef.ANY_ELEMENT) ? bestElement(build, content) : null;
            int level = Integer.MAX_VALUE;
            for (String part : hybrid.parts()) {
                int partLevel = part.equals(BranchDef.ANY_ELEMENT)
                        ? element == null ? 0 : build.levelOf(element.id())
                        : build.levelOf(part);
                level = Math.min(level, partLevel);
            }
            if (level >= BranchDef.HYBRID_UNLOCK) {
                levels.put(hybrid.id(), level);
                if (element != null) hybridElements.put(hybrid.id(), element.element());
            }
        }

        Map<AttackType, Integer> attack = new EnumMap<>(AttackType.class);
        attack.put(AttackType.PHYSICAL, s.strength() * 3);
        attack.put(AttackType.SPELL, s.essence() * 3);
        attack.put(AttackType.SOUL, s.sense() * 3);
        attack.put(AttackType.IMPACT, s.body() * 3);
        attack.put(AttackType.CRAFT, s.comprehension() * 3);

        int realm = Realms.realm(build.level());
        int agility = s.agility();
        int ap = 4 + realm + (agility >= 20 ? 1 : 0) + (agility >= 50 ? 1 : 0) + (agility >= 100 ? 1 : 0);
        return new Profile(build, s, realm,
                100 + s.body() * 12,
                50 + s.essence() * 5,
                s.body() * 2,
                s.sense() * 2,
                attack,
                Math.min(0.70, 0.40 + s.strength() * 0.003),
                ap,
                1 + s.sense() / 25,
                levels, hybridElements);
    }

    /** The highest element branch; on a tie, the one matching the root. */
    private static BranchDef bestElement(Build build, Content content) {
        return content.elementBranches().stream()
                .filter(e -> build.levelOf(e.id()) > 0)
                .max(Comparator.<BranchDef>comparingInt(e -> build.levelOf(e.id()))
                        .thenComparing(e -> e.element() == build.root() ? 1 : 0))
                .orElse(null);
    }

    /** Everything wrong with a build; empty when it follows the rules. */
    public static List<String> validate(Build build, Content content) {
        List<String> errors = new ArrayList<>();
        if (build.level() < 1 || build.level() > Realms.MAX_LEVEL) errors.add("Cultivation level must be 1–60");
        int cap = Realms.cap(build.level());
        int spent = 0;
        for (var entry : build.levels().entrySet()) {
            BranchDef b = content.findBranch(entry.getKey());
            int level = entry.getValue();
            if (b == null) {
                errors.add("Unknown branch " + entry.getKey());
                continue;
            }
            if (b.kind() == BranchDef.Kind.HYBRID) {
                errors.add(b.name() + " is a hybrid: its level comes from its branches");
                continue;
            }
            if (level < 0) errors.add(b.name() + " level can't be negative");
            if (level > cap) errors.add(b.name() + " level " + level + " is above the realm cap " + cap);
            if (b.kind() == BranchDef.Kind.BRANCH) {
                int root = build.levelOf(b.root());
                if (level > root) errors.add(b.name() + " level " + level + " is above its root (" + root + ")");
                if (level > 0 && root < BRANCH_UNLOCK) errors.add(b.name() + " needs its root at level " + BRANCH_UNLOCK);
            }
            spent += Math.max(0, level);
        }
        int points = Realms.points(build.level());
        if (spent > points) errors.add("Spends " + spent + " points, but level " + build.level() + " gives " + points);

        Profile profile = compute(build, content);
        for (var fork : build.forks().entrySet()) {
            String key = fork.getKey();
            boolean second = key.endsWith(":2");
            String id = second ? key.substring(0, key.length() - 2) : key;
            BranchDef b = content.findBranch(id);
            if (b == null) {
                errors.add("Fork for unknown branch " + id);
                continue;
            }
            if (!fork.getValue().equals("A") && !fork.getValue().equals("B")) errors.add(b.name() + " fork must be A or B");
            int needed = second ? FORK_2_LEVEL : b.forkLevel();
            if (profile.level(id) < needed) errors.add(b.name() + " fork " + (second ? 2 : 1) + " needs level " + needed);
        }

        if (build.skills().size() > Build.SKILL_SLOTS) errors.add("At most " + Build.SKILL_SLOTS + " skills can be equipped");
        Set<String> seen = new HashSet<>();
        for (String id : build.skills()) {
            if (!seen.add(id)) errors.add("Skill " + id + " is equipped twice");
            SkillDef skill = content.findSkill(id);
            if (skill == null) {
                errors.add("Unknown skill " + id);
                continue;
            }
            if (profile.level(skill.branch()) < skill.level()) {
                errors.add(skill.name() + " needs " + content.branch(skill.branch()).name() + " level " + skill.level());
            }
            if (skill.fork() != null && !skill.fork().equals(build.forks().get(skill.branch()))) {
                errors.add(skill.name() + " needs fork " + skill.fork() + " in " + content.branch(skill.branch()).name());
            }
        }
        return errors;
    }
}
