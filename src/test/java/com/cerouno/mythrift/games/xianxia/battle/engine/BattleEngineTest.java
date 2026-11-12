package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The xianxia battle engine against the rules and examples in docs/games/xianxia. */
class BattleEngineTest {

    private static final Content CONTENT = Content.load();

    /** The worked example in 02-stats.md: Qi Refining 30, Body Refining 10, Sword 30, Fire 20. */
    private static Build fireSwordsman() {
        return new Build("Fire Swordsman", 36, Element.FIRE,
                Map.of("qi_refining", 30, "body_refining", 10, "sword", 30, "fire", 20), Map.of(),
                List.of("quick_slash", "intent_release", "sword_qi_wave", "riposte_stance", "flying_swords",
                        "fireball", "ember_flick", "spell_blade"));
    }

    private static Build ironDummy() {
        return new Build("Iron Dummy", 36, Element.METAL, Map.of("body_refining", 30, "iron_body", 30), Map.of(), List.of());
    }

    private static Build lightningMage() {
        return new Build("Lightning Mage", 20, Element.LIGHTNING, Map.of("qi_refining", 20, "lightning", 20, "fire", 10), Map.of(),
                List.of("spark", "lightning_bolt", "fireball", "ember_flick"));
    }

    private static Build bloodCultivator() {
        return new Build("Blood Cultivator", 20, Element.FIRE, Map.of("body_refining", 20, "blood", 20), Map.of(),
                List.of("blood_strike", "blood_rush"));
    }

    private static Build ghost() {
        return new Build("Ghost", 20, Element.DARK, Map.of("qi_refining", 20, "ghost", 20), Map.of(),
                List.of("soul_bolt", "raise_skeleton"));
    }

    /** A controller that plays fixed actions on given turns and records its AP at the start of each turn. */
    static final class Script implements Controller {
        private final Map<Integer, Deque<Function<Battle, Action>>> turns = new HashMap<>();
        private final List<Integer> apAtStart = new ArrayList<>();
        private ReactionPlan plan = ReactionPlan.NONE;
        private int seenTurn;

        @SafeVarargs
        final Script on(int turn, Function<Battle, Action>... actions) {
            turns.put(turn, new ArrayDeque<>(List.of(actions)));
            return this;
        }

        Script plan(ReactionPlan plan) {
            this.plan = plan;
            return this;
        }

        @Override
        public Action next(Battle battle, Fighter me) {
            if (me.turns != seenTurn) {
                seenTurn = me.turns;
                apAtStart.add(me.ap());
            }
            Deque<Function<Battle, Action>> queue = turns.get(me.turns);
            return queue == null || queue.isEmpty() ? null : queue.poll().apply(battle);
        }

        @Override
        public ReactionPlan reactionPlan(Battle battle, Fighter me) {
            return plan;
        }
    }

    private static Fighter player(Build build) {
        return Fighters.create(CONTENT, build, Fighter.Side.PLAYER);
    }

    private static Fighter enemy(Build build) {
        return Fighters.create(CONTENT, build, Fighter.Side.ENEMY);
    }

    // ------------------------------------------------------------- Content

    @Test
    void contentLoads() {
        assertEquals(36, CONTENT.branches().size(), "2 roots, 30 branches, the NPC-only monster branch, 3 hybrids");
        assertTrue(CONTENT.skills().size() >= 80);
        CONTENT.skills().forEach(s -> assertNotNull(CONTENT.branch(s.branch()), s.id()));
    }

    // -------------------------------------------------------------- Stats

    @Test
    void fireSwordsmanMatchesTheStatsDoc() {
        Profile p = ProfileCalculator.compute(fireSwordsman(), CONTENT);
        assertEquals(25, p.stats().body());
        assertEquals(75, p.stats().strength());
        assertEquals(155, p.stats().essence());
        assertEquals(35, p.stats().agility());
        assertEquals(55, p.stats().sense());
        assertEquals(13, p.stats().comprehension());
        assertEquals(400, p.maxHp());
        assertEquals(825, p.maxQi());
        assertEquals(9, p.ap(), "4 + realm 4 + 1 for Agility 20");
        assertEquals(225, p.attack(AttackType.PHYSICAL));
        assertEquals(465, p.attack(AttackType.SPELL));
        assertEquals(0.625, p.block(), 1e-9);
        assertEquals(3, p.summonCap());
        assertEquals(20, p.level("element_sword"), "Spirit Sword follows the lower of Sword 30 and Fire 20");
        assertEquals(Element.FIRE, p.hybridElements().get("element_sword"));
        assertTrue(ProfileCalculator.validate(fireSwordsman(), CONTENT).isEmpty());
    }

