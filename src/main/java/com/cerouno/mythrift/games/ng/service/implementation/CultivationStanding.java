package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Auction;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.AuctionView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Lot;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.LotView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.StandingView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Phase 5 (docs/games/cultivation/01-design.md §9, §11, §12): fame by land, the sect's contribution and promotions,
 * auctions, raids on his home, and the demonic path. The story describes; the code keeps every number.
 */
final class CultivationStanding {

    private CultivationStanding() {
    }

    // ----- Where he is -----

    /** The memory step's land: the first is home; "here" follows him. */
    static Standing at(Standing s, String region) {
        Standing st = s == null ? Standing.EMPTY : s;
        String key = CultivationSystem.regionKey(region);
        if (key.length() < 3) return st;
        String home = st.home() == null ? key : st.home();
        return new Standing(st.fame(), home, key, st.contribution(), st.auction(), st.fameDay(), st.events(), st.store(), st.properties());
    }

    // ----- Fame (§12): 0–100 by land, raised by deeds -----

    /** Fame a deed is worth: a tournament won 10, a famous kill or a sect honour 5, a renowned craft or a public feat 3, a scandal −5. */
    static int deedFame(String kind) {
        String k = kind == null ? "" : kind.toLowerCase(Locale.ROOT);
        if (k.contains("tournament") || k.contains("competition")) return 10;
        if (k.contains("kill") || k.contains("sect") || k.contains("honour") || k.contains("honor")) return 5;
        if (k.contains("scandal") || k.contains("disgrace") || k.contains("shame")) return -5;
        if (k.contains("craft") || k.contains("feat") || k.contains("rescue") || k.contains("deed")) return 3;
        return 2;
    }

    /** Fame from the reply's deeds, in the land he is in: at most +15 an exchange. */
    static Standing famed(Standing s, List<Effect> effects, List<String> lines, Integer today) {
        if (s == null || effects == null) return s;
        String land = s.here() != null ? s.here() : s.home();
        if (land == null) return s;
        int gained = 0;
        for (Effect e : effects) {
            if (e == null || !"fame".equalsIgnoreCase(e.type())) continue;
            gained += deedFame(e.kind() != null ? e.kind() : e.what());
        }
        if (gained == 0) return s;
        gained = Math.max(-15, Math.min(15, gained));
        Map<String, Integer> fame = new LinkedHashMap<>(s.fameOrEmpty());
        int now = Math.max(0, Math.min(100, fame.getOrDefault(land, 0) + gained));
        fame.put(land, now);
        Map<String, Integer> when = new LinkedHashMap<>(s.fameDayOrEmpty());
        if (today != null && gained > 0) when.put(land, today);
        lines.add("Fame in " + land + ": " + now + " (" + (gained > 0 ? "+" : "") + gained + ")");
        return new Standing(fame, s.home(), s.here(), s.contribution(), s.auction(), when, s.events(), s.store(), s.properties());
    }

    static Standing famed(Standing s, List<Effect> effects, List<String> lines) {
        return famed(s, effects, lines, null);
    }

    /** Fame fades: 5 a year in a land where he has done nothing worth telling. */
    static Standing faded(Standing s, Integer today) {
        if (s == null || today == null || s.fameOrEmpty().isEmpty()) return s;
        Map<String, Integer> fame = new LinkedHashMap<>(s.fameOrEmpty());
        Map<String, Integer> when = new LinkedHashMap<>(s.fameDayOrEmpty());
        boolean changed = false;
        for (var e : s.fameOrEmpty().entrySet()) {
            int last = when.getOrDefault(e.getKey(), today);
            if (!when.containsKey(e.getKey())) {
                when.put(e.getKey(), today);
                changed = true;
                continue;
            }
            int years = (today - last) / 360;
            if (years <= 0 || e.getValue() <= 0) continue;
            fame.put(e.getKey(), Math.max(0, e.getValue() - 5 * years));
            when.put(e.getKey(), last + years * 360);
            changed = true;
        }
        return changed ? new Standing(fame, s.home(), s.here(), s.contribution(), s.auction(), when, s.events(), s.store(), s.properties()) : s;
    }

    static String fameWord(int fame) {
        if (fame >= 90) return "legendary";
        if (fame >= 60) return "famous";
        if (fame >= 30) return "known";
        if (fame >= 10) return "whispered of";
        return "unknown";
    }

    /** Shops of a land where he is known take a little off: 5% at 30, 10% at 60, 15% at 90. */
    static double discount(int fame) {
        return fame >= 90 ? 0.15 : fame >= 60 ? 0.10 : fame >= 30 ? 0.05 : 0;
    }

    // ----- The sect (§12) -----

