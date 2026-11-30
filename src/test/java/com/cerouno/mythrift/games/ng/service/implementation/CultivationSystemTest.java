package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Boon;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The System (phase 4, §11): milestones per stage, the Life Simulator, rewards held by the code. */
class CultivationSystemTest {

    private static Sheet hero(int realm, int stage, String root, List<Art> arts) {
        return new Sheet(null, "Lin Feng", realm, stage, 0.0, root, null, null, null, "righteous", 0, 0, arts, null, null, List.of(),
                List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static CultState state(Sheet h) {
        return new CultState(h, List.of(), 8 * 60, 0, 100, List.of(), List.of(), null, null, null, null, null, List.of(), null);
    }

    @Test
    void theQiWorkingMultipliesOutToTheRate() {
        // The player, 30 Nov: show how the System comes to Qi an hour. Every "×n" line multiplied must be the rate itself
        Sheet star = new Sheet(null, "Lin Feng", 2, 1, 0.0, "genius:water", "Star Body", null, null, "righteous", 0, 0, List.of(), null,
                null, List.of(), List.of(), 25.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        for (double age : new double[]{1, 4, 9, 14, 30}) {
            List<String> steps = CultivationRules.qiSteps(star, age);
            double product = 1;
            for (String s : steps) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("×([0-9.]+)").matcher(s);
                if (m.find()) product *= Double.parseDouble(m.group(1));
            }
            assertEquals(CultivationRules.qiPerHour(star, 1, age), product, 1e-9, steps.toString());
        }
        List<String> nine = CultivationRules.qiSteps(star, 9);
        assertTrue(nine.contains("Root: single water root (genius) ×2"), nine.toString());
        assertTrue(nine.stream().anyMatch(s -> s.startsWith("Method: none") && s.endsWith("×0.5")), nine.toString());
        assertTrue(nine.contains("Wounds: " + CultivationRules.woundLevel(25) + " (over 20) ×0.5"), nine.toString());
        assertTrue(nine.stream().anyMatch(s -> s.startsWith("Body: Star Body ×1.25 (")), nine.toString());
        assertTrue(nine.stream().anyMatch(s -> s.startsWith("Age 9: ×0.5")), nine.toString());
    }

    @Test
    void aChapterRewardIsGivenAtHisRealmsWorth() {
        // The player, 1 Dec: the writer picks what fits, the code sets its worth
        CultState c = state(hero(1, 5, "average", List.of()));
        java.util.function.Function<String, CultivationSystem.Taken> give = k -> CultivationSystem.chapterReward(c,
                new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterReward(k, "Jade Spring Gift", "at the spring"), "The Spring");
        assertTrue(give.apply("qi").state().hero().progressNow() > 0 || give.apply("qi").state().hero().stageNow() > 5);
        assertEquals("manual", give.apply("manual").state().hero().itemsOrEmpty().get(0).kind());
        assertEquals(2, give.apply("pill").state().hero().itemsOrEmpty().get(0).countNow());
        assertTrue(give.apply("recipe").state().hero().itemsOrEmpty().get(0).name().startsWith("Recipe: "));
        assertEquals("gear:weapon", give.apply("gear").state().hero().itemsOrEmpty().get(0).kind());
        assertEquals(10 * 100_000L, CultivationRules.copperValue(give.apply("stones").state().hero().moneyOrZero()), "ten days of QC stones");
        assertTrue(give.apply("blessing").line().contains("+5% cultivation speed"));
        assertTrue(give.apply("qi").line().startsWith("📜 Chapter reward (The Spring): "));
    }

    @Test
    void aRealPlanTurnsOnlyCloseEvenFights() {
        // The player, 1 Dec: an Even fight has two outcomes, plain and with a real plan (+15% to win); other bands don't move
        double p = CultivationRules.evenWinChance(1.0);
        var plain = CultivationRules.fight(100, 100, p + 0.10, 0.5, 0);
        var planned = CultivationRules.withTactics(100, 100, p + 0.10, 0.5, 0);
        assertFalse(plain.won());
        assertTrue(planned.won(), "a roll just past the line is turned by a plan");
        assertFalse(CultivationRules.withTactics(100, 100, p + 0.20, 0.5, 0).won(), "a bad roll isn't");
        assertTrue(planned.heroWound() <= plain.heroWound(), "the winner takes the lighter end");
        assertFalse(CultivationRules.withTactics(30, 100, 0.0, 0.5, 0).won(), "a plan doesn't win an Outclassed fight");
    }

    @Test
    void aRewardThatGivesNothingStaysWaiting() {
        // The 1 Dec QA: Spirit Marrow picked twice gave nothing the second time; a second method quietly replaced the first
        Boon marrow = new Boon("temper", "Spirit Marrow (Qi Condensation)", "+10% healing", null, null, null, "heal", 0.1, null);
        CultState c = state(hero(1, 9, "genius:fire", List.of()));
        assertEquals(null, CultivationSystem.refusal(c, marrow));
        CultState once = CultivationSystem.take(c, marrow, 100).state();
        assertTrue(CultivationSystem.refusal(once, marrow).startsWith("He already has Spirit Marrow"));
        Boon low = new Boon("method", "Crimson Flame Heart Method", "", null, null, 4, null, null, null);
        Boon mid = new Boon("method", "Cinder Breath Refining Manual", "", null, null, 5, null, null, null);
        CultState withLow = CultivationSystem.take(c, low, 100).state();
        assertTrue(CultivationSystem.refusal(withLow, low).contains("as good or better"));
        assertEquals(null, CultivationSystem.refusal(withLow, mid), "a better method is welcome");
        assertTrue(CultivationSystem.take(withLow, mid, 100).line().endsWith("in place of Crimson Flame Heart Method"));
        CultState withMid = CultivationSystem.take(withLow, mid, 100).state();
        assertTrue(CultivationSystem.refusal(withMid, low).contains("as good or better"), "never a worse one in its place");
    }

    @Test
    void theStarBodyShinesOnlyAtNight() {
        // The player, 30 Nov: "why is the Star Body still 1.25 at 13:00 if it's only a night benefit?" Then: caves too
        Sheet star = new Sheet(null, "Lin Feng", 1, 1, 0.0, "average", "Star Body", null, null, "righteous", 0, 0, List.of(), null,
                null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        assertEquals(1, CultivationRules.starFactor(star, 13 * 60, 2, 16), 1e-9, "two hours from 13:00: daytime");
        assertEquals(2, CultivationRules.starFactor(star, 20 * 60, 2, 16), 1e-9, "two hours from 20:00: night");
        assertEquals(1.5, CultivationRules.starFactor(star, 19 * 60, 2, 16), 1e-9, "19:00 to 21:00: half night");
        // 16 h a day from 06:00: each day's 20:00 to 22:00 is night
        assertEquals(1 + 2.0 / 16, CultivationRules.starFactor(star, 6 * 60, 16 * 10, 16), 1e-9);
        // Round the clock: 9 of every 24 hours
        assertEquals(1 + 9.0 / 24, CultivationRules.starFactor(star, 0, 24 * 5, 24), 1e-9);
        assertEquals(1, CultivationRules.starFactor(hero(1, 1, "average", List.of()), 22 * 60, 2, 16), 1e-9, "no Star Body");
        // The working follows the clock
        assertTrue(CultivationRules.qiSteps(star, 30, 13 * 60).contains("Body: Star Body ×1 (daytime: ×2 from 20:00 to 05:00)"));
        assertTrue(CultivationRules.qiSteps(star, 30, 23 * 60).contains("Body: Star Body ×2 (night: 20:00 to 05:00)"));
        assertEquals(2 * CultivationRules.qiPerHourAt(star, 1, 30, 13 * 60), CultivationRules.qiPerHourAt(star, 1, 30, 1 * 60), 1e-9);
    }

    @Test
    void everyBodyThatCanBeGivenSaysWhatItDoes() {
        // The 30 Nov QA: a Star Body awakened and nothing said what it does; Myriad Beast Affinity did nothing at all
        for (String p : CultivationEffects.PHYSIQUES) {
            if (CultivationEffects.NO_EFFECT_PHYSIQUES.contains(p)) continue;
            assertNotNull(CultivationRules.physiqueEffect(p), p);
        }
        assertEquals("Star Body (cultivates twice as fast at night, 20:00 to 05:00)",
                CultivationRules.physiqueText("Star Body"));
        assertEquals("Myriad Beast Affinity", CultivationRules.physiqueText("Myriad Beast Affinity"));
        for (int i = 0; i < 200; i++) {
            Boon b = CultivationSystem.rewards(i, hero(1, 1, "average", List.of()), 1, 1, i % 7, i % 3).stream()
                    .filter(x -> "physique".equals(x.kind())).findFirst().orElse(null);
            if (b == null) continue;
            assertFalse(CultivationEffects.NO_EFFECT_PHYSIQUES.contains(b.target()), b.target());
            assertTrue(b.detail().contains(":"), b.detail());
        }
    }

    @Test
    void eachStageReachedOnceGivesAMilestoneAndANewRealmASimulation() {
        SystemState s = CultivationSystem.born(null, 1);
        assertEquals("s0", s.sims().get(0).id(), "a simulation waits at birth");
        // A long meditation: Mortal to Qi Condensation 3rd layer passes 3 stages
        s = CultivationSystem.after(1L, s, hero(0, 0, "average", List.of()), hero(1, 3, "average", List.of()), 50);
        assertEquals(List.of("Qi Condensation 1st layer", "Qi Condensation 2nd layer", "Qi Condensation 3rd layer"),
                s.pendingOrEmpty().stream().map(m -> m.why()).toList());
        assertTrue(s.simsOrEmpty().stream().anyMatch(x -> "s1".equals(x.id())), "entering Qi Condensation runs a simulation");
        // The same stages again give nothing
        SystemState again = CultivationSystem.after(1L, s, hero(1, 1, "average", List.of()), hero(1, 3, "average", List.of()), 60);
        assertEquals(3, again.pendingOrEmpty().size());
        // An undo back to layer 1: layers 2 and 3 can be earned again
        SystemState undone = CultivationSystem.undone(s, hero(1, 1, "average", List.of()));
        assertEquals(1, undone.pendingOrEmpty().size());
        SystemState earned = CultivationSystem.after(1L, undone, hero(1, 1, "average", List.of()), hero(1, 2, "average", List.of()), 70);
        assertEquals(2, earned.pendingOrEmpty().size());
        // Through a realm gate: Foundation 1 gives a milestone and a simulation
        SystemState fe = CultivationSystem.after(1L, SystemState.EMPTY, hero(1, 9, "average", List.of()), hero(2, 1, "average", List.of()), 80);
        assertEquals("Foundation Establishment, early stage", fe.pendingOrEmpty().get(0).why());
        assertTrue(fe.simsOrEmpty().stream().anyMatch(x -> "s2".equals(x.id())));
    }

    @Test
    void rewardsAreThreeKindsTwoStepsAheadAndTheSameOnARewind() {
        Sheet h = hero(1, 3, "genius:fire", List.of());
        List<Boon> a = CultivationSystem.rewards(7L, h, 1, 3, 13, 2);
        List<Boon> b = CultivationSystem.rewards(7L, h, 1, 3, 13, 2);
        assertEquals(a, b, "seeded: a rewind redraws the same three");
        assertEquals(3, a.size());
        Boon first = a.get(0);
        assertTrue(first.kind().equals("art") || first.kind().equals("method"));
        assertEquals(CultivationRules.normStep(1, 3) + 2, first.step(), "two grade steps above his stage's norm");
        if (first.kind().equals("art")) assertEquals("fire", first.element(), "an element his root carries");
        // A simulation's rewards are one step better
        assertEquals(CultivationRules.normStep(1, 3) + 3, CultivationSystem.rewards(7L, h, 1, 3, 1001, 3).get(0).step());
    }

    @Test
    void takingARewardAppliesItAsAGift() {
        CultState c = state(hero(1, 3, "trash", List.of(new Art("Basic Fist", "attack", "none", 0, 2, 50.0, 0.0, false))));
        // An art: past the realm gate, Initial
        CultivationSystem.Taken art = CultivationSystem.take(c, new Boon("art", "Blazing Sun Palm", "", "attack", "fire", 6, null, null, null), 100);
        Art got = Cultivation.artNamed(art.state().hero().artsOrEmpty(), "Blazing Sun Palm");
        assertNotNull(got);
        assertTrue(got.gift());
        assertEquals(3, CultivationRules.masteryCap(got, art.state().hero()), "a System art can be mastered whole, root and realm aside");
        // Root purity: one step
        assertEquals("average", CultivationSystem.take(c, new Boon("root", "Root Purification", "", null, null, null, null, null, "average"), 100)
                .state().hero().root());
        // A lasting blessing
        CultState tempered = CultivationSystem.take(c, new Boon("temper", "Tempered Bones (Qi Condensation)", "", null, null, null, "bp", 0.05, null), 100).state();
        assertEquals(0.05, CultivationEffects.mod(tempered, "bp", 500), 1e-9, "for good");
        // Insight on an art, past its gate
        CultState insight = CultivationSystem.take(c, new Boon("mastery", "Insight: Basic Fist", "", null, null, null, null, null, "Basic Fist"), 100).state();
        assertEquals(3, Cultivation.artNamed(insight.hero().artsOrEmpty(), "Basic Fist").masteryNow());
        // A craft level
        CultState craft = CultivationSystem.take(c, new Boon("craft", "Inheritance of Alchemy", "", null, null, null, null, null, "alchemy"), 100).state();
        assertEquals(2, CultivationCraft.level(craft.hero(), "alchemy"));
        // Dao insight: progress, held at the gate
        CultState peak = state(hero(1, 9, "average", List.of()));
        Sheet after = CultivationSystem.take(peak, new Boon("insight", "Dao Insight", "", null, null, null, null, 300.0, null), 100).state().hero();
        assertEquals(9, after.stageNow());
        assertEquals(100, after.progressNow(), 1e-9);
        // A physique only when he has none
        CultState body = CultivationSystem.take(c, new Boon("physique", "Vajra Body Awakening", "", null, null, null, null, null, "Vajra Body"), 100).state();
        assertEquals("Vajra Body", body.hero().physique());
        assertEquals("Vajra Body", CultivationSystem.take(body, new Boon("physique", "Sword Body Awakening", "", null, null, null, null, null, "Sword Body"), 100)
                .state().hero().physique());
    }

    @Test
    void aBlessingHeHasIsNotOfferedAgain() {
        // The 30 Nov test: Widened Meridians, taken from a simulation, came back in the next milestone
        java.util.Set<String> all = java.util.Set.of("Tempered Bones (Qi Condensation)", "Widened Meridians (Qi Condensation)",
                "Spirit Marrow (Qi Condensation)");
        for (int seed = 0; seed < 60; seed++) {
            for (Boon b : CultivationSystem.rewards(seed, hero(1, 1, "genius:water", List.of()), 1, 1, 11, 2, all)) {
                assertFalse(b.kind().equals("temper"), "every blessing of the realm is his: " + b.title());
            }
        }
        CultivationSystem.Taken t = CultivationSystem.take(state(hero(1, 1, "genius:water", List.of())),
                new Boon("art", "Azure Tide Palm", "", "attack", "water", 2, null, null, null), 1);
        assertEquals("[Ding!] Azure Tide Palm (Mortal-high, Initial)", t.line(), "the art named once");
    }

    @Test
    void theNarratorKnowsTheSystemIsHisAlone() {
        assertTrue(CultivationSystem.noteLine(SystemState.EMPTY).contains("nobody can sense it"));
        assertFalse(CultivationSystem.noteLine(SystemState.EMPTY).contains("simulated"));
    }

    @Test
    void aRandomRootSometimesRollsAPhysiqueAndAPickedRootIsKept() {
        int bodies = 0;
        for (int i = 0; i < 400; i++) {
            Sheet h = Cultivation.start(Map.of("start", Map.of("root", "pick")), null, "Lin Feng").hero();
            if (h.physique() != null) {
                bodies++;
                assertFalse(h.physique().equals("Nine Yin Body"), "a man's body");
            }
        }
        assertTrue(bodies > 10 && bodies < 90, "about one in ten: " + bodies);
        assertEquals("variant:thunder", Cultivation.start(Map.of("start", Map.of("root", "pick")), Map.of("root", "variant:thunder"), "Lin Feng").hero().root());
    }
}
