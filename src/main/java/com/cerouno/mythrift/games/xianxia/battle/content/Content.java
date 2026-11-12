package com.cerouno.mythrift.games.xianxia.battle.content;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Branch and skill data, read from {@code src/main/resources/games/xianxia/*.json}. During balancing the numbers live
 * in these files; they move to the database once they settle.
 */
public final class Content {

    private static final String BASE = "/games/xianxia/";

    private final Map<String, BranchDef> branches = new LinkedHashMap<>();
    private final Map<String, SkillDef> skills = new LinkedHashMap<>();
    private final Map<String, List<Reward>> rewards = new LinkedHashMap<>();
    private final SkillPatcher patcher;

    private Content(JsonMapper mapper, List<BranchDef> branches, List<SkillDef> skills, Map<String, List<Reward>> rewards) {
        this.patcher = new SkillPatcher(mapper);
        branches.forEach(b -> this.branches.put(b.id(), b));
        skills.forEach(s -> this.skills.put(s.id(), s));
        rewards.forEach((branch, list) -> this.rewards.put(branch, list.stream()
                .sorted(java.util.Comparator.comparingInt(Reward::level)).toList()));
        validate();
    }

    public static Content load() {
        JsonMapper mapper = mapper();
        return new Content(mapper, read(mapper, "branches.json", new TypeReference<>() {
        }), read(mapper, "skills.json", new TypeReference<>() {
        }), read(mapper, "rewards.json", new TypeReference<>() {
        }));
    }

    /** Unknown fields are typos and fail; missing numbers and flags mean 0 / false, which keeps the files short. */
    public static JsonMapper mapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .build();
    }

    /** Reads a JSON file under {@code /games/xianxia/}. */
    public static <T> T read(JsonMapper mapper, String file, TypeReference<T> type) {
        try (InputStream in = Content.class.getResourceAsStream(BASE + file)) {
            if (in == null) throw new IllegalStateException("Missing content file " + BASE + file);
            return mapper.readValue(in, type);
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read " + BASE + file, e);
        }
    }

    private void validate() {
        List<String> errors = new ArrayList<>();
        for (BranchDef b : branches.values()) {
            if (b.kind() == BranchDef.Kind.BRANCH && !branches.containsKey(b.root())) errors.add(b.id() + ": unknown root " + b.root());
            if (b.kind() != BranchDef.Kind.HYBRID && b.attack() == null && b.kind() == BranchDef.Kind.BRANCH) errors.add(b.id() + ": no attack type");
            for (String part : b.parts()) {
                if (!part.equals(BranchDef.ANY_ELEMENT) && !branches.containsKey(part)) errors.add(b.id() + ": unknown part " + part);
            }
        }
        for (SkillDef s : skills.values()) {
            if (!branches.containsKey(s.branch())) errors.add(s.id() + ": unknown branch " + s.branch());
            if (s.effects().isEmpty()) errors.add(s.id() + ": no effects");
            if (s.name() == null || s.type() == null) errors.add(s.id() + ": missing name or type");
        }
        for (var entry : rewards.entrySet()) {
            if (!branches.containsKey(entry.getKey())) {
                errors.add("rewards: unknown branch " + entry.getKey());
                continue;
            }
            for (Reward r : entry.getValue()) {
                for (Reward.Upgrade u : r.upgrades()) {
                    SkillDef s = skills.get(u.skill());
                    if (s == null) {
                        errors.add(entry.getKey() + " Lv " + r.level() + ": unknown skill " + u.skill());
                        continue;
                    }
                    try {
                        patcher.apply(s, List.of(u));
                    } catch (RuntimeException e) {
                        errors.add(entry.getKey() + " Lv " + r.level() + " (" + u.skill() + "): " + e.getMessage());
                    }
                }
                for (Passive p : r.passives()) {
                    if (p.kind() == null) errors.add(entry.getKey() + " Lv " + r.level() + ": passive without a kind");
                }
            }
        }
        if (!errors.isEmpty()) throw new IllegalStateException("Invalid xianxia content:\n" + String.join("\n", errors));
    }

    public BranchDef branch(String id) {
        BranchDef b = branches.get(id);
        if (b == null) throw new IllegalArgumentException("Unknown branch " + id);
        return b;
    }

    public BranchDef findBranch(String id) {
        return branches.get(id);
    }

    public SkillDef skill(String id) {
        SkillDef s = skills.get(id);
        if (s == null) throw new IllegalArgumentException("Unknown skill " + id);
        return s;
    }

    public SkillDef findSkill(String id) {
        return skills.get(id);
    }

    /** The rewards of a branch, by level. */
    public List<Reward> rewards(String branch) {
        return rewards.getOrDefault(branch, List.of());
    }

    /** A skill with these upgrades applied. */
    public SkillDef upgraded(SkillDef skill, List<Reward.Upgrade> upgrades) {
        return patcher.apply(skill, upgrades);
    }

    /** Which root a branch grows from: its own id for a root, null for a hybrid. */
    public String side(String branchId) {
        BranchDef b = branch(branchId);
        return switch (b.kind()) {
            case ROOT -> b.id();
            case BRANCH -> b.root();
            case HYBRID -> null;
        };
    }

    public List<BranchDef> branches() {
        return List.copyOf(branches.values());
    }

    public List<SkillDef> skills() {
        return List.copyOf(skills.values());
    }

    public List<BranchDef> hybrids() {
        return branches.values().stream().filter(b -> b.kind() == BranchDef.Kind.HYBRID).toList();
    }

    public List<BranchDef> elementBranches() {
        return branches.values().stream().filter(b -> b.kind() == BranchDef.Kind.BRANCH && b.element() != null).toList();
    }

    /** The attack value a part of a hybrid uses: an element part attacks with Spell. */
    public AttackType partAttack(String part) {
        return part.equals(BranchDef.ANY_ELEMENT) ? AttackType.SPELL : branch(part).attack();
    }

    /** Whether a skill belongs to a branch, or to a hybrid that contains it (e.g. Blood Sword is in the Sword family). */
    public boolean inFamily(SkillDef skill, String branchId) {
        if (skill.branch().equals(branchId)) return true;
        BranchDef b = branch(skill.branch());
        return b.kind() == BranchDef.Kind.HYBRID && b.parts().contains(branchId);
    }
}