    @Test
    void pointsFollowTheRealmsDoc() {
        assertEquals(25, Realms.points(10));
        assertEquals(50, Realms.points(20));
        assertEquals(75, Realms.points(30));
        assertEquals(150, Realms.points(60));
        assertEquals(4, Realms.realm(36));
        assertEquals(40, Realms.cap(36));
    }

    @Test
    void buildsThatBreakTheRulesAreRefused() {
        Build aboveRoot = new Build("x", 30, Element.FIRE, Map.of("qi_refining", 10, "fire", 20), Map.of(), List.of());
        assertTrue(String.join(";", ProfileCalculator.validate(aboveRoot, CONTENT)).contains("above its root"));

        Build aboveCap = new Build("x", 10, Element.FIRE, Map.of("qi_refining", 15), Map.of(), List.of());
        assertTrue(String.join(";", ProfileCalculator.validate(aboveCap, CONTENT)).contains("realm cap"));

        Build tooManyPoints = new Build("x", 10, Element.FIRE, Map.of("qi_refining", 10, "fire", 10, "lightning", 10), Map.of(), List.of());
        assertTrue(String.join(";", ProfileCalculator.validate(tooManyPoints, CONTENT)).contains("points"));

        Build locked = new Build("x", 10, Element.FIRE, Map.of("qi_refining", 10, "fire", 10), Map.of(), List.of("meteor"));
        assertTrue(String.join(";", ProfileCalculator.validate(locked, CONTENT)).contains("needs Fire Cultivation level 30"));

        Build noFork = new Build("x", 60, Element.FIRE, Map.of("qi_refining", 60, "fire", 60), Map.of(), List.of("sun_descends"));
        assertTrue(String.join(";", ProfileCalculator.validate(noFork, CONTENT)).contains("needs fork A"));
    }

    // ------------------------------------------------------------ Elements

    @Test
    void elementMatchups() {
        assertEquals(1.3, Element.multiplier(Element.WATER, Element.FIRE, false));
        assertEquals(0.75, Element.multiplier(Element.FIRE, Element.WATER, false));
        assertEquals(0.8, Element.multiplier(Element.FIRE, Element.FIRE, false));
        assertEquals(1.3, Element.multiplier(Element.LIGHT, Element.DARK, false));
        assertEquals(1.3, Element.multiplier(Element.DARK, Element.LIGHT, false));
        assertEquals(0.75, Element.multiplier(Element.LIGHTNING, Element.EARTH, false));
        assertEquals(1.3, Element.multiplier(Element.LIGHT, null, true), "Light counters the undead");
        assertEquals(1.0, Element.multiplier(null, Element.FIRE, false));
    }

    // -------------------------------------------------------------- Damage

    @Test
    void damageFollowsTheCombatDoc() {
        Fighter mage = player(fireSwordsman());
        Fighter dummy = enemy(ironDummy());
        Battle.HitSpec fireball = new Battle.HitSpec("Fireball", 1.2, mage.attack(AttackType.SPELL), AttackType.SPELL,
                Element.FIRE, false, false, false, false, false, 0, false, 0, 0, false, "fireball");
        DamageCalculator.Breakdown b = DamageCalculator.compute(mage, dummy, fireball, false);
        // raw 1.2 × 465 = 558; spell def 10 → 1 − 10/(10 + 3600); Fire counters Metal ×1.3; Fire root ×1.2.
        double expected = 558 * (1 - 10.0 / 3610) * 1.3 * 1.2;
        assertEquals((int) Math.round(expected), b.total());
        assertEquals(1.3, b.element());
        assertEquals(1.2, b.root());

        DamageCalculator.Breakdown crit = DamageCalculator.compute(mage, dummy, fireball, true);
        assertEquals((int) Math.round(expected * 1.5), crit.total());
    }

    @Test
    void realmGapMultiplies() {
        assertEquals(1.0, DamageCalculator.realmGap(3, 3));
        assertEquals(0.6, DamageCalculator.realmGap(2, 3), 1e-9);
        assertEquals(0.36, DamageCalculator.realmGap(1, 3), 1e-9);
        assertEquals(1.4, DamageCalculator.realmGap(4, 3), 1e-9);
        assertEquals(Math.pow(0.6, 3), DamageCalculator.realmGap(1, 6), 1e-9, "at most 3 realms");
    }

