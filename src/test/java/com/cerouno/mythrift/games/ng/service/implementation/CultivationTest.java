package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fight;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Gear;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Hours;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.service.implementation.CultivationRules.Band;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cultivation Life's numbers (docs/games/cultivation/01-design.md), confirmed by the player 2026-11-30. */
class CultivationTest {

    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    private static Sheet sheet(int realm, int stage, String root, Integer method, List<Art> arts, Gear weapon) {
        return new Sheet(null, "Lin Feng", realm, stage, 0.0, root, null, method == null ? null : "Azure Breath", method, "righteous", 0,
                DAY_10 - 16 * 360, arts, weapon, null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static CultState state(Sheet hero) {
        return new CultState(hero, List.of(), 8 * 60, 16 * 360, DAY_10, List.of(), List.of(), null, null, null, null, null, null, null);
    }

    private static StoryCast.Card card(long id, String name, String level, String age) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.level = level;
        c.age = age;
        return c;
    }

    @Test
    void battleProwessFollowsTheDesign() {
        assertEquals(100, CultivationRules.baseBp(1, 1));
        assertEquals(200, CultivationRules.baseBp(1, 9));
        assertEquals(1000, CultivationRules.baseBp(2, 1));
        assertEquals(20000, CultivationRules.baseBp(3, 4));
        assertEquals(1e10, CultivationRules.baseBp(9, 1), 1);
        // §5's check: QC6, a Heaven-low method, a System-given Heaven-low attack art at Full, an Earth-mid weapon below its realm
        Sheet genius = sheet(1, 6, "genius:fire", 8, List.of(new Art("Flame Palm", "attack", "fire", 8, 3, 0.0, 0.0, true)),
                new Gear("Red Jade Sword", "weapon", 5, null));
        assertEquals(162.5 * 1.25 * 1.65, CultivationRules.bp(genius, 16), 0.1);
        // Without the System the same art waits at Medium below Nascent Soul
        Sheet held = sheet(1, 6, "genius:fire", 8, List.of(new Art("Flame Palm", "attack", "fire", 8, 3, 0.0, 0.0, false)), null);
        assertEquals(162.5 * 1.25 * (1 + 0.5 * 2 / 3), CultivationRules.bp(held, 16), 0.1);
        // Movement arts add nothing; only the best attack art counts in full and the second at half
        Sheet many = sheet(1, 1, "average", 0, List.of(new Art("Cloud Step", "movement", null, 3, 3, 0.0, 0.0, false),
                new Art("A", "attack", null, 3, 3, 0.0, 0.0, false), new Art("B", "attack", null, 3, 3, 0.0, 0.0, false),
                new Art("C", "attack", null, 3, 3, 0.0, 0.0, false)), null);
        assertEquals(100 * (1 + 0.2 + 0.1), CultivationRules.bp(many, 16), 0.01);
        // A wound cuts it
        assertEquals(0.75, CultivationRules.woundFactor(30));
        assertEquals("Heavy", CultivationRules.woundLevel(50));
    }

    @Test
    void fightsGoByRatioSoTheGapMeansTheSameInEveryRealm() {
        assertEquals(Band.EVEN, CultivationRules.band(416.0 / 400));
        assertEquals(Band.EVEN, CultivationRules.band(2_000_000.0 / 1_999_800));
        assertEquals(Band.CRUSHING, CultivationRules.band(2.08));
        assertEquals(Band.SUPERIOR, CultivationRules.band(1.5));
        assertEquals(Band.OUTCLASSED, CultivationRules.band(0.6));
        assertEquals(Band.HOPELESS, CultivationRules.band(0.42));
        var crush = CultivationRules.fight(500, 200, 0.99, 0.99, 0);
        assertTrue(crush.won());
        assertEquals(0, crush.heroWound());
        var hopeless = CultivationRules.fight(400, 1000, 0.0, 0.5, 0);
        assertFalse(hopeless.won());
        assertEquals(80, hopeless.heroWound(), 0.1);
        // Armour and defence arts stop at most 70%
        assertEquals(24, CultivationRules.fight(400, 1000, 0.0, 0.5, 0.9).heroWound(), 0.1);
        // Numbers don't beat quality: three equals make a side of 1.75 of one
        assertEquals(175, CultivationRules.sideBp(List.of(100.0, 100.0, 100.0)), 0.01);
    }

    @Test
    void cultivationIsPerHourAndCalibratedToTheClassicPace() {
        Sheet avg = sheet(1, 1, "average", 0, List.of(), null);
        // An average root on a Mortal method, 8 h a day: a Qi Condensation layer in 540 days (1.5 years)
        double perHour = CultivationRules.progressPerHour(avg, 1);
        assertEquals(540, 100 / perHour / 8, 0.01);
        // Lin Feng: Heaven root ×3, Earth method ×1.5, a tier-2 place ×1.5, 16 h a day → 40 days
        Sheet lin = sheet(1, 1, "variant:thunder", 4, List.of(), null);
        assertEquals(40, 100 / CultivationRules.progressPerHour(lin, 1.5) / 16, 0.01);
        assertEquals(12, CultivationRules.dailyCap(3, 0));
        assertEquals(16, CultivationRules.dailyCap(10, 1));
        assertEquals(24, CultivationRules.dailyCap(30, 2));
        // Stages break through on their own; the realm's last stage holds at the gate
        assertArrayEquals(new double[]{1, 3, 20, 2}, CultivationRules.advance(1, 1, 50, 170), 0.001);
        assertArrayEquals(new double[]{1, 9, 100, 0}, CultivationRules.advance(1, 9, 90, 50), 0.001);
        assertArrayEquals(new double[]{1, 1, 10, 1}, CultivationRules.advance(0, 0, 90, 20), 0.001);
        // Every lifespan holds the average path
        assertTrue(6 + 13 + 20 + 50 < CultivationRules.lifespan(3));
    }

    @Test
    void gatesAndTribulations() {
        Sheet s = sheet(2, 4, "variant:ice", 4, List.of(), null);
        assertEquals(80, CultivationRules.gateChance(s, true, false));
        assertEquals(95, CultivationRules.gateChance(s, true, true) + 5);
        assertEquals(1.0, CultivationRules.tribulationSurvival(12_000, 3, false));
        assertEquals(0.5, CultivationRules.tribulationSurvival(10_000, 3, false), 1e-9);
        assertEquals(0.0, CultivationRules.tribulationSurvival(7_000, 3, false));
        assertEquals(1.0, CultivationRules.tribulationSurvival(8_400, 3, true), "the Thunder Body takes lightning at ×0.7");
        assertEquals(1.0, CultivationRules.tribulationSurvival(1, 2, false), "no tribulation before Golden Core");
    }

    @Test
    void gradesAndRealmsAreReadFromTheStory() {
        assertEquals(5, CultivationRules.parseGrade("Earth-grade mid"));
        assertEquals(8, CultivationRules.parseGrade("Heaven"));
        assertEquals(15, CultivationRules.parseGrade("Immortal peak"));
        assertNull(CultivationRules.parseGrade("a fine sword"));
        assertArrayEquals(new int[]{1, 5}, CultivationRules.parseRealm("Qi Condensation 5th layer"));
        assertArrayEquals(new int[]{1, 7}, CultivationRules.parseRealm("seventh layer of Qi Condensation"));
        assertArrayEquals(new int[]{2, 1}, CultivationRules.parseRealm("early Foundation Establishment"));
        assertArrayEquals(new int[]{3, 3}, CultivationRules.parseRealm("Golden Core, late stage"));
        assertArrayEquals(new int[]{0, 0}, CultivationRules.parseRealm("mortal"));
        assertNull(CultivationRules.parseRealm("a kind old woman"));
        assertEquals(4, CultivationRules.requiredRealm(8), "Heaven needs Nascent Soul (grades spread over 9 realms)");
        assertEquals(6, CultivationRules.requiredRealm(12), "Immortal needs Void Refining");
    }

    @Test
    void moneyIsPaidFromLargerCoinsWithChange() {
        Money m = new Money(0, 0, 3, 1, 0, 0, 0);
        Money paid = CultivationRules.add(m, -50, 0, 0, 0, 0, 0, 0);
        assertEquals(new Money(50, 99, 2, 1, 0, 0, 0), paid);
        assertEquals(CultivationRules.copperValue(m) - 50, CultivationRules.copperValue(paid));
        assertNull(CultivationRules.add(Money.ZERO, -1, 0, 0, 0, 0, 0, 0), "he can't pay with nothing");
        assertEquals(1, CultivationRules.price(0, "pill"), 1e-9);
        assertEquals(10 * 2.2 * 2.2 * 2.2 * 2.2, CultivationRules.price(4, "manual"), 1e-6);
    }

    @Test
    void anExchangeIsCountedByTheCode() {
        Item heal = new Item("Spring Healing Pill", "pill:healing", 0, null, 2);
        Sheet h = new Sheet(null, "Lin Feng", 1, 2, 10.0, "average", null, "Azure Breath", 0, "righteous", 0, DAY_10 - 16 * 360,
                List.of(new Art("Azure Fist", "attack", null, 1, 1, 0.0, 0.0, false)), null, null, List.of(), List.of(heal), 30.0,
                List.of(), new Money(0, 0, 5, 0, 0, 0, 0), Map.of(), 0, null, false, null);
        StoryCast.Card wang = card(7, "Wang Hu", "Qi Condensation 1st layer", "19");
        List<StoryCast.Card> cards = List.of(wang);
        CultUpdate u = new CultUpdate("12:00", 3.0, List.of(new Hours("Azure Fist", 2.0, null, null, null)),
                List.of(new Hours("Cloud Step Manual", 10.0, "movement", null, "Mortal mid")),
                new Fight(true, List.of("Wang Hu"), null, "won", "spared", List.of("Azure Fist")), List.of(), List.of(),
                List.of(new Thing("Spring Healing Pill", "healing pill", "Mortal", 1, null)), List.of(),
                new Coins(null, -50L, -1L, null, null, null, null), List.of(), List.of());
        Cultivation.Rolls rolls = new Cultivation.Rolls(3, 0.1, 0.5, 0.5);
        Cultivation.Applied a = Cultivation.apply(1L, state(h), u, DAY_10, DAY_10, cards, rolls);
        Sheet after = a.state().hero();
        // 4 hours passed (08:00 → 12:00), 3 of them cultivated
        assertEquals(10 + 3 * CultivationRules.progressPerHour(h, 1), after.progressNow(), 0.01);
        assertEquals(1, after.itemsOrEmpty().get(0).countNow(), "one healing pill taken");
        assertTrue(a.lines().stream().anyMatch(l -> l.startsWith("Took Spring Healing Pill: wound")), "the pill healed him");
        assertEquals(new Money(0, 50, 3, 0, 0, 0, 0), after.moneyOrZero(), "paid 1 gold 50 silver");
        Art fist = Cultivation.artNamed(after.artsOrEmpty(), "Azure Fist");
        assertTrue(fist.toNext() > 0, "practice and the fight grew it");
        Art step = Cultivation.artNamed(after.artsOrEmpty(), "Cloud Step Manual");
        assertNotNull(step);
        assertEquals(0, step.masteryNow(), "10 of 25 study hours");
        assertEquals(10, step.studied(), 1e-9);
        // Wang Hu got a sheet from his card and took the fight's wound
        Sheet wangSheet = Cultivation.sheetOf(a.state().peopleOrEmpty(), 7L);
        assertNotNull(wangSheet);
        assertTrue(wangSheet.woundNow() > 0);
        assertEquals(12 * 60, a.state().minuteNow());
        assertTrue(a.lines().stream().anyMatch(l -> l.startsWith("Fight (")));
    }

    @Test
    void aPaymentHeCantAffordIsntCounted() {
        Sheet h = sheet(1, 1, "average", 0, List.of(), null);
        CultUpdate u = new CultUpdate(null, null, null, null, null, null, null, null, null, new Coins(null, null, null, -5L, null, null, null), null, null);
        Cultivation.Applied a = Cultivation.apply(1L, state(h), u, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0));
        assertEquals(Money.ZERO, a.state().hero().moneyOrZero());
        assertTrue(a.lines().get(0).startsWith("Couldn't pay"));
    }

