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
    /** Damage dealt and taken per turn in a build's duels. */
    private static final class Power {
        double dealt;
        double taken;
        long ownTurns;
        long enemyTurns;
        double effectiveHp;
        int fights;
        int draws;

        void add(BattleResult r, Fighter player, Fighter enemy) {
            fights++;
            if (r.outcome() == Battle.Outcome.DRAW) draws++;
            dealt += damage(r, player);
            // A summoner's summons are part of what it stands on: hits they take count as taken and their HP as its own
            // (otherwise what they soak vanished, and summoners came out at twice their duel results).
            double hits = player.damageTaken() - player.healed();
            double pool = player.maxHp() + player.barrierMax();
            for (Fighter s : r.fighters()) {
                if (!s.isSummon() || s.owner() != player) continue;
                hits += s.damageTaken() - s.healed();
                pool += s.maxHp();
            }
            taken += Math.max(0, hits);
            ownTurns += player.turns();
            enemyTurns += enemy.turns();
            effectiveHp += pool;
        }

        private static double damage(BattleResult r, Fighter f) {
            Map<String, SkillUse> uses = r.usage().get(f);
            return uses == null ? 0 : uses.values().stream().mapToDouble(SkillUse::damage).sum();
        }

        double damagePerTurn() {
            return ownTurns == 0 ? 0 : dealt / ownTurns;
        }

        double takenPerTurn() {
            return enemyTurns == 0 ? 0 : taken / enemyTurns;
        }

        double effectiveHp() {
            return fights == 0 ? 0 : effectiveHp / fights;
        }

        /** Capped at the fight's round limit: surviving longer than a fight lasts is worth no more. */
        double turnsToFall() {
            return takenPerTurn() <= 0 ? MAX_ROUNDS : Math.min(MAX_ROUNDS, effectiveHp() / takenPerTurn());
        }
    }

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
            // Elites and bosses are party fights (05-combat.md): they're also fought beside two companions
            List<Build> party = companions(builds);
            for (Build build : builds) {
                for (Column col : columns()) {
                    Tally tally = new Tally();
                    for (int i = 0; i < settings.runs(); i++) {
                        Battle battle = new Battle(content, new Battle.Options(settings.seed() + i, MAX_ROUNDS, null, false, false));
                        Fighter player = battle.add(Fighters.create(content, build, Fighter.Side.PLAYER), ai);
                        if (col.party()) for (Build c : party) battle.add(Fighters.create(content, c, Fighter.Side.PLAYER), ai);
                        for (Fighter e : data.spawn(content, col.group(), realm)) battle.add(e, ai);
                        BattleResult result = battle.run();
                        tally.add(result, player);
                        // What each build did: its own fights only, so a companion's share doesn't blur it
                        if (!col.party()) {
                            collect(usage, build.name(), result, player);
                            fightsPerBuild.merge(build.name(), 1, Integer::sum);
                        }
                    }
                    pve.computeIfAbsent(build.name(), k -> new LinkedHashMap<>()).put(col.name(), tally);
                }
            }

            // Duels between builds.
            Map<String, Map<String, Tally>> duels = new LinkedHashMap<>();
            Map<String, Power> power = new LinkedHashMap<>();
            for (Build build : builds) {
                for (Build opponent : builds) {
                    Build rival = opponent.named(opponent.name() + " (rival)");
                    Tally tally = new Tally();
                    for (int i = 0; i < settings.runs(); i++) {
                        Battle battle = new Battle(content, new Battle.Options(settings.seed() + i, MAX_ROUNDS, null, false, false));
                        Fighter player = battle.add(Fighters.create(content, build, Fighter.Side.PLAYER), ai);
                        Fighter enemy = battle.add(Fighters.create(content, rival, Fighter.Side.ENEMY), ai);
                        BattleResult result = battle.run();
                        tally.add(result, player);
                        power.computeIfAbsent(build.name(), k -> new Power()).add(result, player, enemy);
                        collect(usage, build.name(), result, player);
                        fightsPerBuild.merge(build.name(), 1, Integer::sum);
                    }
                    duels.computeIfAbsent(build.name(), k -> new LinkedHashMap<>()).put(opponent.name(), tally);
                }
            }

            writePve(md, builds, pve);
            writeLengths(md, builds, pve);
            writeDuels(md, builds, duels);
            writePower(md, builds, power);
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

    /** A column of the group tables: a group fought alone, or (elites and bosses) beside two companions. */
    private record Column(String name, SimData.Group group, boolean party) {
    }

    private List<Column> columns() {
        List<Column> out = new ArrayList<>();
        for (SimData.Group g : data.groups()) {
            out.add(new Column(g.name(), g, false));
            if (g.kind() != SimData.Kind.NORMAL) out.add(new Column(g.name() + " + 2 companions", g, true));
        }
        return out;
    }

    /** Levels below the player a companion usually stands (15-npcs.md: 1–3 layers below). */
    static final int COMPANION_GAP = 2;

    /**
     * Two companions for the realm's party fights, a tank and a damage dealer: the realm's Iron Body and Fire Mage
     * builds, {@link #COMPANION_GAP} layers lower, without the skills those layers don't reach yet.
     */
    private List<Build> companions(List<Build> builds) {
        List<Build> out = new ArrayList<>();
        for (String name : List.of("Iron Body", "Fire Mage")) {
            Build b = builds.stream().filter(x -> x.name().equals(name)).findFirst().orElse(null);
            if (b == null) continue;
            Map<String, Integer> levels = new LinkedHashMap<>();
            b.levels().forEach((k, v) -> levels.put(k, Math.max(1, v - COMPANION_GAP)));
            List<String> skills = b.skills().stream().filter(id -> {
                var s = content.skill(id);
                return s.level() <= levels.getOrDefault(s.branch(), 0);
            }).toList();
            out.add(new Build("Companion " + name, b.root(), levels, b.forks(), b.focus(), skills));
        }
        return out;
    }

    private void writePve(StringBuilder md, List<Build> builds, Map<String, Map<String, Tally>> pve) {
        md.append("### Against enemy groups\n\nWin rate · average rounds · HP left on wins. Elites and bosses are party fights: their \"+ 2 companions\" column adds an Iron Body and a Fire Mage ")
                .append(COMPANION_GAP).append(" layers below the build (a win counts when the side wins, even if the build fell).\n\n| Build |");
        List<Column> columns = columns();
        columns.forEach(c -> md.append(' ').append(c.name()).append(" (").append(c.group().kind().name().toLowerCase(Locale.ROOT)).append(") |"));
        md.append("\n|---|");
        columns.forEach(c -> md.append("---|"));
        md.append('\n');
        for (Build b : builds) {
            md.append("| ").append(b.name()).append(" |");
            for (Column c : columns) {
                Tally t = pve.get(b.name()).get(c.name());
                md.append(String.format(Locale.ROOT, " %s · %.1f · %s |", pct(t.winRate()), t.avgRounds(), t.wins == 0 ? "–" : pct(t.hpLeft())));
            }
            md.append('\n');
        }
        md.append('\n');
    }

    private void writeLengths(StringBuilder md, List<Build> builds, Map<String, Map<String, Tally>> pve) {
        md.append("### Fight length\n\nTarget from the combat doc: normal 3–6 rounds, elite 6–10, boss 10–15 (elites and bosses with companions). Average win rate over all builds.\n\n| Group | Target | Average | Win rate | Shortest build | Longest build | |\n|---|---|---|---|---|---|---|\n");
        for (Column c : columns()) {
            String g = c.name();
            int[] target = switch (c.group().kind()) {
                case NORMAL -> new int[]{3, 6};
                case ELITE -> new int[]{6, 10};
                case BOSS -> new int[]{10, 15};
            };
            double avg = builds.stream().mapToDouble(b -> pve.get(b.name()).get(g).avgRounds()).average().orElse(0);
            double wins = builds.stream().mapToDouble(b -> pve.get(b.name()).get(g).winRate()).average().orElse(0);
            Build shortest = builds.stream().min((a, b) -> Double.compare(pve.get(a.name()).get(g).avgRounds(), pve.get(b.name()).get(g).avgRounds())).orElseThrow();
            Build longest = builds.stream().max((a, b) -> Double.compare(pve.get(a.name()).get(g).avgRounds(), pve.get(b.name()).get(g).avgRounds())).orElseThrow();
            String flag = avg < target[0] ? "too short" : avg > target[1] ? "too long" : "ok";
            md.append(String.format(Locale.ROOT, "| %s | %d–%d | %.1f | %s | %s (%.1f) | %s (%.1f) | %s |%n", g, target[0], target[1], avg, pct(wins),
                    shortest.name(), pve.get(shortest.name()).get(g).avgRounds(),
                    longest.name(), pve.get(longest.name()).get(g).avgRounds(), flag));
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

    private void writePower(StringBuilder md, List<Build> builds, Map<String, Power> power) {
        md.append("### Power (from duels)\n\n")
                .append("Win rates in mirror-like duels are close to all-or-nothing, so this compares builds by what they do per turn. ")
                .append("**Damage per turn**: damage the build deals per turn of its own (summons, counters and damage over time included). ")
                .append("**Taken per enemy turn**: damage that reaches the build and its summons per opponent turn, minus their healing and Protective Qi regeneration. ")
                .append("**Turns to fall**: effective HP (HP + Protective Qi + the HP of every summon it raised) ÷ damage taken per enemy turn, at most the 30-round fight limit. ")
                .append("**Power index**: damage per turn × turns to fall, against the realm's geometric mean (1.00 = typical; 2.00 = twice as strong). ")
                .append("The crafting arts (Alchemy, Artifact Refining, Talisman, Formation) are measured against the mean but left out of it: ")
                .append("their strength is what they make (01-paths-and-branches.md), and their low fight power lifted every other index.\n\n")
                .append("| Build | Damage per turn | Effective HP | Taken per enemy turn | Turns to fall | Power index | Draws |\n|---|---|---|---|---|---|---|\n");
        // Geometric means, so one extreme build (a tank that heals almost everything) doesn't move every other index.
        List<Build> fighting = builds.stream().filter(b -> !crafting(b)).toList();
        double avgDamage = geometricMean(fighting.stream().mapToDouble(b -> power.get(b.name()).damagePerTurn()).toArray());
        double avgTurns = geometricMean(fighting.stream().mapToDouble(b -> power.get(b.name()).turnsToFall()).toArray());
        for (Build b : builds) {
            Power p = power.get(b.name());
            double index = (p.damagePerTurn() / avgDamage) * (p.turnsToFall() / avgTurns);
            md.append("| ").append(b.name()).append(" | ").append(big(p.damagePerTurn())).append(" | ").append(big(p.effectiveHp()))
                    .append(" | ").append(big(p.takenPerTurn())).append(" | ").append(String.format(Locale.ROOT, "%.1f", p.turnsToFall()))
                    .append(" | ").append(String.format(Locale.ROOT, "%.2f", index)).append(" | ")
                    .append(pct(p.draws / (double) Math.max(1, p.fights))).append(" |\n");
        }
        md.append('\n');
    }

    /** The crafting arts: a crafter's strength comes from what they make. */
    static final java.util.Set<String> CRAFTING = java.util.Set.of("alchemy", "artifact", "talisman", "formation");

    /** Whether a build's highest art (its roots aside) is a crafting art. */
    static boolean crafting(Build b) {
        return b.levels().entrySet().stream()
                .filter(e -> !e.getKey().equals("qi_refining") && !e.getKey().equals("body_refining"))
                .max(Map.Entry.comparingByValue())
                .map(e -> CRAFTING.contains(e.getKey())).orElse(false);
    }

    private static double geometricMean(double[] values) {
        if (values.length == 0) return 1;
        double logs = 0;
        for (double v : values) logs += Math.log(Math.max(1e-9, v));
        return Math.exp(logs / values.length);
    }

    /** Short number: 1234 → 1.2k, 1234567 → 1.2M. */
    static String big(double n) {
        if (n >= 1e6) return String.format(Locale.ROOT, "%.1fM", n / 1e6);
        if (n >= 1e4) return String.format(Locale.ROOT, "%.0fk", n / 1e3);
        if (n >= 1e3) return String.format(Locale.ROOT, "%.1fk", n / 1e3);
        return String.format(Locale.ROOT, "%.0f", n);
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