    /** Contribution from sect work the reply showed: each at most 5 pills' worth at his level. */
    static Standing contributed(Standing s, CultState c, List<Effect> effects, List<String> lines) {
        if (s == null || effects == null || c.fxOrEmpty().sect() == null) return s;
        double cap = 5 * CultivationRules.price(CultivationRules.normStep(c.hero().realmNow(), Math.max(1, c.hero().stageNow())), "pill");
        int got = 0;
        for (Effect e : effects) {
            if (e == null || !"contribution".equalsIgnoreCase(e.type())) continue;
            double asked = e.amount() == null ? cap / 2 : Math.abs(e.amount());
            int pts = (int) Math.round(Math.min(asked, cap));
            got += "lose".equalsIgnoreCase(e.direction()) ? -pts : pts;
        }
        if (got == 0) return s;
        int now = Math.max(0, s.contributionNow() + got);
        lines.add("Sect contribution: " + now + " (" + (got > 0 ? "+" : "") + got + ")");
        return new Standing(s.fame(), s.home(), s.here(), now, s.auction(), s.fameDay(), s.events(), s.store(), s.properties());
    }

    private static final List<String> RANKS = List.of("outer", "inner", "core", "elder");

    /** Promotion by realm (§12): inner at Qi Condensation 7, core at Foundation, elder at Golden Core; never a demotion. */
    static CultState promoted(CultState c, List<String> lines) {
        Fx fx = c.fxOrEmpty();
        if (fx.sect() == null) return c;
        Sheet h = c.hero();
        String due = h.realmNow() >= 3 ? "elder" : h.realmNow() >= 2 ? "core" : h.realmNow() == 1 && h.stageNow() >= 7 ? "inner" : "outer";
        String now = fx.rank() == null ? "outer" : fx.rank().toLowerCase(Locale.ROOT);
        int at = RANKS.indexOf(RANKS.stream().filter(now::contains).findFirst().orElse("outer"));
        if (RANKS.indexOf(due) <= at) return c;
        lines.add("Promoted to " + due + " disciple of " + fx.sect());
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(), due,
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    // ----- Auctions (§12): lots and rival ceilings rolled by the code; he bids from the panel -----

    private static final String[] RIVALS = {"a masked elder", "the young master of a great clan", "a merchant prince", "a veiled woman in red",
            "a sect envoy", "an old hermit in rags"};
    private static final String[][] LOTS = {
            {"pill:breakthrough", "Foundation-Opening Pill"}, {"manual", "Fragment of a Lost Manual"}, {"gear:weapon", "Spirit Blade"},
            {"treasure", "Ancient Jade Token"}, {"pill:cultivation", "Spirit Gathering Pill"}, {"gear:armour", "Spirit Silk Robe"},
            {"material", "Thousand-Year Spirit Herb"}, {"gear:accessory", "Concealing Jade Ring"}};

    /** An auction opens where the story has him at one: five lots from his level up to three grades above. */
    static Standing opened(long storyId, Standing s, Sheet h, String name, Integer day, List<String> lines) {
        Standing st = s == null ? Standing.EMPTY : s;
        if (st.auction() != null && Boolean.TRUE.equals(st.auction().open())) return st;
        Random r = CultivationRules.seeded(storyId * 31L + (day == null ? 0 : day) * 7L);
        int norm = CultivationRules.normStep(Math.max(1, h.realmNow()), Math.max(1, h.stageNow()));
        List<Lot> lots = new ArrayList<>();
        List<Integer> picked = new ArrayList<>();
        while (lots.size() < 5) {
            int i = r.nextInt(LOTS.length);
            if (picked.contains(i)) continue;
            picked.add(i);
            int step = Math.min(15, norm + r.nextInt(4));
            String kind = LOTS[i][0];
            double value = CultivationEffects.value(kind, step, 1);
            double start = Math.max(1, Math.round(value * 0.5));
            double ceiling = Math.round(value * (0.8 + 0.8 * r.nextDouble()));
            lots.add(new Lot(LOTS[i][1] + " (" + CultivationRules.gradeName(step) + ")", kind, step, start, Math.max(start, ceiling), start,
                    RIVALS[r.nextInt(RIVALS.length)], RIVALS[r.nextInt(RIVALS.length)]));
        }
        String title = name == null || name.isBlank() ? "the auction" : name.trim();
        lines.add("Auction: " + title + " (" + lots.size() + " lots)");
        return new Standing(st.fame(), st.home(), st.here(), st.contribution(), new Auction(title, day, lots, true, List.of()), st.fameDay(), st.events(), st.store(), st.properties());
    }

    static double step(Lot l) {
        return Math.max(1, Math.round(l.start() * 0.1));
    }

    /** What a bid did: the auction after it, and the line. */
    record Bid(Standing standing, String line, String refused) {
    }

    /**
     * His bid on a lot: he must top the current bid by a step and hold that much. Over the rival's ceiling he leads at the
     * ceiling plus a step (no more than he offered); under it, the rival answers a step higher, up to the ceiling.
     */
    static Bid bid(Standing s, Sheet h, int index, double amount) {
        Auction a = s == null ? null : s.auction();
        if (a == null || !Boolean.TRUE.equals(a.open())) return new Bid(s, null, "There is no auction under way.");
        if (index < 0 || index >= a.lots().size()) return new Bid(s, null, "No such lot.");
        Lot l = a.lots().get(index);
        double min = "him".equals(l.leader()) ? l.bid() : l.bid() + step(l);
        if ("him".equals(l.leader())) return new Bid(s, null, "He already holds the highest bid.");
        if (amount < min) return new Bid(s, null, "The next bid is at least " + CultivationCraft.priceText(min) + ".");
        double has = CultivationRules.copperValue(h.moneyOrZero()) / 100_000.0;
        double owed = owed(a, index);
        if (amount + owed > has) return new Bid(s, null, "He hasn't that much: " + CultivationCraft.priceText(has - owed) + " to spend.");
        Lot next;
        String line;
        if (amount > l.rivalMax()) {
            double price = Math.min(amount, l.rivalMax() + step(l));
            next = new Lot(l.name(), l.kind(), l.step(), l.start(), l.rivalMax(), price, "him", l.rival());
            line = "He leads on " + l.name() + " at " + CultivationCraft.priceText(price);
        } else {
            double price = Math.min(l.rivalMax(), amount + step(l));
            next = new Lot(l.name(), l.kind(), l.step(), l.start(), l.rivalMax(), price, l.rival(), l.rival());
            line = l.rival() + " outbids him on " + l.name() + ": " + CultivationCraft.priceText(price);
        }
        List<Lot> lots = new ArrayList<>(a.lots());
        lots.set(index, next);
        List<String> results = new ArrayList<>(a.results());
        results.add(line);
        Auction after = new Auction(a.name(), a.day(), lots, true, results);
        return new Bid(new Standing(s.fame(), s.home(), s.here(), s.contribution(), after, s.fameDay(), s.events(), s.store(), s.properties()), line, null);
    }

    /** What he has promised on the other lots he leads. */
    private static double owed(Auction a, int except) {
        double sum = 0;
        for (int i = 0; i < a.lots().size(); i++) if (i != except && "him".equals(a.lots().get(i).leader())) sum += a.lots().get(i).bid();
        return sum;
    }

    /** The hammer falls: he pays for what he leads and takes it home; the lines are for the narrator. */
    record Closed(CultState state, Standing standing, List<String> lines) {
    }

    static Closed closed(CultState c, Standing s) {
        Auction a = s == null ? null : s.auction();
        if (a == null || !Boolean.TRUE.equals(a.open())) return new Closed(c, s, List.of());
        Sheet h = c.hero();
        List<Item> items = new ArrayList<>(h.itemsOrEmpty());
        Money money = h.moneyOrZero();
        List<String> lines = new ArrayList<>();
        for (Lot l : a.lots()) {
            if ("him".equals(l.leader())) {
                Money left = CultivationCraft.pay(money, l.bid());
                if (left == null) {
                    lines.add("He couldn't pay for " + l.name() + "; it went to " + l.rival());
                    continue;
                }
                money = left;
                items.add(new Item(l.name(), l.kind(), l.step(), null, 1));
                lines.add("Won at " + a.name() + ": " + l.name() + " for " + CultivationCraft.priceText(l.bid()));
            } else if (l.bid() > l.start()) {
                lines.add(l.leader() + " took " + l.name() + " for " + CultivationCraft.priceText(l.bid()));
            }
        }
        Sheet after = Cultivation.withMoney(Cultivation.withItems(h, items), money);
        Auction done = new Auction(a.name(), a.day(), a.lots(), false, lines);
        return new Closed(c.withHero(after), new Standing(s.fame(), s.home(), s.here(), s.contribution(), done, s.fameDay(), s.events(), s.store(), s.properties()), lines);
    }

    static AuctionView auctionView(Standing s) {
        Auction a = s == null ? null : s.auction();
        if (a == null || !Boolean.TRUE.equals(a.open())) return null;
        List<LotView> lots = new ArrayList<>();
        for (int i = 0; i < a.lots().size(); i++) {
            Lot l = a.lots().get(i);
            boolean his = "him".equals(l.leader());
            double min = his ? l.bid() : l.bid() + step(l);
            lots.add(new LotView(i, l.name(), CultivationRules.gradeName(l.step()), CultivationCraft.priceText(l.start()),
                    CultivationCraft.priceText(l.bid()), l.bid(), his, his ? "you" : l.bid() > l.start() ? l.leader() : "no bids yet",
                    CultivationCraft.priceText(min), min));
        }
        return new AuctionView(a.name(), lots, a.results());
    }

    // ----- Carrying and the store at home (the player, 30 Nov: a Vault, since a traveller carries only so much) -----

    /** Stacks he can carry: a pouch of 8; a storage ring adds 10, 20, 40 or 80 by its grade (Mortal to Immortal). */
    static int capacity(Sheet h) {
        int cap = 8;
        for (var g : h.accessoriesOrEmpty()) {
            String n = g.name() == null ? "" : g.name().toLowerCase(Locale.ROOT);
            if (n.contains("storage") || n.contains("spatial") || n.contains("interspatial") || n.contains("qiankun")) {
                int[] add = {10, 20, 40, 80};
                cap += add[Math.max(0, Math.min(15, g.stepNow())) / 4];
            }
        }
        return cap;
    }

    /** Stacks his home holds: a chest of 10, a Vault of 30, 60 or 120. */
    static int homeCapacity(Space s) {
        int v = s == null ? 0 : s.facility("vault");
        return v <= 0 ? 10 : new int[]{30, 60, 120}[Math.min(3, v) - 1];
    }

    /** What moving a stack did: him, the store, the line, or why not. */
    record Moved(Sheet hero, Standing standing, String line, String refused) {
    }

    /** Puts a stack (or some of it) away at home; he must be inside, and the store must have room. */
    static Moved store(Sheet h, Standing s, Space home, String name, Integer count) {
        Item i = Cultivation.itemNamed(h.itemsOrEmpty(), name);
        if (i == null) return new Moved(h, s, null, "He isn't carrying that.");
        int n = Math.max(1, Math.min(i.countNow(), count == null ? i.countNow() : count));
        List<Item> store = new ArrayList<>(s.storeOrEmpty());
        Item had = Cultivation.itemNamed(store, i.name());
        boolean stacks = had != null && had.name().equalsIgnoreCase(i.name()) && !i.kind().startsWith("gear");
        if (!stacks && store.size() >= homeCapacity(home)) {
            return new Moved(h, s, null, "There's no room at home (" + store.size() + "/" + homeCapacity(home) + "): build or raise a vault.");
        }
        if (stacks) store.set(store.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + n));
        else store.add(new Item(i.name(), i.kind(), i.step(), i.quality(), n));
        List<Item> carried = new ArrayList<>();
        for (Item x : h.itemsOrEmpty()) {
            if (x != i) carried.add(x);
            else if (x.countNow() > n) carried.add(new Item(x.name(), x.kind(), x.step(), x.quality(), x.countNow() - n));
        }
        return new Moved(Cultivation.withItems(h, carried), withStore(s, store), "Put away at home: " + (n > 1 ? n + " × " : "") + i.name(), null);
    }

