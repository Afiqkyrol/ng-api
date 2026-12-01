package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceView;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Opening;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The personal space (phase 2 of docs/games/cultivation/01-design.md): actions counted by the code, with the clock. */
class CultivationSpaceTest {

    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    private static Space home(int tier, Map<String, Integer> facilities) {
        return new Space("Lin Family House", "house", "his father", null, "dweller", tier, facilities, 4, List.of("father", "mother"),
                List.of(), List.of(), true, List.of(), DAY_10);
    }

    private static Sheet hero(int realm, int stage, double ageYears, double wound, List<Art> arts, List<Item> items) {
        return new Sheet(null, "Lin Feng", realm, stage, 0.0, "average", null, "Azure Breath", 0, "righteous", 0,
                DAY_10 - (int) Math.round(ageYears * 360), arts, null, null, List.of(), items, wound, List.of(), Money.ZERO, Map.of(),
                0, null, false, null);
    }

    private static CultState state(Sheet h, Space s) {
        return new CultState(h, List.of(), 8 * 60, null, DAY_10, List.of(), List.of(), null, s, null, null, null, null, null);
    }

    @Test
    void thePlaceSetsTheRates() {
        Space plain = home(0, Map.of());
        assertEquals(1.0, CultivationSpace.cultivationFactor(plain));
        assertEquals(1.5, CultivationSpace.healingFactor(plain));
        Space rich = home(2, Map.of("meditation chamber", 2, "gathering formation", 1));
        assertEquals(3, CultivationSpace.tier(rich), "a gathering formation raises the tier by one");
        assertEquals(2.0 * 1.2, CultivationSpace.cultivationFactor(rich), 1e-9);
        assertEquals(15, CultivationSpace.craftBonus(rich));
        assertEquals(4, CultivationSpace.tier(home(4, Map.of("gathering formation", 1))), "never past tier 4");
    }

    @Test
    void longActionsSleepBetweenDays() {
        assertEquals(2, CultivationSpace.wallHours(2, 16));
        assertEquals(16, CultivationSpace.wallHours(16, 16));
        assertEquals(24 + 4, CultivationSpace.wallHours(20, 16), "16 hours, a night, 4 more");
        assertEquals(24 + 16, CultivationSpace.wallHours(32, 16));
        assertEquals(30, CultivationSpace.wallHours(30, 24), "from Foundation on he needs no sleep");
    }

    @Test
    void meditatingMovesProgressAndTheClock() {
        CultState c = state(hero(1, 1, 16, 0, List.of(), List.of()), home(1, Map.of()));
        CultivationSpace.Done d = CultivationSpace.act(1L, c, "meditate", 2.0, false, null, false, DAY_10, Chapters.EMPTY);
        assertNull(d.warning());
        double perHour = CultivationRules.progressPerHour(c.hero(), 1.2);
        assertEquals(2 * perHour, d.state().hero().progressNow(), 1e-3);
        assertEquals(10 * 60, d.minute());
        assertEquals(DAY_10, d.day());
        assertTrue(d.state().logOrEmpty().get(0).contains("Meditated 2.0 h"));
        assertEquals(1, d.state().space().visitOrEmpty().size(), "what he did is kept for when he leaves");
        // Until the next stage: it runs the hours it takes, with nights between
        CultivationSpace.Done until = CultivationSpace.act(1L, c, "meditate", null, true, null, false, DAY_10, Chapters.EMPTY);
        assertEquals(1, until.state().hero().realmNow());
        assertEquals(2, until.state().hero().stageNow(), "the layer broke through on its own");
        assertTrue(until.day() > DAY_10 + 200, "about 225 days at 16 h a day for an average root at tier 1");
    }

