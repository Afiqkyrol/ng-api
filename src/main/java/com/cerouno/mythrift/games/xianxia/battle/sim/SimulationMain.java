package com.cerouno.mythrift.games.xianxia.battle.sim;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;

import java.nio.file.Path;

/**
 * Runs the xianxia battle simulation and writes the report.
 *
 * <pre>./mvnw -q compile exec:java -Dexec.mainClass=com.cerouno.mythrift.games.xianxia.battle.sim.SimulationMain -Dexec.args="--runs 200"</pre>
 *
 * Options: {@code --runs N} (fights per matchup, default 200), {@code --seed N} (first seed, default 1),
 * {@code --out DIR} (default {@code target/xianxia-sim}).
 */
public final class SimulationMain {

    private SimulationMain() {
    }

    public static void main(String[] args) throws Exception {
        int runs = 200;
        long seed = 1;
        Path out = Path.of("target", "xianxia-sim");
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--runs" -> runs = Integer.parseInt(args[++i]);
                case "--seed" -> seed = Long.parseLong(args[++i]);
                case "--out" -> out = Path.of(args[++i]);
                default -> throw new IllegalArgumentException("Unknown option " + args[i] + " (use --runs, --seed, --out)");
            }
        }
        long start = System.nanoTime();
        Path report = new Simulation(Content.load(), SimData.load(), new Simulation.Settings(runs, seed, out)).run();
        System.out.printf("Report: %s (%.1f s)%n", report.toAbsolutePath(), (System.nanoTime() - start) / 1e9);
    }
}
