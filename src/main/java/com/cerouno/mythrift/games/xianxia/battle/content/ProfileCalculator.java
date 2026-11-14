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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns a build into stats and combat values, and checks the build follows the rules. */
public final class ProfileCalculator {

    /** Root skills that don't use a slot: unlocked by a root level (roots/body-refining.md, Dharma Body). */
    private static final Map<String, Integer> ROOT_SKILLS = Map.of("dharma_avatar", 31);
    /** HP = HP_BASE + Physique × HP_PER_PHYSIQUE, × Body Refining's bonus (02-stats.md). */
    public static final int HP_BASE = Integer.getInteger("xianxia.hpBase", 200);
    public static final int HP_PER_PHYSIQUE = Integer.getInteger("xianxia.hpPerPhysique", 40);
    /**
     * Realm toughness: HP and protective Qi × (1 + this × (highest realm − 1)), so ×1 in realm 1 and ×2.25 in realm 6. Damage
     * grows faster than HP across the realms (more AP, stronger skills, stacked bonuses); without it a realm-6 fight was
     * over in about 2 rounds (02-stats.md).
     */
    public static final double REALM_TOUGHNESS = Double.parseDouble(System.getProperty("xianxia.realmToughness", "0.25"));

    /** The realm toughness multiplier for a highest realm. */
    public static double toughness(int highestRealm) {
        return 1 + REALM_TOUGHNESS * Math.max(0, highestRealm - 1);
    }
    /** Protective Qi = (Essence + Divine Sense) × BARRIER_PER_ESSENCE, × Qi Refining's max-Qi bonus; only with Qi Refining 1+. */
    public static final int BARRIER_PER_ESSENCE = Integer.getInteger("xianxia.barrierPerEssence", 35);
    private static final List<Stat> DEFAULT_FOCUS = List.of(Stat.PHYSIQUE, Stat.ESSENCE, Stat.DIVINE_SENSE, Stat.AGILITY);

    private ProfileCalculator() {
    }

    public static Profile compute(Build build, Content content) {
        return compute(build, content, java.util.function.UnaryOperator.identity());
    }

    /**
     * As {@link #compute(Build, Content)}, with the six stats adjusted before anything is derived from them: a
     * character's bonus stats from its origin and events, and an injury's penalty (06-progression.md).
     */
    public static Profile compute(Build build, Content content, java.util.function.UnaryOperator<Stats> adjust) {
        return compute(build, content, adjust, null);
    }

    /**
     * As above; with {@code placed}, the free stat points are the ones the player placed by hand (stat → points
     * bought) instead of following the focus, and any not yet placed add nothing.
     */
    public static Profile compute(Build build, Content content, java.util.function.UnaryOperator<Stats> adjust,
                                  Map<Stat, Integer> placed) {
        return compute(build, content, adjust, placed, List.of());
    }

    /** As above, with passives from outside the branches added to theirs: gear bonuses (09-items-and-equipment.md). */
    public static Profile compute(Build build, Content content, java.util.function.UnaryOperator<Stats> adjust,
                                  Map<Stat, Integer> placed, List<Passive> extra) {
        int qi = build.qi();
        int body = build.body();

        double[] acc = new double[Stat.values().length];
        java.util.Arrays.fill(acc, 5);
        double free = rootPoints(build, content, acc);
        if (placed != null) {
            placed.forEach((stat, n) -> {
                if (stat.buyable() && n != null && n > 0) acc[stat.ordinal()] += n;
            });
        } else {
            spendFreePoints(acc, free, build.focus());
        }
        Stats s = new Stats((int) Math.round(acc[0]), (int) Math.round(acc[1]), (int) Math.round(acc[2]),
                (int) Math.round(acc[3]), (int) Math.round(acc[4]), (int) Math.round(acc[5]));
        return derive(build, content, adjust.apply(s), qi, body, extra);
    }

    /** The free stat points a build's root layers give in all (before any are spent). */
    public static double freePoints(Build build, Content content) {
        return rootPoints(build, content, new double[Stat.values().length]);
    }

