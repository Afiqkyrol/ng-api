package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Cultivation Life: what each person has (the player, 2 Dec, interviewed). Everyone gets a wealth inside the range of
 * their position, and of their realm for a cultivator, at a place in it of their own, so no two equals hold the same.
 * Mortals hold money (only a great house keeps a few stones as heirlooms); cultivators hold spirit stones and a little
 * gold. They carry part of it and keep the rest at home. Below their range they earn it back over about a season; a
 * breakthrough or a promotion lifts the range and they grow into it; a ruin lowers it and they spend down to it.
 */
final class CultivationWealth {

    private CultivationWealth() {
    }

    static final long COPPER = 1, SILVER = 100, GOLD = 10_000, LOW = 100_000;
    /** Days to close the gap to their range. */
    static final double SEASON = 90;

    /** Mortal tiers, poorest first, with their totals in copper. */
    static final List<String> MORTAL = List.of("destitute", "poor", "common", "comfortable", "wealthy", "great");
    private static final long[][] MORTAL_RANGE = {
            {0, 50 * COPPER}, {50 * COPPER, 5 * SILVER}, {5 * SILVER, 50 * SILVER}, {50 * SILVER, 5 * GOLD}, {5 * GOLD, 100 * GOLD},
            {100 * GOLD, 2000 * GOLD}};

    /** Cultivator positions, lowest first, with their share of the realm's stones. */
    static final List<String> CULTIVATOR = List.of("lowly", "outer", "inner", "core", "elder", "master");
    private static final double[] POSITION = {0.3, 1, 2, 5, 10, 30};

    /** Every tier a card may take, for the judging call. */
    static final List<String> TIERS = new ArrayList<>();

    static {
        TIERS.addAll(MORTAL);
        TIERS.addAll(CULTIVATOR);
    }

    /** The middle of the range, for a role that doesn't say. */
    static String middle(boolean mortal) {
        return mortal ? "common" : "outer";
    }

    static boolean mortal(Sheet s) {
        return s == null || s.realmNow() <= 0;
    }

    /** A tier that fits: a mortal tier for a mortal, a cultivator's position for a cultivator; otherwise the middle. */
    static String fit(String tier, boolean mortal) {
        String t = tier == null ? "" : tier.trim().toLowerCase(Locale.ROOT);
        return (mortal ? MORTAL : CULTIVATOR).contains(t) ? t : middle(mortal);
    }

    /** Their whole wealth's range in copper's worth: by tier, and by realm for a cultivator (QC 2–10 stones, ×10 a realm). */
    static long[] range(String tier, int realm) {
        if (realm <= 0) return MORTAL_RANGE[MORTAL.indexOf(fit(tier, true))];
        double base = Math.pow(10, realm - 1);
        double p = POSITION[CULTIVATOR.indexOf(fit(tier, false))];
        return new long[]{Math.round(2 * base * p * LOW), Math.round(10 * base * p * LOW)};
    }

    /** Where they sit in their range: on a log scale, since the ranges are wide. */
    static long target(String tier, int realm, double pct) {
        long[] r = range(tier, realm);
        double lo = Math.max(1, r[0]), hi = Math.max(lo, r[1]);
        return Math.round(lo * Math.pow(hi / lo, Math.max(0, Math.min(1, pct))));
    }

    private static final Pattern CARRIES_MORE = Pattern.compile("(?i)\\b(merchant|trader|peddler|pedlar|courier|caravan|smuggler|moneylender|broker)\\b");

    private static Random rng(long storyId, Long cardId, long salt) {
        return CultivationRules.seeded(storyId * 1_000_003L + (cardId == null ? 0 : cardId) * 7919L + salt);
    }

    /** What they have now in all, on them and at home, in copper's worth. */
    static long total(Sheet s, StoryCast.Card card) {
        return CultivationRules.copperValue(s == null ? Money.ZERO : s.moneyOrZero()) + CultivationRules.copperValue(home(card));
    }

    static Money home(StoryCast.Card card) {
        return card == null || card.home == null ? Money.ZERO : card.home;
    }

