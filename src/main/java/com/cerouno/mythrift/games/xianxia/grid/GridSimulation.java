package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.grid.legacy.content.Content;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The headless grid simulator (prototype/grid-combat.md): the AI plays both sides of many practice fights, for each build
 * against each encounter, alone and beside two companions, on random boards. The report gives win rates, fight
 * lengths, HP left, which skills the builds used, and how often each board rule fired. Balance targets stay those of
 * 05-combat.md: a normal fight wins most of the time in 3–6 rounds.
 */
public final class GridSimulation {

    /**
     * A build to test. Every build has both roots at the chosen level, so they have the same stat points and only their arts
     * differ (art points: 1 per root layer, so two Qi arts share Qi Refining's).
     */
    public record BuildSpec(String name, int qi, int body, int water, int spear, int lightning, String weapon) {
    }

    public record Encounter(String name, List<String> enemies) {
    }

    /** What one cell of the table measured. */
    static final class Cell {
        int fights;
        int wins;
        int draws;
        long winRounds;
        double hpLeft;
        final Map<String, Integer> skills = new TreeMap<>();
        final Map<String, Integer> rules = new LinkedHashMap<>();
    }

    private static final Pattern USES = Pattern.compile("· You use (.+)\\.$");

    /** The board rules counted in the report, by the log line each writes. */
    private static final Map<String, String> RULES = new LinkedHashMap<>();

    static {
        RULES.put("Steam", "to steam");
        RULES.put("Electrified water", "Lightning runs through the water");
        RULES.put("Charged steam", "Lightning fills the steam");
        RULES.put("Shock", "Shock:");
        RULES.put("Collision", "slams into");
        RULES.put("Stray shot", "The stray shot");
        RULES.put("Opportunity strike", "as it steps away");
        RULES.put("Spear Wall", "Spear Wall catches");
        RULES.put("Dodge", " dodge");
        RULES.put("Paralyzed", "paralyzed:");
    }

    public static List<BuildSpec> builds(int level) {
        int l = Math.max(1, Math.min(10, level));
        int half = Math.max(1, l / 2);
        return List.of(
                new BuildSpec("Water", l, l, l, 0, 0, "NONE"),
                new BuildSpec("Lightning", l, l, 0, 0, l, "NONE"),
                new BuildSpec("Spear", l, l, 0, l, 0, "SPEAR"),
                new BuildSpec("Water + Lightning", l, l, half, 0, l - half, "NONE"),
                new BuildSpec("Water + Spear", l, l, l, l, 0, "SPEAR"),
                new BuildSpec("No art, sword", l, l, 0, 0, 0, "SWORD"));
    }

    public static List<Encounter> encounters() {
        return List.of(
                new Encounter("Boar", List.of("boar")),
                new Encounter("Wolf pack (3)", List.of("wolf", "wolf", "wolf")),
                new Encounter("Archers (2)", List.of("archer", "archer")),
                new Encounter("Toad + eel", List.of("fire_toad", "thunder_eel")),
                new Encounter("Mixed (boar, archer, toad)", List.of("boar", "archer", "fire_toad")));
    }

    private GridSimulation() {
    }

    static Cell run(BuildSpec b, Encounter e, List<String> allies, int level, int runs, long seed0, Content content) {
        Cell cell = new Cell();
        for (int i = 0; i < runs; i++) {
            GridSetup.Spec spec = new GridSetup.Spec(b.qi(), b.body(), b.water(), b.spear(), b.lightning(), b.weapon(),
                    allies, e.enemies(), level, seed0 + i * 7919L, 20);
            GridFight fight = GridSetup.create(spec, content, true);
            cell.fights++;
            GFighter you = fight.fighter(1);
            if (fight.winner != null && fight.winner == 0) {
                cell.wins++;
                cell.winRounds += fight.round;
                cell.hpLeft += (double) you.hp / you.maxHp;
            } else if (fight.winner == null || fight.winner == -1) {
                cell.draws++;
            }
            for (String line : fight.log) {
                Matcher m = USES.matcher(line);
                if (m.find()) cell.skills.merge(m.group(1), 1, Integer::sum);
                for (Map.Entry<String, String> r : RULES.entrySet()) {
                    if (line.contains(r.getValue())) cell.rules.merge(r.getKey(), 1, Integer::sum);
                }
            }
        }
        return cell;
    }

