package com.cerouno.mythrift.games.ng.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the formulas against the worked examples and tables in the design docs. */
class RulesHelperTest {

    @Test
    void ranksFollowLevelAndJobsHaveTheirOwnLevels() {
        assertEquals("F", Ranks.of(1));
        assertEquals("E", Ranks.of(10));
        assertEquals("C", Ranks.of(35));
        assertEquals("A", Ranks.of(79));
        assertEquals("S", Ranks.of(80));
        assertArrayEquals(new int[]{1, 5}, Ranks.forOccupation("Shop vendor"));
        assertArrayEquals(new int[]{50, 79}, Ranks.forOccupation("Guild master of Velmoor"));
        assertArrayEquals(new int[]{1, 19}, Ranks.forOccupation("spear fighter"), "a fighter with no special title");
        assertEquals("High Orc", MonsterKinds.match("Scarred High Orc Chief").orElseThrow().name());
        assertEquals("Orc", MonsterKinds.match("Young Orc").orElseThrow().name());
        assertEquals("Dragon", MonsterKinds.match("Ancient Red Dragon").orElseThrow().name());
        assertTrue(MonsterKinds.match("Moss Beast").isEmpty());
        assertEquals(1, MonsterKinds.anomalyOvershoot(6, 10), "an anomalous orc is one level past the cap, never a High Orc");
        assertEquals(java.util.Optional.of("E"), Guild.nextRank("F", 5, 5, java.util.Set.of("F"), 0));
        assertEquals(java.util.Optional.empty(), Guild.nextRank("F", 5, 4, java.util.Set.of("F"), 0), "level 5 too");
        assertEquals(java.util.Optional.empty(), Guild.nextRank("D", 15, 22, java.util.Set.of("D"), 0), "C needs a C job done as its promotion test");
        assertEquals(java.util.Optional.of("C"), Guild.nextRank("D", 15, 22, java.util.Set.of("D", "C"), 0));
        assertEquals(java.util.Optional.empty(), Guild.nextRank("A", 30, 60, java.util.Set.of("A", "S"), 50), "S needs fame as well");
        assertEquals(java.util.Optional.empty(), Guild.nextRank(null, 50, 99, java.util.Set.of(), 100), "nobody unregistered has a rank to raise");
        assertEquals(9L, ActionResolver.readPrice("three copper a loaf", 3));
        assertEquals(300L, ActionResolver.readPrice("a silver a night", 3));
        assertEquals(20_500L, ActionResolver.readPrice("2 gold 5 silver", 4), "a price for the lot isn't multiplied");
        assertEquals(15L, ActionResolver.readPrice("15 cp", 1));
        assertNull(ActionResolver.readPrice("a fair price", 2), "nothing to read, so the AI's total is used");
        assertTrue(RulesHelper.fameReach(0).startsWith("unknown"));
        assertTrue(RulesHelper.fameReach(19).startsWith("unknown"));
        assertTrue(RulesHelper.fameReach(20).startsWith("known locally"));
        assertTrue(RulesHelper.fameReach(50).startsWith("known across the region"));
        assertTrue(RulesHelper.fameReach(80).startsWith("famous"));
        assertEquals("right eye", Limbs.choose("its eye", null));
        assertEquals("left eye", Limbs.choose("its eye", "right eye:put out"), "the other one next");
        assertNull(Limbs.choose("its eyes", "right eye:put out,left eye:put out"), "nothing left to take");
        assertEquals(15, Limbs.hitPenalty("right eye:put out"));
        assertEquals(30, Limbs.hitPenalty("right eye:put out,left eye:burned out"), "blind for good");
        assertTrue(Limbs.canRun("right eye:put out"));
        assertFalse(Limbs.canRun("right eye:put out,left eye:put out"), "nobody blind gets far");
        assertEquals(15, Limbs.easierToHit("right eye:put out,left eye:put out"));
        assertEquals(7, MonsterKinds.anomalyOvershoot(60, 90));
    }