    /** Coins only: copper, silver and gold, never stones (a mortal's purse). */
    static Money coinsOnly(long copper) {
        long c = Math.max(0, copper);
        long gold = c / GOLD;
        c -= gold * GOLD;
        long silver = c / SILVER;
        return new Money(c - silver * SILVER, silver, gold, 0, 0, 0, 0);
    }

    /** Stones only, in the fewest stones, low to top. */
    static Money stonesOnly(long lowStones) {
        return CultivationCraft.coins(Math.max(0, lowStones) * LOW);
    }

    static Money plus(Money a, Money b) {
        return new Money(a.copper() + b.copper(), a.silver() + b.silver(), a.gold() + b.gold(), a.low() + b.low(), a.mid() + b.mid(),
                a.high() + b.high(), a.top() + b.top());
    }

    /** The stones in a purse, counted in low-grade stones. */
    static long stones(Money m) {
        return m.low() + m.mid() * 100 + m.high() * 10_000 + m.top() * 1_000_000;
    }

    static long coinCopper(Money m) {
        return m.copper() + m.silver() * SILVER + m.gold() * GOLD;
    }

    /**
     * Their wealth split as they hold it, for a total: a mortal in coins (a great house keeps 1–5 stones at home as
     * heirlooms); a cultivator in stones and 1–20 gold. returns {on them, at home}.
     */
    static Money[] split(long total, boolean mortal, String tier, double share, long storyId, Long cardId) {
        Random r = rng(storyId, cardId, 31);
        if (mortal) {
            long heirloom = "great".equals(tier) ? (1 + r.nextInt(5)) : 0;
            long coins = Math.max(0, total - heirloom * LOW);
            // the poor carry what they have; the rich keep it at home
            double carry = MORTAL.indexOf(fit(tier, true)) <= 3 ? 0.6 + 0.3 * r.nextDouble() : share;
            long on = Math.round(coins * carry);
            return new Money[]{coinsOnly(on), plus(coinsOnly(coins - on), stonesOnly(heirloom))};
        }
        long gold = (1 + r.nextInt(20)) * GOLD;
        long stones = Math.max(0, (total - gold) / LOW);
        long onStones = Math.round(stones * share);
        long onGold = Math.round(gold * 0.8);
        return new Money[]{plus(stonesOnly(onStones), coinsOnly(onGold)), plus(stonesOnly(stones - onStones), coinsOnly(gold - onGold))};
    }

