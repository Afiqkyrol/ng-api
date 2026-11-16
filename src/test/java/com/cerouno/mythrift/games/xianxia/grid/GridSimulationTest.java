package com.cerouno.mythrift.games.xianxia.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.cerouno.mythrift.games.xianxia.grid.legacy.content.Content;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** The headless grid simulator: a quick check always, the full report with -Dxianxia.gridsim=true. */
class GridSimulationTest {

    @Test
    void aSmallCellPlaysThroughAndCountsTheRules() {
        GridSimulation.Cell cell = GridSimulation.run(new GridSimulation.BuildSpec("Water + Lightning", 6, 0, 3, 0, 3, "NONE"),
                new GridSimulation.Encounter("Toad + eel", List.of("fire_toad", "thunder_eel")), List.of(), 6, 4, 11, Content.load());
        assertEquals(4, cell.fights);
        assertFalse(cell.skills.isEmpty(), "the build used its skills");
    }

    /** {@code ./mvnw test -Dtest=GridSimulationTest -Dxianxia.gridsim=true [-Dxianxia.gridsim.level=10 -Dxianxia.gridsim.runs=30]} */
    @Test
    @EnabledIfSystemProperty(named = "xianxia.gridsim", matches = "true")
    void fullReport() throws Exception {
        int level = Integer.getInteger("xianxia.gridsim.level", 10);
        int runs = Integer.getInteger("xianxia.gridsim.runs", 30);
        String md = GridSimulation.report(level, runs, 1, Content.load());
        Path out = Path.of("target", "grid-sim", "report-level-" + level + ".md");
        Files.createDirectories(out.getParent());
        Files.writeString(out, md);
        System.out.println("GRID SIM report: " + out.toAbsolutePath());
        System.out.println(md);
    }
}