    @Test
    void skillTemplatesSetEveryNumber() {
        var fireball = SkillTemplates.build(SkillTemplates.find("elemental_bolt").orElseThrow(), "basic", List.of("fire"), "A ball of fire.");
        assertEquals("burn", fireball.status());
        assertEquals(18, fireball.basePower());
        assertEquals(20, fireball.mpCost());
        assertEquals(2, fireball.cooldownTurns());
        assertTrue(fireball.description().contains("Leaves the target burning for 3 turns, taking 25% of the attack's power each turn, which grows with INT"), fireball.description());
        assertEquals(14.5, SkillTemplates.damagePerTurn(SkillTemplates.status("burn").orElseThrow(), 58));
        assertEquals(22, SkillTemplates.basePowerOf(SkillTemplates.build(SkillTemplates.find("hex").orElseThrow(), "basic", List.of("dark"), "")));

        assertEquals(22, SkillTemplates.build(SkillTemplates.find("strike").orElseThrow(), "basic", List.of(), "").basePower());
        assertEquals(0, SkillTemplates.build(SkillTemplates.find("strike").orElseThrow(), "basic", List.of(), "").cooldownTurns());
        assertNull(SkillTemplates.build(SkillTemplates.find("bolt").orElseThrow(), "basic", List.of(), ""), "a spell needs an element");
        assertTrue(SkillTemplates.find("laser").isEmpty());
        assertEquals("basic", SkillTemplates.tierForLevel("ultimate", 8));
        assertEquals("advanced", SkillTemplates.tierForLevel("ultimate", 45));
        assertEquals("ultimate", SkillTemplates.tierForLevel("ultimate", 70));
    }

    @Test
    void statusesRefreshAndChangeTheNumbers() {
        var burn = SkillTemplates.status("burn").orElseThrow();
        assertEquals("slow:2,burn:3:14", SkillTemplates.with("burn:1:9,slow:2", burn, 14));
        assertEquals(14, SkillTemplates.damageOf("burn:3:14"));
        assertEquals(0, SkillTemplates.damageOf("slow:2"));
        assertEquals(3, SkillTemplates.turnsLeft("burn:3:14"));
        assertEquals("burning, slowed", SkillTemplates.describe("burn:1,slow:2"));
        assertEquals(0.5, SkillTemplates.incomingMultiplier(List.of("guard")));
        assertEquals(30, SkillTemplates.hitPenalty(List.of("blind")));
        assertEquals(15, SkillTemplates.easierToHit(List.of("slow")));
        assertTrue(SkillTemplates.losesAction(List.of("stun")));
        assertFalse(SkillTemplates.losesAction(List.of("burn")));
        assertTrue(SkillTemplates.silenced(List.of("silence")));
    }

    @Test
    void limbsKnowWhichOneIsMeant() {
        assertEquals("right arm", Limbs.choose("arm", null));
        assertEquals("right arm", Limbs.choose("sword arm", null));
        assertEquals("left arm", Limbs.choose("the arm holding its shield", null));
        assertEquals("left leg", Limbs.choose("left leg", "right leg:cut off"));
        assertEquals("left hand", Limbs.choose("hand", "right arm:cut off"));
        assertEquals("right foot", Limbs.choose("ankle", null));
        assertEquals("tail", Limbs.choose("tail", null));
        assertNull(Limbs.choose("tail", "tail:cut off"));
        assertNull(Limbs.choose("sword arm", "right hand:cut off"));
        assertNull(Limbs.choose("arm", "right arm:cut off,left arm:crushed"));
    }

    @Test
    void weakPointsAreNotLimbs() {
        // An eye is taken like a limb, so it isn't on this list.
        for (String part : List.of("neck", "throat", "armpit", "armor", "heart", "legend")) {
            assertFalse(Limbs.isLimb(part), part);
        }
        assertFalse(Limbs.isLimb(null));
        assertTrue(Limbs.isFormless("Green Slime"));
        assertFalse(Limbs.isFormless("High Orc"));
    }

    @Test
    void lostLimbsCostSomething() {
        assertEquals(1.0, Limbs.attackMultiplier(null));
        assertEquals(0.5, Limbs.attackMultiplier("right hand:cut off"));
        assertEquals(0.4, Limbs.attackMultiplier("right arm:cut off,left arm:cut off"), 0.001);
        assertEquals(15, Limbs.easierToHit("left leg:crushed"));
        assertEquals(30, Limbs.easierToHit("left leg:crushed,right foot:cut off,left wing:cut off"));
        assertTrue(Limbs.canRun("right arm:cut off"));
        assertFalse(Limbs.canRun("right foot:shattered"));
        assertEquals("right arm cut off, left leg crushed", Limbs.describe(Limbs.add("right arm:cut off", "left leg", Limbs.CRUSHED)));
    }

