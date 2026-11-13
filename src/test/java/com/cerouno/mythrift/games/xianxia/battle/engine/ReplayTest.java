package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fights by replay (docs/games/xianxia/16-save-and-data.md): a fight stops when the player's recorded moves run out and,
 * rebuilt from its setup and seed with one more move, carries on exactly as it would have.
 */
class ReplayTest {

    private static final Content CONTENT = Content.load();

    private static Build swordsman() {
        return new Build("Swordsman", Element.METAL, Map.of("qi_refining", 10, "sword", 10), Map.of(),
                Map.of(Stat.ESSENCE, 1), List.of("quick_slash", "sword_qi_wave"));
    }

    private static Build brawler(String name) {
        return new Build(name, Element.METAL, Map.of("body_refining", 10, "fist", 8), Map.of(),
                Map.of(Stat.PHYSIQUE, 1), List.of());
    }

    /** The ScoringAi, writing down every action it takes as a move. */
    private static final class Recorder implements Controller {
        final ScoringAi ai = new ScoringAi();
        final List<Move> moves = new ArrayList<>();

        @Override
        public Action next(Battle battle, Fighter me) {
            Action action = ai.next(battle, me);
            moves.add(Move.of(battle, action));
            return action;
        }
    }

    /** The same fight every time: the player and a companion against two brawlers, seed 42. */
    private static Battle fight(Controller player) {
        Battle battle = new Battle(CONTENT, Battle.Options.seed(42));
        battle.add(Fighters.create(CONTENT, swordsman(), Fighter.Side.PLAYER), player);
        battle.add(Fighters.create(CONTENT, brawler("Companion"), Fighter.Side.PLAYER), new ScoringAi());
        battle.add(Fighters.create(CONTENT, brawler("Bandit"), Fighter.Side.ENEMY), new ScoringAi());
        battle.add(Fighters.create(CONTENT, brawler("Bandit Chief"), Fighter.Side.ENEMY), new ScoringAi());
        return battle;
    }

    private static Battle replay(List<Move> moves) {
        return fight(new ReplayController(moves, ReactionPlan.DEFAULT, new ScoringAi()));
    }

    @Test
    void aFightStopsForEachMoveAndResumesWithTheSameResult() {
        Recorder recorder = new Recorder();
        BattleResult original = fight(recorder).run();
        List<Move> moves = recorder.moves;
        assertTrue(moves.size() > 5, "a real fight: " + moves.size() + " moves");

        // One move at a time, as the API plays it: each replay waits for the player, and what's shown so far is the
        // start of the original fight.
        for (int k = 0; k < moves.size(); k++) {
            Battle.Progress progress = replay(moves.subList(0, k)).play();
            assertFalse(progress.finished(), "waiting after " + k + " moves");
            assertEquals("Swordsman", progress.waiting().name());
            List<String> log = progress.log();
            assertEquals(original.log().subList(0, log.size()), log, "after " + k + " moves");
        }

        Battle.Progress done = replay(moves).play();
        assertTrue(done.finished());
        assertEquals(original.outcome(), done.result().outcome());
        assertEquals(original.rounds(), done.result().rounds());
        assertEquals(original.log(), done.result().log());
    }

    @Test
    void whileWaitingTheBattleShowsTheCurrentStateAndJudgesTheNextMove() {
        Battle battle = replay(List.of());
        Battle.Progress progress = battle.play();
        Fighter me = progress.waiting();
        assertTrue(me.ap() > 0, "the player's turn has started");
        assertEquals(1, progress.round());
        assertNull(battle.whyNot(me, Move.basic(2).toAction(battle)));
        assertNotNull(battle.whyNot(me, Move.skill("no_such_skill", 2).toAction(battle)));
    }

    @Test
    void autoPlaysTheTurnAsTheAiWould() {
        BattleResult ai = fight(new ScoringAi()).run();
        // One AUTO per turn: the whole fight is the AI's.
        List<Move> moves = new ArrayList<>();
        for (int i = 0; i < 40; i++) moves.add(Move.auto());
        Battle.Progress progress = replay(moves).play();
        assertTrue(progress.finished());
        assertEquals(ai.log(), progress.result().log());
    }

    @Test
    void aPlanMoveChangesTheReactionPlan() {
        ReplayController controller = new ReplayController(
                List.of(Move.plan(ReactionPlan.NONE), Move.end()), ReactionPlan.DEFAULT, new ScoringAi());
        Battle battle = fight(controller);
        Battle.Progress progress = battle.play();
        assertFalse(progress.finished());
        Fighter me = battle.fighters().getFirst();
        assertEquals(ReactionPlan.NONE, controller.reactionPlan(battle, me));
        assertEquals(2, controller.used());
    }

    @Test
    void movesNameFightersByIndex() {
        Battle battle = replay(List.of());
        battle.play();
        Function<Integer, Fighter> at = i -> battle.fighters().get(i);
        Action action = Action.basic(at.apply(3));
        Move move = Move.of(battle, action);
        assertEquals(3, move.target());
        assertSame(at.apply(3), move.toAction(battle).target());
        assertEquals(Move.end(), Move.of(battle, null));
    }
}
