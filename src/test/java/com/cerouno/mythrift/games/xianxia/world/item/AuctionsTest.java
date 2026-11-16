package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuctionsTest {

    private static Auctions.Rival rival(int id, long budget, String... traits) {
        Auctions.Rival r = new Auctions.Rival();
        r.npcId = id;
        r.name = "Rival " + id;
        r.budget = budget;
        r.traits = new ArrayList<>(List.of(traits));
        return r;
    }

    private static Auctions.Open lot(Auctions.Rival... rivals) {
        return Auctions.open("auction_x", "x", "sword@PEAK", "a sword", 4, 1000, new ArrayList<>(List.of(rivals)));
    }

    @Test
    void biddingOpensAtSeventyPercentOnTheFirstTenDaysOfASeason() {
        assertEquals(700, lot().bid);
        assertTrue(Auctions.bidding(0));
        assertTrue(Auctions.bidding(9));
        assertFalse(Auctions.bidding(10));
        assertTrue(Auctions.bidding(90));
        assertEquals(1, Auctions.season(95));
    }

    @Test
    void budgetsFollowThePriceAndTheTraits() {
        for (int seed = 0; seed < 200; seed++) {
            long plain = Auctions.budget(1000, List.of("kind"), new Rng(seed));
            assertTrue(plain >= 800 && plain <= 1600, "plain " + plain);
            long greedy = Auctions.budget(1000, List.of("greedy"), new Rng(seed));
            assertEquals(Math.round(plain * 1.2), greedy, 1);
            long cautious = Auctions.budget(1000, List.of("cautious"), new Rng(seed));
            assertEquals(Math.round(plain * 0.8), cautious, 1);
        }
    }

    @Test
    void aRaiseNobodyCanFollowWinsTheLot() {
        Auctions.Open a = lot(rival(1, 750), rival(2, 790));
        assertEquals(Auctions.Result.WON, Auctions.raise(a, false, new Rng(1)));
        assertEquals(800, a.bid);
        assertTrue(Auctions.outbid(a).isEmpty(), "they never bid, so nobody was outbid");
    }

    @Test
    void theDeepestPocketAnswersAndAHardRaiseOutpacesIt() {
        Auctions.Open a = lot(rival(1, 1000), rival(2, 1300));
        assertEquals(Auctions.Result.ONGOING, Auctions.raise(a, false, new Rng(1)));
        assertEquals(2, a.leader, "the rival with more to spend answers");
        assertEquals(900, a.bid);
        assertEquals(Auctions.Result.ONGOING, Auctions.raise(a, true, new Rng(1)));
        assertEquals(1250, a.bid - 0, "your hard raise to 1150, then the rival to 1250");
        assertEquals(Auctions.Result.WON, Auctions.raise(a, true, new Rng(1)));
        assertEquals(1500, a.bid);
        assertEquals(List.of(2), Auctions.outbid(a).stream().map(r -> r.npcId).toList());
    }

    @Test
    void passingLetsTheRivalsFinishItAmongThemselves() {
        Auctions.Open a = lot(rival(1, 1000), rival(2, 1250));
        assertEquals(Auctions.Result.LOST, Auctions.pass(a, new Rng(3)));
        assertEquals(2, a.leader);
        assertTrue(a.bid <= 1250 && a.bid >= 1000, "the richer rival tops the other: " + a.bid);
        Auctions.Open none = lot(rival(1, 650));
        assertEquals(Auctions.Result.UNSOLD, Auctions.pass(none, new Rng(3)), "nobody will pay the opening bid");
    }

    @Test
    void cautiousRivalsDropOutPastThePrice() {
        int dropped = 0;
        for (int seed = 0; seed < 100; seed++) {
            Auctions.Open a = lot(rival(1, 5000, "cautious"));
            a.bid = 1100;
            if (!Auctions.answer(a, new Rng(seed))) dropped++;
        }
        assertTrue(dropped > 30 && dropped < 70, "about half drop each round: " + dropped);
    }

    @Test
    void aVengefulLoserSometimesWaitsOutsideForADearLot() {
        int robbed = 0;
        for (int seed = 0; seed < 2000; seed++) {
            Auctions.Open a = lot(rival(1, 900, "vengeful"));
            Auctions.raise(a, false, new Rng(seed));
            Auctions.raise(a, false, new Rng(seed));
            if (Auctions.robber(a, 10, new Rng(seed)) != null) robbed++;
        }
        assertTrue(robbed > 120 && robbed < 290, "about 10%: " + robbed);
        Auctions.Open cheap = lot(rival(1, 900, "vengeful"));
        Auctions.raise(cheap, false, new Rng(1));
        Auctions.raise(cheap, false, new Rng(1));
        assertNull(Auctions.robber(cheap, 1000, new Rng(1)), "a lot under 20 × D(tier) isn't worth the ambush");
    }

    @Test
    void aConsignedItemSellsAfterTheNextSeasonsBiddingFor90To150Percent() {
        Auctions.Consigned c = new Auctions.Consigned();
        c.season = 2;
        c.price = 1000;
        assertFalse(Auctions.sold(c, 279));
        assertTrue(Auctions.sold(c, 280));
        for (int seed = 0; seed < 200; seed++) {
            long sale = Auctions.sale(c, new Rng(seed));
            assertTrue(sale >= 900 && sale <= 1500, "sale " + sale);
        }
        assertEquals(100, Auctions.fee(1000));
    }
}
