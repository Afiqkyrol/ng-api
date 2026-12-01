package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Condition;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fact;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Mod;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Story effects (docs/games/cultivation/01-design.md §20): the AI describes, the code decides. Every mechanical change the
 * story makes comes as a typed effect; a rule by type and source caps it, what goes over is trimmed and the narrator told
 * how to make the story fit, and what no rule fits is kept as a story fact.
 */
final class CultivationEffects {

    private static final Logger log = LoggerFactory.getLogger(CultivationEffects.class);
    private static final int FACTS_KEPT = 50;

    private CultivationEffects() {
    }

    static final List<String> TYPES = List.of("progress", "realm", "root", "tested", "physique", "art", "item", "money", "condition", "home",
            "sect", "relation", "lifespan", "fame", "contribution", "auction", "path", "fact");
    static final List<String> SOURCES = List.of("gift", "reward", "found", "loot", "teaching", "treasure", "trade", "barter", "debt",
            "given", "stolen", "lost", "injury", "cure", "event");
    static final List<String> ITEM_KINDS = List.of("pill:cultivation", "pill:healing", "pill:breakthrough", "pill:fight", "talisman",
            "material", "manual", "recipe", "gear:weapon", "gear:armour", "gear:accessory", "treasure", "token", "food", "other");
    /** Bodies the code gives nothing to yet: known when a story names one, never rolled or offered (the 30 Nov QA). */
    static final List<String> NO_EFFECT_PHYSIQUES = List.of("Myriad Beast Affinity");
    static final List<String> PHYSIQUES = List.of("Sword Body", "Pure Yang Body", "Hundred Poison Body", "Vajra Body", "Spirit Eye",
            "Myriad Beast Affinity", "Heavenly Dao Body", "Wind Spirit Body", "Nine Yin Body", "Nine Yang Body", "Thunder Body",
            "Chaos Body", "Immortal Bone", "Undying Body", "Star Body");

    /** What one exchange's effects did: the state, the lines for the log, and notes for the narrator to make the story fit. */
    record Result(CultState state, List<String> lines, List<String> reconcile) {
    }

    // ----- Closeness and gifts -----

    /** Closeness by card: the memory step's, else read from the card's feeling, else 0. */
    static int closeness(CultState c, StoryCast.Card card) {
        if (card == null || card.id == null) return 0;
        Integer v = c.fxOrEmpty().closenessOrEmpty().get(card.id);
        if (v != null) return Math.max(-3, Math.min(3, v));
        if (card.feeling == null) return 0;
        String f = card.feeling.toLowerCase(Locale.ROOT);
        if (f.matches(".*(hate|loath|despis|hostil|furious|enemy).*")) return -2;
        if (f.matches(".*(distrust|resent|wary|suspicio|dislike|contempt|annoy).*")) return -1;
        if (f.matches(".*(love|adore|devot|cherish|sworn|dote).*")) return 3;
        if (f.matches(".*(trust|fond|close|dear|loyal|friend|warm|admir).*")) return 2;
        return 0;
    }

    /** The share of what a giver owns they would give him, by closeness (§20): −3..0 1%, +1 3%, +2 10%, +3 25%, family 50%. */
    static double giftShare(int closeness, boolean family) {
        if (family && closeness >= 2) return 0.5;
        return switch (Math.max(-3, Math.min(3, closeness))) {
            case 3 -> 0.25;
            case 2 -> 0.10;
            case 1 -> 0.03;
            default -> 0.01;
        };
    }

    /** What someone owns, in low-grade stones: their money and things. */
    static double wealth(Sheet s) {
        double v = CultivationRules.copperValue(s.moneyOrZero()) / 100_000.0;
        for (Item i : s.itemsOrEmpty()) v += CultivationRules.price(i.stepNow(), i.kind()) * i.countNow();
        // Gear and arts count for little: they wouldn't give those away
        return v;
    }

    /** At most what a giver would give, in low-grade stones; a stranger with no sheet gives a little of his own grade. */
    static double giftCap(CultState c, StoryCast.Card giver, Sheet hero) {
        if (giver == null) return CultivationRules.price(CultivationRules.normStep(hero.realmNow(), hero.stageNow()), "pill");
        Sheet s = Cultivation.sheetOf(c.peopleOrEmpty(), giver.id);
        // all they have: what they carry and what they keep at home (the player, 2 Dec)
        double w = s == null ? 5 : Math.max(0.0005, wealth(s) + CultivationRules.copperValue(CultivationWealth.home(giver)) / 100_000.0);
        return w * giftShare(closeness(c, giver), Boolean.TRUE.equals(giver.family));
    }

    /** The value of a thing, in low-grade stones. */
    static double value(String kind, int step, int count) {
        String k = kind == null ? "other" : kind;
        if (k.startsWith("food") || k.startsWith("other") || k.startsWith("token")) return 0.01 * count;
        String priced = k.startsWith("gear") ? "gear" : k.startsWith("treasure") ? "gear" : k;
        return CultivationRules.price(step, priced) * count;
    }

    // ----- One exchange's effects -----

    static Result apply(long storyId, CultState c, List<Effect> effects, List<StoryCast.Card> cards, Integer today, String input) {
        List<String> lines = new ArrayList<>(), reconcile = new ArrayList<>();
        if (effects == null || effects.isEmpty()) return new Result(c, lines, reconcile);
        effects = mergedCopies(effects);
        java.util.Set<String> seen = new java.util.HashSet<>();
        boolean moneyReported = effects.stream().anyMatch(x -> x != null && "money".equalsIgnoreCase(x.type()));
        for (Effect e : effects) {
            if (e == null || e.type() == null) continue;
            // The 30 Nov QA: a sword in both the gained list and the effects came twice; stones came as a thing and as money
            if ("item".equalsIgnoreCase(e.type()) && e.what() != null) {
                String key = e.what().trim().toLowerCase(Locale.ROOT) + "|" + (gaining(e) ? "+" : "-");
                if (!seen.add(key)) continue;
                if (gaining(e) && CURRENCY.matcher(e.what()).find()) {
                    if (!moneyReported) lines.add("(" + e.what() + " is money: counted as money, not a thing)");
                    continue;
                }
            }
            if (e == null || e.type() == null) continue;
            String type = e.type().toLowerCase(Locale.ROOT).trim();
            String source = e.source() == null ? "event" : e.source().toLowerCase(Locale.ROOT).trim();
            try {
                c = switch (type) {
                    case "item" -> item(storyId, c, e, source, cards, lines, reconcile);
                    case "money" -> money(c, e, source, cards, lines, reconcile);
                    case "progress" -> progress(c, e, source, cards, lines, reconcile);
                    case "realm" -> realm(c, e, lines, reconcile);
                    case "art" -> art(c, e, source, cards, lines, reconcile);
                    case "condition" -> condition(c, e, source, today, lines);
                    // An untested root: a test in the story shows it, never changes it (the orphan story, 1 Dec)
                    case "root", "tested" -> Cultivation.rootHidden(c) ? shown(c, lines)
                            : e.type().equalsIgnoreCase("tested") ? c : root(c, e, source, lines, reconcile, today);
                    case "physique" -> physique(c, e, source, lines, reconcile, today);
                    case "lifespan" -> lifespan(c, e, lines, reconcile, today);
                    case "relation" -> relation(c, e, cards, lines);
                    case "home" -> home(c, e, source, cards, today, lines);
                    case "sect" -> sect(c, e, today, lines);
                    // Phase 5: the path is his; fame, contribution and an auction are kept in his standing by the caller
                    case "path" -> c.withHero(CultivationStanding.pathed(c.hero(), e, lines));
                    case "fame", "contribution", "auction" -> c;
                    default -> fact(c, e, today, lines);
                };
            } catch (RuntimeException ex) {
                log.warn("Story {}: an effect couldn't be applied ({}): {}", storyId, e, ex.getMessage());
                c = fact(c, e, today, lines);
            }
        }
        if (!lines.isEmpty()) log.info("Story {}: effects: {}", storyId, lines);
        if (!reconcile.isEmpty()) log.info("Story {}: trimmed: {}", storyId, reconcile);
        return new Result(c, lines, reconcile);
    }

