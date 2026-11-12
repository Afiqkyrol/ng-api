package com.cerouno.mythrift.games.xianxia.battle.sim;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighter;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighters;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * The simulation's test content: player builds and enemy groups, from {@code games/xianxia/sim/}. Enemy groups are
 * defined once; each member is the enemy build with that name in the realm being simulated.
 */
public final class SimData {

    public enum Kind { NORMAL, ELITE, BOSS }

    public record Member(String build, int count, double hpMultiplier, boolean boss) {
        public Member {
            if (count <= 0) count = 1;
            if (hpMultiplier <= 0) hpMultiplier = 1;
        }
    }

    public record Group(String name, Kind kind, List<Member> members) {
    }

    record EnemyFile(List<Build> builds, List<Group> groups) {
    }

    private final List<Build> players;
    private final List<Build> enemies;
    private final List<Group> groups;

    private SimData(List<Build> players, List<Build> enemies, List<Group> groups) {
        this.players = players;
        this.enemies = enemies;
        this.groups = groups;
    }

    public static SimData load() {
        JsonMapper mapper = Content.mapper();
        List<Build> players = Content.read(mapper, "sim/builds.json", new TypeReference<>() {
        });
        EnemyFile enemies = Content.read(mapper, "sim/enemies.json", new TypeReference<>() {
        });
        return new SimData(players, enemies.builds(), enemies.groups());
    }

    public List<Integer> realms() {
        return players.stream().map(b -> Realms.realm(b.level())).distinct().sorted().toList();
    }

    public List<Build> players(int realm) {
        return players.stream().filter(b -> Realms.realm(b.level()) == realm).toList();
    }

    public List<Group> groups() {
        return groups;
    }

    /** Fresh fighters for a group in a realm, numbered when a build appears more than once. */
    public List<Fighter> spawn(Content content, Group group, int realm) {
        List<Fighter> out = new ArrayList<>();
        int total = group.members().stream().mapToInt(Member::count).sum();
        for (Member m : group.members()) {
            Build build = enemies.stream()
                    .filter(b -> b.name().equals(m.build()) && Realms.realm(b.level()) == realm)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No enemy build " + m.build() + " in realm " + realm));
            for (int i = 0; i < m.count(); i++) {
                String name = total > 1 && m.count() > 1 ? build.name() + " " + (i + 1) : build.name();
                Build named = new Build(name, build.level(), build.root(), build.levels(), build.forks(), build.skills());
                Fighter f = Fighters.create(content, named, Fighter.Side.ENEMY);
                f.scaleHp(m.hpMultiplier());
                f.setBoss(m.boss());
                out.add(f);
            }
        }
        return out;
    }
}