    @Test
    void failureOddsMatchTheLuckTable() {
        assertArrayEquals(new double[]{50, 35, 15}, RulesHelper.failureOdds(0));
        assertArrayEquals(new double[]{55, 35, 10}, RulesHelper.failureOdds(10));
        assertArrayEquals(new double[]{60, 35, 5}, RulesHelper.failureOdds(20));
        assertArrayEquals(new double[]{65, 30, 5}, RulesHelper.failureOdds(30));
        assertArrayEquals(new double[]{75, 20, 5}, RulesHelper.failureOdds(50));
        assertArrayEquals(new double[]{85, 10, 5}, RulesHelper.failureOdds(70));
        assertArrayEquals(new double[]{85, 10, 5}, RulesHelper.failureOdds(100));
    }

    @Test
    void critDamageMatchesTheDocExample() {
        assertEquals(2.5, RulesHelper.critDamage(25));
        assertEquals(3.0, RulesHelper.critDamage(50));
        assertEquals(3.0, RulesHelper.critDamage(168), "never above 300%");
    }

    @Test
    void combatCapsHold() {
        assertEquals(0.75, RulesHelper.physicalMitigation(100_000, 1));
        assertEquals(0.36, RulesHelper.physicalMitigation(25, 1), 0.01, "a level 1 monster's armor of 25 blocks about a third against a level 1 attacker");
        assertEquals(-30.0, RulesHelper.levelGapHit(1, 20), 0.0, "capped");
        assertEquals(30.0, RulesHelper.levelGapHit(50, 1), 0.0, "capped");
        assertEquals(-27.0, RulesHelper.levelGapHit(1, 10), 0.0);
        assertEquals(0.82, RulesHelper.levelGapDamage(1, 10), 0.001);
        assertEquals(1.4, RulesHelper.levelGapDamage(50, 1), 0.0);
        assertEquals(51, RulesHelper.commonWeapon(1));
        assertEquals(157, SoulWeaponCatalog.baseDamage(SoulWeaponCatalog.KATANA, 1), "2.2 good weapons: 2.2 × 1.4 × 51");
        assertEquals(51, SoulWeaponCatalog.baseDamage(SoulWeaponCatalog.ARCHMAGE_STAFF, 1), "the staff's blows are an ordinary staff's");
        assertEquals(143, SoulWeaponCatalog.staffSpellBase(1, false));
        assertEquals(22.0, RulesHelper.wardRating(5, 10, 7));
        assertArrayEquals(new double[]{0.2, 1.0}, RulesHelper.armorWeightShares("cloth"));
        assertArrayEquals(new double[]{0.7, 0.5}, RulesHelper.armorWeightShares(""), "medium when nothing is said");

        var fireball = SkillTemplates.build(SkillTemplates.find("elemental_bolt").orElseThrow(), "basic", List.of("fire"), "");
        assertEquals(53.04, SkillTemplates.spellBase(fireball, 1), 0.01, "1.3 for costing MP × basic 1.0 × the bolt's 0.8 × a common weapon of 51");
        assertEquals(156.0, SkillTemplates.spellBase(fireball, 100), 0.01, "it grows with the caster's level");
        var heavy = SkillTemplates.build(SkillTemplates.find("heavy_strike").orElseThrow(), "intermediate", List.of(), "");
        assertEquals(2.0, SkillTemplates.blowMultiplier(heavy), 0.001, "intermediate 1.6 × heavy strike's 1.25");
        var mend = SkillTemplates.build(SkillTemplates.find("heal").orElseThrow(), "basic", List.of("water"), "");
        assertEquals(86, SkillTemplates.healAmount(mend, 1, 10), "1.3 × 51 + INT 10 × 2");
        assertEquals(99.0, RulesHelper.accuracy(100));
        assertEquals(40.0, RulesHelper.evasion(1000));
        assertEquals(50.0, RulesHelper.critRate(500, 500));
        assertEquals(50.0, RulesHelper.elementalResistance(100, 50));
        // 85 accuracy − 40 capped evasion − 20 for aiming at a weak point.
        assertEquals(45.0, RulesHelper.hitChance(0, 1000));
    }

