package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Phase 5 (§9, §11, §12): fame, the sect, auctions, raids and the demonic path. */
class CultivationStandingTest {

    private static Sheet hero(int realm, int stage, Money money, List<Item> items, String path) {
        return new Sheet(null, "Lin Feng", realm, stage, 0.0, "average", null, "Azure Breath", 2, path, 0, 0, List.of(), null, null, List.of(),
                items, 0.0, List.of(), money, Map.of(), 0, null, false, null);
    }

    private static Effect fx(String type, String kind, String what, Double amount) {
        return new Effect(type, "event", null, what, kind, null, null, "gain", amount, null, null, null, null, null, null, null, null);
    }

    private static CultState state(Sheet h, Space s, String sect, String rank) {
        Fx f = new Fx(Map.of(), List.of(), List.of(), List.of(), Map.of(), Map.of(), sect, rank, null, null, List.of(), 0);
        return new CultState(h, List.of(), 8 * 60, 0, 100, List.of(), List.of(), null, s, null, null, null, List.of(), f);
    }

    private static Space home(Map<String, Integer> facilities) {
        return new Space("his courtyard", "courtyard", null, null, "owner", 1, facilities, 3, List.of(), List.of(), List.of(), false, List.of(), null);
    }

    @Test
    void theRegionToldAtHomeIsHomesLand() {
        // The 1 Dec QA: the first region told was "Lin Clan", and fame won at Mount Heng, where his home stands, never counted
        Standing s = CultivationStanding.at(null, "Lin Clan");
        assertEquals(CultivationSystem.regionKey("Lin Clan"), s.home());
        s = CultivationStanding.at(s, "Mount Heng");
        assertEquals(CultivationSystem.regionKey("Lin Clan"), s.home(), "away: home stays");
        s = CultivationStanding.at(s, "Mount Heng", true);
        assertEquals(CultivationSystem.regionKey("Mount Heng"), s.home(), "at home: its land");
    }

    @Test
    void fameGrowsByDeedsInTheLandHeIsIn() {
        Standing s = CultivationStanding.at(null, "Jinghe Prefecture");
        assertEquals("jinghe", s.home());
        List<String> lines = new ArrayList<>();
        s = CultivationStanding.famed(s, List.of(fx("fame", "tournament", "won the clan tournament", null), fx("fame", "kill", "slew a bandit chief", null)), lines);
        assertEquals(15, s.fameAt("jinghe"), "10 + 5");
        // At most +15 an exchange
        s = CultivationStanding.famed(s, List.of(fx("fame", "tournament", "", null), fx("fame", "tournament", "", null)), lines);
        assertEquals(30, s.fameAt("jinghe"));
        assertEquals("known", CultivationStanding.fameWord(30));
        assertEquals(0.05, CultivationStanding.discount(30), 1e-9);
        // Elsewhere he starts unknown
        s = CultivationStanding.at(s, "Azure Mist Valley");
        assertEquals("jinghe", s.home());
        assertEquals(0, s.fameAt(s.here()));
    }

    @Test
    void contributionIsCappedAndRankFollowsTheRealm() {
        CultState c = state(hero(1, 7, Money.ZERO, List.of(), "righteous"), null, "Azure Cloud Sect", "outer");
        List<String> lines = new ArrayList<>();
        Standing s = CultivationStanding.contributed(Standing.EMPTY, c, List.of(fx("contribution", null, "guarded the herb fields", 1e6)), lines);
        double cap = 5 * CultivationRules.price(CultivationRules.normStep(1, 7), "pill");
        assertEquals(Math.round(cap), s.contributionNow(), "at most five pills' worth a job");
        // No sect, no contribution
        assertEquals(0, CultivationStanding.contributed(Standing.EMPTY, state(hero(1, 7, Money.ZERO, List.of(), "righteous"), null, null, null),
                List.of(fx("contribution", null, "x", 10.0)), lines).contributionNow());
        // Qi Condensation 7: inner; never back down
        assertEquals("inner", CultivationStanding.promoted(c, lines).fxOrEmpty().rank());
        assertEquals("core", CultivationStanding.promoted(state(hero(2, 1, Money.ZERO, List.of(), "righteous"), null, "S", "inner"), lines).fxOrEmpty().rank());
        assertEquals("elder", CultivationStanding.promoted(state(hero(1, 1, Money.ZERO, List.of(), "righteous"), null, "S", "elder"), lines).fxOrEmpty().rank());
    }

