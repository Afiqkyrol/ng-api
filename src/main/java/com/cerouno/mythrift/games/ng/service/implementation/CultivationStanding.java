package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Auction;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.AuctionView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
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
        return new Standing(st.fame(), home, key, st.contribution(), st.auction());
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
    static Standing famed(Standing s, List<Effect> effects, List<String> lines) {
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
        lines.add("Fame in " + land + ": " + now + " (" + (gained > 0 ? "+" : "") + gained + ")");
        return new Standing(fame, s.home(), s.here(), s.contribution(), s.auction());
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
        return new Standing(s.fame(), s.home(), s.here(), now, s.auction());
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
        return new Standing(st.fame(), st.home(), st.here(), st.contribution(), new Auction(title, day, lots, true, List.of()));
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
        return new Bid(new Standing(s.fame(), s.home(), s.here(), s.contribution(), after), line, null);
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
        return new Closed(c.withHero(after), new Standing(s.fame(), s.home(), s.here(), s.contribution(), done), lines);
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

    // ----- Raids (§9): fame and riches draw thieves; his home's defence can make it nothing -----

    /** What is stored at home, in low-grade stones: his money and the things he isn't wearing. */
    static double stored(Sheet h) {
        double v = CultivationRules.copperValue(h.moneyOrZero()) / 100_000.0;
        for (Item i : h.itemsOrEmpty()) v += CultivationEffects.value(i.kind(), i.stepNow(), i.countNow());
        return v;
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
     * The chance a day (§9): 0.2% × (fame ÷ 50) × (1 + log₁₀(stored ÷ 1,000)); ×0.5 behind a concealment formation, ×0.2 on
     * a sect's grounds; nothing when the defence is at least 1.5 × the thieves.
     */
    static double raidChance(Sheet h, Space home, int fame, boolean sectGrounds, double defence) {
        double v = stored(h);
        double riches = 1 + Math.log10(Math.max(1e-9, v / 1000));
        if (riches <= 0 || fame <= 0) return 0;
        double p = 0.002 * (fame / 50.0) * riches;
        if (home != null && home.facility("concealment formation") > 0) p *= 0.5;
        if (sectGrounds) p *= 0.2;
        if (defence >= 1.5 * thieves(h)) return 0;
        return Math.min(0.2, p);
    }

    /** What a raid did. */
    record Raid(CultState state, List<String> lines, boolean won) {
    }

    /**
     * The raid: he fights beside his people (fight), flees (loses what they take, keeps his skin), or is away (the defence
     * alone). Lost, they take 10–30% of his stones and of the things he isn't wearing; a facility may be damaged.
     */
    static Raid raided(CultState c, double heroBp, double defence, String how, Random r) {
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
        if (won) {
            lines.add(how.equals("away") ? "Raiders struck his home while he was away; " + (defence > 0 ? "its defenders" : "the house")
                    + " drove them off" : "He fought off raiders at his home" + (wound > 0 ? " (wound +" + Math.round(wound) + ")" : ""));
        } else {
            double share = 0.10 + 0.20 * r.nextDouble();
            double v = CultivationRules.copperValue(after.moneyOrZero()) / 100_000.0;
            Money left = CultivationCraft.pay(after.moneyOrZero(), v * share);
            after = Cultivation.withMoney(after, left == null ? Money.ZERO : left);
            List<Item> items = new ArrayList<>();
            List<String> taken = new ArrayList<>();
            for (Item i : after.itemsOrEmpty()) {
                int lose = (int) Math.floor(i.countNow() * share + r.nextDouble());
                if (lose > 0) taken.add((lose > 1 ? lose + " × " : "") + i.name());
                if (i.countNow() - lose > 0) items.add(new Item(i.name(), i.kind(), i.step(), i.quality(), i.countNow() - lose));
            }
            after = Cultivation.withItems(after, items);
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
                    + ": " + Math.round(share * 100) + "% of his stones" + (taken.isEmpty() ? "" : ", " + String.join(", ", taken))
                    + (damaged == null ? "" : "; the " + damaged + " was damaged"));
        }
        CultState out = c.withHero(after);
        if (home != c.space()) out = out.withSpace(home);
        return new Raid(out, lines, won);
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
        Standing st = s == null ? Standing.EMPTY : s;
        int here = st.fameAt(st.here() != null ? st.here() : st.home());
        return new StandingView(st.here(), here, fameWord(here), st.home(), st.fameAt(st.home()), st.contributionNow(),
                h.path() == null ? "righteous" : h.path(), h.heartMarks() == null ? 0 : h.heartMarks(), auctionView(st));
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
        Auction a = st.auction();
        if (a != null && Boolean.TRUE.equals(a.open())) {
            out.add("He is at " + a.name() + "; the lots, the bids and the prices are the code's (he bids from his panel): "
                    + String.join("; ", a.lots().stream().map(l -> l.name() + " at " + CultivationCraft.priceText(l.bid())
                    + ("him".equals(l.leader()) ? " (his bid)" : l.bid() > l.start() ? " (" + l.leader() + ")" : "")).toList()));
        }
        return out.isEmpty() ? null : String.join(". ", out) + ".";
    }
}