    private static final Pattern CURRENCY = Pattern.compile("(?i)(spirit stones?|\\bstones\\b|\\bcoins?\\b|\\btaels?\\b|\\bcopper\\b|\\bsilver\\b|\\bgold\\b)");

    /**
     * The same thing reported twice (in gained and as an effect) is one thing with what each copy says: the keeper
     * comparison (30 Nov) had the blade's signature on one copy and its grade on the other, a stall's count on one only.
     */
    static List<Effect> mergedCopies(List<Effect> effects) {
        Map<String, Effect> byKey = new LinkedHashMap<>();
        List<Effect> out = new ArrayList<>();
        for (Effect e : effects) {
            if (e == null || !"item".equalsIgnoreCase(e.type()) || e.what() == null) {
                out.add(e);
                continue;
            }
            String key = e.what().trim().toLowerCase(Locale.ROOT) + "|" + (gaining(e) ? "+" : "-");
            Effect a = byKey.get(key);
            if (a == null) {
                byKey.put(key, e);
                out.add(e);
                continue;
            }
            Effect m = new Effect(a.type(), a.source() != null ? a.source() : e.source(), a.from() != null ? a.from() : e.from(), a.what(),
                    a.kind() != null && !a.kind().isBlank() ? a.kind() : e.kind(), a.grade() != null ? a.grade() : e.grade(),
                    a.count() != null ? a.count() : e.count(), a.direction(), a.amount(), a.coins(),
                    a.mods() != null && !a.mods().isEmpty() ? a.mods() : e.mods(), a.days(), a.cure() != null ? a.cure() : e.cure(),
                    a.reason() != null ? a.reason() : e.reason(), a.holding(), a.tier(), a.element());
            byKey.put(key, m);
            out.set(out.indexOf(a), m);
        }
        return out;
    }

    private static boolean gaining(Effect e) {
        return e.direction() == null || !e.direction().toLowerCase(Locale.ROOT).startsWith("lo");
    }

    private static String nameOf(Effect e) {
        return e.what() == null ? null : e.what().trim();
    }