    @Test
    void cultivationHoursCantExceedTheTimeThatPassed() {
        Sheet h = sheet(1, 1, "average", 0, List.of(), null);
        CultUpdate u = new CultUpdate("09:00", 40.0, null, null, null, null, null, null, null, null, null, null);
        Cultivation.Applied a = Cultivation.apply(1L, state(h), u, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0));
        assertEquals(1 * CultivationRules.progressPerHour(h, 1), a.state().hero().progressNow(), 1e-3);
    }

    @Test
    void peopleGrowAgeAndDieOfOldAge() {
        StoryCast.Card grandpa = card(3, "Grandfather Lin", "mortal", "79");
        StoryCast.Card elder = card(4, "Elder Mo", "Foundation Establishment, early stage", "120");
        CultState c = Cultivation.withPeople(state(sheet(1, 1, "average", 0, List.of(), null)), List.of(grandpa, elder), DAY_10);
        assertEquals(2, c.peopleOrEmpty().size());
        CultState later = Cultivation.growPeople(1L, c, List.of(grandpa, elder), DAY_10 + 2 * 360);
        Sheet g = Cultivation.sheetOf(later.peopleOrEmpty(), 3L);
        assertTrue(g.dead(), "a mortal past 80 dies of old age");
        assertTrue(later.newsOrEmpty().get(0).contains("Grandfather Lin died of old age"));
        Sheet e = Cultivation.sheetOf(later.peopleOrEmpty(), 4L);
        assertTrue(e.progressNow() > 0 || e.stageNow() > 1, "two years of 8 hours a day");
        assertFalse(e.dead());
        assertTrue(Cultivation.syncCards(later, List.of(grandpa, elder)));
        assertEquals(StoryCast.DEAD, grandpa.status);
    }

    @Test
    void theNarratorGetsRealNumbersAndRolledFights() {
        StoryCast.Card wang = card(7, "Wang Hu", "Qi Condensation 3rd layer", "19");
        Sheet h = sheet(1, 6, "average", 2, List.of(new Art("Azure Fist", "attack", null, 2, 2, 0.0, 0.0, false)), null);
        CultState c = Cultivation.withPeople(state(h), List.of(wang), DAY_10);
        String note = Cultivation.note(1L, c, List.of(wang), DAY_10, "Lin Feng", "I glare at Wang Hu", 4);
        assertTrue(note.contains("Qi Condensation 6th layer"));
        assertTrue(note.contains("battle prowess"));
        assertTrue(note.contains("Wang Hu: Qi Condensation 3rd layer (he senses it)"));
        assertTrue(note.contains("never start one"));
        assertTrue(note.contains("Against strangers"));
        assertFalse(note.contains("Prices"), "prices only when buying comes up");
        assertTrue(Cultivation.note(1L, c, List.of(), DAY_10, "Lin Feng", "I want to buy a pill", 4).contains("Prices"));
    }

    @Test
    void aHostShownByHisLabelIsStillTheOwnerOfHome() {
        // The 1 Dec QA: a new game's opening put him at "Lin Family Hut", host card 8566 shown as "his father" (a name not
        // heard yet); his home "the Lin farmhouse", owner "Lin De (father, mortal stone-cutter)", with no card: no Enter, and
        // a guest's visit offered to his own home
        StoryCast.Card father = card(8566, "Lin De", "mortal", "30");
        father.label = "his father";
        father.nameKnown = false;
        var farm = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("the Lin farmhouse", "farmhouse", "Lin De (father, mortal stone-cutter)", null, "dweller", 0, Map.of(), 3,
                List.of(), List.of(), List.of(), false, List.of(), null);
        CultState c = state(sheet(0, 0, "average", 0, List.of(), null)).withSpace(farm)
                .withAt(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Lin Family Hut", "his father", 8566L, DAY_10));
        var v = Cultivation.view(1L, c, DAY_10, null, List.of(father), null);
        assertEquals("the Lin farmhouse", v.canEnter());
        assertNull(v.canVisit(), "never a guest's visit to his own home");
    }

    @Test
    void theFightOfThisReplyIsSaidOnItsOwn() {
        // The 1 Dec QA: the result one clause in a long note, the narrator wrote the win the player asked for, twice
        StoryCast.Card wang = card(7, "Wang Hu", "Qi Condensation 3rd layer", "19");
        Sheet h = sheet(1, 6, "average", 2, List.of(new Art("Azure Fist", "attack", null, 2, 2, 0.0, 0.0, false)), null);
        CultState c = Cultivation.withPeople(state(h), List.of(wang), DAY_10);
        Cultivation.note(1L, c, List.of(wang), DAY_10, "Lin Feng", "I strike at Wang Hu", 9);
        String line = Cultivation.fightLine(1L, c, List.of(wang), DAY_10, "I strike at Wang Hu", 9);
        assertTrue(line.startsWith("THE FIGHT IN THIS REPLY"), line);
        assertTrue(line.contains("against Wang Hu"), line);
        assertTrue(line.contains("however hard he tries"));
        assertEquals(null, Cultivation.fightLine(1L, c, List.of(wang), DAY_10, "I bow to Wang Hu and leave", 9), "no fight, no line");
        // No one known: the results by realm, for whoever the story brings (a tournament's made-up opponent)
        assertTrue(Cultivation.fightLine(1L, c, List.of(), DAY_10, "I fight my way through every round", 9)
                .contains("against anyone the story brings against him now"));
    }

    @Test
    void theRealmGateIsRolledByTheCode() {
        Sheet atGate = new Sheet(null, "Lin Feng", 1, 9, 100.0, "average", null, "Azure Breath", 0, "righteous", 0, DAY_10 - 16 * 360,
                List.of(), null, null, List.of(), List.of(new Item("Foundation Establishment Pill", "pill:breakthrough", 3, null, 1)),
                0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        Cultivation.Gate g = Cultivation.breakthrough(1L, state(atGate), "Lin Feng", DAY_10, new Random(1));
        assertTrue(g.tried());
        assertTrue(g.text().contains("Chance: 60%"));
        assertTrue(g.state().hero().itemsOrEmpty().isEmpty(), "the pill is taken either way");
        Cultivation.Gate notYet = Cultivation.breakthrough(1L, state(sheet(1, 5, "average", 0, List.of(), null)), "Lin Feng", DAY_10, new Random(1));
        assertFalse(notYet.tried());
    }

    @Test
    void theStartSheetComesFromTheStory() {
        CultState c = Cultivation.start(Map.of("start", Map.of("realm", 0, "ageYears", 0, "root", "Thunder",
                "money", Map.of("copper", 20))), Map.of("root", "single fire root"), "Lin Feng");
        assertEquals(0, c.hero().realmNow());
        assertEquals("genius:fire", c.hero().root(), "the picked choice wins over the story's start");
        assertEquals(20, c.hero().moneyOrZero().copper());
        assertEquals(0, c.startAgeDays());
        CultState dated = Cultivation.dated(c, DAY_10);
        assertEquals(DAY_10, dated.hero().bornDay());
    }

    /** The 1 Dec QA: twelve days of travel healed the tournament wound that came at their end. */
    @Test
    void timeHealsTheOldWoundBeforeTheFightLands() {
        Sheet hurt = sheet(1, 1, "average", 0, List.of(), null);
        hurt = Cultivation.withWound(hurt, 10);
        Fight brawl = new Fight(true, List.of("a thug"), "Qi Condensation 1st layer", "lost", "none", List.of());
        CultUpdate u = new CultUpdate(null, null, null, null, brawl, null, null, null, null, null, null, null);
        Cultivation.Applied a = Cultivation.apply(1L, state(hurt), u, DAY_10, DAY_10 + 12, List.of(), new Cultivation.Rolls(1, 0.99, 0.5, 0.5), "I fight him");
        String fight = a.lines().stream().filter(l -> l.startsWith("Fight (")).findFirst().orElseThrow();
        // The old 10 healed over the twelve days; the new wound stands whole at the end
        double added = Double.parseDouble(fight.replaceAll(".*wound \\+([0-9.]+) → .*", "$1"));
        assertEquals(added, a.state().hero().woundNow(), 0.06, fight);
    }

    /** The 30 Nov local test: a brawl that ran into the next reply was counted twice, the second time as Hopeless. */
    @Test
    void aFightOverSeveralRepliesIsCountedOnceWithTheRollsItBeganWith() {
        Sheet h = sheet(1, 1, "average", 0, List.of(), null);
        Fight going = new Fight(true, List.of("a thug"), null, "ongoing", "none", List.of());
        CultUpdate first = new CultUpdate(null, null, null, null, going, null, null, null, null, null, null, null);
        Cultivation.Applied a = Cultivation.apply(1L, state(h), first, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0.9, 0.5, 0.5), "I fight him");
        assertNotNull(a.state().fight(), "it goes on");
        // A part of the rolled wound lands each reply (the 30 Nov QA: a pill mid-fight healed nothing)
        assertEquals(a.state().fight().applied(), a.state().hero().woundNow(), 0.06, "the first reply's share");
        // The next reply's note keeps the first rolls
        String note = Cultivation.note(1L, a.state(), List.of(), DAY_10, "Lin Feng", "I keep fighting", 6);
        assertTrue(note.contains("A fight is under way"));
        assertEquals(0.9, Cultivation.rolled(1L, 6).win(), 1e-9);
        // It ends, reported with a strong stranger's realm: the realm it began with stands, and it counts once
        Fight ends = new Fight(true, List.of("a thug"), "Golden Core", "lost", "none", List.of());
        CultUpdate second = new CultUpdate(null, null, null, null, ends, null, null, null, null, null, null, null);
        Cultivation.Applied b = Cultivation.apply(1L, a.state(), second, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(6, 0.0, 0.0, 0.0), "I keep fighting");
        assertNull(b.state().fight());
        assertEquals(1, b.lines().stream().filter(l -> l.startsWith("Fight (")).count());
        assertTrue(b.lines().get(0).contains("Hopeless"), "the realm the strangers were reported with when it ended is used: " + b.lines());
        // A fight left without a report is settled as stopped
        Cultivation.Applied c = Cultivation.apply(1L, a.state(), new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null),
                DAY_10, DAY_10, List.of(), new Cultivation.Rolls(6, 0, 0, 0), "I walk away");
        assertNull(c.state().fight());
        assertTrue(c.lines().get(0).contains("story: stopped"));
    }

    /** The 30 Nov local test: two steamed buns bought, then reported bought again in the fight a turn later. */
    @Test
    void aPurchaseCopiedFromTheExchangeBeforeIsntCountedAgain() {
        Sheet h = sheet(1, 1, "average", 0, List.of(), null);
        h = Cultivation.withMoney(h, new Money(11, 1, 0, 0, 0, 0, 0));
        CultUpdate buy = new CultUpdate(null, null, null, null, null, null, List.of(new Thing("steamed bun", "food", null, 2, null)),
                null, null, new Coins(-10L, null, null, null, null, null, null), null, null);
        Cultivation.Applied a = Cultivation.apply(1L, state(h), buy, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0),
                "I buy two steamed buns", "Afiq: I buy two steamed buns\n\nNarrator:\nThe baker took his ten copper and handed him two steamed buns.");
        assertEquals(new Money(1, 1, 0, 0, 0, 0, 0), a.state().hero().moneyOrZero());
        Cultivation.Applied b = Cultivation.apply(1L, a.state(), buy, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(2, 0, 0, 0),
                "I fight back with my fists", "Afiq: I fight back\n\nNarrator:\n\"Hand over the coin,\" the thug said, eyeing the remaining bun. The taste of copper filled his mouth.");
        assertEquals(new Money(1, 1, 0, 0, 0, 0, 0), b.state().hero().moneyOrZero(), "the same payment again isn't counted");
        assertEquals(2, b.state().hero().itemsOrEmpty().get(0).countNow(), "buns the reply never told of aren't counted");
    }

    @Test
    void cultivationCountsOnlyWhenHisMessageAsksForIt() {
        Sheet h = sheet(1, 1, "average", 0, List.of(), null);
        CultUpdate u = new CultUpdate("11:00", 3.0, null, null, null, null, null, null, null, null, null, null);
        assertEquals(0, Cultivation.apply(1L, state(h), u, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0),
                "I buy two steamed buns").state().hero().progressNow());
        assertTrue(Cultivation.apply(1L, state(h), u, DAY_10, DAY_10, List.of(), new Cultivation.Rolls(1, 0, 0, 0),
                "I sit down and meditate for three hours").state().hero().progressNow() > 0);
    }

    @Test
    void theNoteGivesTheDateAndKeepsNumbersInProse() {
        String note = Cultivation.note(1L, state(sheet(1, 1, "average", 0, List.of(), null)), List.of(), DAY_10, "Lin Feng", "hi", 2);
        assertTrue(note.contains("Today is Day 10, Month 3, Year 1"));
        assertTrue(note.contains("never add a status box"));
        // A mortal hero gets the odds against mortals (the 30 Nov test: a mortal brawl had no line to follow)
        Sheet mortal = sheet(0, 0, "average", null, List.of(), null);
        assertTrue(Cultivation.note(1L, state(mortal), List.of(), DAY_10, "Lin Feng", "hi", 2).contains("Mortal → Even"));
        // The memory step is told what was already counted
        CultState counted = new CultState(mortal, List.of(), 480, 0, DAY_10, List.of("Day 10 Got 2 × steamed bun"), List.of(), null, null, null, null, null, null, null);
        assertTrue(Cultivation.forKeeper(counted, "Lin Feng").contains("never report these again"));
    }

    @Test
    void theMemoryStepReportsChangesNotTotals() {
        assertTrue(StoryPrompts.KEEPER_CULTIVATION.contains("never totals"));
        assertTrue(StoryPrompts.KEEPER_CULTIVATION.contains("happened only when blows were really exchanged"));
    }
}