    @Test
    void homeLearnsTheNamesTheStoryCallsIt() {
        // The player, 1 Dec: a name known only by its people is kept, so the name alone is enough next time
        StoryCast.Card father = new StoryCast.Card();
        father.id = 8566L;
        father.name = "Lin De";
        father.label = "his father";
        father.family = true;
        Space farm = new Space("the Lin farmhouse", "farmhouse", "Lin De (father, mortal stone-cutter)", null, "dweller", 0, Map.of(), 3,
                List.of(), List.of(), List.of(), false, List.of(), null);
        CultState c = state(hero(0, 0, 1, 0, List.of(), List.of()), farm)
                .withAt(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Lin Family Hut", "his father", 8566L, DAY_10));
        CultState learned = CultivationSpace.learnedName(c, List.of(father), DAY_10);
        assertEquals(List.of("Lin Family Hut"), learned.space().aliasesOrEmpty());
        // Next time: the name alone, with no host and no cards
        var nameOnly = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Lin Family Hut", null, null, DAY_10);
        assertTrue(CultivationSpace.atHome(learned.withAt(nameOnly), DAY_10));
        assertTrue(CultivationSpace.namedAs(CultivationSpace.left(learned).space(), "Lin Family Hut"), "kept when he goes out");
        // Learned once, never twice; and a stranger's place isn't learned
        assertEquals(1, CultivationSpace.learnedName(learned, List.of(father), DAY_10).space().aliasesOrEmpty().size());
        CultState away = c.withAt(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Chen Bo's mill", "Chen Bo", 9L, DAY_10));
        assertTrue(CultivationSpace.learnedName(away, List.of(father), DAY_10).space().aliasesOrEmpty().isEmpty());
        // Never a guest of his household
        assertTrue(CultivationSpace.household(farm, List.of(father), 8566L));
        assertFalse(CultivationSpace.household(farm, List.of(father), 9L));
    }

    @Test
    void homeByAnotherWordIsStillHome() {
        // The 1 Dec QA: /home reported "Lin family farmhouse" with host Lin Hu; his home is "the Lin farmhouse", owner
        // "Lin Hu (father, …)" with no card: no door, and a guest's visit offered to his own home
        Space farm = new Space("the Lin farmhouse", "farmhouse", "Lin Hu (father, stonemason-farmer)", null, "dweller", 0, Map.of(), 3,
                List.of(), List.of(), List.of(), false, List.of(), null);
        CultState c = state(hero(0, 0, 1, 0, List.of(), List.of()), farm);
        var at = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Lin family farmhouse", "Lin Hu", 8559L, DAY_10);
        assertTrue(CultivationSpace.atHome(c.withAt(at), DAY_10), "the owner by name");
        var nameOnly = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Lin family farmhouse", null, null, DAY_10);
        assertTrue(CultivationSpace.atHome(c.withAt(nameOnly), DAY_10), "the same words");
        var elsewhere = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where("Chen family farmhouse", "Chen Bo", 9L, DAY_10);
        assertFalse(CultivationSpace.atHome(c.withAt(elsewhere), DAY_10), "a neighbour's farmhouse isn't his");
    }

    @Test
    void spiritStonesSetOutBoostMeditationThereOnly() {
        // The player, 1 Dec: bought by the day, kept as hours in that place, used only while he meditates there
        Sheet h = Cultivation.withMoney(hero(1, 1, 20, 0, List.of(), List.of()), CultivationRules.add(Money.ZERO, 0, 0, 0, 10, 1, 0, 0));
        Space house = home(0, Map.of());
        CultState c = state(h, house);
        assertTrue(CultivationSpace.boosted(state(hero(0, 0, 1, 0, List.of(), List.of()), house), house, 2, "low").refused().contains("mortal"));
        assertTrue(CultivationSpace.boosted(c, house, 0, "low").refused().contains("at least one day"));
        assertTrue(CultivationSpace.boosted(c, house, 2, "jade").refused().contains("low, mid, high or top"));
        assertTrue(CultivationSpace.boosted(c, house, 2, "high").refused().contains("2 high-grade stones"), "he can't pay");
        CultivationSpace.Boosted b = CultivationSpace.boosted(c, house, 2, "low");
        assertEquals(48, b.state().boostAt(house.name()), 1e-9, "2 days, 48 h");
        assertEquals(8, CultivationRules.copperValue(b.state().hero().moneyOrZero()) / 100_000 - 100, "2 low stones paid (1 a day in QC)");
        // One mid stone a day: the best grade is drawn first
        CultState both = CultivationSpace.boosted(b.state(), house, 1, "mid").state();
        assertEquals("mid", CultivationRules.bestStone(both, house.name()));
        assertEquals(1 + (24 * 1.0 + 6 * 0.5) / 30, CultivationRules.stoneFactor(both, house.name(), 30), 1e-9);
        // Four hours of meditation use four hours; the rest stays
        CultivationSpace.Done d = CultivationSpace.act(1L, both, "meditate", 4.0, false, null, true, DAY_10, Chapters.EMPTY);
        assertEquals(68, d.state().boostAt(house.name()), 1e-6, d.lines().toString());
        assertEquals(20, d.state().boostAt(house.name(), "mid"), 1e-6, "mid first");
        assertTrue(d.lines().stream().anyMatch(l -> l.startsWith("Spirit stones: 4.0 h of mid-grade")), d.lines().toString());
        // Another place has none of it
        Space cave = new Space("Cliff Cave", "cave abode", null, null, "owner", 0, Map.of(), 2, List.of(), List.of(), List.of(), true, List.of(), DAY_10);
        assertEquals(0, d.state().boostAt(cave.name()), 1e-9);
        // More Qi with stones than without, over the same hours
        CultivationSpace.Done plain = CultivationSpace.act(1L, c, "meditate", 4.0, false, null, true, DAY_10, Chapters.EMPTY);
        assertTrue(d.state().hero().progressNow() > plain.state().hero().progressNow());
    }

    @Test
    void meditationStopsAtThePeakOfHisRealm() {
        // The 1 Dec QA: 5,000 h at QC9 100% spent 312 days each for nothing
        Sheet peak = Cultivation.withRealm(hero(1, 9, 20, 0, List.of(), List.of()), 1, 9, 100);
        CultivationSpace.Done refused = CultivationSpace.act(1L, state(peak, home(0, Map.of())), "meditate", 5000.0, false, null, true, DAY_10, Chapters.EMPTY);
        assertNull(refused.state());
        assertTrue(refused.warning().contains("peak of his realm"), refused.warning());
        // Short of it: he stops when he gets there, not 5,000 h later
        Sheet near = Cultivation.withRealm(hero(1, 9, 20, 0, List.of(), List.of()), 1, 9, 90);
        CultivationSpace.Done d = CultivationSpace.act(1L, state(near, home(0, Map.of())), "meditate", 5000.0, false, null, true, DAY_10, Chapters.EMPTY);
        assertTrue(CultivationRules.atGate(d.state().hero()), d.lines().toString());
        double need = 0.1 * CultivationRules.qiNeeded(1);
        assertTrue(d.day() - DAY_10 < need / 16 + 2, "about " + Math.round(need) + " h, not 5,000: day " + (d.day() - DAY_10));
    }

    @Test
    void anActionNoOneHasIsNotCalledTooEarly() {
        // The 30 Nov QA: "teleport" was answered "At 9 he can't teleport yet"
        CultState baby = state(hero(0, 0, 0.1, 0, List.of(), List.of()), home(0, Map.of()));
        CultivationSpace.Done d = CultivationSpace.act(1L, baby, "teleport", 2.0, false, null, false, DAY_10, Chapters.EMPTY);
        assertNull(d.state());
        assertEquals("Choose what to do: meditate, rest.", d.warning());
    }

    @Test
    void theUndoButtonSaysWhatItUndoes() {
        assertNull(Cultivation.undoLast(List.of()));
        // Older snapshots carry the day alone
        assertNull(Cultivation.undoLast(List.of("Day 1, Month 1, Year 1\n{}")));
        assertEquals("Meditated 2.0 h", Cultivation.undoLast(List.of("x\tRested\n{}", "Day 1, Month 1, Year 1\tMeditated 2.0 h\n{}")));
    }

    @Test
    void aBabyCanOnlyMeditateAndRest() {
        CultState baby = state(hero(0, 0, 0.1, 0, List.of(), List.of()), home(0, Map.of()));
        assertEquals(List.of("meditate", "rest"), CultivationSpace.actions(0.1));
        CultivationSpace.Done d = CultivationSpace.act(1L, baby, "study", 2.0, false, "Cloud Step", false, DAY_10, Chapters.EMPTY);
        assertNull(d.state());
        assertTrue(d.warning().contains("can't study yet"));
        // A baby's day has 12 waking hours of cultivation
        CultivationSpace.Done m = CultivationSpace.act(1L, baby, "meditate", 24.0, false, null, false, DAY_10, Chapters.EMPTY);
        assertEquals(DAY_10 + 1, m.day());
        assertEquals(8 * 60 + 12 * 60 - 24 * 60 + 24 * 60, m.minute() + 0 * 0 + (m.day() - DAY_10 - 1) * 1440, "12 h, a night, 12 h");
    }

    @Test
    void restingHealsAtThePlacesRate() {
        CultState hurt = state(hero(1, 1, 16, 40, List.of(), List.of()), home(0, Map.of()));
        CultivationSpace.Done d = CultivationSpace.act(1L, hurt, "rest", null, true, null, false, DAY_10, Chapters.EMPTY);
        assertEquals(0, d.state().hero().woundNow());
        // QC heals 1 a day, ×1.5 at tier 0: 40 points in about 27 days
        assertEquals(27, d.day() - DAY_10, 1);
        CultivationSpace.Done blocked = CultivationSpace.act(1L, state(hero(1, 1, 16, 50, List.of(), List.of()), home(0, Map.of())),
                "meditate", 2.0, false, null, false, DAY_10, Chapters.EMPTY);
        assertTrue(blocked.warning().contains("only rest"));
    }

    @Test
    void studyAndPractice() {
        Item manual = new Item("Cloud Step Manual", "manual", 1, null, 1);
        Art fist = new Art("Azure Fist", "attack", null, 0, 1, 0.0, 0.0, false);
        CultState c = state(hero(1, 1, 16, 0, List.of(fist), List.of(manual)), home(0, Map.of("training ground", 1)));
        CultivationSpace.Done s = CultivationSpace.act(1L, c, "study", 30.0, false, "Cloud Step Manual", false, DAY_10, Chapters.EMPTY);
        Art learned = Cultivation.artNamed(s.state().hero().artsOrEmpty(), "Cloud Step Manual");
        assertEquals(1, learned.masteryNow(), "25 study hours for a Mortal-mid manual");
        CultivationSpace.Done p = CultivationSpace.act(1L, c, "practise", 20.0, false, "Azure Fist", false, DAY_10, Chapters.EMPTY);
        Art grown = Cultivation.artNamed(p.state().hero().artsOrEmpty(), "Azure Fist");
        assertEquals(55, grown.toNext(), 0.1, "20 h × 1.1 for the training ground, of 40 h to Medium");
        assertNotNull(CultivationSpace.act(1L, c, "practise", 2.0, false, "Unknown Art", false, DAY_10, Chapters.EMPTY).warning());
    }

    @Test
    void aDatedEventItWouldPassIsAWarningFirst() {
        Opening tourney = new Opening("The Clan Root Test", "x", StoryServiceImpl.dateOfDay(DAY_10 + 5), "y", true, 1);
        Chapters ch = new Chapters(List.of(tourney), null, List.of(), List.of(), 1, 1);
        CultState c = state(hero(1, 1, 16, 0, List.of(), List.of()), home(0, Map.of()));
        CultivationSpace.Done d = CultivationSpace.act(1L, c, "meditate", 16.0 * 10, false, null, false, DAY_10, ch);
        assertNull(d.state());
        assertTrue(d.warning().contains("The Clan Root Test"));
        assertNotNull(CultivationSpace.act(1L, c, "meditate", 16.0 * 10, false, null, true, DAY_10, ch).state(), "confirmed");
        assertNotNull(CultivationSpace.act(1L, c, "meditate", 16.0, false, null, false, DAY_10, ch).state(), "a day doesn't reach it");
        assertEquals(1, CultivationSpace.upcoming(ch, DAY_10).size());
    }

    @Test
    void guestsGoHomeWhenHeSettlesIntoSomethingLong() {
        Space withGuest = new Space("Lin Family House", "house", "his father", null, "dweller", 0, Map.of(), 4, List.of(), List.of(),
                List.of(9L), true, List.of(), DAY_10);
        CultState c = state(hero(1, 1, 16, 0, List.of(), List.of()), withGuest);
        assertEquals(List.of(9L), CultivationSpace.act(1L, c, "meditate", 2.0, false, null, false, DAY_10, Chapters.EMPTY).state().space().guests());
        assertTrue(CultivationSpace.act(1L, c, "meditate", 6.0, false, null, false, DAY_10, Chapters.EMPTY).state().space().guestsOrEmpty().isEmpty());
    }

    @Test
    void theHouseholdIsFoundByRoleAndTheStartSheetMakesTheSpace() {
        Space s = CultivationSpace.fromSpec(Map.of("name", "Lin Family House", "kind", "house", "owner", "his father", "tier", 0,
                "rooms", 4, "residents", List.of("mother"), "startInside", true));
        assertEquals("dweller", s.holding());
        assertTrue(s.insideNow());
        StoryCast.Card father = new StoryCast.Card();
        father.id = 1L;
        father.name = "Lin Tao";
        father.role = "his father, a clan guard";
        StoryCast.Card mother = new StoryCast.Card();
        mother.id = 2L;
        mother.name = "Su Yue";
        mother.role = "Mother";
        Space k = CultivationSpace.withCards(s, List.of(father, mother));
        assertEquals(1L, k.ownerCardId());
        assertTrue(k.residentsOrEmpty().containsAll(List.of(1L, 2L)));
        SpaceView v = CultivationSpace.view(state(hero(0, 0, 0.1, 0, List.of(), List.of()), k), List.of(father, mother), DAY_10, Chapters.EMPTY, null);
        // Here or away (the 1 Dec routines: a clan guard is on duty most days), he is the owner
        var household = new java.util.ArrayList<>(v.people());
        household.addAll(v.away());
        assertEquals("owner", household.stream().filter(p -> p.cardId() != null && p.cardId() == 1L).findFirst().orElseThrow().relation());
        assertTrue(v.owner().startsWith("Lin Tao"));
        assertFalse(v.blocked().isEmpty(), "a baby's limits are shown");
    }

    /** The 30 Nov story #1 test: the parents' roles were "Coastal overseer of the Lin Clan side branch" and "Wife of Lin Kang". */
    @Test
    void theFamilyHouseholdIsFoundFromTheFamilyMarkWhenRolesDontSayFather() {
        Space s = CultivationSpace.fromSpec(Map.of("name", "the side-branch courtyard", "owner", "his father", "residents",
                List.of("father", "mother"), "startInside", true));
        StoryCast.Card kang = new StoryCast.Card();
        kang.id = 1L;
        kang.name = "Lin Kang";
        kang.role = "Coastal overseer of the Lin Clan side branch";
        kang.sex = "male";
        kang.family = true;
        StoryCast.Card yan = new StoryCast.Card();
        yan.id = 2L;
        yan.name = "Shen Yan";
        yan.role = "Wife of Lin Kang and former scholar";
        yan.sex = "female";
        yan.family = true;
        StoryCast.Card grandpa = new StoryCast.Card();
        grandpa.id = 3L;
        grandpa.name = "Lin Biao";
        grandpa.role = "Grandfather, former cultivator";
        grandpa.sex = "male";
        grandpa.family = true;
        StoryCast.Bond toSon = new StoryCast.Bond();
        toSon.with = "Lin Kang";
        toSon.bond = "father";
        grandpa.bonds = List.of(toSon);
        StoryCast.Card midwife = new StoryCast.Card();
        midwife.id = 4L;
        midwife.role = "Midwife";
        Space k = CultivationSpace.withCards(s, List.of(kang, yan, grandpa, midwife));
        assertEquals(1L, k.ownerCardId(), "the father is the married man of the family who isn't the grandfather");
        assertTrue(k.residentsOrEmpty().containsAll(List.of(1L, 2L, 3L)));
        assertFalse(k.residentsOrEmpty().contains(4L), "the midwife isn't family");
    }

    @Test
    void leavingTellsTheNarratorWhatHeDid() {
        Space s = new Space("Lin Family House", "house", null, null, "owner", 0, Map.of(), 1, List.of(), List.of(), List.of(), true,
                List.of("Meditated 16 h: QC1 0% → QC1 3%"), DAY_10 - 10);
        CultState c = state(hero(1, 1, 16, 0, List.of(), List.of()), s);
        String note = CultivationSpace.leaveNote(c, "Lin Feng", "Xiao Hu", DAY_10, List.of());
        assertTrue(note.contains("with Xiao Hu"));
        assertTrue(note.contains("Meditated 16 h"));
        assertTrue(note.contains("10 days"), "a long stay opens with what changed meanwhile");
        CultState out = CultivationSpace.left(c);
        assertFalse(out.space().insideNow());
        assertTrue(out.space().visitOrEmpty().isEmpty());
        assertTrue(CultivationSpace.entered(out, DAY_10).space().insideNow());
    }
}
