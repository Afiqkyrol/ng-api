package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.common.Rng;

import java.util.ArrayList;
import java.util.List;

/**
 * Live bidding at the auction houses (docs/games/xianxia/29-abodes-founding-and-lords.md, section 4): a season's lots go
 * by rounds against 2–4 named rivals with hidden budgets, and a player's own items can be consigned to the next season.
 * Pure rules; the service picks the rivals, takes the stones and plays the robbery fight.
 */
public final class Auctions {

    private Auctions() {
    }

    /** A season's length, and the days at its start when the lots are bid on (the rest of the season they sell at their price). */
    public static final int SEASON = 90;
    public static final int BID_DAYS = 10;
    /** Bidding opens at 70% of the lot's price; a raise adds 10% of it, a hard raise 25%. */
    public static final double OPEN = 0.70, RAISE = 0.10, HARD = 0.25;
    /** Rivals' budgets: the price × 0.8–1.6, ×1.2 for Greedy and Ambitious, ×0.8 for Cautious. */
    public static final double BUDGET_MIN = 0.8, BUDGET_SPAN = 0.8;
    /** Consigning: the fee (share of the price, paid up front) and the sale (90–150% of the price). */
    public static final double FEE = 0.10, SALE_MIN = 0.9, SALE_SPAN = 0.6;
    /** A Vengeful or Ruthless rival who lost a lot worth this many D(tier) or more waits outside, this often. */
    public static final double ROB_WORTH_D = 20, ROB_CHANCE = 0.10;
    /** Affinity a rival you outbid loses (more if it's already one of your rivals). */
    public static final int GRUDGE = 5, RIVAL_GRUDGE = 10;

    /** Who leads the bidding: nobody yet, or you (rivals lead by their NPC id). */
    public static final int NOBODY = -1, YOU = 0;

    public static int season(int day) {
        return day / SEASON;
    }

    /** The bidding days: the first ten of a season. */
    public static boolean bidding(int day) {
        return day % SEASON < BID_DAYS;
    }

    /** A rival at the lot: its NPC, what it will go to (hidden from the player), and whether it's still in. */
    public static class Rival {
        public int npcId;
        public String name;
        public long budget;
        public List<String> traits = new ArrayList<>();
        public boolean out;
        /** It bid at least once (an outbid rival holds it against you). */
        public boolean bid;
        public boolean rival;

        public Rival() {
        }

        public boolean cautious() {
            return traits.contains("cautious");
        }
    }

    /** A lot being bid on: saved on the world like an open fight or event until it's won, lost or passed. */
    public static class Open {
        public String shop;
        public String region;
        public String lot;
        public String name;
        public int tier;
        public long price;
        public long bid;
        public int leader = NOBODY;
        public int round;
        public List<Rival> rivals = new ArrayList<>();
        public List<String> log = new ArrayList<>();

        public Open() {
        }

        public long step() {
            return Math.max(1, Math.round(price * RAISE));
        }

        public long hardStep() {
            return Math.max(1, Math.round(price * HARD));
        }

        public Rival rival(int npcId) {
            for (Rival r : rivals) if (r.npcId == npcId) return r;
            return null;
        }

        public String leaderName() {
            if (leader == YOU) return "you";
            Rival r = rival(leader);
            return r == null ? "nobody" : r.name;
        }
    }

    public enum Result { ONGOING, WON, LOST, UNSOLD }

    /** A rival's budget for a lot: the price × 0.8–1.6, leaning with its traits. */
    public static long budget(long price, List<String> traits, Rng rng) {
        double share = BUDGET_MIN + BUDGET_SPAN * rng.nextInt(1001) / 1000.0;
        if (traits.contains("greedy") || traits.contains("ambitious")) share *= 1.2;
        if (traits.contains("cautious")) share *= 0.8;
        return Math.max(1, Math.round(price * share));
    }

    /** Opens the bidding at 70% of the price, nobody leading; the player moves first. */
    public static Open open(String shop, String region, String lot, String name, int tier, long price, List<Rival> rivals) {
        Open a = new Open();
        a.shop = shop;
        a.region = region;
        a.lot = lot;
        a.name = name;
        a.tier = tier;
        a.price = price;
        a.bid = Math.max(1, Math.round(price * OPEN));
        a.rivals = rivals;
        a.log.add("The lot is " + name + ". Bidding opens at " + a.bid + " spirit stones.");
        return a;
    }