    // ------------------------------------------------------------------ AP

    @Test
    void firstRoundIsHalfApAndUpToTwoCarryOver() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 3, null, false));
        Script idle = new Script();
        battle.add(player(fireSwordsman()), idle);
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(List.of(5, 11, 11), idle.apAtStart, "round 1: half of 9 rounded up; then 9 + 2 carried");
    }

    @Test
    void ambushersGetFullApInRoundOne() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 1, Fighter.Side.PLAYER, false));
        Script idle = new Script();
        battle.add(player(fireSwordsman()), idle);
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(List.of(9), idle.apAtStart);
    }

    @Test
    void theSameSeedReplaysTheSameFight() {
        assertEquals(duel(42).log(), duel(42).log());
    }

    private BattleResult duel(long seed) {
        Battle battle = new Battle(CONTENT, new Battle.Options(seed, 5, null, false));
        Fighter dummy = enemy(ironDummy());
        Script attacks = new Script();
        for (int turn = 1; turn <= 5; turn++) {
            attacks.on(turn, b -> Action.skill("quick_slash", dummy), b -> Action.skill("fireball", dummy), b -> Action.skill("quick_slash", dummy));
        }
        battle.add(player(fireSwordsman()), attacks);
        battle.add(dummy, new Script().plan(ReactionPlan.DEFAULT).on(1, b -> Action.end()));
        return battle.run();
    }

    // ----------------------------------------------------------- Reactions

    /** Round 1: both idle (the defender keeps its AP). Round 2: the attacker uses {@code skill}. */
    private List<String> reactionFight(String skill, ReactionPlan plan) {
        Battle battle = new Battle(CONTENT, new Battle.Options(7, 2, null, false));
        Fighter defender = enemy(ironDummy());
        battle.add(player(fireSwordsman()), new Script().on(2, b -> Action.skill(skill, defender)));
        battle.add(defender, new Script().plan(plan));
        return battle.run().log();
    }

    @Test
    void blockAlwaysWorks() {
        ReactionPlan block = ReactionPlan.of(new ReactionPlan.Rule(ReactionPlan.Reaction.BLOCK, ReactionPlan.When.ANY, false));
        assertTrue(reactionFight("quick_slash", block).stream().anyMatch(l -> l.contains("Quick Slash") && l.contains("blocked −")));
    }

    @Test
    void areaAttacksCantBeDodged() {
        ReactionPlan dodge = ReactionPlan.of(new ReactionPlan.Rule(ReactionPlan.Reaction.DODGE, ReactionPlan.When.ANY, false));
        List<String> log = reactionFight("sword_qi_wave", dodge);
        assertFalse(log.stream().anyMatch(l -> l.contains("dodge")), String.join("\n", log));
    }

    @Test
    void onlyMeleeAttacksCanBeCountered() {
        ReactionPlan counter = ReactionPlan.of(new ReactionPlan.Rule(ReactionPlan.Reaction.COUNTER, ReactionPlan.When.ANY, false));
        assertTrue(reactionFight("quick_slash", counter).stream().anyMatch(l -> l.contains(": Counter ")));
        assertFalse(reactionFight("fireball", counter).stream().anyMatch(l -> l.contains(": Counter ")));
    }

    // ------------------------------------------------------- Statuses

    @Test
    void burnTicksOnTheTargetsTurnAndLosesAStack() {
        Battle battle = new Battle(CONTENT, new Battle.Options(3, 3, null, false));
        Fighter dummy = enemy(ironDummy());
        // Two realms below the dummy (×0.36), so it survives long enough for Burn to tick twice.
        battle.add(player(lightningMage()), new Script().on(1, b -> Action.skill("fireball", dummy), b -> Action.skill("ember_flick", dummy)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("Iron Dummy takes") && l.contains("burn damage (2 stacks)")), String.join("\n", log));
        assertTrue(log.stream().anyMatch(l -> l.contains("Iron Dummy takes") && l.contains("burn damage (1 stacks)")), String.join("\n", log));
    }

    @Test
    void lightningOnABurningTargetOverloads() {
        Battle battle = new Battle(CONTENT, new Battle.Options(3, 2, Fighter.Side.PLAYER, false));
        Fighter dummy = enemy(ironDummy());
        battle.add(player(lightningMage()), new Script().on(1, b -> Action.skill("ember_flick", dummy), b -> Action.skill("spark", dummy)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("Overload")), String.join("\n", log));
        assertFalse(dummy.has(StatusType.BURN));
    }

    // ---------------------------------------------------- Branch mechanics

    @Test
    void swordIntentBuildsToItsCapAndReleaseSpendsIt() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 2, Fighter.Side.PLAYER, false));
        Fighter dummy = enemy(ironDummy());
        Fighter swordsman = player(fireSwordsman());
        battle.add(swordsman, new Script()
                .on(1, b -> Action.skill("quick_slash", dummy), b -> Action.skill("quick_slash", dummy),
                        b -> Action.skill("quick_slash", dummy), b -> Action.skill("quick_slash", dummy))
                .on(2, b -> Action.skill("intent_release", dummy)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("Fire Swordsman's turn") && l.contains("3 Intent")), "capped at 3");
        assertTrue(log.stream().anyMatch(l -> l.contains("uses Intent Release") && l.contains("3 intent")));
        assertEquals(0, swordsman.intent());
    }

    @Test
    void spellBladeCastsAnElementSkillForNoAp() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter dummy = enemy(ironDummy());
        Fighter swordsman = player(fireSwordsman());
        swordsman.intent = 2;
        battle.add(swordsman, new Script().on(1, b -> Action.spellBlade(dummy, "fireball")));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("uses Fireball on Iron Dummy (0 AP")), String.join("\n", log));
        assertTrue(log.contains("    Iron Dummy has 1 burn"));
        assertEquals(swordsman.maxQi() - (int) Math.ceil(swordsman.maxQi() * 0.08), swordsman.qi(), "the Qi cost is still paid");
    }

    @Test
    void bloodRushTurnsHpIntoAnAction() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter blood = player(bloodCultivator());
        Fighter dummy = enemy(ironDummy());
        int[] apAfter = new int[1];
        battle.add(blood, new Script().on(1, b -> Action.skill("blood_rush", null), b -> {
            apAfter[0] = blood.ap();
            return Action.end();
        }));
        battle.add(dummy, new Script());
        battle.run();
        int start = ProfileCalculator.compute(bloodCultivator(), CONTENT).ap();
        assertEquals(start + 1, apAfter[0], "pay 1 AP, gain 2");
        assertTrue(blood.hp() < blood.maxHp());
    }

    @Test
    void anHpCostCantKill() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, null, false));
        Fighter blood = player(bloodCultivator());
        Fighter dummy = enemy(ironDummy());
        battle.add(blood, new Script());
        battle.add(dummy, new Script());
        blood.hp = 5;
        blood.ap = 5;
        assertEquals("not enough HP", battle.whyNot(blood, Action.skill("blood_strike", dummy)));
        assertNull(battle.whyNot(blood, Action.basic(dummy)));
    }

    @Test
    void summonsActFromTheNextRound() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 2, Fighter.Side.PLAYER, false));
        Fighter necro = player(ghost());
        Fighter dummy = enemy(ironDummy());
        necro.souls = 1;
        battle.add(necro, new Script().on(1, b -> Action.skill("raise_skeleton", null)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertEquals(1, necro.summons().size());
        assertTrue(log.stream().anyMatch(l -> l.startsWith("Skeleton 1's turn")), String.join("\n", log));
        assertTrue(log.indexOf(log.stream().filter(l -> l.startsWith("Skeleton 1's turn")).findFirst().orElseThrow())
                > log.indexOf("— Round 2 —"));
    }

    @Test
    void tauntForcesSingleTargetAttacks() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, null, false));
        Fighter a = player(fireSwordsman());
        Fighter tank = enemy(ironDummy());
        Fighter other = enemy(new Build("Other", 36, Element.METAL, Map.of("body_refining", 30), Map.of(), List.of()));
        battle.add(a, new Script());
        battle.add(tank, new Script());
        battle.add(other, new Script());
        tank.addStatus(StatusType.TAUNT, 1, 1, 0, 0);
        a.ap = 5;
        assertTrue(battle.whyNot(a, Action.skill("quick_slash", other)).contains("taunt"));
        assertNull(battle.whyNot(a, Action.skill("quick_slash", tank)));
    }
}
