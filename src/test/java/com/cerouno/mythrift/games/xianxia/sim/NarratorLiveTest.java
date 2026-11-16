package com.cerouno.mythrift.games.xianxia.sim;

import com.cerouno.mythrift.games.xianxia.world.explore.Move;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.*;
import com.cerouno.mythrift.games.xianxia.service.XianxiaWorldService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Narrates a short life with the real model, to read the prose and measure what it costs (19-build-plan.md, milestone 7:
 * "the cost per day of play is measured"). Spends real money (a fraction of a cent), so it only runs when asked:
 *
 * <pre>./mvnw test -Dtest=NarratorLiveTest -Dxianxia.narrate.live=true [-Dxianxia.narrate.scenes=12]</pre>
 */
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "xianxia.narrate.live", matches = "true")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/xianxia_live?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC",
        "logging.level.root=WARN"
})
class NarratorLiveTest {

    private static final long USER = 1L;

    @Autowired
    XianxiaWorldService svc;
    @Autowired
    JdbcTemplate jdbc;

    @AfterAll
    void dropScratchDatabase() {
        jdbc.execute("DROP DATABASE IF EXISTS xianxia_live");
    }

    ActionRequest req(long w, String type, String choice, Move move, Integer days, String root, String until) {
        return new ActionRequest(w, type, root, until, null, days, null, null, null, null, move, choice, null, null, null, null, null);
    }

    void settle(long w) {
        for (int i = 0; i < 100; i++) {
            WorldView now = svc.get(USER, w);
            if (now.fight() != null) {
                svc.act(USER, now.fight().elite() || now.fight().death() ? req(w, "FIGHT", null, Move.end(), null, null, null) : req(w, "AUTO_FIGHT", null, null, null, null, null));
            } else if (now.event() != null) {
                svc.act(USER, req(w, "CHOOSE", now.event().choices().getFirst().id(), null, null, null, null));
            } else {
                return;
            }
        }
    }

    @Test
    void narrateAShortLife() {
        int wanted = Integer.getInteger("xianxia.narrate.scenes", 12);
        for (WorldSummary s : svc.list(USER)) svc.delete(USER, s.id());
        long w = svc.create(USER, new CreateWorldRequest("Live")).id();
        svc.startLife(USER, new StartLifeRequest(w, "hard_road", "Han Li", null, null, null));
        settle(w);
        // Play until there are enough narratable scenes: explore, meditate to the peak, break through.
        for (int i = 0; i < 60; i++) {
            List<SceneView> all = scenes(w);
            if (all.stream().filter(SceneView::narratable).count() >= wanted) break;
            WorldView now = svc.get(USER, w);
            if (!"ALIVE".equals(now.status())) break;
            CharacterView c = now.character();
            String root = c.body().level() >= c.qi().level() ? "BODY" : "QI";
            RootView r = root.equals("BODY") ? c.body() : c.qi();
            if (c.injury() != null) svc.act(USER, req(w, "REST", null, null, 10, null, null));
            else if (r.breakthroughReady()) svc.act(USER, req(w, "BREAKTHROUGH", null, null, null, root, null));
            else if (i % 3 == 2) svc.act(USER, req(w, "MEDITATE", null, null, null, root, "LAYER"));
            else svc.act(USER, req(w, "EXPLORE", null, null, 10, null, null));
            settle(w);
        }
        List<SceneView> narratable = scenes(w).stream().filter(SceneView::narratable).toList().reversed();
        int done = 0;
        for (SceneView s : narratable) {
            if (done >= wanted) break;
            long started = System.nanoTime();
            SceneView out = svc.narrate(USER, new NarrateRequest(w, s.id()));
            done++;
            System.out.printf(Locale.ROOT, "%nNARRATE %s (%.1f s, %s)%nPLAIN: %s%nPROSE: %s%n", s.kind(), (System.nanoTime() - started) / 1e9,
                    out.narrated() ? "narrated" : "FELL BACK", s.text().replace('\n', ' '), out.text());
        }
        UsageView usage = svc.usage(USER, w);
        System.out.printf(Locale.ROOT, "%nUSAGE %d calls, %d scenes, %d tokens in, %d out, $%.5f, $%.6f a scene, %.1f years played, $%.5f a year%n",
                usage.calls(), usage.scenesNarrated(), usage.inputTokens(), usage.outputTokens(), usage.costUsd(), usage.costPerScene(),
                usage.yearsPlayed(), usage.costPerYear());
        svc.delete(USER, w);
    }

    List<SceneView> scenes(long w) {
        List<SceneView> out = new ArrayList<>();
        for (int page = 0; page < 20; page++) {
            List<SceneView> batch = svc.scenes(USER, w, page);
            out.addAll(batch);
            if (batch.size() < 20) break;
        }
        return out;
    }
}