    @Test
    void anAuctionHeBidsAtAndWins() {
        Sheet rich = hero(1, 5, new Money(0, 0, 0, 100_000, 0, 0, 0), List.of(), "righteous");
        List<String> lines = new ArrayList<>();
        Standing s = CultivationStanding.opened(1L, Standing.EMPTY, rich, "the Jade Pavilion auction", 50, lines);
        assertEquals(5, s.auction().lots().size());
        var lot = s.auction().lots().get(0);
        // Too low
        assertNotNull(CultivationStanding.bid(s, rich, 0, lot.bid()).refused());
        // Over the rival's ceiling: he leads at the ceiling plus a step, no more than he offered
        var won = CultivationStanding.bid(s, rich, 0, lot.rivalMax() * 3);
        assertNull(won.refused());
        var after = won.standing().auction().lots().get(0);
        assertEquals("him", after.leader());
        assertEquals(Math.min(lot.rivalMax() * 3, lot.rivalMax() + CultivationStanding.step(lot)), after.bid(), 1e-9);
        // Under it on another lot: the rival answers
        var lot2 = won.standing().auction().lots().get(1);
        var outbid = CultivationStanding.bid(won.standing(), rich, 1, lot2.bid() + CultivationStanding.step(lot2));
        if (lot2.bid() + CultivationStanding.step(lot2) <= lot2.rivalMax()) assertFalse("him".equals(outbid.standing().auction().lots().get(1).leader()));
        // He can't promise more than he holds
        Sheet poor = hero(1, 5, new Money(0, 0, 0, 1, 0, 0, 0), List.of(), "righteous");
        assertNotNull(CultivationStanding.bid(s, poor, 0, lot.rivalMax() * 3).refused());
        // The hammer: he pays and takes it
        CultivationStanding.Closed done = CultivationStanding.closed(state(rich, null, null, null), outbid.standing());
        assertTrue(done.state().hero().itemsOrEmpty().stream().anyMatch(i -> i.name().equals(lot.name())));
        assertTrue(CultivationRules.copperValue(done.state().hero().moneyOrZero()) < CultivationRules.copperValue(rich.moneyOrZero()));
        assertFalse(done.standing().auction().open());
        assertNull(CultivationStanding.auctionView(done.standing()));
    }

