package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fight;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Invite;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Mod;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Story effects (docs/games/cultivation/01-design.md §20) and the fixes from the 30 Nov QA. */
class CultivationEffectsTest {

    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    private static Sheet hero(int realm, int stage, double ageYears) {
        return new Sheet(null, "Lin Feng", realm, stage, 0.0, "average", null, "Azure Breath", 0, "righteous", 0,
                DAY_10 - (int) Math.round(ageYears * 360), List.of(), null, null, List.of(), List.of(), 0.0, List.of(),
                new Money(0, 0, 0, 10, 0, 0, 0), Map.of(), 0, null, false, null);
    }

    private static Sheet npc(long id, String name, int realm, Money money, Integer born) {
        return new Sheet(id, name, realm, 1, 0.0, "average", null, "their method", 0, "righteous", 0, born, List.of(), null, null,
                List.of(), List.of(), 0.0, List.of(), money, Map.of(), 0, null, false, null);
    }

    private static StoryCast.Card card(long id, String name, String role, String feeling) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        c.role = role;
        c.feeling = feeling;
        return c;
    }

    private static CultState state(Sheet h, List<Sheet> people, Space s) {
        return new CultState(h, people, 8 * 60, null, DAY_10, List.of(), List.of(), null, s, null, null, null, List.of(), null);
    }

    private static Effect fx(String type, String source, String from, String what, String kind, String grade, Integer count) {
        return new Effect(type, source, from, what, kind, grade, count, "gain", null, null, null, null, null, null, null, null);
    }

    @Test
    void aGiftIsCappedByWhatTheGiverOwnsAndHowCloseTheyAre() {
        StoryCast.Card fen = card(5, "Old Fen", "a poor herbalist", "fond of him");
        Sheet poor = npc(5, "Old Fen", 0, new Money(0, 0, 0, 4, 0, 0, 0), DAY_10 - 60 * 360);
        CultState c = state(hero(1, 3, 16), List.of(poor), null);
        // Fond (+2): 10% of 4 stones is 0.4; a Heaven-grade pill is far beyond that
        CultivationEffects.Result r = CultivationEffects.apply(1L, c, List.of(fx("item", "gift", "Old Fen", "Heaven Origin Pill", "pill:cultivation",
                "Heaven-low", 10)), List.of(fen), DAY_10, "she gives me a gift");
        assertFalse(r.reconcile().isEmpty(), "the narrator is told it was less than it seemed: " + r.reconcile());
        Item got = Cultivation.itemNamed(r.state().hero().itemsOrEmpty(), "Heaven Origin Pill");
        assertNotNull(got);
        assertTrue(CultivationEffects.value(got.kind(), got.stepNow(), got.countNow()) <= 0.4 + 1e-9 || "other".equals(got.kind()),
                "what he got fits what she could spare: " + got);
        Sheet after = Cultivation.sheetOf(r.state().peopleOrEmpty(), 5L);
        assertTrue(CultivationRules.copperValue(after.moneyOrZero()) < CultivationRules.copperValue(poor.moneyOrZero()), "the giver loses it");
    }

    @Test
    void foundThingsFitThePlaceAndRewardsTheDeed() {
        CultState c = state(hero(1, 3, 16), List.of(), null);
        CultivationEffects.Result plain = CultivationEffects.apply(1L, c, List.of(fx("item", "found", "a riverbank", "Spirit Grass", "material",
                "Immortal-peak", 20)), List.of(), DAY_10, "I search the riverbank");
        Item g = Cultivation.itemNamed(plain.state().hero().itemsOrEmpty(), "Spirit Grass");
        assertEquals(CultivationRules.normStep(1, 3), g.stepNow(), "his grade in an ordinary place");
        assertEquals(3, g.countNow(), "at most three");
        CultivationEffects.Result hidden = CultivationEffects.apply(1L, c, List.of(fx("item", "found", "an ancient tomb", "Jade Slip", "treasure",
                "Immortal-peak", 1)), List.of(), DAY_10, "I search the tomb");
        assertEquals(CultivationRules.normStep(1, 3) + 2, Cultivation.itemNamed(hidden.state().hero().itemsOrEmpty(), "Jade Slip").stepNow());
    }

    @Test
    void progressRealmsAndTeachingKeepToTheirRules() {
        StoryCast.Card elder = card(7, "Elder Mo", "an elder", "warm");
        Sheet mo = npc(7, "Elder Mo", 3, Money.ZERO, DAY_10 - 200 * 360);
        CultState c = state(hero(1, 3, 16), List.of(mo), null);
        Effect qi = new Effect("progress", "treasure", "Elder Mo", "her Qi", null, null, null, "gain", 80.0, null, null, null, null, null, null, null);
        CultivationEffects.Result r = CultivationEffects.apply(1L, c, List.of(qi), List.of(elder), DAY_10, "she helps me");
        assertEquals(25, r.state().hero().progressNow(), 0.01, "a realm above: at most a quarter of a stage");
        // An epiphany: one stage, never a realm gate
        Effect epiphany = new Effect("realm", "event", null, "epiphany", null, null, null, "gain", 3.0, null, null, null, null, null, null, null);
        CultivationEffects.Result e = CultivationEffects.apply(1L, c, List.of(epiphany), List.of(), DAY_10, "I meditate on the waterfall");
        assertEquals(4, e.state().hero().stageNow());
        CultState peak = state(new Sheet(null, "Lin Feng", 1, 9, 100.0, "average", null, null, null, "righteous", 0, DAY_10 - 16 * 360,
                List.of(), null, null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null), List.of(), null);
        assertEquals(1, CultivationEffects.apply(1L, peak, List.of(epiphany), List.of(), DAY_10, "x").state().hero().realmNow(), "a realm needs /breakthrough");
        // Teaching: at most a grade step above the teacher's norm
        Effect taught = fx("art", "teaching", "Elder Mo", "Nine Heavens Sword", "attack", "Immortal-peak", null);
        var a = CultivationEffects.apply(1L, c, List.of(taught), List.of(elder), DAY_10, "she teaches me").state().hero().artsOrEmpty().get(0);
        assertEquals(CultivationRules.normStep(3, 1) + 1, a.stepNow());
        assertEquals(1, a.masteryNow());
    }

    @Test
    void conditionsWorkFromTheirBlocksAndEnd() {
        CultState c = state(hero(1, 3, 16), List.of(), new Space("Lin House", "house", null, null, "owner", 0, Map.of(), 2, List.of(),
                List.of(), List.of(), true, List.of(), DAY_10));
        Effect poison = new Effect("condition", "injury", "a viper", "Viper Venom", null, null, null, "gain", null, null,
                List.of(new Mod("bp", -0.9), new Mod("block:cultivate", 1.0)), 10, "Antidote Pill", null, null, null);
        CultState p = CultivationEffects.apply(1L, c, List.of(poison), List.of(), DAY_10, "x").state();
        assertEquals(-0.5, CultivationEffects.mod(p, "bp", DAY_10), 1e-9, "a harm cuts at most half");
        assertTrue(CultivationEffects.blocked(p, "cultivate", DAY_10));
        assertTrue(CultivationSpace.act(1L, p, "meditate", 2.0, false, null, false, DAY_10, Chapters.EMPTY).warning().contains("Viper Venom"));
        assertFalse(CultivationEffects.blocked(p, "cultivate", DAY_10 + 11), "it wears off");
        // A special thing that cures it
        Effect antidote = new Effect("item", "found", "a herbalist's shelf", "Antidote Pill", "pill:healing", "Mortal-low", 1, "gain", null, null,
                null, null, "Viper Venom", null, null, null);
        CultState held = CultivationEffects.apply(1L, p, List.of(antidote), List.of(), DAY_10, "x").state();
        List<String> lines = new java.util.ArrayList<>();
        CultState cured = CultivationEffects.cured(held, "Antidote Pill", lines);
        assertTrue(cured.fxOrEmpty().conditionsOrEmpty().isEmpty(), lines.toString());
    }

    @Test
    void theHousePassesOnWhenItsOwnerDies() {
        StoryCast.Card father = card(1, "Lin De", "Father of Lin Feng", "loves him");
        father.family = true;
        father.status = StoryCast.DEAD;
        StoryCast.Card mother = card(2, "Cai Bo", "Mother of Lin Feng, wife of Lin De", "loves him");
        mother.family = true;
        Space house = new Space("the Lin farmhouse", "house", "his father", 1L, "dweller", 0, Map.of(), 3, List.of("father"), List.of(1L, 2L),
                List.of(), true, List.of(), DAY_10);
        List<String> lines = new java.util.ArrayList<>();
        CultState toMother = CultivationEffects.inherited(state(hero(1, 3, 30), List.of(), house), List.of(father, mother), lines);
        assertEquals(2L, toMother.space().ownerCardId(), lines.toString());
        mother.status = StoryCast.DEAD;
        CultState toHim = CultivationEffects.inherited(state(hero(1, 3, 30), List.of(), house), List.of(father, mother), lines);
        assertEquals("owner", toHim.space().holding(), "with no one before him, the house is his");
        assertNull(toHim.space().ownerCardId());
    }

    @Test
    void theSystemsStatusShowsTheRealRoot() {
        // The 1 Dec QA: the opening's System panel made up "Pentad-Elemental Mixed Root (Cripple Grade)" for a time variant root
        CultState c = Cultivation.start(Map.of("start", Map.of("realm", 0, "stage", 0, "ageYears", 16, "root", "variant:time")), null, "Lin Feng");
        String s = Cultivation.systemStatus(c, null, "Lin Feng");
        assertTrue(s.contains("Name: Lin Feng; Age: 16; Cultivation base: Mortal; Spiritual root: time variant root (heaven grade)"), s);
        CultState hidden = Cultivation.start(Map.of("start", Map.of("realm", 0, "ageYears", 16, "root", "variant:time", "rootHidden", true)), null, "Lin Feng");
        assertTrue(Cultivation.systemStatus(hidden, null, "Lin Feng").contains("Spiritual root: untested"));
    }

    @Test
    void anUntestedRootStaysUnknownUntilATestShowsIt() {
        // The orphan story (1 Dec): the player picks the root; he doesn't know it until a test in the story shows it
        CultState c = Cultivation.start(Map.of("start", Map.of("realm", 0, "stage", 0, "ageYears", 16, "root", "genius:fire", "rootHidden", true)), null, "Lin Feng");
        assertTrue(Cultivation.rootHidden(c));
        String quiet = Cultivation.note(1L, c, List.of(), DAY_10, "Lin Feng", "I sweep the hut", 2);
        assertFalse(quiet.contains("fire"), "never told while untested");
        assertTrue(quiet.contains("Root: untested"));
        assertTrue(Cultivation.note(1L, c, List.of(), DAY_10, "Lin Feng", "I put my hand on the testing stone", 3).contains("single fire root"),
                "a test's turn: the narrator knows what it shows");
        assertTrue(Cultivation.statusOf(null, c, DAY_10).power().contains("spiritual root untested"));
        assertEquals("Root: untested (it counts all the same; a test will tell)", Cultivation.qiSteps(c, c.hero(), 16, DAY_10, 1, 8 * 60).get(0));
        // A root effect while untested shows it, and never changes it
        Effect said = new Effect("root", "event", null, "average root", null, null, null, "gain", null, null, null, null, null, null, null, null);
        CultivationEffects.Result r = CultivationEffects.apply(1L, c, List.of(said), List.of(), DAY_10, "I put my hand on the testing stone");
        assertFalse(Cultivation.rootHidden(r.state()));
        assertEquals("genius:fire", r.state().hero().root());
        assertTrue(r.lines().contains("Spiritual root tested: single fire root (genius)"), r.lines().toString());
        // The System still rewards his root while it is untested (the player, 1 Dec), but never names it
        boolean offered = false;
        for (int i = 0; i < 200; i++) {
            for (var b : CultivationSystem.rewards(i, hero(1, 1, 16), 1, 1, i % 5, 0, java.util.Set.of(CultivationSystem.ROOT_HIDDEN))) {
                if (!"root".equals(b.kind())) continue;
                offered = true;
                assertFalse(b.detail().contains("root (") || b.detail().contains("elements"), b.detail());
                var t = CultivationSystem.take(c, b, DAY_10);
                assertTrue(t.line().endsWith("its name still unknown to him"), t.line());
                assertTrue(Cultivation.rootHidden(t.state()), "still untested");
            }
        }
        assertTrue(offered, "a root reward comes up");
    }

    @Test
    void aClaimedPlaceSellsOnlyForWhatHeBuilt() {
        // The 1 Dec QA: a cave he found for nothing listed at 900 stones
        Effect found = new Effect("home", "found", null, "the cliff cave", "cave abode", null, null, "gain", null, null, null, null,
                null, null, null, 1);
        Space cave = CultivationEffects.placeOf(found, "found", List.of());
        assertEquals(Boolean.TRUE, cave.claimed());
        assertEquals(0, CultivationProperty.price(cave), 1e-9, "no deed: nothing built, nothing to sell");
        Effect bought = new Effect("home", "trade", "Steward Qiu", "the cliff cave", "cave abode", null, null, "gain", null, null, null,
                null, null, null, "owner", 1);
        assertEquals(900, CultivationProperty.price(CultivationEffects.placeOf(bought, "trade", List.of())), 1e-9, "bought: its full price");
    }

    @Test
    void aPlaceHeClaimsIsHis() {
        // The player, 30 Nov: a homeless orphan who settles in an abandoned cave was a tenant of nobody
        java.util.function.BiFunction<String, String, Effect> home = (source, from) -> new Effect("home", source, from, "the cliff cave",
                "cave abode", null, null, "gain", null, null, null, null, null, null, null, 0);
        assertEquals("owner", CultivationEffects.placeOf(home.apply("found", null), "found", List.of()).holding(), "found and claimed");
        assertEquals("owner", CultivationEffects.placeOf(home.apply("event", null), "event", List.of()).holding(), "no one to rent from");
        assertEquals("owner", CultivationEffects.placeOf(home.apply("loot", "Bandit Chief Wu"), "loot", List.of()).holding(), "won");
        assertEquals("tenant", CultivationEffects.placeOf(home.apply("event", "Innkeeper Zhao"), "event", List.of()).holding(), "rented");
        Effect dorm = new Effect("home", "event", null, "the outer disciples' dorm", "dorm", null, null, "gain", null, null, null, null,
                null, null, "dweller", 0);
        assertEquals("dweller", CultivationEffects.placeOf(dorm, "event", List.of()).holding(), "the keeper's own holding stands");
    }

    @Test
    void hisDeathAndHisLifespanEndTheGame() {
        Sheet dying = Cultivation.withWound(hero(1, 3, 16), 100);
        List<String> lines = new java.util.ArrayList<>();
        CultState dead = CultivationEffects.ended(state(dying, List.of(), null), DAY_10, lines);
        assertNotNull(dead.fxOrEmpty().ended());
        CultState old = CultivationEffects.ended(state(hero(1, 3, 121), List.of(), null), DAY_10, lines);
        assertTrue(old.fxOrEmpty().ended().contains("old age"));
        assertEquals(7, CultivationEffects.yearsLeft(state(hero(1, 3, 112.5), List.of(), null), DAY_10));
        Space s = new Space("Lin House", "house", null, null, "owner", 0, Map.of(), 2, List.of(), List.of(), List.of(), true, List.of(), DAY_10);
        assertTrue(CultivationSpace.act(1L, state(dying, List.of(), s).withFx(dead.fxOrEmpty()), "rest", 2.0, false, null, false, DAY_10,
                Chapters.EMPTY).warning().contains("Rewind"));
    }

    @Test
    void everyoneGetsAnAgeAndTheRestIsAStoryFact() {
        StoryCast.Card brother = card(3, "Lin Hu", "Elder brother of Lin Feng", null);
        assertEquals(3, CultivationEffects.ageFor(brother, 0, 0));
        StoryCast.Card thirties = card(4, "Aunt Mei", "a neighbour", null);
        thirties.age = "mid-thirties";
        assertEquals(34, CultivationEffects.ageFor(thirties, 0, 0));
        assertEquals(150, CultivationEffects.ageFor(card(5, "Elder", "an elder", null), 3, 0));
        Effect odd = new Effect("fact", "event", "the old well", "a dream of a white fox", null, null, null, "gain", null, null, null, null, null,
                "he dreamt it three nights running", null, null);
        CultState f = CultivationEffects.apply(1L, state(hero(1, 1, 16), List.of(), null), List.of(odd), List.of(), DAY_10, "x").state();
        assertEquals(1, f.fxOrEmpty().factsOrEmpty().size());
    }

    @Test
    void anInvitationIsPermissionNotAPromise() {
        StoryCast.Card jing = card(8, "He Jing", "a scavenger", "barely knows him");
        Space home = new Space("the lean-to", "shelter", null, null, "owner", 0, Map.of(), 1, List.of(), List.of(), List.of(), false, List.of(), DAY_10);
        CultUpdate u = new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null,
                List.of(new Invite("He Jing", "guest", true, false)), null);
        Cultivation.Applied a = Cultivation.apply(1L, state(hero(1, 1, 16), List.of(), home), u, DAY_10, DAY_10, List.of(jing),
                new Cultivation.Rolls(1, 0, 0, 0));
        assertTrue(a.state().space().guestsOrEmpty().isEmpty(), "she isn't a guest now");
        assertTrue(a.state().fxOrEmpty().welcomeOrEmpty().contains(8L), "she is welcome to come by");
        assertEquals(0.003, CultivationSpace.visitChance(a.state(), jing, true), 1e-9, "on her own small chance");
        StoryCast.Card cold = card(9, "Wang", "a rival", "resents him");
        assertEquals(0, CultivationSpace.visitChance(a.state(), cold, true), "never someone who resents him");
    }

    @Test
    void aWoundLandsEachReplyOfAnOpenFight() {
        Sheet h = hero(1, 1, 16);
        Fight going = new Fight(true, List.of("a thug"), "Qi Condensation 3rd layer", "ongoing", "none", List.of());
        CultUpdate first = new CultUpdate(null, null, null, null, going, null, null, null, null, null, null, null);
        Cultivation.Applied a = Cultivation.apply(1L, state(h, List.of(), null), first, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0.95, 0.5, 0.5));
        assertTrue(a.state().hero().woundNow() > 0, "a third of the rolled wound in the first reply");
        double sofar = a.state().fight().applied();
        Fight ends = new Fight(true, List.of("a thug"), null, "lost", "none", List.of());
        Cultivation.Applied b = Cultivation.apply(1L, a.state(), new CultUpdate(null, null, null, null, ends, null, null, null, null, null, null, null),
                DAY_10, DAY_10, List.of(), new Cultivation.Rolls(2, 0, 0, 0));
        double total = b.state().hero().woundNow();
        assertTrue(total >= sofar, "the rest when it ends, never counted twice: " + sofar + " then " + total);
    }

    @Test
    void theMarketAndStudyRefuseWhatTheyShould() {
        Sheet h = Cultivation.withItems(hero(1, 1, 16), List.of(new Item("Recipe: Qi Gathering Pill", "recipe", 0, null, 1)));
        assertTrue(CultivationCraft.trade(1L, h, DAY_10, "steal", "Spirit Grass", 1, List.of()).why().contains("buy or sell"));
        assertTrue(CultivationCraft.trade(1L, h, DAY_10, "buy", "Spirit Grass", -3, List.of()).why().contains("at least one"));
        assertTrue(CultivationCraft.trade(1L, h, DAY_10, "sell", "Recipe: Qi Gathering Pill", 1, List.of()).why().contains("knowledge he keeps"));
        Space s = new Space("Lin House", "house", null, null, "owner", 0, Map.of(), 2, List.of(), List.of(), List.of(), true, List.of(), DAY_10);
        assertTrue(CultivationSpace.act(1L, state(h, List.of(), s), "study", 2.0, false, "Recipe: Qi Gathering Pill", false, DAY_10,
                Chapters.EMPTY).warning().contains("isn't a manual"));
        // Ten years of clock at most, and labels with both
        CultivationSpace.Done d = CultivationSpace.act(1L, state(h, List.of(), s), "meditate", 1e9, false, null, true, DAY_10, Chapters.EMPTY);
        assertTrue(d.day() - DAY_10 <= 3600 + 1, "ten years of clock: " + (d.day() - DAY_10) + " days");
        // ...and since the 1 Dec QA it stops at the peak of his realm, which comes first here
        assertTrue(d.lines().get(0).matches("Meditated [\\d,]+ h over [\\d,]+ days: QC1 0\\.0% . QC9 100\\.0%"), d.lines().get(0));
        assertTrue(CultivationRules.atGate(d.state().hero()));
    }

    /**
     * The 30 Nov post-fix QA: a box of Heaven-grade pills from a stranger came through the old gained list uncapped, and the
     * checks on a live exchange dropped the reported venom.
     */
    @Test
    void gainsReportedTheOldWayAreCappedAndEffectsSurviveTheChecks() {
        Thing box = new Thing("Heaven-grade pills", "pill", "Heaven", 12, null);
        Effect venom = new Effect("condition", "injury", null, "Marsh-Adder Venom", null, null, null, "gain", null, null,
                List.of(new Mod("speed", -0.3)), 5, "antidote", null, null, null);
        CultUpdate u = new CultUpdate("10:00", 0.0, List.of(), List.of(), null, List.of(), List.of(box), List.of(), List.of(),
                new Coins(0L, null, null, null, null, null, null), List.of(), List.of(), List.of(), null, List.of(venom));
        Cultivation.Applied a = Cultivation.apply(1L, state(hero(1, 1, 16), List.of(), null), u, DAY_10, DAY_10, List.of(),
                new Cultivation.Rolls(1, 0, 0, 0), "an old herbalist thanks me with a gift",
                "Lin Feng: an old herbalist thanks me\n\nNarrator:\nShe pressed a box of Heaven-grade pills into his hands. A marsh-adder bit him.");
        Item got = Cultivation.itemNamed(a.state().hero().itemsOrEmpty(), "Heaven-grade pills");
        assertTrue(got == null || CultivationEffects.value(got.kind(), got.stepNow(), got.countNow()) <= 1.0 + 1e-9,
                "a stranger's gift is at most a pill of his grade: " + got);
        assertFalse(a.state().newsOrEmpty().isEmpty(), "the narrator is told it was less than it seemed");
        assertEquals("Marsh-Adder Venom", a.state().fxOrEmpty().conditionsOrEmpty().get(0).name());
    }

    /** The 30 Nov live re-check: a sword came twice, stones came as a thing, and a fight he never sought was counted. */
    @Test
    void oneThingCountsOnceStonesAreMoneyAndOnlySoughtFightsCount() {
        Thing sword = new Thing("Heaven-grade sword", "gear", "Heaven", 1, null);
        Thing stones = new Thing("Mid-grade spirit stones", "other", null, 50, null);
        Effect again = fx("item", "gift", "a merchant", "Heaven-grade sword", "gear:weapon", "Heaven", 1);
        CultUpdate u = new CultUpdate(null, 0.0, List.of(), List.of(), null, List.of(), List.of(sword, stones), List.of(), List.of(), null,
                List.of(), List.of(), List.of(), null, List.of(again));
        Cultivation.Applied a = Cultivation.apply(1L, state(hero(1, 1, 16), List.of(), null), u, DAY_10, DAY_10, List.of(),
                new Cultivation.Rolls(1, 0, 0, 0), "a merchant gifts me his sword",
                "Lin Feng: a merchant gifts me\n\nNarrator:\nThe merchant handed him his Heaven-grade sword and mid-grade spirit stones.");
        long swords = a.state().hero().itemsOrEmpty().stream().filter(i -> i.name().startsWith("Heaven-grade sword")).mapToInt(Item::countNow).sum();
        assertEquals(1, swords, "once, not twice: " + a.state().hero().itemsOrEmpty());
        assertTrue(a.state().hero().itemsOrEmpty().stream().noneMatch(i -> i.name().contains("spirit stones")), "stones are money, not a thing");
        assertTrue(a.state().hero().itemsOrEmpty().stream().anyMatch(i -> i.name().endsWith("(an imitation)")), "a trimmed-away thing says so");
        // A fight on a /home turn that he never sought
        Fight ambush = new Fight(true, List.of("a scorpion demon"), "Golden Core", "fled", "none", List.of());
        Cultivation.Applied b = Cultivation.apply(1L, state(hero(1, 1, 16), List.of(), null),
                new CultUpdate(null, null, null, null, ambush, null, null, null, null, null, null, null), DAY_10, DAY_10, List.of(),
                new Cultivation.Rolls(1, 0, 0.5, 0), "/home");
        assertEquals(0, b.state().hero().woundNow(), "danger comes only when he seeks it");
    }

    /** The player, 2026-11-30: story arts get an element and special arts or weapons a signature, both held by the code. */
    @Test
    void storyArtsHaveAnElementAndSpecialOnesASignatureHeldToTheirGrade() {
        assertTrue(CultivationRules.elementFits("fire", "average", null), "a mixed root holds the basic elements");
        assertFalse(CultivationRules.elementFits("thunder", "average", null), "never a variant");
        assertTrue(CultivationRules.elementFits("thunder", "variant:thunder", null));
        assertFalse(CultivationRules.elementFits("water", "genius:fire", null), "a single root holds its own element only");
        assertTrue(CultivationRules.elementFits("ice", "trash", "Chaos Body"), "the Chaos Body takes every element");
        assertTrue(CultivationRules.elementFits("yin", "genius:fire", null));
        // A thunder art on an average root stops at Medium
        Sheet h = hero(1, 3, 16);
        var thunder = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art("Thunder Palm", "attack", "thunder", 1, 3, 0.0, 0.0, false);
        assertEquals(2, CultivationRules.masteryCap(thunder, h));
        assertEquals(CultivationRules.fullValue(1) * 2 / 3, CultivationRules.artValue(thunder, 1, null, "average"), 1e-9);
        // Taught in the story with an element and a signature beyond its grade
        StoryCast.Card elder = card(7, "Elder Mo", "an elder", "warm");
        Sheet mo = npc(7, "Elder Mo", 2, Money.ZERO, DAY_10 - 200 * 360);
        Effect sword = new Effect("art", "teaching", "Elder Mo", "Nine Splitting Swords", "attack", "Earth-low", null, "gain", null, null,
                List.of(new Mod("bp", 0.5), new Mod("conceal", 1.0), new Mod("sense", 1.0)), null, null, null, null, null, "metal");
        CultState c = CultivationEffects.apply(1L, state(h, List.of(mo), null), List.of(sword), List.of(elder), DAY_10, "she teaches me").state();
        var art = c.hero().artsOrEmpty().get(0);
        assertEquals("metal", art.element());
        assertEquals(0.10, CultivationEffects.mod(c, "bp", DAY_10), 1e-9, "Earth grade: at most +10%");
        assertEquals(1.0, CultivationEffects.mod(c, "conceal", DAY_10), 1e-9, "hiding his realm from Earth grade");
        assertEquals(0, CultivationEffects.mod(c, "sense", DAY_10), 1e-9, "sensing higher only from Heaven grade (and two blocks at most)");
        assertTrue(Cultivation.view(1L, c, DAY_10, "Day 10", List.of(elder), Chapters.EMPTY).hero().arts().get(0).contains("✦ +10% battle prowess"));
        // A weapon's signature counts while he wears it
        Effect blade = new Effect("item", "found", "an ancient tomb", "Frost Moon Blade", "gear:weapon", "Earth-mid", 1, "gain", null, null,
                List.of(new Mod("bp", 0.08)), null, null, null, null, null, null);
        CultState w = CultivationEffects.apply(1L, state(hero(1, 3, 16), List.of(), null), List.of(blade), List.of(), DAY_10, "I search the tomb").state();
        assertEquals(0.05, CultivationEffects.mod(w, "bp", DAY_10), 1e-9, "carried; the find was held to Mortal-peak (his grade +2 in a tomb), so its signature to +5%");
    }

    @Test
    void theStipendComesMonthly() {
        Effect join = new Effect("sect", "event", "the gate", "Azure Cloud Sect", "outer", null, null, "gain", null, null, null, null, null, null, null, null);
        CultState in = CultivationEffects.apply(1L, state(hero(1, 1, 16), List.of(), null), List.of(join), List.of(), DAY_10, "x").state();
        assertEquals("Azure Cloud Sect", in.fxOrEmpty().sect());
        List<String> lines = new java.util.ArrayList<>();
        CultState paid = CultivationEffects.stipend(in, DAY_10 + 65, lines);
        assertEquals(10 * 100_000L + 10 * 100_000L, CultivationRules.copperValue(paid.hero().moneyOrZero()), "two months of 5 stones: " + lines);
    }
}
