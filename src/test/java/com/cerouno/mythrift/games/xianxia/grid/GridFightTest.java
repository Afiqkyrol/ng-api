package com.cerouno.mythrift.games.xianxia.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.cerouno.mythrift.games.xianxia.grid.legacy.content.Content;
import com.cerouno.mythrift.games.xianxia.grid.legacy.model.AttackType;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.grid.Board.Cloud;
import com.cerouno.mythrift.games.xianxia.grid.Board.Ground;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Ai;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Status;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The grid rules of prototype/grid-combat.md, on hand-built boards. */
class GridFightTest {

    private static GFighter fighter(int id, int side, Pos pos, double initiative, Map<String, Integer> arts, String weapon) {
        List<String> skills = new java.util.ArrayList<>();
        for (String art : List.of("water", "spear", "lightning")) skills.addAll(GSkill.ofArt(art, arts.getOrDefault(art, 0)));
        return new GFighter(id, "F" + id, side, side == 0 ? Ai.PLAYER : Ai.DUMMY, weapon, null, arts, skills, pos, 1000, 0,
                Map.of(AttackType.SPELL, 100, AttackType.PHYSICAL, 100), 0, 0, 0, 0, 6, initiative);
    }

    private static GFighter me(Pos pos, Map<String, Integer> arts) {
        return fighter(1, 0, pos, 100, arts, "NONE");
    }

    @Test
    void movingCostsOneApATileDiagonalsIncludedAndSlowedDoubles() {
        GFighter me = me(new Pos(0, 0), Map.of());
        GridFight fight = new GridFight(new Board(), List.of(me, fighter(2, 1, new Pos(9, 7), 1, Map.of(), "NONE")), 1);
        assertEquals(me, fight.current());
        fight.move(me, new Pos(3, 3));
        assertEquals(new Pos(3, 3), me.pos);
        assertEquals(3, me.ap);
        me.status.put(Status.SLOWED, 1);
        assertNotNull(fight.whyNotMove(me, new Pos(5, 3)), "2 tiles Slowed cost 4 AP; 3 left");
        fight.move(me, new Pos(4, 3));
        assertEquals(1, me.ap);
    }

    @Test
    void steppingAwayFromAnEnemyWithReactionApProvokesAStrike() {
        GFighter me = me(new Pos(4, 4), Map.of());
        GFighter guard = new GFighter(2, "Guard", 1, Ai.CHARGER, "SWORD", null, Map.of(), List.of(), new Pos(5, 4), 1000, 0,
                Map.of(AttackType.PHYSICAL, 100), 0, 0, 0, 0, 6, 1);
        guard.reactionAp = 2;
        GridFight fight = new GridFight(new Board(), List.of(me, guard), 1);
        fight.move(me, new Pos(2, 4));
        assertTrue(me.hp < 1000, "struck on the way out");
        assertEquals(1, guard.reactionAp);
    }

    @Test
    void fireOnAnyTileOfAPuddleTurnsTheWholeConnectedPuddleToSteamThatBlocksSight() {
        GFighter me = me(new Pos(0, 3), Map.of("water", 4));
        GridFight fight = new GridFight(new Board(), List.of(me, fighter(2, 1, new Pos(9, 0), 1, Map.of(), "NONE")), 1);
        fight.use(me, "tidal_wave", new Pos(4, 3));
        assertEquals(9, fight.board.connected(new Pos(4, 3), t -> t.ground == Ground.WATER).size());
        fight.addFire(new Pos(5, 4), 10);
        for (Pos p : fight.board.square(new Pos(4, 3), 1)) {
            assertEquals(Cloud.STEAM, fight.board.tile(p).cloud, "steam at " + p);
            assertEquals(Ground.NONE, fight.board.tile(p).ground);
        }
        assertFalse(fight.board.sight(new Pos(2, 3), new Pos(6, 3)), "the steam blocks sight");
    }

    @Test
    void lightningElectrifiesTheConnectedWaterAndShocksAWetTargetOnce() {
        GFighter me = me(new Pos(0, 3), Map.of("water", 4, "lightning", 1));
        GFighter target = fighter(2, 1, new Pos(4, 3), 1, Map.of(), "NONE");
        GridFight fight = new GridFight(new Board(), List.of(me, target), 1);
        fight.use(me, "tidal_wave", new Pos(4, 3));
        fight.electrify(new Pos(3, 2), me);
        assertTrue(fight.board.tile(new Pos(5, 4)).charged());
        assertTrue(target.has(Status.WET));
        fight.damage(me, target, 0.7, AttackType.SPELL, Element.LIGHTNING, 0, false);
        assertEquals(2, target.paralyzeLoss);
        assertFalse(target.has(Status.WET), "Shock removes Wet");
        target.status.put(Status.WET, 2);
        fight.damage(me, target, 0.7, AttackType.SPELL, Element.LIGHTNING, 0, false);
        assertEquals(2, target.paralyzeLoss, "Paralyze never costs more than 2 AP a turn");
    }