    /**
     * The player raises (by 10% of the price, or 25% with {@code hard}) and takes the lead; then the rivals answer. Returns
     * WON when nobody answers.
     */
    public static Result raise(Open a, boolean hard, Rng rng) {
        a.round++;
        a.bid += hard ? a.hardStep() : a.step();
        a.leader = YOU;
        a.log.add("You bid " + a.bid + ".");
        return answer(a, rng) ? Result.ONGOING : Result.WON;
    }

    /** The player drops out: the rivals bid among themselves to the end. */
    public static Result pass(Open a, Rng rng) {
        a.log.add("You pass.");
        if (a.leader == YOU) a.leader = NOBODY;
        // Nobody has bid yet: the rival who wants it most takes it at the opening bid, if any will pay that
        if (a.leader == NOBODY) {
            Rival best = null;
            for (Rival r : a.rivals) if (!r.out && r.budget >= a.bid && (best == null || r.budget > best.budget)) best = r;
            if (best == null) {
                a.log.add("Nobody else bids. The lot goes unsold.");
                return Result.UNSOLD;
            }
            best.bid = true;
            a.leader = best.npcId;
            a.log.add(best.name + " bids " + a.bid + ".");
        }
        int guard = 0;
        while (answer(a, rng) && guard++ < 100) {
            // keep going until no rival will top the leader
        }
        Rival winner = a.rival(a.leader);
        a.log.add(winner.name + " takes it for " + a.bid + ".");
        return Result.LOST;
    }

    /**
     * The rivals answer the leading bid: Cautious ones may drop out once it passes the price; the first rival (by the
     * deepest pocket) that can top it by a raise does, and leads. Rivals who can't follow drop out. Returns whether one did.
     */
    static boolean answer(Open a, Rng rng) {
        long next = a.bid + a.step();
        Rival best = null;
        for (Rival r : a.rivals) {
            if (r.out || r.npcId == a.leader) continue;
            if (r.cautious() && a.bid > a.price && rng.chance(0.5)) {
                r.out = true;
                a.log.add(r.name + " shakes their head and sits back.");
                continue;
            }
            if (r.budget < next) {
                r.out = true;
                continue;
            }
            if (best == null || r.budget > best.budget) best = r;
        }
        if (best == null) return false;
        a.bid = next;
        a.leader = best.npcId;
        best.bid = true;
        a.log.add(best.name + " raises to " + a.bid + ".");
        return true;
    }

    /** The rivals the player outbid: those who bid at least once and lost to them. */
    public static List<Rival> outbid(Open a) {
        List<Rival> out = new ArrayList<>();
        for (Rival r : a.rivals) if (r.bid) out.add(r);
        return out;
    }

    /**
     * After the player wins a lot worth {@link #ROB_WORTH_D} × D(tier) or more, a Vengeful or Ruthless rival they outbid
     * may wait outside (10%). Returns that rival, or null.
     */
    public static Rival robber(Open a, double tierD, Rng rng) {
        if (a.price < ROB_WORTH_D * tierD) return null;
        for (Rival r : outbid(a)) {
            if ((r.traits.contains("vengeful") || r.traits.contains("ruthless")) && rng.chance(ROB_CHANCE)) return r;
        }
        return null;
    }

    // ---- Consigning ----

    /** An item left with an auction house for the next season's bidding. */
    public static class Consigned {
        public String item;
        public String shop;
        public String region;
        /** The season it was left in: it sells in the next one. */
        public int season;
        public long price;

        public Consigned() {
        }
    }

    public static long fee(long price) {
        return Math.max(1, Math.round(price * FEE));
    }

    /** Whether a consigned item has sold: once the next season's bidding days are over. */
    public static boolean sold(Consigned c, int day) {
        return day >= (c.season + 1) * SEASON + BID_DAYS;
    }

    /** What it sold for: 90–150% of its price, to the highest NPC bid. */
    public static long sale(Consigned c, Rng rng) {
        return Math.max(1, Math.round(c.price * (SALE_MIN + SALE_SPAN * rng.nextInt(1001) / 1000.0)));
    }
}
