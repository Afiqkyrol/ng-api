package com.cerouno.mythrift.games.xianxia.battle.sim;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.BattleResult;
import com.cerouno.mythrift.games.xianxia.battle.engine.Controller;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighter;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighters;
import com.cerouno.mythrift.games.xianxia.battle.engine.SkillUse;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Runs every simulation build against every enemy group and every other build of its realm, and writes a Markdown
 * report plus sample fight logs (docs/games/xianxia/05-combat.md, "What the simulation reports").
 */
public final class Simulation {

    public record Settings(int runs, long seed, Path out) {
    }

    private static final int MAX_ROUNDS = 30;
    private static final Set<String> REACTIONS = Set.of("dodge tried", "dodge worked", "block", "counter reaction", "interrupt");

    /** Totals for one action over many fights. */
    private static final class Acc {
        long uses;
        long ap;
        long qi;
        long damage;
    }

    /** Results of one matchup over many fights, from the player side's point of view. */
    private static final class Tally {
        int fights;
        int wins;
        int fled;
        int draws;
        long rounds;
        double hpLeftOnWins;

        void add(BattleResult r, Fighter player) {
            fights++;
            rounds += r.rounds();
            switch (r.outcome()) {
                case PLAYER_WIN -> {
                    wins++;
                    hpLeftOnWins += player.hp() / (double) player.maxHp();
                }
                case PLAYER_FLED, ENEMY_FLED -> fled++;
                case DRAW -> draws++;
                default -> {
                }
            }
        }

        double winRate() {
            return fights == 0 ? 0 : wins / (double) fights;
        }

        double avgRounds() {
            return fights == 0 ? 0 : rounds / (double) fights;
        }

        double hpLeft() {
            return wins == 0 ? 0 : hpLeftOnWins / wins;
        }
    }

    private final Content content;
    private final SimData data;
    private final Settings settings;
    private final Controller ai = new ScoringAi();

    public Simulation(Content content, SimData data, Settings settings) {
        this.content = content;
        this.data = data;
        this.settings = settings;
    }