    @Test
    void aPushIntoAWallHurtsTenPercentOfMaxHpPerTileLeft() {
        GFighter me = fighter(1, 0, new Pos(Board.WIDTH - 3, 3), 100, Map.of("spear", 2), "SPEAR");
        GFighter target = fighter(2, 1, new Pos(Board.WIDTH - 1, 3), 1, Map.of(), "NONE");
        GridFight fight = new GridFight(new Board(), List.of(me, target), 1);
        int before = target.hp;
        fight.use(me, "hold_back", new Pos(Board.WIDTH - 1, 3));
        assertEquals(new Pos(Board.WIDTH - 1, 3), target.pos, "against the board's edge");
        int dealt = before - target.hp;
        assertTrue(dealt >= 100, "the hit plus 10% of 1000 for the collision: " + dealt);
    }

    @Test
    void aMissedProjectileLandsWithinTwoTilesOfItsTarget() {
        GFighter me = me(new Pos(0, 3), Map.of("water", 1));
        GFighter far = fighter(2, 1, new Pos(8, 3), 1, Map.of(), "NONE");
        GridFight fight = new GridFight(new Board(), List.of(me, far), 3);
        assertEquals(0.7, fight.hitChance(me, GSkill.get("water_bullet"), new Pos(8, 3)), 1e-9, "3 tiles past the band");
        for (int i = 0; i < 6; i++) {
            if (me.ap < 1) break;
            fight.use(me, "water_bullet", new Pos(8, 3));
        }
        for (int x = 0; x < Board.WIDTH; x++) for (int y = 0; y < Board.HEIGHT; y++) {
            Pos p = new Pos(x, y);
            if (fight.board.tile(p).ground == Ground.WATER) assertTrue(p.dist(new Pos(8, 3)) <= 2, "a puddle at " + p);
        }
    }

    @Test
    void aPracticeFightPlaysToTheEnd() {
        Content content = Content.load();
        for (long seed = 1; seed <= 5; seed++) {
            GridFight fight = GridSetup.create(new GridSetup.Spec(6, 4, 6, 4, 6, "SPEAR", List.of("spear_ally", "water_ally"),
                    List.of("boar", "wolf", "archer", "fire_toad", "thunder_eel"), 5, seed, 6), content);
            for (int i = 0; i < 200 && fight.winner == null; i++) {
                GFighter me = fight.current();
                GridAi.takeTurn(fight, me);
                fight.endTurn();
                fight.runAi();
            }
            assertNotNull(fight.winner, "seed " + seed + " ended");
        }
    }

    @Test
    void everyStepAndHitIsRecordedForTheBoardToReplay() {
        GFighter me = me(new Pos(0, 3), Map.of("water", 1));
        GFighter target = fighter(2, 1, new Pos(9, 3), 1, Map.of(), "NONE");
        GridFight fight = new GridFight(new Board(), List.of(me, target), 1);
        int from = fight.lastSeq();
        fight.move(me, new Pos(3, 3));
        fight.use(me, "water_bullet", new Pos(7, 3));
        List<GridFight.Event> after = fight.events.stream().filter(e -> e.seq() > from).toList();
        List<GridFight.Event> steps = after.stream().filter(e -> e.kind().equals("STEP")).toList();
        assertEquals(3, steps.size(), "one event a tile");
        for (GridFight.Event e : steps) assertEquals(1, e.path().get(0).dist(e.path().get(1)));
        GridFight.Snap last = steps.getLast().fighters().stream().filter(x -> x.id() == 1).findFirst().orElseThrow();
        assertEquals(3, last.x());
        assertTrue(after.stream().anyMatch(e -> e.kind().equals("SHOT") && e.actor() == 1), "the shot flies");
        assertTrue(after.stream().anyMatch(e -> e.tiles() != null), "the new puddle is sent");
        target.pos = new Pos(4, 3);
        fight.use(me, "basic", new Pos(4, 3));
        GridFight.Event hit = fight.events.getLast();
        assertEquals("HIT", hit.kind());
        int hpAfter = hit.fighters().stream().filter(x -> x.id() == 2).findFirst().orElseThrow().hp();
        assertEquals(1000 - hit.amount(), hpAfter, "the snapshot is taken after the damage");
    }