    // Things
    private static CultState item(long storyId, CultState c, Effect e, String source, List<StoryCast.Card> cards, List<String> lines,
                                  List<String> reconcile) {
        String name0 = nameOf(e);
        if (name0 == null || name0.isEmpty()) return c;
        String name = name0;
        Sheet h = c.hero();
        int count = Math.max(1, e.count() == null ? 1 : e.count());
        String kind = e.kind() != null && ITEM_KINDS.contains(e.kind()) ? e.kind() : Cultivation.kindOf(e.kind(), name);
        Integer parsed = CultivationRules.parseGrade(e.grade());
        int step = parsed == null ? CultivationRules.normStep(h.realmNow(), h.stageNow()) : parsed;
        if (!gaining(e)) {
            Item had = Cultivation.itemNamed(h.itemsOrEmpty(), name);
            if (had == null) return c;
            int n = Math.min(had.countNow(), count);
            List<Item> items = new ArrayList<>();
            for (Item i : h.itemsOrEmpty()) {
                if (i != had) items.add(i);
                else if (i.countNow() > n) items.add(new Item(i.name(), i.kind(), i.step(), i.quality(), i.countNow() - n));
            }
            // What he gives someone they now have, and they feel it
            if (source.equals("given")) {
                StoryCast.Card to = Cultivation.cardNamed(cards, e.from());
                if (to != null) c = givenTo(c, to, had, n);
            }
            lines.add((source.equals("stolen") ? "Stolen: " : source.equals("given") ? "Gave away: " : "Lost: ") + (n > 1 ? n + " × " : "") + had.name());
            return pruned(c.withHero(Cultivation.withItems(h, items)));
        }
        // A cap by the source
        StoryCast.Card giver = Cultivation.cardNamed(cards, e.from());
        double cap = switch (source) {
            case "gift", "barter" -> giftCap(c, giver, h);
            case "reward" -> 5 * CultivationRules.price(CultivationRules.normStep(h.realmNow(), h.stageNow()), "pill");
            case "found", "loot", "treasure" -> Double.MAX_VALUE;
            case "trade" -> Double.MAX_VALUE;
            default -> giftCap(c, giver, h);
        };
        if (source.equals("found") || source.equals("treasure")) {
            boolean hidden = e.from() != null && e.from().toLowerCase(Locale.ROOT).matches(".*(realm|ruin|tomb|cave|secret|ancient|forbidden).*");
            int top = CultivationRules.normStep(h.realmNow(), h.stageNow()) + (hidden ? 2 : 0);
            if (step > top) {
                reconcile.add("What he found (" + name + ") is of a lower grade than it seemed: " + CultivationRules.gradeName(top) + ".");
                step = top;
            }
            if (count > 3) {
                reconcile.add("He found fewer " + name + " than it seemed: 3.");
                count = 3;
            }
        }
        boolean imitation = false;
        double v = value(kind, step, count);
        if (v > cap && cap < Double.MAX_VALUE) {
            int fits = (int) Math.floor(cap / Math.max(1e-9, value(kind, step, 1)));
            while (fits < 1 && step > 0) {
                step--;
                fits = (int) Math.floor(cap / Math.max(1e-9, value(kind, step, 1)));
            }
            if (fits < 1) {
                reconcile.add((giver == null ? "The giver" : StoryCast.display(giver)) + " couldn't truly part with " + name
                        + ": it was a lesser, near-worthless keepsake.");
                kind = "other";
                count = 1;
                name = name + " (an imitation)";
                imitation = true;
            } else {
                if (fits < count) reconcile.add((giver == null ? "The giver" : StoryCast.display(giver)) + " gave fewer than it seemed: " + fits + " " + name + ".");
                else reconcile.add("The " + name + " " + (giver == null ? "" : StoryCast.display(giver) + " gave ") + "is a lesser grade than it seemed: " + CultivationRules.gradeName(step) + ".");
                count = Math.min(count, fits);
            }
        }
        // The giver loses it
        if (giver != null && (source.equals("gift") || source.equals("reward") || source.equals("barter"))) c = paidBy(c, giver, value(kind, step, count));
        boolean special = !imitation && (e.mods() != null && !e.mods().isEmpty() || e.cure() != null);
        if (special && heldNames(c, true).contains(name)) {
            // The 30 Nov QA: a second special Iron Sword took the first one's signature; the new one is its own thing
            String[] marks = {" (II)", " (III)", " (IV)", " (V)", " (VI)"};
            for (String m : marks) {
                if (!heldNames(c, true).contains(name0 + m)) {
                    name = name0 + m;
                    break;
                }
            }
        }
        List<Item> items = new ArrayList<>(c.hero().itemsOrEmpty());
        Item had = Cultivation.itemNamed(items, name);
        if (had != null && had.name().equalsIgnoreCase(name) && !kind.startsWith("gear")) {
            items.set(items.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + count));
        } else {
            items.add(new Item(name, kind, step, null, count));
        }
        CultState out = c.withHero(Cultivation.withItems(c.hero(), items));
        // A special thing's blocks, while he holds it, and what it cures
        if (special) {
            Fx fx = out.fxOrEmpty();
            Map<String, List<Mod>> mods = new LinkedHashMap<>(fx.itemModsOrEmpty());
            if (e.mods() != null && !e.mods().isEmpty()) mods.put(name, signature(e.mods(), step));
            Map<String, String> cures = new LinkedHashMap<>(fx.itemCuresOrEmpty());
            if (e.cure() != null && !e.cure().isBlank()) cures.put(name, e.cure().trim());
            out = out.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), mods, cures, fx.sect(), fx.rank(), fx.stipendDay(),
                    fx.ended(), fx.undo(), fx.actions()));
        }
        lines.add("Got " + (count > 1 ? count + " × " : "") + name + " (" + source + (giver == null ? "" : ", from " + StoryCast.display(giver)) + ")");
        return out;
    }

    private static CultState paidBy(CultState c, StoryCast.Card giver, double lowStones) {
        Sheet s = Cultivation.sheetOf(c.peopleOrEmpty(), giver.id);
        if (s == null) return c;
        // a gift comes from what they carry, then from home (the player, 2 Dec)
        Money[] after = CultivationWealth.takeFrom(s, giver, Math.round(lowStones * 100_000), true);
        giver.home = after[1];
        List<Sheet> people = new ArrayList<>(c.peopleOrEmpty());
        people.set(people.indexOf(s), Cultivation.withMoney(s, after[0]));
        return new CultState(c.hero(), people, c.minute(), c.startAgeDays(), c.grownDay(), c.log(), c.news(), c.fight(), c.space(),
                c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
    }

    private static CultState givenTo(CultState c, StoryCast.Card to, Item what, int n) {
        Sheet s = Cultivation.sheetOf(c.peopleOrEmpty(), to.id);
        Fx fx = c.fxOrEmpty();
        Map<Long, Integer> close = new LinkedHashMap<>(fx.closenessOrEmpty());
        // A gift worth something warms them a little (at most +1, never past +2 by gifts alone)
        int now = closeness(c, to);
        if (value(what.kind(), what.stepNow(), n) >= 1 && now < 2) close.put(to.id, now + 1);
        CultState out = c.withFx(new Fx(close, fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(),
                fx.rank(), fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
        if (s == null) return out;
        List<Item> items = new ArrayList<>(s.itemsOrEmpty());
        items.add(new Item(what.name(), what.kind(), what.step(), what.quality(), n));
        List<Sheet> people = new ArrayList<>(out.peopleOrEmpty());
        people.set(people.indexOf(s), Cultivation.withItems(s, items));
        return new CultState(out.hero(), people, out.minute(), out.startAgeDays(), out.grownDay(), out.log(), out.news(), out.fight(),
                out.space(), out.visiting(), out.at(), out.settings(), out.inbox(), out.fx(), out.boost());
    }

    // Money
    private static CultState money(CultState c, Effect e, String source, List<StoryCast.Card> cards, List<String> lines, List<String> reconcile) {
        Coins k = e.coins();
        if (k == null) return c;
        Money zero = Money.ZERO;
        Money delta = CultivationRules.add(zero, abs(k.copper()), abs(k.silver()), abs(k.gold()), abs(k.low()), abs(k.mid()), abs(k.high()), abs(k.top()));
        if (delta == null) return c;
        double v = CultivationRules.copperValue(delta) / 100_000.0;
        Sheet h = c.hero();
        if (!gaining(e)) {
            Money left = CultivationCraft.pay(h.moneyOrZero(), v);
            if (left == null) {
                reconcile.add("He didn't have that much money: he paid what he had.");
                left = Money.ZERO;
            }
            StoryCast.Card to = Cultivation.cardNamed(cards, e.from());
            lines.add((source.equals("stolen") ? "Robbed of " : source.equals("given") ? "Gave " : "Paid ") + CultivationCraft.priceText(v)
                    + (to == null ? "" : " to " + StoryCast.display(to)));
            return c.withHero(Cultivation.withMoney(h, left));
        }
        StoryCast.Card giver = Cultivation.cardNamed(cards, e.from());
        // Taken from someone by threat, force or theft (the player, 2 Dec): at most what they carry, whatever they feel
        boolean taken = giver != null && (source.equals("loot") || source.equals("stolen"));
        Sheet giverSheet = giver == null ? null : Cultivation.sheetOf(c.peopleOrEmpty(), giver.id);
        double cap = switch (source) {
            case "found", "trade" -> Double.MAX_VALUE;
            case "loot" -> taken ? carried(giverSheet) : Double.MAX_VALUE;
            case "reward" -> 5 * CultivationRules.price(CultivationRules.normStep(h.realmNow(), h.stageNow()), "pill");
            case "stolen" -> taken ? carried(giverSheet) : giftCap(c, giver, h);
            default -> giftCap(c, giver, h);
        };
        if (source.equals("found")) cap = 3 * CultivationRules.price(CultivationRules.normStep(h.realmNow(), h.stageNow()), "pill");
        Money got = delta;
        // of each kind, no more than they have of it: stones from someone with none never come (the player, 2 Dec)
        if (giverSheet != null && giver.wealthTier != null) {
            Money has = taken ? giverSheet.moneyOrZero() : CultivationWealth.plus(giverSheet.moneyOrZero(), CultivationWealth.home(giver));
            Money limited = limitKinds(delta, has);
            if (!limited.equals(delta)) {
                got = limited;
                double lv = CultivationRules.copperValue(limited) / 100_000.0;
                cap = Math.min(cap, lv);
                if (lv < v) {
                    if (lv <= 0) {
                        reconcile.add("The money from " + StoryCast.display(giver) + " never came to him: they didn't have " + (taken ? "it on them." : "it."));
                        return c;
                    }
                    reconcile.add("The money from " + StoryCast.display(giver) + " came to less than it seemed: " + CultivationRules.moneyText(limited)
                            + ", all they had" + (taken ? " on them." : " of it."));
                    v = lv;
                }
            }
        }
        if (v > cap) {
            // cut in its own money: fewer stones, fewer coins, never stones turned into silver (story 79, 2 Dec)
            got = shrunk(got, cap / v);
            double gotV = CultivationRules.copperValue(got) / 100_000.0;
            String who = giver == null ? "" : StoryCast.display(giver) + " ";
            reconcile.add(gotV <= 0
                    ? "The money " + (giver == null ? "" : "from " + who) + "never came to him: " + (taken ? who + "didn't have it on them." : "they wouldn't part with that much.")
                    : "The money " + (giver == null ? "" : "from " + who) + "came to less than it seemed: " + CultivationRules.moneyText(got)
                    + (taken ? ", all they had on them." : "."));
            v = gotV;
        }
        if (v <= 0) return c;
        if (giver != null && taken) {
            c = takenFrom(c, giver, v, cards);
        } else if (giver != null) {
            c = paidBy(c, giver, v);
        }
        lines.add((taken ? "Took " : "Got ") + CultivationRules.moneyText(got) + " (" + source + (giver == null ? "" : ", from " + StoryCast.display(giver)) + ")");
        return c.withHero(Cultivation.withMoney(c.hero(), CultivationWealth.plus(c.hero().moneyOrZero(), got)));
    }

    /** What was handed, kept to what they have: stones to their stones, coins to their coins (by worth within each kind). */
    static Money limitKinds(Money asked, Money has) {
        long stones = Math.min(CultivationWealth.stones(asked), CultivationWealth.stones(has));
        long coins = Math.min(CultivationWealth.coinCopper(asked), CultivationWealth.coinCopper(has));
        Money s = CultivationWealth.stones(asked) == stones ? new Money(0, 0, 0, asked.low(), asked.mid(), asked.high(), asked.top())
                : CultivationWealth.stonesOnly(stones);
        Money k = CultivationWealth.coinCopper(asked) == coins ? new Money(asked.copper(), asked.silver(), asked.gold(), 0, 0, 0, 0)
                : CultivationWealth.coinsOnly(coins);
        return CultivationWealth.plus(s, k);
    }

    /** What someone carries, in low-grade stones' worth. */
    static double carried(Sheet s) {
        return s == null ? 0 : CultivationRules.copperValue(s.moneyOrZero()) / 100_000.0;
    }

    /** The same coins and stones, each count cut to a share, rounded down. */
    static Money shrunk(Money m, double share) {
        double f = Math.max(0, Math.min(1, share));
        Money out = new Money((long) Math.floor(m.copper() * f), (long) Math.floor(m.silver() * f), (long) Math.floor(m.gold() * f),
                (long) Math.floor(m.low() * f), (long) Math.floor(m.mid() * f), (long) Math.floor(m.high() * f), (long) Math.floor(m.top() * f));
        // a single coin kind under one: what they could give is in smaller coins of the same kind (gold → silver, never stones → coins)
        if (CultivationRules.copperValue(out) == 0 && CultivationWealth.stones(m) == 0) {
            out = CultivationWealth.coinsOnly((long) Math.floor(CultivationRules.copperValue(m) * f));
        }
        return out;
    }

    /**
     * He took it from them: out of what they carry, never their home; they think less of him, and it stays on their card
     * (each time counts: someone robbed again and again keeps away from him).
     */
    private static CultState takenFrom(CultState c, StoryCast.Card from, double lowStones, List<StoryCast.Card> cards) {
        Sheet s = Cultivation.sheetOf(c.peopleOrEmpty(), from.id);
        if (s != null) {
            Money[] after = CultivationWealth.takeFrom(s, from, Math.round(lowStones * 100_000), false);
            List<Sheet> people = new ArrayList<>(c.peopleOrEmpty());
            people.set(people.indexOf(s), Cultivation.withMoney(s, after[0]));
            c = new CultState(c.hero(), people, c.minute(), c.startAgeDays(), c.grownDay(), c.log(), c.news(), c.fight(), c.space(),
                    c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
        }
        from.extorted = (from.extorted == null ? 0 : from.extorted) + 1;
        Fx fx = c.fxOrEmpty();
        Map<Long, Integer> close = new LinkedHashMap<>(fx.closenessOrEmpty());
        close.put(from.id, Math.max(-3, closeness(c, from) - 1));
        return c.withFx(new Fx(close, fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(),
                fx.rank(), fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    private static long abs(Long v) {
        return v == null ? 0 : Math.abs(v);
    }

    // Progress from someone's Qi, a fruit, an epiphany
    private static CultState progress(CultState c, Effect e, String source, List<StoryCast.Card> cards, List<String> lines, List<String> reconcile) {
        Sheet h = c.hero();
        double want = e.amount() == null ? 5 : Math.abs(e.amount());
        if (!gaining(e)) {
            double[] a = {h.realmNow(), h.stageNow(), Math.max(0, h.progressNow() - want)};
            lines.add("Lost " + round(want) + "% of his progress");
            return c.withHero(Cultivation.withRealm(h, (int) a[0], (int) a[1], a[2]));
        }
        StoryCast.Card from = Cultivation.cardNamed(cards, e.from());
        Sheet fs = from == null ? null : Cultivation.sheetOf(c.peopleOrEmpty(), from.id);
        double cap = fs != null && fs.realmNow() > h.realmNow() ? 25 : 10;
        if (want > cap) {
            reconcile.add("It did less for his cultivation than it seemed: about " + round(cap) + "% of a stage.");
            want = cap;
        }
        if (CultivationRules.atGate(h)) {
            reconcile.add("He was already at the peak of his realm: it only steadied his foundation.");
            return c;
        }
        double[] a = CultivationRules.advance(h.realmNow(), h.stageNow(), h.progressNow(), want);
        lines.add("Cultivation +" + round(want) + "% (" + source + (from == null ? "" : ", from " + StoryCast.display(from)) + ")"
                + (a[3] > 0 ? ": " + CultivationRules.realmName((int) a[0], (int) a[1]) : ""));
        return c.withHero(Cultivation.withRealm(h, (int) a[0], (int) a[1], a[2]));
    }

    // Stages up (an epiphany) or down (crippled); never through a realm gate
    private static CultState realm(CultState c, Effect e, List<String> lines, List<String> reconcile) {
        Sheet h = c.hero();
        int n = (int) Math.round(e.amount() == null ? 1 : Math.abs(e.amount()));
        if (!gaining(e)) {
            int realm = h.realmNow(), stage = h.stageNow();
            for (int i = 0; i < Math.max(1, n); i++) {
                if (stage > 1) stage--;
                else if (realm > 1) {
                    realm--;
                    stage = CultivationRules.stages(realm);
                } else if (realm == 1) {
                    realm = 0;
                    stage = 0;
                }
            }
            lines.add("Cultivation fell to " + CultivationRules.realmName(realm, stage));
            return c.withHero(Cultivation.withRealm(h, realm, stage, 0));
        }
        if (h.realmNow() == 0 || CultivationRules.atGate(h) || h.stageNow() >= CultivationRules.stages(h.realmNow())) {
            reconcile.add("It brought him to the edge of a breakthrough, no further: a realm needs its own breakthrough.");
            return c.withHero(Cultivation.withRealm(h, h.realmNow(), h.stageNow(), Math.max(h.progressNow(), 95)));
        }
        lines.add("Broke through to " + CultivationRules.realmName(h.realmNow(), h.stageNow() + 1) + " (" + (e.reason() == null ? "an epiphany" : e.reason()) + ")");
        if (n > 1) reconcile.add("It carried him one stage, not " + n + ".");
        return c.withHero(Cultivation.withPills(Cultivation.withRealm(h, h.realmNow(), h.stageNow() + 1, 0), 0));
    }

    // An art taught: at most a grade step above the teacher's realm norm
    private static CultState art(CultState c, Effect e, String source, List<StoryCast.Card> cards, List<String> lines, List<String> reconcile) {
        String name = nameOf(e);
        if (name == null || name.isEmpty()) return c;
        Sheet h = c.hero();
        if (!gaining(e)) {
            List<Art> arts = new ArrayList<>(h.artsOrEmpty());
            Art had = Cultivation.artNamed(arts, name);
            if (had == null) return c;
            arts.remove(had);
            lines.add("Lost the art " + had.name());
            return c.withHero(Cultivation.withArts(h, arts));
        }
        if (Cultivation.artNamed(h.artsOrEmpty(), name) != null) return c;
        Integer parsed = CultivationRules.parseGrade(e.grade());
        int step = parsed == null ? CultivationRules.normStep(h.realmNow(), h.stageNow()) : parsed;
        StoryCast.Card teacher = Cultivation.cardNamed(cards, e.from());
        Sheet ts = teacher == null ? null : Cultivation.sheetOf(c.peopleOrEmpty(), teacher.id);
        int top = (ts == null ? CultivationRules.normStep(h.realmNow(), h.stageNow()) : CultivationRules.normStep(ts.realmNow(), ts.stageNow())) + 1;
        if (step > top) {
            reconcile.add("What " + (teacher == null ? "he learned" : StoryCast.display(teacher) + " could teach") + " of " + name + " is "
                    + CultivationRules.gradeName(top) + ", less than it seemed.");
            step = top;
        }
        String type = e.kind() == null ? Cultivation.typeOf(name) : Cultivation.typeOf(e.kind());
        if ("method".equalsIgnoreCase(e.kind())) {
            lines.add("New cultivation method: " + name + " (" + CultivationRules.gradeName(step) + ")");
            return c.withHero(withMethod(h, name, step));
        }
        List<Art> arts = new ArrayList<>(h.artsOrEmpty());
        String element = CultivationRules.elementOf(e.element(), name);
        arts.add(new Art(name, type, element, step, 1, 0.0, 0.0, false));
        CultState out0 = c.withHero(Cultivation.withArts(h, arts));
        if (e.mods() != null && !e.mods().isEmpty()) {
            // The art's signature (a step that leaves an afterimage, a sword that splits): its own blocks, by its grade
            Fx fx = out0.fxOrEmpty();
            Map<String, List<Mod>> mods = new LinkedHashMap<>(fx.itemModsOrEmpty());
            mods.put(name, signature(e.mods(), step, true));
            out0 = out0.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), mods, fx.itemCures(), fx.sect(), fx.rank(),
                    fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
        }
        lines.add("Learned " + name + " (" + (element.equals("none") ? "" : element + " ") + type + ", " + CultivationRules.gradeName(step)
                + ", Initial" + (teacher == null ? "" : ", taught by " + StoryCast.display(teacher)) + ")"
                + (e.mods() == null || e.mods().isEmpty() ? "" : " ✦ " + modsText(signature(e.mods(), step, true))));
        return out0;
    }

    private static Sheet withMethod(Sheet s, String method, int step) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), method, step, s.path(),
                s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(), s.lasting(),
                s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    // A condition on him, or its cure
    private static CultState condition(CultState c, Effect e, String source, Integer today, List<String> lines) {
        String name = nameOf(e);
        if (name == null || name.isEmpty()) return c;
        Fx fx = c.fxOrEmpty();
        List<Condition> list = new ArrayList<>(fx.conditionsOrEmpty());
        if (source.equals("cure") || !gaining(e)) {
            boolean removed = list.removeIf(k -> k.name().equalsIgnoreCase(name) || k.cure() != null && k.cure().equalsIgnoreCase(name));
            if (removed) lines.add("Cured: " + name);
        } else {
            list.removeIf(k -> k.name().equalsIgnoreCase(name));
            boolean harmful = !source.equals("gift") && !source.equals("treasure") && !source.equals("reward");
            // The Hundred Poison Body: no poison takes hold (§11)
            if (harmful && CultivationRules.physiqueIs(c.hero(), "hundred poison") && name.toLowerCase(Locale.ROOT).matches(".*(poison|venom|toxin|toxic).*")) {
                lines.add("The Hundred Poison Body shrugged off " + name);
                return c;
            }
            // The keeper comparison (30 Nov): a scorpion's sting came with block:fight, no days and no cure, so it would
            // have stopped him fighting for ever; a harm with neither wears off in a week
            Integer days = e.days() != null && e.days() > 0 ? e.days() : harmful && (e.cure() == null || e.cure().isBlank()) ? 7 : null;
            Integer until = days == null ? null : (today == null ? 0 : today) + Math.min(360, days);
            list.add(new Condition(name, clampMods(e.mods(), harmful), until, e.cure() == null || e.cure().isBlank() ? null : e.cure().trim()));
            lines.add("Condition: " + name + (until == null ? " (until cured)" : " (" + Math.min(360, days) + " days)"));
        }
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), List.copyOf(list), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    /**
     * A signature for a special art or thing: at most two blocks, each held to its grade. BP, speed and healing up to
     * +5% Mortal, +10% Earth, +15% Heaven, +25% Immortal (a cursed thing may cut as much); hiding his realm from Earth
     * grade, sensing realms higher from Heaven grade.
     */
    static List<Mod> signature(List<Mod> mods, int step) {
        return signature(mods, step, false);
    }

    /**
     * The 30 Nov QA: the same stat twice ("+10% BP, +10% BP") is one part, held to the grade; an art can't stop anything,
     * since he can never put an art down (a curse that stops him is a condition with a cure, or a thing he can drop).
     */
    static List<Mod> signature(List<Mod> mods, int step, boolean art) {
        int g = Math.max(0, Math.min(15, step)) / 4;
        double[] top = {0.05, 0.10, 0.15, 0.25};
        Map<String, Double> parts = new LinkedHashMap<>();
        if (mods != null) for (Mod m : mods) {
            if (m == null || m.stat() == null) continue;
            String stat = m.stat().toLowerCase(Locale.ROOT).trim();
            double v = m.value() == null ? 0 : m.value();
            if (Math.abs(v) > 1.5) v = v / 100;
            boolean numeric = List.of("bp", "speed", "heal").contains(stat);
            boolean allowed = switch (stat) {
                case "bp", "speed", "heal" -> true;
                case "conceal" -> g >= 1;
                case "sense" -> g >= 2;
                case "block:cultivate", "block:craft", "block:fight" -> !art;
                default -> false;
            };
            if (!allowed || !parts.containsKey(stat) && parts.size() >= 2) continue;
            parts.merge(stat, numeric ? v : 1.0, numeric ? Double::sum : (x, y) -> 1.0);
        }
        List<Mod> out = new ArrayList<>();
        for (var p : parts.entrySet()) {
            boolean numeric = List.of("bp", "speed", "heal").contains(p.getKey());
            out.add(new Mod(p.getKey(), numeric ? Math.max(-top[g], Math.min(top[g], p.getValue())) : 1.0));
        }
        return out;
    }

    /** Signatures no longer on anything he holds go (the 30 Nov QA: a plain sword bought later took the lost one's). */
    static CultState pruned(CultState c) {
        Fx fx = c.fxOrEmpty();
        if (fx.itemModsOrEmpty().isEmpty() && fx.itemCuresOrEmpty().isEmpty()) return c;
        java.util.Set<String> held = heldNames(c, true);
        Map<String, List<Mod>> mods = new LinkedHashMap<>(fx.itemModsOrEmpty());
        Map<String, String> cures = new LinkedHashMap<>(fx.itemCuresOrEmpty());
        boolean changed = mods.keySet().removeIf(k -> !held.contains(k)) | cures.keySet().removeIf(k -> !held.contains(k));
        if (!changed) return c;
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), mods, cures, fx.sect(), fx.rank(), fx.stipendDay(),
                fx.ended(), fx.undo(), fx.actions()));
    }

    /** The names of what he carries, wears and (with allArts, also studies) knows. */
    private static java.util.Set<String> heldNames(CultState c, boolean allArts) {
        java.util.Set<String> held = new java.util.LinkedHashSet<>();
        Sheet h = c.hero();
        for (Item i : h.itemsOrEmpty()) held.add(i.name());
        if (h.weapon() != null) held.add(h.weapon().name());
        if (h.armour() != null) held.add(h.armour().name());
        for (var g : h.accessoriesOrEmpty()) held.add(g.name());
        for (var a : h.artsOrEmpty()) if (allArts || a.masteryNow() >= 1) held.add(a.name());
        return held;
    }

    /** "+10% BP, hides his realm": a signature as the panel and the narrator read it. */
    static String modsText(List<Mod> mods) {
        List<String> out = new ArrayList<>();
        if (mods != null) for (Mod m : mods) {
            double v = m.value() == null ? 0 : m.value();
            switch (m.stat()) {
                case "bp" -> out.add((v >= 0 ? "+" : "") + Math.round(v * 100) + "% battle prowess");
                case "speed" -> out.add((v >= 0 ? "+" : "") + Math.round(v * 100) + "% cultivation speed");
                case "heal" -> out.add((v >= 0 ? "+" : "") + Math.round(v * 100) + "% healing");
                case "conceal" -> out.add("hides his realm");
                case "sense" -> out.add("senses a realm higher");
                case "block:cultivate" -> out.add("stops cultivation");
                case "block:craft" -> out.add("stops crafting");
                case "block:fight" -> out.add("stops fighting");
                default -> {
                }
            }
        }
        return String.join(", ", out);
    }

    /** A blessing: it only adds (no cut, no block). */
    static boolean blessing(Condition k) {
        if (k.mods() == null || k.mods().isEmpty()) return false;
        for (Mod m : k.mods()) {
            if (m == null || m.stat() == null) continue;
            if (m.stat().startsWith("block:") || m.value() != null && m.value() < 0) return false;
        }
        return true;
    }

    /** Blocks kept in their bounds: a harm cuts at most half, a blessing adds at most a fifth. */
    static List<Mod> clampMods(List<Mod> mods, boolean harmful) {
        List<Mod> out = new ArrayList<>();
        if (mods == null) return out;
        for (Mod m : mods) {
            if (m == null || m.stat() == null) continue;
            String stat = m.stat().toLowerCase(Locale.ROOT).trim();
            double v = m.value() == null ? 0 : m.value();
            if (Math.abs(v) > 1.5) v = v / 100; // a percentage written as a number
            switch (stat) {
                case "bp", "speed", "heal" -> out.add(new Mod(stat, harmful ? Math.max(-0.5, Math.min(0, v)) : Math.max(-0.5, Math.min(0.2, v))));
                case "block:cultivate", "block:craft", "block:fight", "conceal" -> out.add(new Mod(stat, 1.0));
                case "sense" -> out.add(new Mod(stat, (double) Math.max(0, Math.min(1, Math.round(v)))));
                default -> {
                }
            }
        }
        return out;
    }

    private static CultState shown(CultState c, List<String> lines) {
        lines.add("Spiritual root tested: " + Cultivation.rootName(c.hero().root()));
        return Cultivation.rootShown(c);
    }

    private static CultState root(CultState c, Effect e, String source, List<String> lines, List<String> reconcile, Integer today) {
        Sheet h = c.hero();
        if (!source.equals("treasure") && !source.equals("event")) return fact(c, e, today, lines);
        String[] ladder = {"trash", "average", "genius"};
        String now = h.root() == null ? "average" : h.root();
        String to;
        if (now.startsWith("variant")) {
            reconcile.add("His root was already of the highest kind: it only grew purer.");
            return c;
        } else if (now.startsWith("genius")) {
            to = "variant:" + variantOf(nameOf(e));
        } else if (now.equals("trash")) {
            to = "average";
        } else {
            to = "genius:" + firstElement(nameOf(e));
        }
        String wanted = Cultivation.rootOf(nameOf(e));
        if (!wanted.equals(to) && !(ladder[0].equals(now) && wanted.equals("average"))) {
            reconcile.add("His root changed less than it seemed: one step, to " + Cultivation.rootName(to) + ".");
        }
        lines.add("Root: " + Cultivation.rootName(now) + " → " + Cultivation.rootName(to));
        return c.withHero(withRoot(h, to));
    }

    private static String variantOf(String text) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (String v : List.of("thunder", "ice", "wind", "space", "time", "darkness", "light")) if (t.contains(v)) return v;
        return "thunder";
    }

    private static String firstElement(String text) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (String el : List.of("metal", "wood", "water", "fire", "earth")) if (t.contains(el)) return el;
        return "fire";
    }

    private static Sheet withRoot(Sheet s, String root) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), root, s.physique(), s.method(), s.methodStep(), s.path(),
                s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(), s.lasting(),
                s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    private static CultState physique(CultState c, Effect e, String source, List<String> lines, List<String> reconcile, Integer today) {
        String name = nameOf(e);
        String fit = null;
        for (String p : PHYSIQUES) if (name != null && name.toLowerCase(Locale.ROOT).contains(p.toLowerCase(Locale.ROOT))) fit = p;
        if (fit == null || !(source.equals("treasure") || source.equals("event"))) return fact(c, e, today, lines);
        Sheet h = c.hero();
        if (h.physique() != null) {
            reconcile.add("His body already had its own nature (" + h.physique() + "): " + fit + " stirred, then faded.");
            return c;
        }
        lines.add("Physique awakened: " + fit);
        Sheet s = h;
        return c.withHero(new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), fit, s.method(), s.methodStep(), s.path(),
                s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(), s.lasting(),
                s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt()));
    }

    // Lifespan: +5/20/100/500 years by grade; kept as years added in a fact-backed field
    private static CultState lifespan(CultState c, Effect e, List<String> lines, List<String> reconcile, Integer today) {
        Integer step = CultivationRules.parseGrade(e.grade());
        int[] add = {5, 20, 100, 500};
        int cap = add[(step == null ? 0 : step) / 4];
        int want = (int) Math.round(e.amount() == null ? cap : Math.abs(e.amount()));
        if (want > cap) {
            reconcile.add("It added fewer years than it seemed: " + cap + ".");
            want = cap;
        }
        Sheet h = c.hero();
        // Years added move his birth day later: a younger body, the same mind
        int born = (h.bornDay() == null ? (today == null ? 0 : today) : h.bornDay()) + want * 360;
        lines.add("Lifespan +" + want + " years");
        return c.withHero(Cultivation.withBorn(h, born));
    }

    // Closeness the story set
    private static CultState relation(CultState c, Effect e, List<StoryCast.Card> cards, List<String> lines) {
        StoryCast.Card who = Cultivation.cardNamed(cards, e.from() != null ? e.from() : e.what());
        if (who == null || e.amount() == null) return c;
        Fx fx = c.fxOrEmpty();
        Map<Long, Integer> close = new LinkedHashMap<>(fx.closenessOrEmpty());
        int v = (int) Math.max(-3, Math.min(3, Math.round(e.amount())));
        close.put(who.id, v);
        lines.add(StoryCast.display(who) + ": closeness " + v);
        return c.withFx(new Fx(close, fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    // A new home (a sect dorm, renting, buying, a gift, adoption, marriage), or the home lost
    private static CultState home(CultState c, Effect e, String source, List<StoryCast.Card> cards, Integer today, List<String> lines) {
        String name = nameOf(e);
        if (!gaining(e)) {
            if (c.space() == null) return c;
            lines.add("His home is gone: " + c.space().name());
            return c.withSpace(null);
        }
        if (name == null || name.isEmpty()) return c;
        // A home already: the new place is another of his (the caller keeps it; the player, 30 Nov)
        if (c.space() != null) return c;
        Space s = placeOf(e, source, cards, c.fxOrEmpty().sect());
        lines.add("New home: " + name + " (" + s.holding() + ", tier " + s.tierNow() + ")");
        return c.withSpace(s);
    }

    /** Sources where he took a place with no deed: it sells only for what he built there (the 1 Dec QA). */
    static final List<String> CLAIMED_SOURCES = List.of("found", "loot", "treasure", "stolen");

    /** Sources that make a place his own: found and claimed, won, bought, given. */
    static final List<String> OWNED_SOURCES = List.of("found", "loot", "treasure", "reward", "trade", "barter", "gift", "given");

    /** The place a "home" effect gives: held as owner, tenant or dweller, of a tier, with a room or two. */
    static Space placeOf(Effect e, String source, List<StoryCast.Card> cards) {
        return placeOf(e, source, cards, null);
    }

    /**
     * mySect: his sect, if any. A place a sect gives him (a disciple's cave, a room in its halls) stays the sect's: he
     * lives there as a dweller, can't sell it, and loses it when he leaves the sect (the player, 1 Dec: Elder Han gave him
     * the Black Lotus Cave).
     */
    static Space placeOf(Effect e, String source, List<StoryCast.Card> cards, String mySect) {
        String name = nameOf(e);
        String src = source == null ? "event" : source;
        String sect = sectGiving(e.from(), mySect, cards);
        if (sect != null) {
            int tier = e.tier() == null ? 0 : Math.max(0, Math.min(4, e.tier()));
            return new Space(name, e.kind(), sect, null, "dweller", tier, Map.of(), 0, List.of(), List.of(), List.of(),
                    false, List.of(), null, null);
        }
        StoryCast.Card owner = Cultivation.cardNamed(cards, e.from());
        // A place he found and claimed, won, bought or was given is his; so is one with no one to rent it from (the player,
        // 30 Nov: a homeless orphan who settles in an abandoned cave was a tenant of nobody). A tenant needs a landlord.
        boolean landlord = owner != null || e.from() != null && !e.from().isBlank();
        String holding = e.holding() == null ? (OWNED_SOURCES.contains(src) || !landlord ? "owner" : "tenant") : e.holding().toLowerCase(Locale.ROOT);
        if (!List.of("owner", "tenant", "dweller").contains(holding)) holding = landlord ? "tenant" : "owner";
        int tier = e.tier() == null ? 0 : Math.max(0, Math.min(4, e.tier()));
        int rooms = holding.equals("owner") ? 2 : holding.equals("tenant") ? 1 : 0;
        return new Space(name, e.kind(), holding.equals("owner") ? null : owner == null ? e.from() : StoryCast.display(owner),
                owner == null || holding.equals("owner") ? null : owner.id, holding, tier, Map.of(), rooms, List.of(), List.of(), List.of(),
                false, List.of(), null, CLAIMED_SOURCES.contains(src) && !landlord ? Boolean.TRUE : null);
    }

    /**
     * The sect that gives a place, or null: from names his sect or one of its people (a card whose role names his sect,
     * such as Elder Han of the Azure Mist Sect), or, with no sect of his on record, names a sect itself.
     */
    static String sectGiving(String from, String mySect, List<StoryCast.Card> cards) {
        if (from == null || from.isBlank()) return null;
        String f = from.trim();
        String lf = f.toLowerCase(Locale.ROOT);
        StoryCast.Card giver = Cultivation.cardNamed(cards, f);
        if (mySect != null && !mySect.isBlank()) {
            String ls = mySect.trim().toLowerCase(Locale.ROOT);
            if (lf.contains(ls) || ls.contains(lf)) return mySect.trim();
            if (giver != null && giver.role != null && giver.role.toLowerCase(Locale.ROOT).contains(ls)) return mySect.trim();
        }
        if (giver == null && lf.matches(".*\\bsect\\b.*")) return f;
        return null;
    }

    // His sect: joining, rank, leaving
    private static CultState sect(CultState c, Effect e, Integer today, List<String> lines) {
        Fx fx = c.fxOrEmpty();
        String sect = fx.sect(), rank = fx.rank();
        if (!gaining(e)) {
            lines.add("Left " + (sect == null ? "his sect" : sect));
            sect = null;
            rank = null;
        } else {
            if (nameOf(e) != null) sect = nameOf(e);
            if (e.kind() != null) rank = e.kind().toLowerCase(Locale.ROOT);
            lines.add("Sect: " + sect + (rank == null ? "" : ", " + rank + " disciple"));
        }
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), sect, rank,
                fx.stipendDay() == null ? today : fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    /** The monthly stipend by rank (§12): outer 5, inner 20, core 100, elder 500 low-grade stones. */
    static CultState stipend(CultState c, Integer today, List<String> lines) {
        Fx fx = c.fxOrEmpty();
        if (fx.sect() == null || today == null) return c;
        int from = fx.stipendDay() == null ? today : fx.stipendDay();
        int months = (today - from) / 30;
        if (months <= 0) return c;
        String r = fx.rank() == null ? "outer" : fx.rank();
        double per = r.contains("elder") ? 500 : r.contains("core") ? 100 : r.contains("inner") ? 20 : 5;
        Money paid = CultivationCraft.receive(c.hero().moneyOrZero(), per * months);
        lines.add("Sect stipend: " + Math.round(per * months) + " low-grade stones (" + months + " month" + (months > 1 ? "s" : "") + ")");
        CultState out = c.withHero(Cultivation.withMoney(c.hero(), paid));
        return out.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                from + months * 30, fx.ended(), fx.undo(), fx.actions()));
    }

    /** The net: kept as a story fact, logged as unhandled so the commonest get rules next. */
    static CultState fact(CultState c, Effect e, Integer today, List<String> lines) {
        // A type of its own (an unknown one) leads the line; "fact" itself doesn't ("Story fact: fact: ..." in the 30 Nov playtest)
        String type = e.type() == null || e.type().equalsIgnoreCase("fact") ? "" : e.type() + ": ";
        String what = type + (e.what() == null ? "" : e.what()) + (e.from() == null ? "" : " (" + e.from() + ")");
        if (what.isBlank()) return c;
        log.info("Unhandled story effect, kept as a fact: {} | {}", what, e);
        Fx fx = c.fxOrEmpty();
        List<Fact> facts = new ArrayList<>(fx.factsOrEmpty());
        facts.add(new Fact(today, what.trim(), e.reason()));
        if (facts.size() > FACTS_KEPT) facts = new ArrayList<>(facts.subList(facts.size() - FACTS_KEPT, facts.size()));
        lines.add("Story fact: " + what.trim());
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), List.copyOf(facts), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(),
                fx.rank(), fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    // ----- Blocks on him: conditions and the special things he holds -----

    /** The sum of a stat's blocks on him now (conditions in force, things he carries). */
    static double mod(CultState c, String stat, Integer today) {
        double sum = 0;
        Fx fx = c.fxOrEmpty();
        for (Condition k : fx.conditionsOrEmpty()) {
            if (k.untilDay() != null && today != null && today > k.untilDay()) continue;
            if (k.mods() != null) for (Mod m : k.mods()) if (stat.equals(m.stat()) && m.value() != null) sum += m.value();
        }
        // The 30 Nov QA: eight special arts gave +120% BP. His two best arts count (he fights with two), every thing he
        // carries or wears counts, and the whole signature part is held to ±50%
        Sheet h = c.hero();
        java.util.Set<String> arts = new java.util.HashSet<>();
        for (var a : h.artsOrEmpty()) arts.add(a.name());
        double things = 0;
        List<Double> fromArts = new ArrayList<>();
        for (String name : heldNames(c, false)) {
            List<Mod> mods = fx.itemModsOrEmpty().get(name);
            if (mods == null) continue;
            for (Mod m : mods) {
                if (!stat.equals(m.stat()) || m.value() == null) continue;
                if (arts.contains(name)) fromArts.add(m.value());
                else things += m.value();
            }
        }
        fromArts.sort(java.util.Comparator.reverseOrder());
        double sig = things;
        for (int i = 0; i < fromArts.size(); i++) if (i < 2 || fromArts.get(i) < 0) sig += fromArts.get(i);
        if (List.of("bp", "speed", "heal").contains(stat)) sig = Math.max(-0.5, Math.min(0.5, sig));
        return sum + sig;
    }

    static boolean blocked(CultState c, String what, Integer today) {
        return mod(c, "block:" + what, today) > 0;
    }

    /** His battle prowess with the blocks on him. */
    static double bp(CultState c, Integer today) {
        double base = CultivationRules.bp(c.hero(), Cultivation.ageYears(c.hero(), today, c));
        return base * Math.max(0.1, 1 + mod(c, "bp", today));
    }

    /** Conditions whose days are over are gone; a thing he used that cures one ends it. */
    static CultState expired(CultState c, Integer today, List<String> lines) {
        Fx fx = c.fxOrEmpty();
        if (today == null || fx.conditionsOrEmpty().isEmpty()) return c;
        List<Condition> keep = new ArrayList<>();
        for (Condition k : fx.conditionsOrEmpty()) {
            if (k.untilDay() != null && today > k.untilDay()) lines.add("Wore off: " + k.name());
            else keep.add(k);
        }
        if (keep.size() == fx.conditionsOrEmpty().size()) return c;
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), List.copyOf(keep), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    /** Using a thing that cures a condition ends that condition. */
    static CultState cured(CultState c, String itemName, List<String> lines) {
        Fx fx = c.fxOrEmpty();
        String cure = itemName == null ? null : fx.itemCuresOrEmpty().get(itemName);
        if (cure == null) return c;
        List<Condition> keep = new ArrayList<>();
        for (Condition k : fx.conditionsOrEmpty()) {
            if (k.name().equalsIgnoreCase(cure) || k.cure() != null && (k.cure().equalsIgnoreCase(itemName) || k.cure().equalsIgnoreCase(cure))) {
                lines.add("Cured: " + k.name());
            } else keep.add(k);
        }
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), List.copyOf(keep), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    // ----- His end, and the house when its owner dies -----

    /** Dead of his wounds, or past his lifespan: the game is over until a rewind. */
    static CultState ended(CultState c, Integer today, List<String> lines) {
        Fx fx = c.fxOrEmpty();
        if (fx.ended() != null) return c;
        Sheet h = c.hero();
        String why = null;
        if (h.woundNow() >= 100) why = h.name() + " died of his wounds.";
        else if (today != null && h.bornDay() != null && (today - h.bornDay()) / 360.0 > CultivationRules.lifespan(h.realmNow())) {
            why = h.name() + " reached the end of his lifespan (" + CultivationRules.lifespan(h.realmNow()) + " years) and died of old age.";
        }
        if (why == null) return c;
        lines.add("THE END: " + why);
        return c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), why, fx.undo(), fx.actions()));
    }

    /** Years he has left, when few: for the narrator and the panel. */
    static Integer yearsLeft(CultState c, Integer today) {
        Sheet h = c.hero();
        if (today == null || h.bornDay() == null) return null;
        double left = CultivationRules.lifespan(h.realmNow()) - (today - h.bornDay()) / 360.0;
        return left <= CultivationRules.lifespan(h.realmNow()) * 0.1 ? (int) Math.max(0, Math.floor(left)) : null;
    }

    /**
     * When the owner of his home dies, it passes on (§20): to the surviving spouse, else the eldest living child of the
     * family, which may be him. A house he inherits is his own.
     */
    static CultState inherited(CultState c, List<StoryCast.Card> cards, List<String> lines) {
        Space s = c.space();
        if (s == null || s.ownerCardId() == null) return c;
        StoryCast.Card owner = null;
        for (StoryCast.Card k : cards) if (s.ownerCardId().equals(k.id)) owner = k;
        Sheet os = Cultivation.sheetOf(c.peopleOrEmpty(), s.ownerCardId());
        boolean dead = owner != null && StoryCast.DEAD.equals(owner.status) || os != null && Boolean.TRUE.equals(os.dead());
        if (!dead) return c;
        String ownerName = owner == null ? s.owner() : StoryCast.display(owner);
        // The spouse: family whose role or bonds say wife or husband
        StoryCast.Card heir = null;
        for (StoryCast.Card k : CultivationSpace.family(cards)) {
            if (k.id == null || k.id.equals(s.ownerCardId())) continue;
            Sheet ks = Cultivation.sheetOf(c.peopleOrEmpty(), k.id);
            if (ks != null && Boolean.TRUE.equals(ks.dead())) continue;
            String t = (k.role == null ? "" : k.role).toLowerCase(Locale.ROOT);
            if (t.matches(".*\\b(wife|husband|mother)\\b.*") && !t.contains("grand")) heir = k;
        }
        // Else the eldest living child: him, or an older sibling
        if (heir == null) {
            Integer heroBorn = c.hero().bornDay();
            for (StoryCast.Card k : CultivationSpace.family(cards)) {
                if (k.id == null || k.id.equals(s.ownerCardId())) continue;
                Sheet ks = Cultivation.sheetOf(c.peopleOrEmpty(), k.id);
                if (ks == null || Boolean.TRUE.equals(ks.dead()) || ks.bornDay() == null) continue;
                String t = (k.role == null ? "" : k.role).toLowerCase(Locale.ROOT);
                if (!t.matches(".*\\b(brother|sister)\\b.*")) continue;
                if (heroBorn != null && ks.bornDay() < heroBorn && (heir == null || ks.bornDay() < Cultivation.sheetOf(c.peopleOrEmpty(), heir.id).bornDay())) heir = k;
            }
        }
        Space next;
        if (heir == null) {
            next = new Space(s.name(), s.kind(), null, null, "owner", s.tier(), s.facilities(), Math.max(1, s.rooms() == null ? 1 : s.rooms()),
                    s.residentRoles(), s.residents(), s.guests(), s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases());
            lines.add("With " + ownerName + " gone, " + s.name() + " is his now");
        } else {
            next = new Space(s.name(), s.kind(), StoryCast.display(heir), heir.id, "dweller", s.tier(), s.facilities(), s.rooms(),
                    s.residentRoles(), s.residents(), s.guests(), s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases());
            lines.add("With " + ownerName + " gone, " + s.name() + " passes to " + StoryCast.display(heir));
        }
        return c.withSpace(next);
    }

    // ----- Ages for people the world gave none -----

    private static final Pattern DECADE = Pattern.compile("(?i)\\b(early|mid|late)?[- ]?(teens|twenties|thirties|forties|fifties|sixties|seventies|eighties|nineties)\\b");

    /**
     * An age in years for a card with no number (the 30 Nov QA: an elder brother with no age never aged): words like
     * "mid-thirties", else by their role against his age, else by their realm.
     */
    static Integer ageFor(StoryCast.Card card, int realm, double heroAge) {
        if (card.age != null) {
            Matcher n = Pattern.compile("(\\d{1,5})").matcher(card.age);
            if (n.find()) return Integer.parseInt(n.group(1));
            Matcher m = DECADE.matcher(card.age);
            if (m.find()) {
                String[] decades = {"teens", "twenties", "thirties", "forties", "fifties", "sixties", "seventies", "eighties", "nineties"};
                int base = 13;
                for (int i = 0; i < decades.length; i++) if (decades[i].equalsIgnoreCase(m.group(2))) base = i == 0 ? 13 : 20 + 10 * (i - 1);
                String part = m.group(1) == null ? "mid" : m.group(1).toLowerCase(Locale.ROOT);
                return base + (part.equals("early") ? 1 : part.equals("late") ? 8 : 4);
            }
        }
        String r = card.role == null ? "" : card.role.toLowerCase(Locale.ROOT);
        if (r.contains("grand")) return (int) heroAge + 50;
        if (r.matches(".*\\b(father|mother|aunt|uncle)\\b.*")) return (int) heroAge + 25;
        if (r.matches(".*\\belder (brother|sister)\\b.*")) return (int) heroAge + 3;
        if (r.matches(".*\\b(younger|little) (brother|sister)\\b.*")) return Math.max(0, (int) heroAge - 2);
        int[] byRealm = {30, 25, 60, 150, 400, 800, 1500, 3000, 6000, 12000};
        return byRealm[Math.max(0, Math.min(9, realm))];
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