    @Test
    void raidsComeToTheFamousAndRichAndNotToTheWellDefended() {
        Sheet rich = hero(2, 3, new Money(0, 0, 0, 50_000, 0, 0, 0), List.of(new Item("Spirit Herb", "material", 4, null, 10)), "righteous");
        Space plain = home(Map.of());
        double p = CultivationStanding.raidChance(rich, plain, 50, false, 0);
        assertTrue(p > 0.002 && p < 0.01, "0.2% × 1 × (1 + log10(50)) ≈ 0.54%: " + p);
        assertEquals(0, CultivationStanding.raidChance(rich, plain, 0, false, 0), 1e-12, "nobody knows him");
        assertEquals(0, CultivationStanding.raidChance(hero(2, 3, new Money(0, 0, 0, 10, 0, 0, 0), List.of(), "righteous"), plain, 50, false, 0), 1e-12,
                "nothing worth taking");
        assertEquals(p * 0.5, CultivationStanding.raidChance(rich, home(Map.of("concealment formation", 1)), 50, false, 0), 1e-12);
        assertEquals(p * 0.2, CultivationStanding.raidChance(rich, plain, 50, true, 0), 1e-12);
        assertEquals(0, CultivationStanding.raidChance(rich, plain, 50, false, 1.5 * CultivationStanding.thieves(rich)), 1e-12, "well defended");
        // Inside and fleeing: 10–30% of his stones and what he carries; the space stays his
        CultivationStanding.Raid r = CultivationStanding.raided(state(rich, plain, null, null), Standing.EMPTY, 0, 0, "flee", new Random(3));
        assertFalse(r.won());
        double before = CultivationRules.copperValue(rich.moneyOrZero()), after = CultivationRules.copperValue(r.state().hero().moneyOrZero());
        assertTrue(after >= before * 0.69 && after <= before * 0.91, "lost 10–30%: " + after / before);
        assertNotNull(r.state().space());
        // Away: his stones and pouch are with him; they take from the store at home, a vault keeping part of it
        Standing stored = CultivationStanding.withStore(Standing.EMPTY, List.of(new Item("Spirit Herb", "material", 4, null, 100)));
        CultivationStanding.Raid away = CultivationStanding.raided(state(rich, plain, null, null), stored, 0, 0, "away", new Random(3));
        assertEquals(before, CultivationRules.copperValue(away.state().hero().moneyOrZero()), 1e-9, "his money was with him");
        int left = away.standing().storeOrEmpty().get(0).countNow();
        assertTrue(left >= 69 && left <= 91, "10–30% of the store: " + left);
        CultivationStanding.Raid vaulted = CultivationStanding.raided(state(rich, home(Map.of("vault", 3)), null, null), stored, 0, 0, "away", new Random(3));
        assertTrue(vaulted.standing().storeOrEmpty().get(0).countNow() >= left, "a vault keeps more");
        // The chance away counts only what is at home
        assertEquals(0, CultivationStanding.raidChance(CultivationStanding.stored(rich, Standing.EMPTY, false), rich, plain, 50, false, 0), 1e-12,
                "an empty home isn't worth robbing");
    }

