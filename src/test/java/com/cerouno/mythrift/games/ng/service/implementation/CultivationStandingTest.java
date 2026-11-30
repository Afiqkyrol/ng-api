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
        // Robbed while away: 10–30% of his stones, never his gear, the space stays his
        CultivationStanding.Raid r = CultivationStanding.raided(state(rich, plain, null, null), 0, 0, "away", new Random(3));
        assertFalse(r.won());
        double before = CultivationRules.copperValue(rich.moneyOrZero()), after = CultivationRules.copperValue(r.state().hero().moneyOrZero());
        assertTrue(after >= before * 0.69 && after <= before * 0.91, "lost 10–30%: " + after / before);
        assertNotNull(r.state().space());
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