    @Test
    void anElementalProjectileThatHitsAlsoMarksTheTargetsTile() {
        GFighter me = me(new Pos(0, 3), Map.of("water", 1, "lightning", 1));
        GFighter target = fighter(2, 1, new Pos(4, 3), 1, Map.of(), "NONE");
        GridFight fight = new GridFight(new Board(), List.of(me, target), 1);
        for (int i = 0; i < 6 && fight.board.tile(target.pos).ground != Ground.WATER; i++) fight.use(me, "water_bullet", target.pos);
        assertEquals(Ground.WATER, fight.board.tile(target.pos).ground, "a hit leaves a puddle under the target");
        me.ap = 6;
        for (int i = 0; i < 6 && !fight.board.tile(target.pos).charged(); i++) fight.use(me, "spark", target.pos);
        assertTrue(fight.board.tile(target.pos).charged(), "a Spark hit electrifies the water it stands in");
    }

    @Test
    void theAiDoesNotEndItsTurnStandingInFire() {
        Content content = Content.load();
        for (String art : List.of("water", "spear", "lightning")) {
            for (long seed = 1; seed <= 10; seed++) {
                GridFight fight = GridSetup.create(new GridSetup.Spec(10, 10, art.equals("water") ? 10 : 0, art.equals("spear") ? 10 : 0,
                        art.equals("lightning") ? 10 : 0, art.equals("spear") ? "SPEAR" : "NONE", List.of(), List.of("boar"), 10, seed, 0), content);
                GFighter me = fight.fighter(1);
                if (fight.current() != me) continue;
                for (GFighter o : fight.fighters) if (o.side == 1) o.pos = me.pos.plus(4, 0);
                fight.addFire(me.pos, 20);
                for (Pos p : fight.board.neighbours(me.pos)) fight.addFire(p, 20);
                me.style = art.equals("spear") ? Ai.CHARGER : Ai.SKIRMISHER;
                GridAi.takeTurn(fight, me);
                assertNotEquals(Ground.FIRE, fight.board.tile(me.pos).ground, art + " seed " + seed + " ended its turn in fire");
            }
        }
    }

    @Test
    void aPathFollowsTheStraightLineWhenRoutesCostTheSame() {
        GFighter me = me(new Pos(0, 0), Map.of());
        GridFight fight = new GridFight(new Board(), List.of(me, fighter(2, 1, new Pos(19, 15), 1, Map.of(), "NONE")), 1);
        List<Pos> steps = fight.path(me, new Pos(6, 2), false);
        assertEquals(6, steps.size());
        for (Pos p : steps) {
            double line = p.x() / 3.0;
            assertTrue(Math.abs(p.y() - line) <= 0.67, "step " + p + " strays from the line to (6,2): " + steps);
        }
    }

    @Test
    void arcJumpsToTheNearestEnemyBeforeAnAllyWithinThreeTiles() {
        GFighter me = me(new Pos(2, 5), Map.of("lightning", 2));
        GFighter target = fighter(2, 1, new Pos(6, 5), 1, Map.of(), "NONE");
        GFighter ally = fighter(3, 0, new Pos(7, 5), 2, Map.of(), "NONE");
        GFighter enemy = fighter(4, 1, new Pos(9, 5), 1, Map.of(), "NONE");
        GFighter far = fighter(5, 1, new Pos(14, 5), 1, Map.of(), "NONE");
        GridFight fight = new GridFight(new Board(), List.of(me, target, ally, enemy, far), 1);
        fight.use(me, "arc", target.pos);
        assertEquals(1000, ally.hp, "the ally next to the target is skipped for an enemy in reach");
        assertTrue(enemy.hp < 1000, "the enemy 3 tiles away is hit");
        assertEquals(1000, far.hp);
    }

    @Test
    void theLogSpeaksToTheYouFighterInTheSecondPerson() {
        assertEquals("You hit Boar for 89 (crit).", GridFight.english("You hits Boar for 89 (crit)."));
        assertEquals("You burn.", GridFight.english("You burns."));
        assertEquals("You flash to (4,4).", GridFight.english("You flashes to (4,4)."));
        assertEquals("You are paralyzed.", GridFight.english("You is paralyzed."));
        assertEquals("You use Arc.", GridFight.english("You uses Arc."));
        assertEquals("Boar hits you for 67.", GridFight.english("Boar hits You for 67."));
        assertEquals("Boar uses Gore.", GridFight.english("Boar uses Gore."));
    }
}