    @Test
    void heCarriesSoMuchAndHisHomeKeepsTheRest() {
        List<Item> ten = new ArrayList<>();
        for (int i = 0; i < 10; i++) ten.add(new Item("Herb " + i, "material", i % 3, null, 1));
        Sheet loaded = hero(1, 3, Money.ZERO, ten, "righteous");
        assertEquals(8, CultivationStanding.capacity(loaded), "a pouch holds 8 stacks");
        // Leaving home: the least valuable two stay in the store
        CultivationStanding.Moved home = CultivationStanding.overflow(loaded, Standing.EMPTY, home(Map.of()), true);
        assertEquals(8, home.hero().itemsOrEmpty().size());
        assertEquals(2, home.standing().storeOrEmpty().size());
        // Out in the world: left behind
        CultivationStanding.Moved road = CultivationStanding.overflow(loaded, Standing.EMPTY, home(Map.of()), false);
        assertTrue(road.line().startsWith("No room in his pouch"));
        assertTrue(road.standing().storeOrEmpty().isEmpty());
        // A storage ring of Earth grade adds 20
        Sheet ringed = new Sheet(null, "Lin Feng", 1, 3, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null,
                List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Gear("Storage Ring", "accessory", 5, null)), ten, 0.0, List.of(), Money.ZERO, Map.of(), 0,
                null, false, null);
        assertEquals(28, CultivationStanding.capacity(ringed));
        // Store and take; a chest holds 10, a vault more
        Sheet light = hero(1, 3, Money.ZERO, ten.subList(0, 5), "righteous");
        CultivationStanding.Moved put = CultivationStanding.store(light, Standing.EMPTY, home(Map.of()), "Herb 1", null);
        assertNull(put.refused());
        assertEquals(4, put.hero().itemsOrEmpty().size());
        CultivationStanding.Moved back = CultivationStanding.take(put.hero(), put.standing(), "Herb 1", null);
        assertNull(back.refused());
        assertEquals(10, CultivationStanding.homeCapacity(home(Map.of())));
        assertEquals(30, CultivationStanding.homeCapacity(home(Map.of("vault", 1))));
        assertNotNull(CultivationStanding.take(loaded, CultivationStanding.withStore(Standing.EMPTY, List.of(new Item("Ore", "material", 0, null, 1))),
                "Ore", null).refused(), "a full pouch takes nothing more");
    }

    @Test
    void fameFadesInvitationsComeAndTheRoadCanBeDangerous() {
        Standing s = CultivationStanding.at(null, "Jinghe");
        s = CultivationStanding.famed(s, List.of(fx("fame", "tournament", "", null), fx("fame", "kill", "", null)), new ArrayList<>(), 100);
        assertEquals(15, s.fameAt("jinghe"));
        assertEquals(15, CultivationStanding.faded(s, 300).fameAt("jinghe"), "under a year: nothing fades");
        assertEquals(5, CultivationStanding.faded(s, 100 + 720).fameAt("jinghe"), "two quiet years: −10");
        // A famous man is invited, within the month ahead, at most three waiting
        Standing famous = new Standing(Map.of("jinghe", 90), "jinghe", "jinghe", 0, null, Map.of("jinghe", 100), List.of(), List.of(), List.of());
        List<String> lines = new ArrayList<>();
        Standing invited = CultivationStanding.invitations(1L, famous, 100, 460, false, lines);
        assertTrue(invited.eventsOrEmpty().size() >= 1 && invited.eventsOrEmpty().size() <= 3, "events: " + invited.eventsOrEmpty().size());
        assertTrue(lines.get(0).startsWith("📜 An invitation"));
        var e = invited.eventsOrEmpty().get(0);
        assertTrue(e.day() > 100);
        // A rich, famous traveller is waylaid sooner or later; a poor unknown one never
        Sheet rich = hero(2, 3, new Money(0, 0, 0, 100_000, 0, 0, 0), List.of(), "righteous");
        Standing road = CultivationStanding.ambushes(1L, famous, rich, 100, 100 + 3000, new ArrayList<>());
        assertTrue(CultivationStanding.ambushing(road));
        assertFalse(CultivationStanding.ambushing(CultivationStanding.ambushes(1L, Standing.EMPTY, hero(1, 1, Money.ZERO, List.of(), "righteous"), 100, 3100,
                new ArrayList<>())));
        assertFalse(CultivationStanding.ambushing(CultivationStanding.ambushDone(road, 3200, true)), "once fought, it's over");
        // Beaten on the road: robbed of 10–30%
        Sheet robbed = CultivationStanding.robbedOnTheRoad(rich, new Random(1), new ArrayList<>());
        double ratio = (double) CultivationRules.copperValue(robbed.moneyOrZero()) / CultivationRules.copperValue(rich.moneyOrZero());
        assertTrue(ratio >= 0.69 && ratio <= 0.91);
    }

    @Test
    void theDemonicPathFeedsOnKillsAndMarksTheHeart() {
        assertEquals(20, CultivationStanding.devoured(100, 1000), 1e-9, "at most 20%");
        assertEquals(5, CultivationStanding.devoured(100, 100), 1e-9);
        List<String> lines = new ArrayList<>();
        Sheet before = hero(1, 3, Money.ZERO, List.of(), "demonic");
        Sheet after = CultivationStanding.marked(before, hero(1, 5, Money.ZERO, List.of(), "demonic"), lines);
        assertEquals(2, after.heartMarks());
        assertEquals(0, CultivationStanding.marked(before, hero(1, 5, Money.ZERO, List.of(), "righteous"), lines).heartMarks());
        Sheet fallen = CultivationStanding.pathed(hero(1, 1, Money.ZERO, List.of(), "righteous"), fx("path", null, "demonic", null), lines);
        assertEquals("demonic", fallen.path());
        assertTrue(CultivationRules.gateChance(after, false, false) < CultivationRules.gateChance(before, false, false), "each mark costs at the gate");
    }
}