    /** Plays every build against every encounter, alone and with a spear and a water companion; returns the report. */
    public static String report(int level, int runs, long seed, Content content) {
        long started = System.nanoTime();
        List<BuildSpec> builds = builds(level);
        List<Encounter> encounters = encounters();
        List<String> party = List.of("spear_ally", "water_ally");
        Map<String, Cell> alone = new LinkedHashMap<>();
        Map<String, Cell> withParty = new LinkedHashMap<>();
        Map<String, Cell> byBuild = new LinkedHashMap<>();
        for (BuildSpec b : builds) {
            Cell all = new Cell();
            for (Encounter e : encounters) {
                Cell a = run(b, e, List.of(), level, runs, seed, content);
                Cell p = run(b, e, party, level, runs, seed + 1, content);
                alone.put(b.name() + "|" + e.name(), a);
                withParty.put(b.name() + "|" + e.name(), p);
                for (Cell c : List.of(a, p)) {
                    c.skills.forEach((k, v) -> all.skills.merge(k, v, Integer::sum));
                    c.rules.forEach((k, v) -> all.rules.merge(k, v, Integer::sum));
                    all.fights += c.fights;
                }
            }
            byBuild.put(b.name(), all);
        }
        StringBuilder md = new StringBuilder("# Grid combat simulation\n\n");
        md.append(String.format(Locale.ROOT, "Level %d (roots and arts), enemies at the same level, %d fights a cell on random 20 × 16 boards (20 obstacles), "
                + "the AI on both sides. %.0f s. Win rate · average rounds of a win · your HP left after a win.%n%n",
                level, runs, (System.nanoTime() - started) / 1e9));
        table(md, "Alone", builds, encounters, alone);
        table(md, "With a spear and a water companion", builds, encounters, withParty);

        md.append("## What each build used\n\nTimes the build's own fighter used each skill, over all its fights.\n\n");
        for (BuildSpec b : builds) {
            Cell c = byBuild.get(b.name());
            md.append("- **").append(b.name()).append(":** ");
            List<String> parts = new ArrayList<>();
            c.skills.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue())
                    .forEach(en -> parts.add(en.getKey() + " " + en.getValue()));
            md.append(parts.isEmpty() ? "nothing" : String.join(", ", parts)).append("\n");
        }
        md.append("\n## Board rules, per fight\n\nHow often each rule fired, on average per fight (both sides).\n\n| Build |");
        for (String r : RULES.keySet()) md.append(" ").append(r).append(" |");
        md.append("\n|---|");
        md.append("---|".repeat(RULES.size())).append("\n");
        for (BuildSpec b : builds) {
            Cell c = byBuild.get(b.name());
            md.append("| ").append(b.name()).append(" |");
            for (String r : RULES.keySet()) {
                md.append(String.format(Locale.ROOT, " %.2f |", c.rules.getOrDefault(r, 0) / (double) Math.max(1, c.fights)));
            }
            md.append("\n");
        }
        return md.toString();
    }

    private static void table(StringBuilder md, String title, List<BuildSpec> builds, List<Encounter> encounters, Map<String, Cell> cells) {
        md.append("## ").append(title).append("\n\n| Build |");
        for (Encounter e : encounters) md.append(" ").append(e.name()).append(" |");
        md.append("\n|---|").append("---|".repeat(encounters.size())).append("\n");
        for (BuildSpec b : builds) {
            md.append("| ").append(b.name()).append(" |");
            for (Encounter e : encounters) {
                Cell c = cells.get(b.name() + "|" + e.name());
                double win = 100.0 * c.wins / Math.max(1, c.fights);
                String rounds = c.wins == 0 ? "–" : String.format(Locale.ROOT, "%.1f", c.winRounds / (double) c.wins);
                String hp = c.wins == 0 ? "–" : String.format(Locale.ROOT, "%.0f%%", 100 * c.hpLeft / c.wins);
                md.append(String.format(Locale.ROOT, " %.0f%% · %s · %s%s |", win, rounds, hp, c.draws > 0 ? " (" + c.draws + " drawn)" : ""));
            }
            md.append("\n");
        }
        md.append("\n");
    }

    /** {@code --level 10 --runs 30 --seed 1 --out target/grid-sim} */
    public static void main(String[] args) throws Exception {
        int level = 10;
        int runs = 30;
        long seed = 1;
        String out = "target/grid-sim";
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--level" -> level = Integer.parseInt(args[i + 1]);
                case "--runs" -> runs = Integer.parseInt(args[i + 1]);
                case "--seed" -> seed = Long.parseLong(args[i + 1]);
                case "--out" -> out = args[i + 1];
                default -> throw new IllegalArgumentException("Unknown option " + args[i]);
            }
        }
        String md = report(level, runs, seed, Content.load());
        java.nio.file.Path dir = java.nio.file.Path.of(out);
        java.nio.file.Files.createDirectories(dir);
        java.nio.file.Files.writeString(dir.resolve("report-level-" + level + ".md"), md);
        System.out.println(md);
    }
}
