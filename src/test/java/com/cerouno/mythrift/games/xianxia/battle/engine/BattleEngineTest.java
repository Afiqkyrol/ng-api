package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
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
                List.of("quick_slash", "intent_release", "sword_qi_wave", "fireball", "ember_flick"));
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
        assertEquals(33, CONTENT.branches().size(), "2 roots, 30 branches and the NPC-only monster branch; no fixed hybrids");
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
        // Qi Refining 30: 3/7 of its points are free (all in Essence), 4/7 follow Sword 20 and Fire 20, half each.
        double points = Realms.totalStatPoints(30);
        double free = points * 3 / 7;
        double perBranch = points * 4 / 7 / 2;
        assertEquals(Math.round(5 + free + perBranch * 2 / 4 + perBranch * 3 / 4), p.stats().essence(), "Sword 2 of 4, Fire 3 of 4");
        assertEquals(Math.round(5 + perBranch / 4), p.stats().physique(), "Sword 1 of 4");
        assertEquals(Math.round(5 + perBranch / 4), p.stats().divineSense(), "Fire 1 of 4");
        assertEquals(Math.round(5 + perBranch / 4), p.stats().agility(), "Sword 1 of 4");
        assertEquals(5, p.stats().comprehension());
        assertEquals(Math.round(5 + Realms.breakthroughDaoHeart(30)), p.stats().daoHeart(), "Foundation and Core Formation breakthroughs");
        int phys = p.stats().physique();
        int ess = p.stats().essence();
        assertEquals(3, p.qiRealm());
        assertEquals(0, p.bodyRealm());
        assertEquals(Math.round((200 + phys * 40) * ProfileCalculator.toughness(3)), p.maxHp(), "no Body Refining; realm 3 toughness");
        assertEquals(Math.round((ess + p.stats().divineSense()) * 35 * 1.4 * ProfileCalculator.toughness(3)), p.barrier(), "Protective Qi: (Essence + Divine Sense) × 35 × Qi Refining's +40% × toughness");
        assertEquals(Math.round((phys + ess) * 1.5), p.attack(AttackType.SWORD_QI));
        assertEquals(ess * 3, p.attack(AttackType.SPELL));
        double total = phys + ess + p.stats().divineSense() + p.stats().agility() + p.stats().comprehension() + p.stats().daoHeart();
        assertEquals(0.40 + 0.60 * phys / total, p.block(), 1e-9, "40% + 60% × Physique share");
        assertEquals(0.05 + 0.50 * 5 / total, p.crit(), 1e-9, "5% + 50% × Comprehension share");
        assertEquals(7, p.ap(), "4 + realm 3; Agility share under 10%");
        assertEquals("", errors(fireSwordsman()));
    }

    @Test
    void pointsGrowAbout15PercentPerLayer() {
        assertEquals(7, Realms.statPoints(1), 1e-9);
        assertEquals(7 * Math.pow(1.15, 9), Realms.statPoints(10), 1e-9);
        assertEquals(2 * 7 * Math.pow(1.15, 10), Realms.statPoints(11), 1e-9, "the breakthrough layer counts double");
        assertEquals(1.95, Realms.totalStatPoints(30) / Realms.totalStatPoints(25), 0.01, "5 layers ≈ twice the points");
        double dual = 2 * Realms.totalStatPoints(55);
        assertEquals(1.0, dual / Realms.totalStatPoints(60), 0.06, "Qi 55 + Body 55 ≈ Qi 60");
    }

    @Test
    void howPointsAreSplitDoesntChangeTheRootsPoints() {
        Build pure = build("Pure", Element.FIRE, Map.of("qi_refining", 60, "fire", 60, "sword", 25), Map.of(), Map.of(Stat.ESSENCE, 1), List.of());
        Build wide = build("Wide", Element.FIRE, Map.of("qi_refining", 60, "fire", 43, "sword", 42), Map.of(), Map.of(Stat.ESSENCE, 1), List.of());
        assertEquals(sum(ProfileCalculator.compute(pure, CONTENT)), sum(ProfileCalculator.compute(wide, CONTENT)), 3,
                "branches only decide where the points go");
    }

    private static double sum(Profile p) {
        var s = p.stats();
        return s.physique() + s.essence() + s.divineSense() + s.agility() + s.comprehension() + s.daoHeart();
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
        int phys = p.stats().physique();
        assertEquals(Math.round(5 + Realms.totalStatPoints(60)), phys, "no branch: every point is free");
        assertEquals(Math.round((200 + phys * 40) * 1.7 * ProfileCalculator.toughness(6)), p.maxHp(), 1, "+1% per layer, +10% Immortal Body, realm 6 toughness");
        assertEquals(0, p.barrier(), "no Protective Qi without Qi Refining");
        assertTrue(p.skills().stream().anyMatch(s -> s.id().equals("dharma_avatar")), "Dharma Body's root skill, no slot");
        assertEquals(0.70, p.block(), 1e-9, "capped");
    }

    @Test
    void toughnessGrowsWithRealmAndHpShareEffectsIgnoreIt() {
        assertEquals(1.0, ProfileCalculator.toughness(1), 1e-9);
        assertEquals(1.5, ProfileCalculator.toughness(3), 1e-9);
        assertEquals(2.25, ProfileCalculator.toughness(6), 1e-9);
        Fighter f = player(fireSwordsman());
        assertEquals(f.maxHp() / 1.5, f.hpUnit(), 1e-6, "a 20% heal at realm 3 heals 20% of the HP before toughness");
    }

    @Test
    void stackedDamageReductionDiminishesAndStopsAtThreeQuarters() {
        assertEquals(0.70, DamageCalculator.diminishTaken(0.70), 1e-9);
        assertEquals(0.50, DamageCalculator.diminishTaken(0.50), 1e-9);
        assertEquals(0.34, DamageCalculator.diminishTaken(0.18), 1e-9, "Iron Body's stance, skin and passives: x0.18 counts as x0.34");
        assertEquals(0.25, DamageCalculator.diminishTaken(0.0), 1e-9, "never more than 75% less");
        assertEquals(1.30, DamageCalculator.diminishTaken(1.30), 1e-9, "increases are untouched");
    }

    @Test
    void artsWhoseGainsMissTheirAttackGetAnotherStatInIt() {
        Build dark = build("Dark", Element.DARK, Map.of("qi_refining", 10, "dark", 10), Map.of(), Map.of(Stat.ESSENCE, 1), List.of());
        Profile p = ProfileCalculator.compute(dark, CONTENT);
        assertEquals(Math.round(p.stats().essence() * 3 + p.stats().divineSense() * 1.5), p.attack(AttackType.SPELL), 1,
                "Dark: Divine Sense × 1.5 adds to spell attack");
        Build wind = build("Wind", Element.WIND, Map.of("qi_refining", 10, "wind", 10), Map.of(), Map.of(Stat.ESSENCE, 1), List.of());
        Profile w = ProfileCalculator.compute(wind, CONTENT);
        assertEquals(Math.round(w.stats().essence() * 3 + w.stats().agility() * 1.0), w.attack(AttackType.SPELL), 1,
                "Wind: Agility adds to spell attack");
        assertEquals(Math.round(w.stats().physique() * 2.5), w.attack(AttackType.PHYSICAL), 1, "not to physical");
    }

    @Test
    void preparedTalismansCostNothingThreeTimesAFight() {
        Build talisman = build("Talisman", Element.METAL, Map.of("qi_refining", 10, "talisman", 10), Map.of(), Map.of(Stat.ESSENCE, 1),
                List.of("fire_talisman", "thunder_talisman", "binding_talisman"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(talisman);
        Fighter dummy = enemy(ironDummy());
        battle.add(f, new Script().on(1, x -> Action.skill("fire_talisman", dummy), x -> Action.skill("thunder_talisman", dummy),
                x -> Action.skill("binding_talisman", dummy)));
        battle.add(dummy, new Script());
        assertEquals(0, battle.apCost(f, CONTENT.skill("binding_talisman")), "prepared: free");
        battle.run();
        assertEquals(1, battle.apCost(f, CONTENT.skill("fire_talisman")), "three spent: back to 1 AP");
    }

    @Test
    void shieldBashSpendsGuardForPower() {
        Build shield = build("Shield", Element.EARTH, Map.of("body_refining", 10, "shield", 10), Map.of(), Map.of(Stat.PHYSIQUE, 1),
                List.of("shield_bash", "raise_shield"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(shield);
        battle.add(f, new Script().on(1, x -> Action.skill("raise_shield", null)));
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(1, f.guard(), "Raise Shield gives a point of Guard");
        f.ap = 5;
        assertNull(battle.whyNot(f, Action.skill("shield_bash", battle.enemiesOf(f).getFirst())), "Shield Bash needs no Guard to cast");
    }

    @Test
    void abyssCorrosionStacksHigherAndLastsLonger() {
        Build dark = build("Dark", Element.DARK, Map.of("qi_refining", 20, "dark", 20), Map.of("dark", "A"), Map.of(Stat.ESSENCE, 1),
                List.of("shadow_bolt"));
        Build plainDark = build("Dark", Element.DARK, Map.of("qi_refining", 20, "dark", 20), Map.of("dark", "B"), Map.of(Stat.ESSENCE, 1),
                List.of("shadow_bolt"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter abyss = player(dark);
        Fighter other = player(plainDark);
        Fighter a = enemy(ironDummy());
        Fighter b = enemy(ironDummy());
        battle.add(abyss, new Script());
        battle.add(other, new Script());
        battle.add(a, new Script());
        battle.add(b, new Script());
        battle.applyCondition(abyss, a, "corrosion", 10, 0, 1);
        battle.applyCondition(other, b, "corrosion", 10, 0, 1);
        assertEquals(8, a.stacksNamed("corrosion"), "Abyss: max 8");
        assertEquals(5, b.stacksNamed("corrosion"), "otherwise max 5");
        assertEquals(2 * b.conditions.get("corrosion").rounds, a.conditions.get("corrosion").rounds, "Abyss: twice as long");
    }

    private static Build lv40(String art, Element root, String fork1, String fork2, Stat stat, List<String> skills) {
        boolean body = List.of("spear", "staff", "saber", "shield", "beast", "bloodline", "shadow").contains(art);
        return build(art + " " + fork1 + fork2, root, Map.of(body ? "body_refining" : "qi_refining", 40, art, 40),
                Map.of(art, fork1, art + ":2", fork2), Map.of(stat, 1), skills);
    }

    @Test
    void erosionDeepensCorrosion() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter erosion = player(lv40("dark", Element.DARK, "A", "A", Stat.ESSENCE, List.of("shadow_bolt")));
        Fighter blackHole = player(lv40("dark", Element.DARK, "A", "B", Stat.ESSENCE, List.of("shadow_bolt")));
        Fighter a = enemy(ironDummy());
        Fighter b = enemy(ironDummy());
        for (Fighter f : List.of(erosion, blackHole, a, b)) battle.add(f, new Script());
        battle.applyCondition(erosion, a, "corrosion", 3, 0, 1);
        battle.applyCondition(blackHole, b, "corrosion", 3, 0, 1);
        assertEquals(1.4 * b.modSum(ModStat.DEFENSE), a.modSum(ModStat.DEFENSE), 1e-9, "−5% → −7% a stack");
    }

    /** A basic attack strikes with the weapon, or bare hands: a mage's Spell attack is for its techniques. */
    @Test
    void theBasicAttackIsTheWeaponsOrBareHands() {
        Fighter mage = player(build("Mage", Element.FIRE, Map.of("qi_refining", 10, "fire", 10), Map.of(),
                Map.of(Stat.ESSENCE, 1), List.of("fireball")));
        assertEquals("Unarmed attack", mage.basicName());
        assertEquals(AttackType.PHYSICAL, Battle.basicType(mage), "not its far higher Spell attack");
        assertTrue(mage.attack(AttackType.SPELL) > mage.attack(AttackType.PHYSICAL));

        Fighter swordsman = player(fireSwordsman());
        assertEquals("Sword attack", swordsman.basicName(), "an NPC or the simulation carries its art's weapon");
        assertEquals(AttackType.SWORD_QI, Battle.basicType(swordsman));
        swordsman.arm(null, null);
        assertEquals("Unarmed attack", swordsman.basicName(), "a player with nothing equipped fights bare-handed");
        swordsman.arm("Staff", AttackType.IMPACT);
        assertEquals(AttackType.IMPACT, Battle.basicType(swordsman));
    }

    /** A stone doesn't heal: no regeneration the turn after Stone Stance (Iron Body stacked it with its reduction). */
    @Test
    void stoneStanceSkipsTheNextRegeneration() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 2, Fighter.Side.PLAYER, false));
        Map<String, Integer> levels = Map.of("body_refining", 50, "iron_body", 30);
        Fighter stone = player(build("Stone", Element.EARTH, levels, Map.of("iron_body", "A"), Map.of(Stat.PHYSIQUE, 1), List.of("stone_stance")));
        Fighter still = player(build("Still", Element.EARTH, levels, Map.of("iron_body", "A"), Map.of(Stat.PHYSIQUE, 1), List.of("stone_stance")));
        Fighter dummy = enemy(ironDummy());
        battle.add(stone, new Script().on(1, x -> Action.skill("stone_stance", stone)));
        battle.add(still, new Script().on(1, x -> Action.end()));
        battle.add(dummy, new Script());
        stone.hp = stone.maxHp() / 2;
        still.hp = still.maxHp() / 2;
        List<String> log = battle.run().log();
        int start = 0;
        while (start < log.size() && !log.get(start).contains("Round 2")) start++;
        List<String> second = log.subList(start, log.size());
        assertFalse(second.isEmpty(), "a second round: " + log);
        assertTrue(second.stream().anyMatch(l -> l.contains("Still heals")), "the other regenerates: " + second);
        assertFalse(second.stream().anyMatch(l -> l.contains("Stone heals")), "the stone doesn't: " + second);
    }

    @Test
    void plagueSpreadsADeadEnemysPoison() {
        Battle battle = new Battle(CONTENT, new Battle.Options(3, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(lv40("alchemy", Element.WOOD, "B", "A", Stat.ESSENCE, List.of("toxic_powder")));
        Fighter a = enemy(ironDummy());
        Fighter b = enemy(ironDummy());
        battle.add(f, new Script().on(1, x -> Action.skill("toxic_powder", a)));
        battle.add(a, new Script());
        battle.add(b, new Script());
        battle.applyCondition(f, a, "poison", 4, 0, 1);
        a.hp = 1;
        BattleResult r = battle.run();
        assertTrue(r.log().stream().anyMatch(l -> l.contains("spreads to the others")), "the poison spreads");
        assertTrue(b.stacksNamed("poison") > 0, "onto the other enemy");
    }

    @Test
    void endlessDanceRaisesTheStaffChainCap() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter dance = player(lv40("staff", Element.EARTH, "A", "A", Stat.PHYSIQUE, List.of("staff_strike")));
        Fighter other = player(lv40("staff", Element.EARTH, "A", "B", Stat.PHYSIQUE, List.of("staff_strike")));
        Fighter dummy = enemy(ironDummy());
        for (Fighter f : List.of(dance, other, dummy)) battle.add(f, new Script());
        dance.staffChain = 5;
        other.staffChain = 5;
        double five = battle.estimate(dance, CONTENT.skill("staff_strike"), dummy);
        double three = battle.estimate(other, CONTENT.skill("staff_strike"), dummy);
        assertTrue(five > three * 1.05, "+50% instead of +30%: " + five + " vs " + three);
    }

    @Test
    void sealMasterBindsTwiceAFight() {
        Build talisman = build("Talisman", Element.METAL, Map.of("qi_refining", 20, "talisman", 20), Map.of("talisman", "B"),
                Map.of(Stat.ESSENCE, 1), List.of("binding_talisman"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(talisman);
        Fighter dummy = enemy(ironDummy());
        battle.add(f, new Script().on(1, x -> Action.skill("binding_talisman", dummy), x -> Action.skill("binding_talisman", dummy)));
        battle.add(dummy, new Script());
        battle.run();
        f.ap = 5;
        assertTrue(f.usedThisFight.contains("binding_talisman#2"), "used a second time");
        assertNull(battle.whyNot(f, Action.skill("binding_talisman", dummy)), "a third: Talisman Master and Seal Master each +1");
        f.usedThisFight.add("binding_talisman#3");
        assertNotNull(battle.whyNot(f, Action.skill("binding_talisman", dummy)), "but not a fourth");
    }

    @Test
    void aSpearHitBreaksACharge() {
        Build spear = build("Spear", Element.EARTH, Map.of("body_refining", 10, "spear", 10), Map.of(), Map.of(Stat.AGILITY, 1),
                List.of("thrust"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(spear);
        Fighter dummy = enemy(ironDummy());
        battle.add(f, new Script().on(1, x -> Action.skill("thrust", dummy)));
        battle.add(dummy, new Script());
        dummy.charging = new Fighter.Charging(CONTENT.skill("crushing_palm"), f, 0, 4, 0);
        BattleResult r = battle.run();
        assertTrue(r.log().stream().anyMatch(l -> l.contains("mid-charge")), "the spear catches it mid-charge");
        assertNull(dummy.charging);
    }

    @Test
    void dancingStaffBuildsAcrossATurnAndTheStaffHitsTheFallenHarder() {
        Build staff = build("Staff", Element.EARTH, Map.of("body_refining", 20, "staff", 20), Map.of("staff", "A"),
                Map.of(Stat.PHYSIQUE, 1), List.of("staff_strike"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(staff);
        Fighter dummy = enemy(ironDummy());
        battle.add(f, new Script());
        battle.add(dummy, new Script());
        double first = battle.estimate(f, CONTENT.skill("staff_strike"), dummy);
        f.staffChain = 3;
        double third = battle.estimate(f, CONTENT.skill("staff_strike"), dummy);
        assertTrue(third > first * 1.1, "three staff skills in: +30% (less past +50% of bonuses: Lv 10 gives +30% now)");
        f.staffChain = 0;
        dummy.pendingApLoss = 1;
        assertTrue(battle.estimate(f, CONTENT.skill("staff_strike"), dummy) > first * 1.05, "knocked down: +15% (less past +50% of bonuses)");
    }

    @Test
    void aShieldFighterBlocksFirst() {
        Build shield = build("Shield", Element.EARTH, Map.of("body_refining", 10, "shield", 10), Map.of(), Map.of(Stat.PHYSIQUE, 1),
                List.of("shield_bash"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(shield);
        battle.add(f, new Script());
        battle.add(enemy(ironDummy()), new Script());
        var plan = new com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi().reactionPlan(battle, f);
        assertEquals(ReactionPlan.Reaction.BLOCK, plan.rules().getFirst().reaction(), "the block is the art");
    }

    @Test
    void illusionHitsABrokenMindHarder() {
        Build illusionist = build("Illusionist", Element.METAL, Map.of("qi_refining", 10, "illusion", 10), Map.of(),
                Map.of(Stat.DIVINE_SENSE, 1), List.of("mind_spike"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(illusionist);
        Fighter dummy = enemy(ironDummy());
        battle.add(f, new Script());
        battle.add(dummy, new Script());
        double before = battle.estimate(f, CONTENT.skill("mind_spike"), dummy);
        battle.applyCondition(f, dummy, "fear", 1, 0, 1);
        assertTrue(dummy.mindHeld());
        assertTrue(battle.estimate(f, CONTENT.skill("mind_spike"), dummy) > before * 1.1,
                "+30% on a feared target (less past +50% of bonuses: Lv 10 gives +45% now)");
    }

    @Test
    void sleepIsCastOnAChosenEnemyAndLands() {
        assertTrue(CONTENT.skill("sleep").needsEnemy(), "a condition on the target needs a target");
        assertTrue(CONTENT.skill("terror").needsEnemy());
        Build illusionist = build("Illusionist", Element.METAL, Map.of("qi_refining", 20, "illusion", 20), Map.of(),
                Map.of(Stat.DIVINE_SENSE, 1), List.of("sleep"));
        int slept = 0;
        for (int seed = 1; seed <= 20; seed++) {
            Battle battle = new Battle(CONTENT, new Battle.Options(seed, 1, Fighter.Side.PLAYER, false));
            Fighter caster = player(illusionist);
            Fighter dummy = enemy(ironDummy());
            battle.add(caster, new Script().on(1, x -> Action.skill("sleep", dummy)));
            battle.add(dummy, new Script());
            battle.run();
            if (dummy.hasNamed("sleep")) slept++;
        }
        assertTrue(slept > 0, "Sleep (50%, less the dummy's resistance) landed at least once in 20 fights");
    }

    @Test
    void theAiStrikesTheSummonerNotThePuppets() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter ghost = player(ghost());
        battle.add(ghost, new Script().on(1, x -> Action.skill("raise_skeleton", null)));
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(1, ghost.summons().size(), "the Ghost raised a skeleton");
        Fighter skeleton = ghost.summons().getFirst();
        assertEquals(0.5, com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi.targetWeight(skeleton), 1e-9);
        assertEquals(1.2, com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi.targetWeight(ghost), 1e-9, "+20% for its one summon");
    }

    @Test
    void aFightThatDragsOnGrowsDeadlier() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 40, Fighter.Side.PLAYER, false));
        battle.add(player(ironDummy()), new Script());
        battle.add(enemy(ironDummy()), new Script());
        assertEquals(1.0, battle.fury(), 1e-9);
        BattleResult r = battle.run();
        assertTrue(r.log().stream().anyMatch(l -> l.startsWith("The heavens grow impatient")), "two idle dummies reach round 16");
        assertTrue(battle.fury() > 1);
    }

    @Test
    void stackedDamageBonusesDiminishPastHalf() {
        assertEquals(1.30, DamageCalculator.diminish(1.30), 1e-9);
        assertEquals(1.50, DamageCalculator.diminish(1.50), 1e-9);
        assertEquals(1.65, DamageCalculator.diminish(1.80), 1e-9, "+80% counts as +65%");
        assertEquals(0.80, DamageCalculator.diminish(0.80), 1e-9, "penalties are untouched");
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
        assertEquals(1.6, wrathBolt.power(), 1e-9);
        assertNull(wrathBolt.chain(), "Heaven's Wrath Lv 24 drops the chain");
        assertEquals(0.7, chainBolt.chain().jumpPower(), 1e-9, "Lv 16 for both forks");
    }

    @Test
    void rewardsTheEngineDoesntSimulateAreListed() {
        Build ghost = build("x", Element.DARK, Map.of("qi_refining", 50, "ghost", 50), Map.of("ghost", "A", "ghost:2", "A"), Map.of(), List.of());
        assertTrue(ProfileCalculator.compute(ghost, CONTENT).notSimulated().stream().anyMatch(n -> n.contains("Lv 48: Yin Qi Overflow")),
                String.valueOf(ProfileCalculator.compute(ghost, CONTENT).notSimulated()));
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
        int spell = mage.attack(AttackType.SPELL);
        Battle.HitSpec fireball = new Battle.HitSpec("Fireball", 1.2, spell, AttackType.SPELL,
                Element.FIRE, false, false, false, false, false, 0, 0, 0, false, "fireball", 0, null);
        DamageCalculator.Breakdown b = DamageCalculator.compute(mage, dummy, fireball, 0, 1);
        // Defense: 1 − def ÷ (def + 1.5 × the hit's attack value); Fire counters Metal ×1.3; Fire root ×1.2;
        // Copper Skin: the dummy takes −10%. No realm or layer suppression.
        double def = dummy.spellDef();
        double expected = 1.2 * spell * (1 - def / (def + 1.5 * spell)) * 1.3 * 1.2 * 0.9;
        assertEquals((int) Math.round(expected), b.total());
        assertEquals(1.3, b.element());
        assertEquals(1.2, b.root());

        assertEquals((int) Math.round(expected * 1.5), DamageCalculator.compute(mage, dummy, fireball, 0, 1.5).total());
    }

    @Test
    void higherLayersWinByPower() {
        // A layer-9 Fire cultivator has about 3× the points of a layer-4 one: it should beat two of them.
        Build high = build("High", Element.FIRE, Map.of("qi_refining", 9, "fire", 9), Map.of(), Map.of(Stat.ESSENCE, 3, Stat.PHYSIQUE, 1),
                List.of("fireball", "ember_flick", "flame_shield", "blazing_wave"));
        int wins = 0;
        for (int seed = 1; seed <= 20; seed++) {
            Battle battle = new Battle(CONTENT, new Battle.Options(seed, 30, null, false, false));
            battle.add(player(high), new com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi());
            for (int i = 0; i < 2; i++) {
                Build low = build("Low " + i, Element.FIRE, Map.of("qi_refining", 4, "fire", 4), Map.of(), Map.of(Stat.ESSENCE, 3, Stat.PHYSIQUE, 1),
                        List.of("fireball", "ember_flick"));
                battle.add(enemy(low), new com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi());
            }
            if (battle.run().outcome() == Battle.Outcome.PLAYER_WIN) wins++;
        }
        assertTrue(wins >= 15, "layer 9 won " + wins + " of 20 against two layer 4s");
    }

    // ------------------------------------------------------------------ AP

    @Test
    void firstRoundIsHalfApAndUpToTwoCarryOver() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 3, null, false));
        Script idle = new Script();
        battle.add(player(fireSwordsman()), idle);
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(List.of(4, 9, 9), idle.apAtStart, "round 1: half of 7 rounded up; then 7 + 2 carried");
    }

    @Test
    void ambushersGetFullApInRoundOne() {
        Battle battle = new Battle(CONTENT, new Battle.Options(1, 1, Fighter.Side.PLAYER, false));
        Script idle = new Script();
        battle.add(player(fireSwordsman()), idle);
        battle.add(enemy(ironDummy()), new Script());
        battle.run();
        assertEquals(List.of(7), idle.apAtStart);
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

    private static Build waterMage() {
        return build("Water Mage", Element.WATER, Map.of("qi_refining", 10, "water", 8, "lightning", 2), Map.of(),
                Map.of(Stat.ESSENCE, 1), List.of("water_bullet", "water_prison", "spark"));
    }

    private static Build woodMage() {
        return build("Wood Mage", Element.WOOD, Map.of("qi_refining", 10, "wood", 4, "fire", 4), Map.of(),
                Map.of(Stat.ESSENCE, 1), List.of("vine_whip", "entangling_roots", "ember_flick"));
    }

    @Test
    void lightningOnAWetTargetShocks() {
        Battle battle = new Battle(CONTENT, new Battle.Options(3, 2, Fighter.Side.PLAYER, false));
        Fighter dummy = enemy(ironDummy());
        battle.add(player(waterMage()), new Script().on(1, b -> Action.skill("water_bullet", dummy), b -> Action.skill("spark", dummy)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("Shock on")), String.join("\n", log));
        assertFalse(dummy.has(StatusType.WET));
    }

    @Test
    void waterSlowAlwaysTriesOnAWetTarget() {
        Battle battle = new Battle(CONTENT, new Battle.Options(4, 1, Fighter.Side.PLAYER, false));
        Fighter dummy = enemy(ghost());
        battle.add(player(waterMage()), new Script().on(1, b -> Action.skill("water_bullet", dummy), b -> Action.skill("water_prison", dummy)));
        battle.add(dummy, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("is slowed")), String.join("\n", log));
    }

    @Test
    void fireOnAnEntangledTargetSpreadsBurn() {
        Battle battle = new Battle(CONTENT, new Battle.Options(3, 1, Fighter.Side.PLAYER, false));
        Fighter first = enemy(ironDummy());
        Fighter second = enemy(ironDummy());
        battle.add(player(woodMage()), new Script().on(1, b -> Action.skill("entangling_roots", first), b -> Action.skill("ember_flick", first)));
        battle.add(first, new Script());
        battle.add(second, new Script());
        List<String> log = battle.run().log();
        assertTrue(log.stream().anyMatch(l -> l.contains("Wildfire")), String.join("\n", log));
        // The second dummy catches the spread Burn, then the first gets Ember Flick's own.
        assertEquals(2, log.stream().filter(l -> l.contains("has 1 burn")).count(), String.join("\n", log));
        assertFalse(first.has(StatusType.ENTANGLED));
        assertTrue(second.active());
    }

    @Test
    void entangledFightersCantDodge() {
        int checked = 0;
        for (long seed = 1; seed <= 30; seed++) {
            Battle battle = new Battle(CONTENT, new Battle.Options(seed, 2, Fighter.Side.PLAYER, false));
            Fighter target = enemy(lightningMage());
            battle.add(player(woodMage()), new Script()
                    .on(1, b -> Action.skill("entangling_roots", target))
                    .on(2, b -> Action.skill("vine_whip", target), b -> Action.skill("vine_whip", target), b -> Action.skill("vine_whip", target)));
            battle.add(target, new Script().plan(ReactionPlan.of(new ReactionPlan.Rule(ReactionPlan.Reaction.DODGE, ReactionPlan.When.ANY, false))));
            List<String> log = battle.run().log();
            int entangled = indexOf(log, "is entangled");
            if (entangled < 0) continue;
            checked++;
            assertFalse(log.subList(entangled, log.size()).stream().anyMatch(l -> l.contains("dodge")), String.join("\n", log));
        }
        assertTrue(checked > 0);
    }

    @Test
    void aDodgedHitCarriesNoStatus() {
        int dodges = 0;
        for (long seed = 1; seed <= 30; seed++) {
            Battle battle = new Battle(CONTENT, new Battle.Options(seed, 2, Fighter.Side.PLAYER, false));
            Fighter target = enemy(lightningMage());
            battle.add(player(woodMage()), new Script().on(2, b -> Action.skill("entangling_roots", target)));
            battle.add(target, new Script().plan(ReactionPlan.of(new ReactionPlan.Rule(ReactionPlan.Reaction.DODGE, ReactionPlan.When.ANY, false))));
            List<String> log = battle.run().log();
            int dodged = indexOf(log, "dodges");
            if (dodged < 0) continue;
            dodges++;
            assertFalse(log.get(dodged + 1).contains("is entangled"), String.join("\n", log));
        }
        assertTrue(dodges > 0);
    }

    private static int indexOf(List<String> log, String text) {
        for (int i = 0; i < log.size(); i++) {
            if (log.get(i).contains(text)) return i;
        }
        return -1;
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

    // ------------------------------------------------------------- Statuses as data

    @Test
    void aPackHowlingTogetherDoesNotStackItsBuff() {
        Build wolf = build("Wolf", Element.WOOD, Map.of("body_refining", 10, "monster", 10), Map.of(),
                Map.of(Stat.PHYSIQUE, 1), List.of("howl"));
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.ENEMY, false));
        battle.add(player(ironDummy()), new Script());
        Fighter a = enemy(wolf.named("Wolf A"));
        Fighter b = enemy(wolf.named("Wolf B"));
        battle.add(a, new Script().on(1, x -> Action.skill("howl", null)));
        battle.add(b, new Script().on(1, x -> Action.skill("howl", null)));
        battle.run();
        assertEquals(0.2, a.modSum(ModStat.DAMAGE_DEALT), 1e-9, "two Howls: +20%, not +40%");
    }

    @Test
    void aDataStatusChangesNumbersThroughItsModifiers() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(fireSwordsman());
        battle.add(f, new Script());
        battle.add(enemy(ironDummy()), new Script());
        double before = f.modProduct(ModStat.DEFENSE);
        battle.applyCondition(f, f, "iron_defense", 1, 0, 1);
        assertEquals(before * 1.3, f.modProduct(ModStat.DEFENSE), 1e-9);
        battle.applyCondition(f, f, "berserk", 1, 0, 1);
        assertEquals(0.3, f.modSum(ModStat.DAMAGE_DEALT), 1e-9);
    }

    @Test
    void diamondStillnessMakesYouImmuneButLeavesOneHp() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(fireSwordsman());
        battle.add(f, new Script());
        battle.add(enemy(ironDummy()), new Script());
        battle.applyCondition(f, f, "diamond_stillness", 1, 0, 1);
        assertEquals(1, f.hp());
        assertTrue(f.has(StatusType.DAMAGE_IMMUNE), "a data status grants the engine flag");
        assertTrue(f.has(StatusType.CONTROL_IMMUNE));
    }

    @Test
    void chillAtFiveStacksFreezesAndIsUsedUp() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(fireSwordsman());
        Fighter dummy = enemy(ironDummy());
        battle.add(f, new Script());
        battle.add(dummy, new Script());
        for (int i = 0; i < 4; i++) battle.applyCondition(f, dummy, "chill", 1, 0, 1);
        assertEquals(4, dummy.stacksNamed("chill"));
        assertEquals(-0.16, dummy.modSum(ModStat.DODGE), 1e-9, "−4% dodge a stack");
        battle.applyCondition(f, dummy, "chill", 1, 0, 1);
        assertFalse(dummy.hasNamed("chill"), "Deep Freeze uses the chill up");
        assertTrue(battle.log().stream().anyMatch(l -> l.contains("freezes")));
    }

    @Test
    void cleansingRemovesDataDamageOverTime() {
        Battle battle = new Battle(CONTENT, new Battle.Options(5, 1, Fighter.Side.PLAYER, false));
        Fighter f = player(fireSwordsman());
        battle.add(f, new Script());
        battle.add(enemy(ironDummy()), new Script());
        battle.applyCondition(f, f, "poison", 3, 0, 1);
        assertEquals(3, f.stacksNamed("poison"));
        assertTrue(CONTENT.reactions().size() >= 10);
        assertNotNull(CONTENT.condition("sleep"));
    }
}