    /**
     * Each person's wealth, made where it is missing and grown by the days since: tiers, judged by the story (id → tier,
     * "unsure" for the middle), are taken where the card has none or its role changed. Changes the cards it touches;
     * returns the state with their purses. changed[0]: whether a card changed.
     */
    static CultState settle(long storyId, CultState c, List<StoryCast.Card> cards, Integer today, Map<Long, String> judged, boolean[] changed) {
        if (c == null || cards == null) return c;
        int day = today == null ? 0 : today;
        List<Sheet> people = new ArrayList<>(c.peopleOrEmpty());
        boolean any = false;
        for (StoryCast.Card card : cards) {
            if (card == null || card.id == null || StoryCast.DEAD.equals(card.status)) continue;
            Sheet s = Cultivation.sheetOf(people, card.id);
            if (s == null) continue;
            boolean mortal = mortal(s);
            String said = judged == null ? null : judged.get(card.id);
            boolean roleChanged = card.tierRole != null && card.role != null && !card.role.equals(card.tierRole);
            if (card.wealthTier == null || said != null && (roleChanged || !fit(card.wealthTier, mortal).equals(fit(said, mortal)))) {
                String tier = fit(said, mortal);
                boolean fresh = card.wealthTier == null;
                card.wealthTier = tier;
                card.tierRole = card.role;
                any = true;
                if (fresh) {
                    Random r = rng(storyId, card.id, 7);
                    card.wealthPct = r.nextDouble();
                    card.carryShare = CARRIES_MORE.matcher(card.role == null ? "" : card.role).find() ? 0.4 + 0.2 * r.nextDouble() : 0.1 + 0.2 * r.nextDouble();
                    Money[] parts = split(target(tier, s.realmNow(), card.wealthPct), mortal, tier, card.carryShare, storyId, card.id);
                    card.home = parts[1];
                    card.wealthDay = day;
                    people.set(people.indexOf(s), Cultivation.withMoney(s, parts[0]));
                    continue;
                }
            }
            if (card.wealthTier != null && !mortal && MORTAL.contains(card.wealthTier) || card.wealthTier != null && mortal && CULTIVATOR.contains(card.wealthTier)) {
                // a mortal who began to cultivate takes a cultivator's place in the middle, and the other way round
                card.wealthTier = middle(mortal);
                any = true;
            }
            Sheet grown = grow(storyId, card, s, day);
            if (grown != s) {
                people.set(people.indexOf(s), grown);
                any = true;
            }
        }
        if (changed != null && changed.length > 0) changed[0] = any;
        if (!any) return c;
        return new CultState(c.hero(), people, c.minute(), c.startAgeDays(), c.grownDay(), c.log(), c.news(), c.fight(), c.space(),
                c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
    }

    /**
     * The days since it was last grown: toward where they belong in their range, a season's worth of it a season; under
     * it they earn, over it (a ruin, a fall) they spend down. What changes is split as they hold it.
     */
    static Sheet grow(long storyId, StoryCast.Card card, Sheet s, int day) {
        if (card.wealthTier == null || card.wealthDay == null) {
            card.wealthDay = day;
            return s;
        }
        int days = day - card.wealthDay;
        if (days <= 0) return s;
        card.wealthDay = day;
        boolean mortal = mortal(s);
        long want = target(card.wealthTier, s.realmNow(), card.wealthPct == null ? 0.5 : card.wealthPct);
        long have = total(s, card);
        long step = Math.round(want * Math.min(1.0, days / SEASON));
        long move = want > have ? Math.min(step, want - have) : -Math.min(step, have - want);
        if (move == 0) return s;
        double share = card.carryShare == null ? 0.2 : card.carryShare;
        if (move > 0) {
            Money[] parts = split(move, mortal, card.wealthTier, share, storyId, card.id + day);
            card.home = plus(home(card), parts[1]);
            return Cultivation.withMoney(s, plus(s.moneyOrZero(), parts[0]));
        }
        // spending down: from home first, then what they carry, by value
        long spend = -move;
        long fromHome = Math.min(spend, CultivationRules.copperValue(home(card)));
        card.home = recoin(CultivationRules.copperValue(home(card)) - fromHome, home(card));
        long rest = spend - fromHome;
        if (rest <= 0) return s;
        return Cultivation.withMoney(s, recoin(CultivationRules.copperValue(s.moneyOrZero()) - rest, s.moneyOrZero()));
    }

    /** A value in the same kind of money a purse held: coins stay coins, stones stay stones where it had any. */
    static Money recoin(long copper, Money like) {
        if (copper <= 0) return Money.ZERO;
        if (stones(like) == 0) return coinsOnly(copper);
        long coins = Math.min(coinCopper(like), copper);
        return plus(stonesOnly((copper - coins) / LOW), coinsOnly(coins + (copper - coins) % LOW));
    }

    /**
     * Taken from what they carry (extortion, robbery, their body looted), or given from what they carry and then their
     * home (a gift): the value, never more than they have there. Returns {their purse after, their home after}.
     */
    static Money[] takeFrom(Sheet s, StoryCast.Card card, long copper, boolean fromHomeToo) {
        Money on = s == null ? Money.ZERO : s.moneyOrZero();
        long fromOn = Math.min(copper, CultivationRules.copperValue(on));
        Money onAfter = recoin(CultivationRules.copperValue(on) - fromOn, on);
        Money homeAfter = home(card);
        long rest = copper - fromOn;
        if (fromHomeToo && rest > 0) {
            long fromHome = Math.min(rest, CultivationRules.copperValue(homeAfter));
            homeAfter = recoin(CultivationRules.copperValue(homeAfter) - fromHome, homeAfter);
        }
        return new Money[]{onAfter, homeAfter};
    }

    /** How he would judge what someone has, from what he sees: a word, never the numbers. */
    static String word(long copper) {
        if (copper < 50 * COPPER) return "destitute";
        if (copper < 5 * SILVER) return "poor";
        if (copper < 50 * SILVER) return "of modest means";
        if (copper < 5 * GOLD) return "comfortable";
        if (copper < 100 * GOLD) return "well-off";
        if (copper < 1000 * GOLD) return "rich";
        return "very rich";
    }

    /**
     * For the narrator and the chat: what each person here has, so nobody gives or pays more than they have, and the
     * most each would freely give him by how they feel.
     */
    static String meansLine(CultState c, List<StoryCast.Card> here) {
        if (c == null || here == null) return null;
        List<String> parts = new ArrayList<>();
        for (StoryCast.Card card : here) {
            if (card == null || card.id == null || card.wealthTier == null) continue;
            Sheet s = Cultivation.sheetOf(c.peopleOrEmpty(), card.id);
            if (s == null) continue;
            double gift = CultivationEffects.giftCap(c, card, c.hero());
            parts.add(StoryCast.display(card) + " carries " + CultivationRules.moneyText(s.moneyOrZero()) + " and keeps "
                    + CultivationRules.moneyText(home(card)) + " at home; would freely give him at most " + CultivationCraft.priceText(gift)
                    + " by how they feel about him");
        }
        if (parts.isEmpty()) return null;
        return "WHAT THE PEOPLE HERE HAVE (the game's numbers; nobody gives, pays or loses more than this, and a gift beyond what they'd "
                + "give is refused or shrunk in their own words; what he takes by force is at most what they carry): " + String.join("; ", parts) + ".";
    }

    /** The judging call's input: who each person is, so their place in the world can be told. */
    static String judgeInput(String world, List<StoryCast.Card> cards, List<Sheet> people) {
        StringBuilder b = new StringBuilder("# The world\n").append(world == null ? "" : world).append("\n\n# People\n");
        for (StoryCast.Card k : cards) {
            Sheet s = Cultivation.sheetOf(people, k.id);
            b.append("- ").append(k.id).append(": ").append(StoryCast.display(k))
                    .append(mortal(s) ? " (mortal)" : " (cultivator, " + CultivationRules.realmName(s.realmNow(), s.stageNow()) + ")")
                    .append(k.role == null ? "" : "; role: " + k.role)
                    .append(k.whereabouts == null ? "" : "; " + k.whereabouts).append("\n");
        }
        return b.toString();
    }

    static final String JUDGE_SYSTEM = """
            For each person, their standing in the world as their role and the world show it, for how much wealth they would \
            have. A mortal: destitute (beggar, orphan), poor (servant, labourer), common (farmer, craftsman, soldier), \
            comfortable (shopkeeper, clerk, sergeant), wealthy (merchant, landlord, magistrate) or great (noble, head of a great \
            house). A cultivator: lowly (rogue cultivator, sect servant), outer (outer disciple, a small clan's member), inner \
            (inner disciple), core (core or elite disciple, a clan's heir), elder (elder, steward, clan head) or master (sect \
            master, patriarch). When the role doesn't tell (a wanderer, someone's friend, a stranger), answer unsure.""";

    static Map<String, Object> judgeSchema() {
        List<String> tiers = new ArrayList<>(TIERS);
        tiers.add("unsure");
        Map<String, Object> item = Map.of("type", "object", "properties", Map.of("id", Map.of("type", "integer"),
                "tier", Map.of("type", "string", "enum", tiers)), "required", List.of("id", "tier"));
        return Map.of("type", "object", "properties", Map.of("people", Map.of("type", "array", "items", item)), "required", List.of("people"));
    }

    record Judged(List<One> people) {
    }

    record One(Long id, String tier) {
    }
}
