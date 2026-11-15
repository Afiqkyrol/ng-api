package com.cerouno.mythrift.games.xianxia.battle.sim;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationTest {

    private static final Content CONTENT = Content.load();

    @Test
    void everySimulationBuildFollowsTheRules() {
        SimData data = SimData.load();
        assertEquals(java.util.List.of(1, 3, 6), data.realms());
        for (int realm : data.realms()) {
            data.players(realm).forEach(b -> assertEquals(java.util.List.of(), ProfileCalculator.validate(b, CONTENT), b.name()));
            data.groups().forEach(g -> assertTrue(!data.spawn(CONTENT, g, realm).isEmpty(), g.name()));
        }
    }

    @Test
    void writesAReportAndSampleLogs(@TempDir Path dir) throws Exception {
        Path report = new Simulation(CONTENT, SimData.load(), new Simulation.Settings(1, 1, dir)).run();
        String text = Files.readString(report);
        assertTrue(text.contains("## Realm 1"));
        assertTrue(text.contains("### Duels"));
        assertTrue(text.contains("### Power (from duels)"));
        assertTrue(text.contains("### What each build did"));
        assertTrue(text.contains("Bandit Chief + 2 companions"), "bosses and elites are also fought as a party");
        try (var logs = Files.list(dir.resolve("logs"))) {
            assertEquals(6, logs.count());
        }
    }
}