    /** Runs everything and returns the report path. */
    public Path run() throws IOException {
        Files.createDirectories(settings.out().resolve("logs"));
        StringBuilder md = new StringBuilder();
        md.append("# Xianxia battle simulation\n\n")
                .append("Generated ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append(". ")
                .append(settings.runs()).append(" fights per matchup, seeds ").append(settings.seed()).append("–")
                .append(settings.seed() + settings.runs() - 1).append(", at most ").append(MAX_ROUNDS).append(" rounds.\n\n")
                .append("Both sides are played by the simulation's scoring AI (`ScoringAi`). A skill that looks weak may only be one the AI uses badly: check \"What each build did\" before changing numbers.\n\n");

        for (int realm : data.realms()) {
            List<Build> builds = data.players(realm);
            md.append("## Realm ").append(realm).append(": ").append(Realms.qiName(realm)).append(" / ").append(Realms.bodyName(realm)).append("\n\n");
            md.append("| Build | Cultivation | Branches | Not simulated yet |\n|---|---|---|---|\n");
            for (Build b : builds) {
                Profile p = ProfileCalculator.compute(b, content);
                String branches = String.join(", ", b.levels().entrySet().stream()
                        .filter(e -> !e.getKey().equals(Realms.QI) && !e.getKey().equals(Realms.BODY))
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .map(e -> content.branch(e.getKey()).name() + " " + e.getValue()).toList());
                md.append("| ").append(b.name()).append(" | Qi ").append(b.qi()).append(" · Body ").append(b.body())
                        .append(" (").append(Realms.display(b.qi(), b.body())).append(") | ").append(branches).append(" | ")
                        .append(p.notSimulated().isEmpty() ? "–" : String.join("; ", p.notSimulated())).append(" |\n");
            }
            md.append("\n");

            Map<String, Map<String, Acc>> usage = new LinkedHashMap<>();
            Map<String, Integer> fightsPerBuild = new LinkedHashMap<>();

            // Against enemy groups.
            Map<String, Map<String, Tally>> pve = new LinkedHashMap<>();
            for (Build build : builds) {
                for (SimData.Group group : data.groups()) {
                    Tally tally = new Tally();
                    for (int i = 0; i < settings.runs(); i++) {
                        Battle battle = new Battle(content, new Battle.Options(settings.seed() + i, MAX_ROUNDS, null, false, false));
                        Fighter player = battle.add(Fighters.create(content, build, Fighter.Side.PLAYER), ai);
                        for (Fighter e : data.spawn(content, group, realm)) battle.add(e, ai);
                        BattleResult result = battle.run();
                        tally.add(result, player);
                        collect(usage, build.name(), result, player);
                        fightsPerBuild.merge(build.name(), 1, Integer::sum);
                    }
                    pve.computeIfAbsent(build.name(), k -> new LinkedHashMap<>()).put(group.name(), tally);
                }
            }

            // Duels between builds.
            Map<String, Map<String, Tally>> duels = new LinkedHashMap<>();
            for (Build build : builds) {
                for (Build opponent : builds) {
                    Build rival = opponent.named(opponent.name() + " (rival)");
                    Tally tally = new Tally();
                    for (int i = 0; i < settings.runs(); i++) {
                        Battle battle = new Battle(content, new Battle.Options(settings.seed() + i, MAX_ROUNDS, null, false, false));
                        Fighter player = battle.add(Fighters.create(content, build, Fighter.Side.PLAYER), ai);
                        battle.add(Fighters.create(content, rival, Fighter.Side.ENEMY), ai);
                        BattleResult result = battle.run();
                        tally.add(result, player);
                        collect(usage, build.name(), result, player);
                        fightsPerBuild.merge(build.name(), 1, Integer::sum);
                    }
                    duels.computeIfAbsent(build.name(), k -> new LinkedHashMap<>()).put(opponent.name(), tally);
                }
            }

            writePve(md, builds, pve);
            writeLengths(md, builds, pve);
            writeDuels(md, builds, duels);
            writeUsage(md, builds, usage, fightsPerBuild);
            writeSampleLogs(md, realm, builds);
        }

        Path report = settings.out().resolve("report.md");
        Files.writeString(report, md.toString(), StandardCharsets.UTF_8);
        return report;
    }

    private static void collect(Map<String, Map<String, Acc>> usage, String build, BattleResult result, Fighter player) {
        Map<String, SkillUse> uses = result.usage().get(player);
        if (uses == null) return;
        Map<String, Acc> into = usage.computeIfAbsent(build, k -> new TreeMap<>());
        uses.forEach((action, u) -> {
            Acc acc = into.computeIfAbsent(action, k -> new Acc());
            acc.uses += u.uses();
            acc.ap += u.ap();
            acc.qi += u.qi();
            acc.damage += u.damage();
        });
    }

    // --------------------------------------------------------------- Writing

    private void writePve(StringBuilder md, List<Build> builds, Map<String, Map<String, Tally>> pve) {
        md.append("### Against enemy groups\n\nWin rate · average rounds · HP left on wins.\n\n| Build |");
        data.groups().forEach(g -> md.append(' ').append(g.name()).append(" (").append(g.kind().name().toLowerCase(Locale.ROOT)).append(") |"));
        md.append("\n|---|");
        data.groups().forEach(g -> md.append("---|"));
        md.append('\n');
        for (Build b : builds) {
            md.append("| ").append(b.name()).append(" |");
            for (SimData.Group g : data.groups()) {
                Tally t = pve.get(b.name()).get(g.name());
                md.append(String.format(Locale.ROOT, " %s · %.1f · %s |", pct(t.winRate()), t.avgRounds(), t.wins == 0 ? "–" : pct(t.hpLeft())));
            }
            md.append('\n');
        }
        md.append('\n');
    }

    private void writeLengths(StringBuilder md, List<Build> builds, Map<String, Map<String, Tally>> pve) {
        md.append("### Fight length\n\nTarget from the combat doc: normal 3–6 rounds, elite 6–10, boss 10–15.\n\n| Group | Target | Average | Shortest build | Longest build | |\n|---|---|---|---|---|---|\n");
        for (SimData.Group g : data.groups()) {
            int[] target = switch (g.kind()) {
                case NORMAL -> new int[]{3, 6};
                case ELITE -> new int[]{6, 10};
                case BOSS -> new int[]{10, 15};
            };
            double avg = builds.stream().mapToDouble(b -> pve.get(b.name()).get(g.name()).avgRounds()).average().orElse(0);
            Build shortest = builds.stream().min((a, b) -> Double.compare(pve.get(a.name()).get(g.name()).avgRounds(), pve.get(b.name()).get(g.name()).avgRounds())).orElseThrow();
            Build longest = builds.stream().max((a, b) -> Double.compare(pve.get(a.name()).get(g.name()).avgRounds(), pve.get(b.name()).get(g.name()).avgRounds())).orElseThrow();
            String flag = avg < target[0] ? "too short" : avg > target[1] ? "too long" : "ok";
            md.append(String.format(Locale.ROOT, "| %s | %d–%d | %.1f | %s (%.1f) | %s (%.1f) | %s |%n", g.name(), target[0], target[1], avg,
                    shortest.name(), pve.get(shortest.name()).get(g.name()).avgRounds(),
                    longest.name(), pve.get(longest.name()).get(g.name()).avgRounds(), flag));
        }
        md.append('\n');
    }

    private void writeDuels(StringBuilder md, List<Build> builds, Map<String, Map<String, Tally>> duels) {
        md.append("### Duels\n\nThe row build's win rate against the column build (row acts as the player side). Average over all opponents in the last column.\n\n| Build |");
        builds.forEach(b -> md.append(' ').append(b.name()).append(" |"));
        md.append(" Average |\n|---|");
        builds.forEach(b -> md.append("---|"));
        md.append("---|\n");
        for (Build b : builds) {
            md.append("| ").append(b.name()).append(" |");
            double sum = 0;
            for (Build o : builds) {
                Tally t = duels.get(b.name()).get(o.name());
                sum += t.winRate();
                md.append(' ').append(pct(t.winRate())).append(t.draws > t.fights / 4 ? " (draws " + pct(t.draws / (double) t.fights) + ")" : "").append(" |");
            }
            md.append(' ').append(pct(sum / builds.size())).append(" |\n");
        }
        md.append('\n');
    }

    private void writeUsage(StringBuilder md, List<Build> builds, Map<String, Map<String, Acc>> usage, Map<String, Integer> fights) {
        md.append("### What each build did\n\nPer fight, over all of the build's fights in this realm. Damage includes summons, counters and damage over time it caused.\n\n");
        for (Build b : builds) {
            Map<String, Acc> u = usage.getOrDefault(b.name(), Map.of());
            int n = Math.max(1, fights.getOrDefault(b.name(), 1));
            long totalDamage = u.entrySet().stream().filter(e -> !REACTIONS.contains(e.getKey())).mapToLong(e -> e.getValue().damage).sum();
            md.append("**").append(b.name()).append("**\n\n| Action | Uses | AP | Damage share | Damage per AP | Damage per 100 Qi |\n|---|---|---|---|---|---|\n");
            List<Map.Entry<String, Acc>> rows = new ArrayList<>(u.entrySet().stream().filter(e -> !REACTIONS.contains(e.getKey())).toList());
            rows.sort((x, y) -> Long.compare(y.getValue().damage, x.getValue().damage) != 0
                    ? Long.compare(y.getValue().damage, x.getValue().damage)
                    : Long.compare(y.getValue().uses, x.getValue().uses));
            for (var row : rows) {
                Acc a = row.getValue();
                md.append(String.format(Locale.ROOT, "| %s | %.2f | %.2f | %s | %s | %s |%n", label(row.getKey()), a.uses / (double) n, a.ap / (double) n,
                        totalDamage == 0 ? "–" : pct(a.damage / (double) totalDamage),
                        a.ap == 0 ? "–" : String.format(Locale.ROOT, "%.0f", a.damage / (double) a.ap),
                        a.qi == 0 ? "–" : String.format(Locale.ROOT, "%.0f", a.damage * 100.0 / a.qi)));
            }
            StringBuilder reactions = new StringBuilder();
            for (String r : List.of("dodge tried", "dodge worked", "block", "counter reaction", "interrupt")) {
                Acc a = u.get(r);
                if (a != null) reactions.append(String.format(Locale.ROOT, "%s %.2f, ", r, a.uses / (double) n));
            }
            if (!reactions.isEmpty()) md.append("\nReactions per fight: ").append(reactions, 0, reactions.length() - 2).append(".\n");
            List<String> unused = b.skills().stream().filter(s -> !u.containsKey(s)).map(s -> content.skill(s).name()).toList();
            if (!unused.isEmpty()) md.append("\nNever used: ").append(String.join(", ", unused)).append(".\n");
            md.append('\n');
        }
    }

    private String label(String key) {
        var skill = content.findSkill(key);
        return skill != null ? skill.name() : key.substring(0, 1).toUpperCase(Locale.ROOT) + key.substring(1);
    }

    private void writeSampleLogs(StringBuilder md, int realm, List<Build> builds) throws IOException {
        md.append("### Sample fights\n\n");
        SimData.Group boss = data.groups().stream().filter(g -> g.kind() == SimData.Kind.BOSS).findFirst().orElse(data.groups().getLast());
        for (Build build : List.of(builds.getFirst(), builds.getLast())) {
            Battle battle = new Battle(content, new Battle.Options(settings.seed(), MAX_ROUNDS, null, false, true));
            battle.add(Fighters.create(content, build, Fighter.Side.PLAYER), ai);
            for (Fighter e : data.spawn(content, boss, realm)) battle.add(e, ai);
            BattleResult result = battle.run();
            String file = "realm-" + realm + "-" + slug(build.name()) + "-vs-" + slug(boss.name()) + ".txt";
            Files.write(settings.out().resolve("logs").resolve(file), result.log(), StandardCharsets.UTF_8);
            md.append("- `logs/").append(file).append("`: ").append(build.name()).append(" vs ").append(boss.name())
                    .append(", ").append(result.outcome()).append(" in ").append(result.rounds()).append(" rounds\n");
        }
        md.append('\n');
    }

    private static String slug(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }

    private static String pct(double fraction) {
        return String.format(Locale.ROOT, "%.0f%%", fraction * 100);
    }
}