    /** What a free point split by the focus gives each stat, before rounding (to start placing by hand from it). */
    public static Map<Stat, Double> focusSplit(double points, Map<Stat, Integer> focus) {
        double[] acc = new double[Stat.values().length];
        spendFreePoints(acc, points, focus);
        Map<Stat, Double> out = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) if (acc[stat.ordinal()] > 0) out.put(stat, acc[stat.ordinal()]);
        return out;
    }

    /**
     * Adds what the root layers give to {@code acc}: every root layer gives growing points; 3/7 are free (spent by
     * focus or by hand), 4/7 follow that root's branch splits weighted by branch level (02-stats.md v0.4). Dao Heart
     * also comes from major breakthroughs. Returns the free points.
     */
    private static double rootPoints(Build build, Content content, double[] acc) {
        double free = 0;
        for (String root : List.of(Realms.QI, Realms.BODY)) {
            int level = build.levelOf(root);
            double points = Realms.totalStatPoints(level);
            List<Map.Entry<String, Integer>> branches = build.levels().entrySet().stream()
                    .filter(e -> e.getValue() > 0 && content.branch(e.getKey()).kind() == BranchDef.Kind.BRANCH
                            && root.equals(content.branch(e.getKey()).root()))
                    .toList();
            int weight = branches.stream().mapToInt(Map.Entry::getValue).sum();
            if (weight == 0) {
                free += points;
            } else {
                free += points * 3 / 7;
                double pool = points * 4 / 7;
                for (var e : branches) {
                    double share = pool * e.getValue() / weight;
                    content.branch(e.getKey()).gains().forEach((stat, gain) -> acc[stat.ordinal()] += share * gain / 4.0);
                }
            }
            acc[Stat.DAO_HEART.ordinal()] += Realms.breakthroughDaoHeart(level);
        }
        return free;
    }

    /** Everything that follows from the six stats: levels, skills, combat values. */
    private static Profile derive(Build build, Content content, Stats s, int qi, int body, List<Passive> extra) {

        // Hybrid levels.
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

        // Branch rewards: passives and skill upgrades.
        List<Passive> passives = new ArrayList<>();
        Map<String, List<Reward.Upgrade>> upgrades = new LinkedHashMap<>();
        List<String> notSimulated = new ArrayList<>();
        for (var entry : levels.entrySet()) {
            String id = entry.getKey();
            for (Reward r : content.rewards(id)) {
                if (!r.appliesTo(entry.getValue(), build.forks().get(id), build.forks().get(id + ":2"))) continue;
                if (!r.sim()) {
                    notSimulated.add(content.branch(id).name() + " Lv " + r.level() + ": " + r.name());
                    continue;
                }
                passives.addAll(r.passives());
                for (Reward.Upgrade u : r.upgrades()) upgrades.computeIfAbsent(u.skill(), k -> new ArrayList<>()).add(u);
            }
        }
        if (extra != null) {
            passives.addAll(extra);
            // Artifact Fork 2 B-A (Treasure Soul): your weapon's and armour's bonuses count double in combat
            if (levels.getOrDefault("artifact", 0) >= BranchDef.FORK_2 && "B".equals(build.forks().get("artifact"))
                    && "A".equals(build.forks().get("artifact:2"))) passives.addAll(extra);
        }
        List<SkillDef> skills = new ArrayList<>();
        for (String id : build.skills()) {
            SkillDef skill = content.skill(id);
            skills.add(content.upgraded(skill, upgrades.getOrDefault(id, List.of())));
        }
        ROOT_SKILLS.forEach((id, level) -> {
            SkillDef skill = content.findSkill(id);
            if (skill != null && build.levelOf(skill.branch()) >= level) skills.add(skill);
        });

        int phys = s.physique();
        int ess = s.essence();
        int ds = s.divineSense();
        Map<AttackType, Integer> attack = new EnumMap<>(AttackType.class);
        attack.put(AttackType.PHYSICAL, (int) Math.round(phys * 2.5));
        attack.put(AttackType.SWORD_QI, (int) Math.round((phys + ess) * 1.5));
        attack.put(AttackType.SPELL, ess * 3);
        attack.put(AttackType.SOUL, ds * 3);
        attack.put(AttackType.IMPACT, (int) Math.round(phys * 2.5));
        attack.put(AttackType.CRAFT, s.comprehension() * 3);
        // Arts whose stat gains don't feed their own attack: another stat adds to it (02-stats.md).
        for (Passive p : passives) {
            int from = p.kind() == Passive.Kind.AGILE_ATTACK ? s.agility() : p.kind() == Passive.Kind.SENSE_ATTACK ? ds : -1;
            if (from < 0) continue;
            AttackType type = p.attack() != null ? p.attack()
                    : p.kind() == Passive.Kind.AGILE_ATTACK ? AttackType.PHYSICAL : AttackType.SPELL;
            attack.merge(type, (int) Math.round(from * p.value()), Integer::sum);
        }

        // Root modifiers per layer and breakthrough rewards (roots/qi-refining.md, roots/body-refining.md).
        double hpPct = 0.01 * body + (body >= 51 ? 0.10 : 0) + sum(passives, Passive.Kind.MAX_HP_PCT);
        double qiPct = 0.01 * qi + (qi >= 21 ? 0.10 : 0) + (qi >= 51 ? 0.10 : 0);
        double physDefPct = 0.005 * body + (body >= 41 ? 0.05 : 0) + sum(passives, Passive.Kind.PHYS_DEF_PCT);
        double spellDefPct = 0.005 * qi + (qi >= 41 ? 0.05 : 0);

        // Shares of the six stats replace raw-stat percentages, so they work at every realm (02-stats.md v0.4).
        double total = Math.max(1, phys + ess + ds + s.agility() + s.comprehension() + s.daoHeart());
        double physShare = phys / total;
        double dsShare = ds / total;
        double agiShare = s.agility() / total;
        int highest = build.highestRealm();
        int ap = 4 + highest + (agiShare >= 0.10 ? 1 : 0) + (agiShare >= 0.25 ? 1 : 0) + (agiShare >= 0.40 ? 1 : 0);
        int maxQi = (int) Math.round((50 + ess * 5) * (1 + qiPct));
        double tough = toughness(highest);
        return new Profile(build, s, Realms.realm(qi), Realms.realm(body), highest,
                (int) Math.round((HP_BASE + phys * HP_PER_PHYSIQUE) * (1 + hpPct) * tough),
                maxQi,
                qi >= 1 ? (int) Math.round((ess + ds) * BARRIER_PER_ESSENCE * (1 + qiPct) * tough) : 0,
                (int) Math.round((phys * 2 + (body >= 1 ? 5 : 0)) * (1 + physDefPct)),
                (int) Math.round((ds * 1.5 + ess * 0.5 + phys * (0.5 + sum(passives, Passive.Kind.SPELL_DEF_PHYSIQUE))) * (1 + spellDefPct)),
                (int) Math.round((ds * 2 + s.daoHeart()) * (1 + (qi >= 31 ? 0.05 : 0))),
                attack,
                Math.min(0.70, 0.40 + 0.60 * physShare + (body >= 11 ? 0.05 : 0) + sum(passives, Passive.Kind.BLOCK)),
                ap,
                1 + (int) Math.floor(dsShare * 5) + (int) sum(passives, Passive.Kind.SUMMON_CAP),
                0.05 + 0.50 * s.comprehension() / total,
                0.50 * dsShare + 0.0025 * body,
                0.005 * body + (body >= 21 ? 0.05 : 0),
                0.10 + 0.001 * qi + (qi >= 21 ? 0.01 : 0),
                0.001 * body + (body >= 41 ? 0.01 : 0) + sum(passives, Passive.Kind.REGEN),
                (body >= 21 ? 0.05 : 0) + sum(passives, Passive.Kind.HEALING),
                1 - 0.0025 * qi,
                0.005 * qi + (qi >= 51 ? 0.05 : 0),
                0.005 * body + (body >= 51 ? 0.05 : 0),
                levels, hybridElements, List.copyOf(passives), List.copyOf(skills), List.copyOf(notSimulated));
    }

    private static double sum(List<Passive> passives, Passive.Kind kind) {
        return passives.stream().filter(p -> p.kind() == kind).mapToDouble(Passive::value).sum();
    }

    /** Splits free points by the focus weights; Comprehension costs 2 points per point. */
    static void spendFreePoints(double[] stats, double points, Map<Stat, Integer> focus) {
        Map<Stat, Integer> weights = new EnumMap<>(Stat.class);
        focus.forEach((stat, w) -> {
            if (stat.buyable() && w > 0) weights.put(stat, w);
        });
        if (weights.isEmpty()) DEFAULT_FOCUS.forEach(stat -> weights.put(stat, 1));
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        weights.forEach((stat, w) -> stats[stat.ordinal()] += points * w / total / stat.cost());
    }

    /** The highest element branch; on a tie, the one matching the spiritual root. */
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
        if (build.qi() <= 0 && build.body() <= 0) errors.add("Needs at least one cultivation base above 0");
        Map<String, Integer> spent = new HashMap<>();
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
            if (level < 0 || level > Realms.MAX_LEVEL) errors.add(b.name() + " level must be 0–60");
            if (b.kind() == BranchDef.Kind.BRANCH) {
                int root = build.levelOf(b.root());
                if (level > root) errors.add(b.name() + " level " + level + " is above its root (" + root + ")");
                spent.merge(b.root(), Math.max(0, level), Integer::sum);
            }
        }
        for (String root : List.of(Realms.QI, Realms.BODY)) {
            int points = Realms.branchPoints(build.levelOf(root));
            int used = spent.getOrDefault(root, 0);
            if (used > points) {
                errors.add("Spends " + used + " " + content.branch(root).name() + " branch points, but level "
                        + build.levelOf(root) + " gives " + points);
            }
        }
        build.focus().forEach((stat, w) -> {
            if (!stat.buyable()) errors.add(stat + " can't be bought with free stat points");
            if (w < 0) errors.add("Focus weights can't be negative");
        });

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
            int needed = second ? BranchDef.FORK_2 : b.forkLevel();
            if (profile.level(id) < needed) errors.add(b.name() + " fork " + (second ? 2 : 1) + " needs level " + needed);
        }

        int slots = Realms.skillSlots(build.highestRealm());
        if (build.skills().size() > slots) errors.add("At most " + slots + " skills can be equipped in realm " + build.highestRealm());
        Set<String> seen = new HashSet<>();
        for (String id : build.skills()) {
            if (!seen.add(id)) errors.add("Skill " + id + " is equipped twice");
            SkillDef skill = content.findSkill(id);
            if (skill == null) {
                errors.add("Unknown skill " + id);
                continue;
            }
            if (ROOT_SKILLS.containsKey(id)) errors.add(skill.name() + " is a root skill: it doesn't use a slot");
            if (profile.level(skill.branch()) < skill.level()) {
                errors.add(skill.name() + " needs " + content.branch(skill.branch()).name() + " level " + skill.level());
            }
            if (!skill.forkAllows(build.forks())) {
                errors.add(skill.name() + " needs fork " + skill.fork() + " in " + content.branch(skill.branch()).name());
            }
        }
        return errors;
    }
}
