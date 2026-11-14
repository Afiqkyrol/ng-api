package com.cerouno.mythrift.games.xianxia.battle.sim;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;

import java.nio.file.Path;

/**
 * Runs the xianxia battle simulation and writes the report.
 *
 * <pre>./mvnw -q compile exec:java -Dexec.mainClass=com.cerouno.mythrift.games.xianxia.battle.sim.SimulationMain -Dexec.args="--runs 200"</pre>
 *
 * Options: {@code --runs N} (fights per matchup, default 200), {@code --seed N} (first seed, default 1),
 * {@code --out DIR} (default {@code target/xianxia-sim}), {@code --fork1 B} (every build takes its first fork's other path).
 */
public final class SimulationMain {

    private SimulationMain() {
    }

    public static void main(String[] args) throws Exception {
        int runs = 200;
        long seed = 1;
        Path out = Path.of("target", "xianxia-sim");
        String fork1 = null;
        String fork2 = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--runs" -> runs = Integer.parseInt(args[++i]);
                case "--seed" -> seed = Long.parseLong(args[++i]);
                case "--out" -> out = Path.of(args[++i]);
                case "--fork1" -> fork1 = args[++i];
                case "--fork2" -> fork2 = args[++i];
                default -> throw new IllegalArgumentException("Unknown option " + args[i] + " (use --runs, --seed, --out, --fork1 A|B)");
            }
        }
        long start = System.nanoTime();
        Content content = Content.load();
        SimData data = fork1 == null ? SimData.load() : SimData.load().withFirstFork(fork1, content);
        if (fork2 != null) data = data.withSecondFork(fork2, content);
        Path report = new Simulation(content, data, new Simulation.Settings(runs, seed, out)).run();
        System.out.printf("Report: %s (%.1f s)%n", report.toAbsolutePath(), (System.nanoTime() - start) / 1e9);
    }
}