    /** Takes a stack (or some of it) from home; he must have room to carry it. */
    static Moved take(Sheet h, Standing s, String name, Integer count) {
        Item i = Cultivation.itemNamed(s.storeOrEmpty(), name);
        if (i == null) return new Moved(h, s, null, "There's none of that at home.");
        int n = Math.max(1, Math.min(i.countNow(), count == null ? i.countNow() : count));
        List<Item> carried = new ArrayList<>(h.itemsOrEmpty());
        Item had = Cultivation.itemNamed(carried, i.name());
        boolean stacks = had != null && had.name().equalsIgnoreCase(i.name()) && !i.kind().startsWith("gear");
        if (!stacks && carried.size() >= capacity(h)) {
            return new Moved(h, s, null, "He can't carry more (" + carried.size() + "/" + capacity(h) + "): a storage ring holds more.");
        }
        if (stacks) carried.set(carried.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + n));
        else carried.add(new Item(i.name(), i.kind(), i.step(), i.quality(), n));
        List<Item> store = new ArrayList<>();
        for (Item x : s.storeOrEmpty()) {
            if (x != i) store.add(x);
            else if (x.countNow() > n) store.add(new Item(x.name(), x.kind(), x.step(), x.quality(), x.countNow() - n));
        }
        return new Moved(Cultivation.withItems(h, carried), withStore(s, store), "Took from home: " + (n > 1 ? n + " × " : "") + i.name(), null);
    }

    static Standing withStore(Standing s, List<Item> store) {
        return new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), s.events(), List.copyOf(store), s.properties());
    }

    /**
     * Too much to carry: at home the rest goes to the store (as room allows); out in the world it is left behind. The least
     * valuable stacks go first.
     */
    static Moved overflow(Sheet h, Standing s, Space home, boolean atHome) {
        return overflow(h, s, home, atHome, null);
    }

    /** A hidden cache (kind "cache"): only a store, kept among his places; never entered, sold, made home or lived in. */
    static final String CACHE = "cache";
    static final int CACHE_ROOM = 10;

    static boolean isCache(Space s) {
        return s != null && CACHE.equals(s.kind());
    }

    static String cacheName(String place) {
        return "Hidden cache at " + place.trim();
    }

    /**
     * What he can't carry: at home it goes into the store; out in the world, into a hidden cache where he is (the 1 Dec
     * QA: a homeless hero lost everything past his pouch), ten stacks a cache; only past that, or with nowhere known, it
     * is left behind. With no home, "at home" can't be (an auction's prize went to a home he didn't have).
     */
    static Moved overflow(Sheet h, Standing s, Space home, boolean atHome, String place) {
        if (home == null) atHome = false;
        int cap = capacity(h);
        if (h.itemsOrEmpty().size() <= cap) return new Moved(h, s, null, null);
        List<Item> carried = new ArrayList<>(h.itemsOrEmpty());
        carried.sort(java.util.Comparator.comparingDouble((Item x) -> CultivationEffects.value(x.kind(), x.stepNow(), x.countNow())).reversed());
        List<Item> keep = new ArrayList<>(carried.subList(0, cap));
        List<Item> extra = carried.subList(cap, carried.size());
        List<Item> store = new ArrayList<>(s.storeOrEmpty());
        List<String> stored = new ArrayList<>(), left = new ArrayList<>(), hid = new ArrayList<>();
        List<Item> toCache = new ArrayList<>();
        for (Item x : extra) {
            if (atHome && store.size() < homeCapacity(home)) {
                store.add(x);
                stored.add(x.name());
            } else if (atHome) {
                keep.add(x);
            } else {
                toCache.add(x);
            }
        }
        Standing out = withStore(s, store);
        if (!toCache.isEmpty()) {
            if (place == null || place.isBlank()) {
                for (Item x : toCache) left.add(x.name());
            } else {
                out = cached(out, place, toCache, hid, left, CACHE_ROOM);
            }
        }
        List<String> parts = new ArrayList<>();
        if (!stored.isEmpty()) parts.add("Put away at home (too much to carry): " + String.join(", ", stored));
        if (!hid.isEmpty()) parts.add("No room in his pouch: hid " + String.join(", ", hid) + " in a " + cacheName(place).toLowerCase(Locale.ROOT));
        if (!left.isEmpty()) parts.add("No room in his pouch" + (hid.isEmpty() ? "" : " or the cache") + ": left behind " + String.join(", ", left));
        return new Moved(Cultivation.withItems(h, keep), out, parts.isEmpty() ? null : String.join("; ", parts), null);
    }

    /** Puts things into his hidden cache at a place (made when there is none), up to room stacks; the rest is left. */
    static Standing cached(Standing s, String place, List<Item> items, List<String> hid, List<String> left, int room) {
        String name = cacheName(place);
        List<Property> list = new ArrayList<>(s.propertiesOrEmpty());
        Property cache = null;
        for (Property p : list) if (isCache(p.space()) && p.space().name().equalsIgnoreCase(name)) cache = p;
        List<Item> in = new ArrayList<>(cache == null ? List.of() : cache.storeOrEmpty());
        for (Item x : items) {
            if (in.size() < room) {
                in.add(x);
                hid.add(x.name());
            } else {
                left.add(x.name());
            }
        }
        if (in.isEmpty()) return s;
        Space space = cache != null ? cache.space() : new Space(name, CACHE, null, null, "owner", 0, Map.of(), 0, List.of(), List.of(),
                List.of(), false, List.of(), null);
        if (cache != null) list.remove(cache);
        list.add(new Property(space, List.copyOf(in)));
        return new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), s.events(), s.store(), List.copyOf(list));
    }

    // ----- Raids (§9): fame and riches draw thieves; his home's defence can make it nothing -----

    /** What is worth taking at home: the store; and, while he is in, his stones and what he carries. */
    static double stored(Sheet h, Standing s, boolean inside) {
        double v = 0;
        for (Item i : s.storeOrEmpty()) v += CultivationEffects.value(i.kind(), i.stepNow(), i.countNow());
        if (inside) {
            v += CultivationRules.copperValue(h.moneyOrZero()) / 100_000.0;
            for (Item i : h.itemsOrEmpty()) v += CultivationEffects.value(i.kind(), i.stepNow(), i.countNow());
        }
        return v;
    }

    static double stored(Sheet h) {
        return stored(h, Standing.EMPTY, true);
    }

    /** The thieves a land of his level sends: three of his realm's middle stage. */
    static double thieves(Sheet h) {
        double one = CultivationRules.typicalBp(Math.max(1, h.realmNow()), 5);
        return CultivationRules.sideBp(List.of(one, one, one));
    }

    /** His home's defence: a defensive formation (half a thief per level) and the people living there. */
    static double defence(Space s, List<Double> residents, Sheet h) {
        List<Double> side = new ArrayList<>(residents);
        int f = s == null ? 0 : s.facility("defensive formation");
        for (int i = 0; i < f; i++) side.add(CultivationRules.typicalBp(Math.max(1, h.realmNow()), 5) * 0.5);
        return side.isEmpty() ? 0 : CultivationRules.sideBp(side);
    }

    /**
     * The chance a day (§9): 0.2% × (fame ÷ 50) × (1 + log₁₀(value ÷ 1,000)); ×0.5 behind a concealment formation, ×0.2 on
     * a sect's grounds; nothing when the defence is at least 1.5 × the thieves.
     */
    static double raidChance(double value, Sheet h, Space home, int fame, boolean sectGrounds, double defence) {
        double riches = 1 + Math.log10(Math.max(1e-9, value / 1000));
        if (riches <= 0 || fame <= 0) return 0;
        double p = 0.002 * (fame / 50.0) * riches;
        if (home != null && home.facility("concealment formation") > 0) p *= 0.5;
        if (sectGrounds) p *= 0.2;
        if (defence >= 1.5 * thieves(h)) return 0;
        return Math.min(0.2, p);
    }

    static double raidChance(Sheet h, Space home, int fame, boolean sectGrounds, double defence) {
        return raidChance(stored(h), h, home, fame, sectGrounds, defence);
    }

    /** What a raid did. */
    record Raid(CultState state, Standing standing, List<String> lines, boolean won) {
    }

    /**
     * The raid: he fights beside his people (fight), flees (they take their share, he keeps his skin), or is away (the
     * defence alone). Lost, they take 10–30% of what is stored at home (a Vault keeps a quarter of it safe a level) and,
     * while he is in, of his stones and what he carries; a facility may be damaged. His space and its people stay.
     */
    static Raid raided(CultState c, Standing st0, double heroBp, double defence, String how, Random r) {
        Standing st = st0 == null ? Standing.EMPTY : st0;
        Sheet h = c.hero();
        double foes = thieves(h);
        List<String> lines = new ArrayList<>();
        boolean won = false;
        double wound = 0;
        if (how.equals("fight") || how.equals("away")) {
            double side = how.equals("fight") ? CultivationRules.sideBp(List.of(heroBp, Math.max(0, defence))) : defence;
            CultivationRules.Outcome o = CultivationRules.fight(side, foes, r.nextDouble(), r.nextDouble(), how.equals("fight")
                    ? CultivationRules.woundReduction(h) : 0);
            won = side > 0 && o.won();
            if (how.equals("fight")) wound = o.heroWound();
        }
        Sheet after = h;
        if (wound > 0) after = Cultivation.withWound(after, Math.min(99, after.woundNow() + wound));
        Space home = c.space();
        Standing stAfter = st;
        if (won) {
            lines.add(how.equals("away") ? "Raiders struck his home while he was away; " + (defence > 0 ? "its defenders" : "the house")
                    + " drove them off" : "He fought off raiders at his home" + (wound > 0 ? " (wound +" + Math.round(wound) + ")" : ""));
        } else {
            double share = 0.10 + 0.20 * r.nextDouble();
            List<String> taken = new ArrayList<>();
            boolean inside = !how.equals("away");
            if (inside) {
                double v = CultivationRules.copperValue(after.moneyOrZero()) / 100_000.0;
                Money left = CultivationCraft.pay(after.moneyOrZero(), v * share);
                after = Cultivation.withMoney(after, left == null ? Money.ZERO : left);
                after = Cultivation.withItems(after, robbed(after.itemsOrEmpty(), share, r, taken));
            }
            double vaultShare = share * Math.max(0.25, 1 - 0.25 * (home == null ? 0 : home.facility("vault")));
            stAfter = withStore(st, robbed(st.storeOrEmpty(), vaultShare, r, taken));
            String damaged = null;
            if (home != null && !home.facilitiesOrEmpty().isEmpty() && r.nextInt(10) < 3) {
                List<String> fs = new ArrayList<>(home.facilitiesOrEmpty().keySet());
                damaged = fs.get(r.nextInt(fs.size()));
                Map<String, Integer> f = new LinkedHashMap<>(home.facilitiesOrEmpty());
                int lvl = f.get(damaged) - 1;
                if (lvl <= 0) f.remove(damaged);
                else f.put(damaged, lvl);
                home = CultivationSpace.withFacilities(home, f);
            }
            lines.add((how.equals("away") ? "Raiders robbed his home while he was away" : how.equals("flee") ? "He fled the raiders; they robbed his home"
                    : "Raiders beat him and robbed his home" + (wound > 0 ? " (wound +" + Math.round(wound) + ")" : ""))
                    + (inside ? ": " + Math.round(share * 100) + "% of his stones" : "") + (taken.isEmpty() ? (inside ? "" : ": nothing worth taking")
                    : (inside ? ", " : ": ") + String.join(", ", taken)) + (damaged == null ? "" : "; the " + damaged + " was damaged"));
        }
        CultState out = c.withHero(after);
        if (home != c.space()) out = out.withSpace(home);
        return new Raid(out, stAfter, lines, won);
    }

    /** A share of each stack, taken. */
    private static List<Item> robbed(List<Item> items, double share, Random r, List<String> taken) {
        List<Item> out = new ArrayList<>();
        for (Item i : items) {
            int lose = (int) Math.floor(i.countNow() * share + r.nextDouble());
            if (lose > 0) taken.add((lose > 1 ? lose + " × " : "") + i.name());
            if (i.countNow() - lose > 0) out.add(new Item(i.name(), i.kind(), i.step(), i.quality(), i.countNow() - lose));
        }
        return out;
    }

    // ----- Out in the world: invitations to dated events, and the road's dangers -----

    private static final String[] HOSTS = {"the Jade Pavilion", "the Myriad Treasures House", "the city lord's manor", "a great merchant clan",
            "the Azure Cloud Sect", "the Iron Fist Hall"};

    /**
     * A known man is invited (§12): each day in a land, a chance of 0.2% plus 1% × fame ÷ 100 of an invitation, 7–30 days
     * ahead: an auction (40%), a banquet (30%), a tournament (20%) or a sect's recruitment (10%, when he has no sect).
     * Three wait at most; past ones go.
     */
    static Standing invitations(long storyId, Standing s, Integer from, Integer to, boolean hasSect, List<String> lines) {
        if (s == null || from == null || to == null || to <= from) return s;
        String land = s.here() != null ? s.here() : s.home();
        if (land == null) return s;
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event> events = new ArrayList<>();
        for (var e : s.eventsOrEmpty()) if (e.day() == null || e.day() >= to - 1) events.add(e);
        double chance = 0.002 + 0.01 * s.fameAt(land) / 100.0;
        for (int d = from + 1; d <= Math.min(to, from + 365) && events.size() < 3; d++) {
            Random r = CultivationRules.seeded(storyId * 41L + d * 13L + land.hashCode());
            if (r.nextDouble() >= chance) continue;
            int roll = r.nextInt(100);
            String kind = roll < 40 ? "auction" : roll < 70 ? "banquet" : roll < 90 || hasSect ? "tournament" : "recruitment";
            String host = HOSTS[r.nextInt(HOSTS.length)];
            String title = switch (kind) {
                case "auction" -> "the auction at " + host;
                case "banquet" -> "a banquet held by " + host;
                case "tournament" -> "a martial tournament hosted by " + host;
                default -> "a sect recruitment at " + host;
            };
            int day = d + 7 + r.nextInt(24);
            events.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event(kind, title, host, land, day));
            lines.add("📜 An invitation: " + title + ", on " + StoryServiceImpl.dateOfDay(day));
        }
        return new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), List.copyOf(events), s.store(), s.properties());
    }

    /** The invitation an auction he attends answers (the next auction event within a few days), or null. */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event auctionDue(Standing s, Integer today) {
        if (s == null || today == null) return null;
        for (var e : s.eventsOrEmpty()) if ("auction".equals(e.kind()) && e.day() != null && Math.abs(e.day() - today) <= 3) return e;
        return null;
    }

    static Standing without(Standing s, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event e) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event> events = new ArrayList<>(s.eventsOrEmpty());
        events.remove(e);
        return new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), List.copyOf(events), s.store(), s.properties());
    }

    /**
     * The road (the player, 30 Nov): a famous man carrying riches may be waylaid. Each day out, half a raid's chance on
     * what he carries, by the fame where he is. When it comes, an ambush waits for the next reply to stage.
     */
    static Standing ambushes(long storyId, Standing s, Sheet h, Integer from, Integer to, List<String> lines) {
        if (s == null || from == null || to == null || to <= from) return s;
        if (s.eventsOrEmpty().stream().anyMatch(e -> "ambush".equals(e.kind()))) return s;
        String land = s.here() != null ? s.here() : s.home();
        double carried = CultivationRules.copperValue(h.moneyOrZero()) / 100_000.0;
        for (Item i : h.itemsOrEmpty()) carried += CultivationEffects.value(i.kind(), i.stepNow(), i.countNow());
        double chance = 0.5 * raidChance(carried, h, null, s.fameAt(land), false, 0);
        for (int d = from + 1; chance > 0 && d <= Math.min(to, from + 365); d++) {
            if (CultivationRules.seeded(storyId * 59L + d * 17L).nextDouble() >= chance) continue;
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event> events = new ArrayList<>(s.eventsOrEmpty());
            events.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event("ambush", "robbers who heard of his wealth", null, land, to));
            return new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), List.copyOf(events), s.store(), s.properties());
        }
        return s;
    }

    /** An ambush staged: it is gone once the reply had its fight, or after a day. */
    static Standing ambushDone(Standing s, Integer today, boolean fought) {
        if (s == null) return null;
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Event> events = new ArrayList<>();
        for (var e : s.eventsOrEmpty()) {
            if ("ambush".equals(e.kind()) && (fought || today != null && e.day() != null && today > e.day() + 1)) continue;
            events.add(e);
        }
        return events.size() == s.eventsOrEmpty().size() ? s
                : new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), List.copyOf(events), s.store(), s.properties());
    }

    static boolean ambushing(Standing s) {
        return s != null && s.eventsOrEmpty().stream().anyMatch(e -> "ambush".equals(e.kind()));
    }

    /** Robbed on the road when the ambush beat him: 10–30% of his stones and what he carries. */
    static Sheet robbedOnTheRoad(Sheet h, Random r, List<String> lines) {
        double share = 0.10 + 0.20 * r.nextDouble();
        double v = CultivationRules.copperValue(h.moneyOrZero()) / 100_000.0;
        Money left = CultivationCraft.pay(h.moneyOrZero(), v * share);
        List<String> taken = new ArrayList<>();
        Sheet after = Cultivation.withItems(Cultivation.withMoney(h, left == null ? Money.ZERO : left), robbed(h.itemsOrEmpty(), share, r, taken));
        lines.add("The robbers took " + Math.round(share * 100) + "% of his stones" + (taken.isEmpty() ? "" : ", " + String.join(", ", taken)));
        return after;
    }

    // ----- The demonic path (§11) -----

    /** Devouring: a kill on the demonic path feeds him 5% of a stage × (their BP ÷ his), at most 20%. */
    static double devoured(double heroBp, double foeBp) {
        if (heroBp <= 0) return 0;
        return Math.min(20, 5 * foeBp / heroBp);
    }

    /** Each stage gained on the demonic path leaves a heart-demon mark (−10% at every gate). */
    static Sheet marked(Sheet before, Sheet after, List<String> lines) {
        if (!"demonic".equalsIgnoreCase(after.path())) return after;
        int gained = CultivationSystem.index(after) - CultivationSystem.index(before);
        if (gained <= 0) return after;
        int marks = (after.heartMarks() == null ? 0 : after.heartMarks()) + gained;
        lines.add("Heart-demon marks: " + marks);
        return new Sheet(after.cardId(), after.name(), after.realm(), after.stage(), after.progress(), after.root(), after.physique(), after.method(),
                after.methodStep(), after.path(), marks, after.bornDay(), after.arts(), after.weapon(), after.armour(), after.accessories(),
                after.items(), after.wound(), after.lasting(), after.money(), after.crafts(), after.pillsThisStage(), after.gateFrom(), after.dead(),
                after.undyingUsedAt());
    }

    /** The path: demonic from a demonic method or a vow; righteous again only by a great purification. */
    static Sheet pathed(Sheet h, Effect e, List<String> lines) {
        String to = e.what() == null ? "" : e.what().toLowerCase(Locale.ROOT);
        String path = to.contains("demon") || to.contains("devil") || to.contains("evil") ? "demonic" : to.contains("right") || to.contains("purif") ? "righteous" : null;
        if (path == null || path.equalsIgnoreCase(h.path())) return h;
        lines.add(path.equals("demonic") ? "He has stepped onto the demonic path" : "He has returned to the righteous path");
        return new Sheet(h.cardId(), h.name(), h.realm(), h.stage(), h.progress(), h.root(), h.physique(), h.method(), h.methodStep(), path,
                h.heartMarks(), h.bornDay(), h.arts(), h.weapon(), h.armour(), h.accessories(), h.items(), h.wound(), h.lasting(), h.money(),
                h.crafts(), h.pillsThisStage(), h.gateFrom(), h.dead(), h.undyingUsedAt());
    }

    // ----- The panel and the narrator -----

    static StandingView view(Standing s, Sheet h) {
        return view(s, h, null, null);
    }

    static StandingView view(Standing s, Sheet h, Space home, CultState c) {
        return view(s, h, home, c, null);
    }

    static StandingView view(Standing s, Sheet h, Space home, CultState c, Integer today) {
        Standing st = s == null ? Standing.EMPTY : s;
        int here = st.fameAt(st.here() != null ? st.here() : st.home());
        List<String> events = new ArrayList<>();
        for (var e : st.eventsOrEmpty()) {
            if ("ambush".equals(e.kind())) continue;
            events.add(e.title() + (e.day() == null ? "" : " · " + StoryServiceImpl.dateOfDay(e.day())));
        }
        return new StandingView(st.here(), here, fameWord(here), st.home(), st.fameAt(st.home()), st.contributionNow(),
                h.path() == null ? "righteous" : h.path(), h.heartMarks() == null ? 0 : h.heartMarks(), auctionView(st), events,
                h.itemsOrEmpty().size(), capacity(h),
                st.storeOrEmpty().stream().map(i -> (i.countNow() > 1 ? i.countNow() + " × " : "") + i.name() + " ("
                        + CultivationRules.gradeName(i.stepNow()) + " " + (i.kind() == null ? "thing" : i.kind()) + ")").toList(),
                homeCapacity(home), c == null ? List.of() : CultivationProperty.views(c, st, today));
    }

    static String noteLine(Standing s, Sheet h) {
        Standing st = s == null ? Standing.EMPTY : s;
        List<String> out = new ArrayList<>();
        String land = st.here() != null ? st.here() : st.home();
        if (land != null) out.add("Here (" + land + ") he is " + fameWord(st.fameAt(land)) + " (fame " + st.fameAt(land) + "/100)");
        if ("demonic".equalsIgnoreCase(h.path())) {
            out.add("He walks the demonic path (" + (h.heartMarks() == null ? 0 : h.heartMarks())
                    + " heart-demon marks): righteous people who learn it turn hostile");
        }
        for (var e : st.eventsOrEmpty()) {
            if ("ambush".equals(e.kind())) {
                out.add("THE ROAD: " + e.title() + " (three of his realm's middle stage, or a match for him) waylay him in this reply, "
                        + "wherever he is out in the open; play the ambush and his answer, and let the code's fight decide");
            } else if (e.day() != null) {
                out.add("He holds an invitation: " + e.title() + " on " + StoryServiceImpl.dateOfDay(e.day())
                        + (e.place() == null ? "" : " (" + e.place() + ")"));
            }
        }
        // His pouch and his caches (the 1 Dec QA: a homeless hero's things vanished with no warning)
        int carried = h.itemsOrEmpty().size(), cap = capacity(h);
        if (carried >= cap - 1) {
            out.add("His pouch is " + (carried >= cap ? "full" : "nearly full") + " (" + carried + " of " + cap
                    + " stacks): anything more he picks up is hidden where he is, or left behind");
        }
        for (Property p : st.propertiesOrEmpty()) {
            if (!isCache(p.space()) || p.storeOrEmpty().isEmpty()) continue;
            out.add("He keeps a " + p.space().name().toLowerCase(Locale.ROOT) + " (" + p.storeOrEmpty().size() + " stacks); only he knows it");
        }
        Auction a = st.auction();
        if (a != null && Boolean.TRUE.equals(a.open())) {
            out.add("He is at " + a.name() + "; the lots, the bids and the prices are the code's (he bids from his panel): "
                    + String.join("; ", a.lots().stream().map(l -> l.name() + " at " + CultivationCraft.priceText(l.bid())
                    + ("him".equals(l.leader()) ? " (his bid)" : l.bid() > l.start() ? " (" + l.leader() + ")" : "")).toList()));
        }
        return out.isEmpty() ? null : String.join(". ", out) + ".";
    }
}
