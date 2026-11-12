package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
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

    private static Build build(String name, Element root, Map<String, Integer> levels, Map<String, String> forks,
                               Map<Stat, Integer> focus, List<String> skills) {
        return new Build(name, root, levels, forks, focus, skills);
    }

    /** Qi Refining 30 (Core Formation), Sword 20 and Fire 20, every free point in Essence. */
    private static Build fireSwordsman() {
        return build("Fire Swordsman", Element.FIRE, Map.of("qi_refining", 30, "sword", 20, "fire", 20), Map.of(),
                Map.of(Stat.ESSENCE, 1),
                List.of("quick_slash", "intent_release", "sword_qi_wave", "fireball", "ember_flick", "spell_blade"));
    }

    /** Body Refining 30 (Marrow Washing) and Iron Body 30, every free point in Physique. */
    private static Build ironDummy() {
        return build("Iron Dummy", Element.METAL, Map.of("body_refining", 30, "iron_body", 30), Map.of(),
                Map.of(Stat.PHYSIQUE, 1), List.of());
    }

    /** Realm 1: two realms below the dummy. */
    private static Build lightningMage() {
        return build("Lightning Mage", Element.LIGHTNING, Map.of("qi_refining", 10, "lightning", 5, "fire", 5), Map.of(),
                Map.of(Stat.ESSENCE, 1), List.of("spark", "lightning_bolt", "fireball", "ember_flick"));
    }

    private static Build bloodCultivator() {
        return build("Blood Cultivator", Element.FIRE, Map.of("body_refining", 20, "blood", 20), Map.of(),
                Map.of(Stat.PHYSIQUE, 1), List.of("blood_strike", "blood_rush"));
    }

    private static Build ghost() {
        return build("Ghost", Element.DARK, Map.of("qi_refining", 20, "ghost", 20), Map.of(),
                Map.of(Stat.DIVINE_SENSE, 1), List.of("soul_bolt", "raise_skeleton"));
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

    private static String errors(Build build) {
        return String.join("; ", ProfileCalculator.validate(build, CONTENT));
    }

    // ------------------------------------------------------------- Content

    @Test
    void contentLoads() {
        assertEquals(36, CONTENT.branches().size(), "2 roots, 30 branches, the NPC-only monster branch, 3 hybrids");
        assertTrue(CONTENT.skills().size() >= 80);
        CONTENT.skills().forEach(s -> assertNotNull(CONTENT.branch(s.branch()), s.id()));
        for (String branch : List.of("fire", "sword", "lightning", "ghost", "iron_body", "blood", "fist")) {
            assertFalse(CONTENT.rewards(branch).isEmpty(), branch);
        }
    }

    // -------------------------------------------------------------- Stats

    @Test
    void statsFollowTheStatsDoc() {
        Profile p = ProfileCalculator.compute(fireSwordsman(), CONTENT);
        // Qi Refining 30 gives 10 × 1 + 10 × 2 + 10 × 3 = 60 free points, all in Essence.
        assertEquals(25, p.stats().physique(), "5 + Sword 1 × 20");
        assertEquals(165, p.stats().essence(), "5 + 60 free + Sword 2 × 20 + Fire 3 × 20");
        assertEquals(25, p.stats().divineSense(), "5 + Fire 1 × 20");
        assertEquals(25, p.stats().agility(), "5 + Sword 1 × 20");
        assertEquals(5, p.stats().comprehension());
        assertEquals(9, p.stats().daoHeart(), "5 + 2 per major breakthrough (2)");
        assertEquals(3, p.qiRealm());
        assertEquals(0, p.bodyRealm());
        assertEquals(1200, p.maxHp(), "200 + 25 × 40, no Body Refining");
        assertEquals(8085, p.barrier(), "Protective Qi: 165 Essence × 35 × Qi Refining's +40%");
        assertEquals(1225, p.maxQi(), "(50 + 165 × 5) × (1 + 30% per layer + 10% Golden Core)");
        assertEquals(50, p.physDef());
        assertEquals(152, p.spellDef(), "(25 × 1.5 + 165 × 0.5 + 25 × 0.5) × 1.15");
        assertEquals(59, p.soulDef(), "25 × 2 + Dao Heart 9");
        assertEquals(285, p.attack(AttackType.SWORD_QI), "(25 + 165) × 1.5");
        assertEquals(495, p.attack(AttackType.SPELL));
        assertEquals(63, p.attack(AttackType.PHYSICAL), "25 × 2.5");
        assertEquals(0.475, p.block(), 1e-9);
        assertEquals(8, p.ap(), "4 + realm 3 + 1 for Agility 20");
        assertEquals(2, p.summonCap());
        assertEquals(0.07, p.crit(), 1e-9, "5% + Comprehension 5 × 0.4%");
        assertEquals(20, p.level("element_sword"), "Spirit Sword follows the lower of Sword 20 and Fire 20");
        assertEquals(Element.FIRE, p.hybridElements().get("element_sword"));
        assertEquals("", errors(fireSwordsman()));
    }

    @Test
    void realmsPointsAndSlotsFollowTheRealmsDoc() {
        assertEquals(0, Realms.realm(0));
        assertEquals(1, Realms.realm(10));
        assertEquals(2, Realms.realm(11));
        assertEquals(6, Realms.realm(60));
        assertEquals(10, Realms.branchPoints(10));
        assertEquals(16, Realms.branchPoints(11), "11 layers + 5 for the breakthrough");
        assertEquals(40, Realms.branchPoints(30));
        assertEquals(85, Realms.branchPoints(60));
        assertEquals(60, Realms.freeStatPoints(30));
        assertEquals(210, Realms.freeStatPoints(60));
        assertEquals(4, Realms.skillSlots(1));
        assertEquals(6, Realms.skillSlots(3));
        assertEquals(8, Realms.skillSlots(6));
        assertEquals("Core Formation · Skin Tempering", Realms.display(30, 5));
        assertEquals("Bone Forging", Realms.display(0, 20));
    }

    @Test
    void rootModifiersAddUp() {
        Build body = build("Body", Element.EARTH, Map.of("body_refining", 60), Map.of(), Map.of(Stat.PHYSIQUE, 1), List.of());
        Profile p = ProfileCalculator.compute(body, CONTENT);
        assertEquals(215, p.stats().physique(), "5 + 210 free points");
        assertEquals((int) Math.round((200 + 215 * 40) * 1.7), p.maxHp(), "+1% per layer and +10% Immortal Body");
        assertEquals(0, p.barrier(), "no Protective Qi without Qi Refining");
        assertTrue(p.skills().stream().anyMatch(s -> s.id().equals("dharma_avatar")), "Dharma Body's root skill, no slot");
        assertEquals(0.70, p.block(), 1e-9, "capped");
    }

    @Test
    void buildsThatBreakTheRulesAreRefused() {
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 10, "fire", 20), Map.of(), Map.of(), List.of()))
                .contains("above its root"));
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 10, "fire", 10, "lightning", 10), Map.of(), Map.of(), List.of()))
                .contains("branch points"));
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 30, "iron_body", 5), Map.of(), Map.of(), List.of()))
                .contains("above its root"), "Body branches need Body Refining");
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 10, "fire", 10), Map.of(), Map.of(), List.of("meteor")))
                .contains("needs Fire Cultivation level 32"));
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 60, "fire", 60), Map.of(), Map.of(), List.of("sun_descends")))
                .contains("needs fork A"));
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 10, "fire", 10), Map.of(), Map.of(),
                List.of("fireball", "ember_flick", "flame_shield", "blazing_wave", "quick_slash"))).contains("At most 4 skills"));
        assertTrue(errors(build("x", Element.FIRE, Map.of("qi_refining", 10), Map.of(), Map.of(Stat.DAO_HEART, 1), List.of()))
                .contains("can't be bought"));
    }

    // ------------------------------------------------------------- Rewards

    @Test
    void upgradesChangeTheFightersSkillOnly() {
        Build fire = build("x", Element.FIRE, Map.of("qi_refining", 20, "fire", 20), Map.of(), Map.of(), List.of("fireball"));
        SkillDef upgraded = player(fire).skill("fireball");
        assertEquals(1.4, ((Effect.Damage) upgraded.effects().getFirst()).power(), 1e-9, "Fire Lv 14");
        assertEquals(1.2, ((Effect.Damage) CONTENT.skill("fireball").effects().getFirst()).power(), 1e-9);
    }

    @Test
    void forkRewardsFollowTheFork() {
        Build wrath = build("x", Element.LIGHTNING, Map.of("qi_refining", 30, "lightning", 30), Map.of("lightning", "B"), Map.of(), List.of("lightning_bolt"));
        Build chain = build("x", Element.LIGHTNING, Map.of("qi_refining", 30, "lightning", 30), Map.of("lightning", "A"), Map.of(), List.of("lightning_bolt"));
        Effect.Damage wrathBolt = (Effect.Damage) player(wrath).skill("lightning_bolt").effects().getFirst();
        Effect.Damage chainBolt = (Effect.Damage) player(chain).skill("lightning_bolt").effects().getFirst();
        assertEquals(1.7, wrathBolt.power(), 1e-9);
        assertNull(wrathBolt.chain(), "Heaven's Wrath Lv 24 drops the chain");
        assertEquals(0.7, chainBolt.chain().jumpPower(), 1e-9, "Lv 16 for both forks");
    }

    @Test
    void rewardsTheEngineDoesntSimulateAreListed() {
        Build phoenix = build("x", Element.FIRE, Map.of("qi_refining", 30, "fire", 30), Map.of("fire", "B"), Map.of(), List.of());
        assertTrue(ProfileCalculator.compute(phoenix, CONTENT).notSimulated().contains("Fire Cultivation Lv 24: Flame Shield heals when it breaks"));
    }

    @Test
    void resistanceIsCappedAt75Percent() {
        Build blood = build("x", Element.FIRE, Map.of("body_refining", 60, "blood", 60), Map.of("blood", "A"), Map.of(), List.of());
        // Thick Blood 60% + Body Refining 30% + Washed Marrow 5%.
        assertEquals(0.75, player(blood).resist(StatusType.BLEED), 1e-9);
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
                Element.FIRE, false, false, false, false, false, 0, false, 0, 0, false, "fireball", 3, 30, 0, null);
        DamageCalculator.Breakdown b = DamageCalculator.compute(mage, dummy, fireball, 0, 1);
        // Dummy: Physique 5 + 60 free + Iron Body 2 × 30 = 125, Divine Sense 5 + 30 = 35.
        // Spell def: 35 × 1.5 + 5 × 0.5 + 125 × (0.5 + 0.5 from Qi-Tempered Skin) = 180.
        // raw 1.2 × 495; defense 1 − 180 / (180 + 20 × Qi level 30); Fire counters Metal ×1.3; Fire root ×1.2;
        // Copper Skin: the dummy takes −10%.
        assertEquals(180, dummy.spellDef());
        double expected = 1.2 * 495 * (1 - 180.0 / 780) * 1.3 * 1.2 * 0.9;
        assertEquals((int) Math.round(expected), b.total());
        assertEquals(1.3, b.element());
        assertEquals(1.2, b.root());

        assertEquals((int) Math.round(expected * 1.5), DamageCalculator.compute(mage, dummy, fireball, 0, 1.5).total());
    }

    @Test
    void realmGapMultiplies() {
        assertEquals(1.0, DamageCalculator.realmGap(3, 3));
        assertEquals(0.6, DamageCalculator.realmGap(2, 3), 1e-9);
        assertEquals(0.36, DamageCalculator.realmGap(1, 3), 1e-9);
        assertEquals(1.4, DamageCalculator.realmGap(4, 3), 1e-9);
        assertEquals(Math.pow(0.6, 3), DamageCalculator.realmGap(1, 6), 1e-9, "at most 3 realms");
    }

    @Test
    void layerGapMultipliesPerLevel() {
        assertEquals(1.0, DamageCalculator.layerGap(30, 30));
        assertEquals(Math.pow(1.15, 5), DamageCalculator.layerGap(29, 24), 1e-9, "5 layers above");
        assertEquals(Math.pow(0.87, 5), DamageCalculator.layerGap(24, 29), 1e-9, "5 layers below");
        assertEquals(Math.pow(1.15, 15), DamageCalculator.layerGap(60, 10), 1e-9, "at most 15 levels");
    }

    @Test
    void skillsUseTheRealmOfTheirRoot() {
        Build dual = build("Dual", Element.METAL, Map.of("qi_refining", 30, "sword", 10, "body_refining", 10, "fist", 10),
                Map.of(), Map.of(), List.of("quick_slash", "jab"));
        Battle battle = new Battle(CONTENT, new Battle.Options(2, 1, Fighter.Side.PLAYER, false));
        Fighter dummy = enemy(ironDummy());
        battle.add(player(dual), new Script().on(1, b -> Action.skill("quick_slash", dummy), b -> Action.skill("jab", dummy)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains(": Quick Slash ") && l.contains("realm 1.00")), "Qi realm 3 = the dummy's realm");
        assertTrue(log.stream().anyMatch(l -> l.contains(": Jab ") && l.contains("realm 0.36")), "Body realm 1, two below");
    }

    // ------------------------------------------------------------------ AP

    @Test
    void firstRoundIsHalfApAndUpToTwoCarryOver() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 3, null, false));
        Script idle = new Script();
        battle.add(player(fireSwordsman()), idle);
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(List.of(4, 10, 10), idle.apAtStart, "round 1: half of 8; then 8 + 2 carried");
    }

    @Test
    void ambushersGetFullApInRoundOne() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 1, Fighter.Side.PLAYER, false));
        Script idle = new Script();
        battle.add(player(fireSwordsman()), idle);
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(List.of(8), idle.apAtStart);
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
        assertTrue(log.stream().anyMatch(l -> l.contains("Fire Swordsman's turn") && l.contains("3 Intent")), "capped at 3 below Sword Lv 30");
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
        int cost = (int) Math.ceil(swordsman.maxQi() * 0.08 * (1 - 0.0025 * 30));
        assertEquals(swordsman.maxQi() - cost, swordsman.qi(), "the Qi cost is still paid, with Qi Refining's discount");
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
    void ghostsStartWithASoulAndSummonsActFromTheNextRound() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 2, Fighter.Side.PLAYER, false));
        Fighter necro = player(ghost());
        Fighter dummy = enemy(ironDummy());
        assertEquals(1, necro.souls(), "Ghost Lv 4");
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
        Fighter other = enemy(build("Other", Element.METAL, Map.of("body_refining", 30), Map.of(), Map.of(), List.of()));
        battle.add(a, new Script());
        battle.add(tank, new Script());
        battle.add(other, new Script());
        tank.addStatus(StatusType.TAUNT, 1, 1, 0, 0);
        a.ap = 5;
        assertTrue(battle.whyNot(a, Action.skill("quick_slash", other)).contains("taunt"));
        assertNull(battle.whyNot(a, Action.skill("quick_slash", tank)));
    }
}