    @Test
    void overwhelmingPowerStartsAtThirtyLevelsAndSparesBosses() {
        assertTrue(RulesHelper.isOverwhelmed(40, 10, "elite"));
        assertEquals(false, RulesHelper.isOverwhelmed(39, 10, "elite"));
        assertEquals(false, RulesHelper.isOverwhelmed(100, 10, "boss"));
    }

    @Test
    void elementCycleAndOpposites() {
        assertEquals(1.5, RulesHelper.matchup("fire", "wind"));
        assertEquals(0.75, RulesHelper.matchup("wind", "fire"));
        assertEquals(1.5, RulesHelper.matchup("thunder", "water"));
        assertEquals(1.5, RulesHelper.matchup("light", "dark"));
        assertEquals(1.5, RulesHelper.matchup("dark", "light"));
        assertEquals(1.0, RulesHelper.matchup("time", "fire"));
    }

    @Test
    void attributeBudgetMatchesTheDocExample() {
        assertEquals(113, RulesHelper.attributeBudget("elite", 10));
        assertEquals(60, RulesHelper.attributeBudget("normal", 1));
    }

    @Test
    void fitBudgetEnforcesTotalAndPerStatCap() {
        RulesHelper.Attrs fitted = RulesHelper.fitBudget(new RulesHelper.Attrs(500, 500, 500, 500, 500, 500), 100);
        assertTrue(fitted.total() <= 100);
        assertTrue(fitted.str() <= 40);
        // The doc's High Orc fits its own budget untouched.
        RulesHelper.Attrs orc = new RulesHelper.Attrs(42, 14, 34, 5, 11, 7);
        assertEquals(orc, RulesHelper.fitBudget(orc, 113));
    }

    @Test
    void levelCurveAndSkillLevels() {
        assertEquals(100, RulesHelper.xpToNext(1));
        assertEquals(1, RulesHelper.skillLevel(9));
        assertEquals(2, RulesHelper.skillLevel(10));
        assertEquals(3, RulesHelper.skillLevel(25));
        assertEquals(4, RulesHelper.skillLevel(45));
        assertEquals(5, RulesHelper.skillLevel(70));
    }

    @Test
    void tiersUseTheDocBoundaries() {
        assertEquals("Nemesis", RulesHelper.friendshipTier(-61));
        assertEquals("Hostile", RulesHelper.friendshipTier(-60));
        assertEquals("Acquaintance", RulesHelper.friendshipTier(0));
        assertEquals("Friend", RulesHelper.friendshipTier(21));
        assertEquals("Sworn Ally", RulesHelper.friendshipTier(81));
        assertEquals("Neutral", RulesHelper.affectionTier(19));
        assertEquals("Interested", RulesHelper.affectionTier(20));
        assertEquals("In Love", RulesHelper.affectionTier(80));
        assertEquals("Revered", RulesHelper.reputationTier(81));
    }

    @Test
    void rollsResolveAtTheirThresholds() {
        assertEquals(DiceHelper.Outcome.CRITICAL_SUCCESS, DiceHelper.firstRollOutcome(7, 70));
        assertEquals(DiceHelper.Outcome.SUCCESS, DiceHelper.firstRollOutcome(70, 70));
        assertNull(DiceHelper.firstRollOutcome(71, 70));
        double[] odds = RulesHelper.failureOdds(0);
        assertEquals(DiceHelper.Outcome.MINOR_FAILURE, DiceHelper.failureTier(50, odds));
        assertEquals(DiceHelper.Outcome.NORMAL_FAILURE, DiceHelper.failureTier(85, odds));
        assertEquals(DiceHelper.Outcome.MAJOR_FAILURE, DiceHelper.failureTier(86, odds));
    }

    @Test
    void moneyFormatsLikeTheUi() {
        assertEquals("1 gp 25 sp 40 cp", ActionResolver.formatMoney(12_540));
        assertEquals("0 cp", ActionResolver.formatMoney(0));
    }
}
