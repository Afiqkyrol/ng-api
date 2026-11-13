package com.cerouno.mythrift.games.xianxia.dto.custom;

import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.world.life.StartingOption;

import java.util.List;
import java.util.Map;

/** Request and response bodies of the xianxia API (docs/games/xianxia/api.md). */
public final class XianxiaDtos {

    private XianxiaDtos() {
    }

    // ---- Requests ----

    public record CreateWorldRequest(String name) {
    }

    public record WorldIdRequest(Long worldId) {
    }

    /** Picks one of the pending starting options by its key, and names the character. */
    public record StartLifeRequest(Long worldId, String optionKey, String name) {
    }

    /**
     * One action. {@code type}: MEDITATE (root, until, cycles), BREAKTHROUGH (root), REST (days), SET_FOCUS (focus),
     * SPEND_BRANCH_POINTS (branch, points). {@code root} is QI or BODY; {@code until} is CYCLES, LAYER or BREAKTHROUGH.
     */
    public record ActionRequest(Long worldId, String type, String root, String until, Double cycles, Integer days,
                                Map<Stat, Integer> focus, String branch, Integer points) {
    }

    // ---- Responses ----

    public record WorldSummary(Long id, String name, int day, String date, int lifeNumber, String status, String realm) {
    }

    /**
     * A world and its current life. {@code status}: CHOOSING (pick one of {@code options}) or ALIVE.
     */
    public record WorldView(Long id, String name, int day, String date, String status, int lifeNumber,
                            List<StartingOption> options, CharacterView character, List<SceneView> recentScenes) {
    }

    public record SceneView(Long id, int day, String date, String kind, String text) {
    }

    public record RootView(String id, int level, int realm, String realmName, double progress, double nextLayerCost,
                           double perCycle, int daysPerCycle, double speed, boolean breakthroughReady,
                           String breakthroughItem, Integer breakthroughChance, int branchPoints) {
    }

    public record CharacterView(String name, String origin, int age, int lifespan, List<String> spiritRoots,
                                String rootGrade, String constitution, String perk, String realm,
                                RootView qi, RootView body, Map<Stat, Integer> stats, Map<Stat, Integer> focus,
                                Map<String, Integer> branches, Map<String, Integer> manuals, String injury,
                                Integer injuryUntil, int impurities, long stones, Map<String, Integer> items,
                                String region, String sect, int karma) {
    }

    /** What an action did: its scenes, newest last, and the world after it. */
    public record ActionResult(List<SceneView> scenes, WorldView world) {
    }
}
