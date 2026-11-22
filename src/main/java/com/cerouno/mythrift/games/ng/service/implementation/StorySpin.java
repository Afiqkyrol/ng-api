package com.cerouno.mythrift.games.ng.service.implementation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The daily spin System (docs/games/story/02-daily-spin.md): no missions, one spin a story day, saved with no cap, a
 * bonus spin on each breakthrough, rolled here so the narrator only shows it. Rewards are shares of the next
 * breakthrough's cost (B), so every realm moves at the same speed; items come from the hero's current realm, so nothing
 * turns useless later (the first table's Legendary Foundation Establishment Pill would have been junk at Golden Core).
 */
final class StorySpin {

    private StorySpin() {
    }

    /** A world whose System gives a daily spin: it says so ("one lucky spin a day, taken with /spin"). */
    private static final Pattern SPIN_WORLD = Pattern.compile("(?i)(/spin\\b|lucky spin a day|daily (lucky )?spin|one spin a day)");

    static boolean spinWorld(String world) {
        return world != null && SPIN_WORLD.matcher(world).find();
    }

    enum Tier {
        COMMON("Common", 55.0, 20), UNCOMMON("Uncommon", 30.0, 35), RARE("Rare", 11.0, 60), EPIC("Epic", 3.5, 100),
        LEGENDARY("Legendary", 0.5, 200);

        final String label;
        final double odds;
        final int share;

        Tier(String label, double odds, int share) {
            this.label = label;
            this.odds = odds;
            this.share = share;
        }
    }

    /**
     * One spin: its tier, the Qi Points it gives (0 when items came instead), the prize as the notice shows it, what goes
     * into his storage, and whether his root rose a step.
     */
    record Result(Tier tier, int qi, String item, String keep, boolean rootUp) {
        Result(Tier tier, int qi, String item) {
            this(tier, qi, item, item, false);
        }
    }

    /** The rolls and the pity counters after them. */
    record Rolled(List<Result> results, int sinceRare, int sinceEpic) {
        int totalQi() {
            return results.stream().mapToInt(Result::qi).sum();
        }
    }

    // ----- Where the hero stands -----

    /**
     * A level as a position on one ladder: Qi Condensation's layers 1 to 9, then each later realm's early, middle and late
     * stage (Foundation Establishment 10 to 12, Golden Core 13 to 15, Nascent Soul 16 to 18, and on); mortal is 0.
     */
    static Integer position(String level) {
        if (level == null || level.isBlank()) return null;
        String l = level.toLowerCase(Locale.ROOT);
        if (l.contains("mortal")) return 0;
        String full = StoryServiceImpl.levelIn(level);
        if (full == null) return null;
        Matcher layer = Pattern.compile("(\\d+)(?:st|nd|rd|th) layer of Qi Condensation").matcher(full);
        if (layer.find()) return Integer.parseInt(layer.group(1));
        String f = full.toLowerCase(Locale.ROOT);
        int realm = f.contains("foundation establishment") ? 1 : f.contains("golden core") ? 2 : f.contains("nascent soul") ? 3
                : f.contains("soul formation") ? 4 : f.contains("void") ? 5 : -1;
        if (realm < 0) return null;
        int stage = f.startsWith("middle") ? 2 : f.startsWith("late") || f.startsWith("peak") ? 3 : 1;
        return 9 + (realm - 1) * 3 + stage;
    }

    private static final Pattern UP_TO = Pattern.compile("(?i)up to (?:the )?([^,)]+)");

    /** How far the hero's methods carry him, as a position, or null when no method says. */
    static Integer methodCap(List<String> arts) {
        if (arts == null) return null;
        Integer cap = null;
        for (String a : arts) {
            if (a == null || !a.toLowerCase(Locale.ROOT).contains("method") && !a.toLowerCase(Locale.ROOT).contains("breathing")) continue;
            Matcher m = UP_TO.matcher(a);
            if (!m.find()) continue;
            String reach = m.group(1).trim();
            // A Heaven method carries its user "beyond": no limit
            if (reach.toLowerCase(Locale.ROOT).startsWith("beyond")) return Integer.MAX_VALUE;
            Integer p = position(reach.matches("(?i)\\d+(st|nd|rd|th) layer") ? reach + " of Qi Condensation" : reach);
            if (p != null) cap = cap == null ? p : Math.max(cap, p);
        }
        return cap;
    }

    /** The method rank that carries past a cap, as the world's METHODS AND ARTS table sets it. */
    static String methodPast(int cap) {
        if (cap <= 3) return "Yellow-rank cultivation method (carries its user to the 6th layer of Qi Condensation)";
        if (cap <= 6) return "Profound-rank cultivation method (carries its user to the 9th layer of Qi Condensation)";
        if (cap <= 9) return "Earth-rank cultivation method (carries its user to late Foundation Establishment)";
        return "Heaven-rank cultivation method (carries its user beyond)";
    }

    /** The realm's pool: pills, stones, its low and high rank, the rank above, and its bottleneck aid near its end. */
    record Pool(String pills, String stones, String low, String high, String above, String aid) {
    }

    /**
     * The pools of "Echoes" worlds (pill grades per realm, stone grades, art ranks), the defaults for any world. A
     * Foundation Establishment Pill is the only item a step needs; later realms end in a tribulation, so their aid is a
     * Tribulation Ward (the player chose, 2026-11-22).
     */
    static Pool pool(int at) {
        if (at <= 3) return new Pool("1st-grade pills", "low-grade spirit stones", "Mortal", "Mortal high", "Yellow", null);
        if (at <= 6) return new Pool("2nd-grade pills", "low-grade spirit stones", "Yellow low", "Yellow high", "Profound", null);
        if (at <= 9) return new Pool("3rd-grade pills", "mid-grade spirit stones", "Profound low", "Profound high", "Earth",
                at >= 7 ? "a Foundation Establishment Pill (the step from the 9th layer to Foundation Establishment needs it)" : null);
        String ward = "a Tribulation Ward (+20% to survive the tribulation into the next realm)";
        if (at <= 12) return new Pool("4th-grade pills", "high-grade spirit stones", "Earth low", "Earth high", "Heaven low", at == 12 ? ward : null);
        if (at <= 15) return new Pool("5th-grade pills", "top-grade spirit stones", "Earth high", "Heaven low", "Heaven", at == 15 ? ward : null);
        return new Pool("6th-grade pills or higher", "immortal stones", "Heaven low", "Heaven", "Heaven high", at % 3 == 0 ? ward : null);
    }

    // ----- The roll -----

    /** A Qi-Gathering Pill's grade and worth for a position, from the world's PILLS (each grade ×8). */
    static int pillGrade(int at) {
        return at <= 3 ? 1 : at <= 6 ? 2 : at <= 9 ? 3 : at <= 12 ? 4 : at <= 15 ? 5 : 6;
    }

    private static final long[] PILL_WORTH = {10, 80, 640, 5_000, 40_000, 320_000, 2_560_000, 20_480_000, 163_840_000};

    static long pillWorth(int grade) {
        return PILL_WORTH[Math.max(1, Math.min(grade, PILL_WORTH.length)) - 1];
    }

    /** A spirit stone's grade and worth for a position, from the world (low 10, mid 100, high 1,000, top 10,000, immortal 100,000). */
    static String stoneGrade(int at) {
        return at <= 6 ? "low-grade" : at <= 9 ? "mid-grade" : at <= 12 ? "high-grade" : at <= 15 ? "top-grade" : "immortal";
    }

    static long stoneWorth(int at) {
        return at <= 6 ? 10 : at <= 9 ? 100 : at <= 12 ? 1_000 : at <= 15 ? 10_000 : 100_000;
    }

    /** Gear by position: spirit artifacts in Qi Condensation (low, mid, high), treasures after. */
    static String gearGrade(int at) {
        return at <= 3 ? "low spirit artifact" : at <= 6 ? "mid spirit artifact" : at <= 9 ? "high spirit artifact" : "treasure";
    }

    private static final List<String> GEAR = List.of("sword", "saber", "spear", "dagger", "padded armour vest");
    private static final List<String> ARTS = List.of("sword art", "saber art", "spear art", "palm art", "fist art", "movement art");
    private static final List<String> TREASURES = List.of(
            "concealment ring (while worn, hides his layer from anyone up to its rank's limit)",
            "storage pouch (holds a room's worth of things)",
            "guardian jade (breaks once to stop one blow of his own realm)",
            "spirit-gathering mat (a place rich in spirit energy wherever he sits, ×1.5)");
    private static final List<String> BODY = List.of("Copper Skin", "Iron Bone", "Jade Marrow");
    private static final List<String> FUNCTIONS = List.of("Inspect", "Appraise", "Sell");

    /** Pills or stones worth about target in all. */
    private static String[] consumables(Random random, int at, long target) {
        if (random.nextInt(3) < 2) {
            int g = pillGrade(at);
            long worth = pillWorth(g);
            long n = Math.max(1, Math.round((double) target / worth));
            String name = StoryServiceImpl.ordinalOf(g) + "-grade Qi-Gathering Pill";
            return new String[]{name + " ×" + n + " (" + worth + " Qi Points each when absorbed, two hours each)", name + " ×" + n};
        }
        long worth = stoneWorth(at);
        long n = Math.max(1, Math.round((double) target / worth));
        String name = stoneGrade(at) + " spirit stone";
        return new String[]{name + " ×" + n + " (" + worth + " Qi Points each when absorbed, a day each)", name + " ×" + n};
    }

    private static String rankArt(Random random, String rank) {
        return rank + " " + pick(random, ARTS) + " (a scroll; Initial mastery once learned)";
    }

    /**
     * Rolls n spins at position at with B the next breakthrough's cost. Pity: the 10th spin without a Rare or better is a
     * Rare, the 50th without an Epic is an Epic. When the methods stop at this layer or the next (cap), the item of a Rare
     * or better is a method that reaches further. owned is what he has (items and arts), so a System function or body
     * stage he already has isn't given twice. Every prize is named here, so nothing is left for the narrator to invent.
     */
    static Rolled roll(Random random, int n, int b, int at, Integer cap, int sinceRare, int sinceEpic, String owned) {
        List<Result> out = new ArrayList<>();
        Pool p = pool(at);
        String have = owned == null ? "" : owned.toLowerCase(Locale.ROOT);
        boolean capped = cap != null && at >= cap - 1;
        for (int i = 0; i < n; i++) {
            Tier t = tier(random.nextDouble() * 100);
            if (sinceEpic >= 49 && t.ordinal() < Tier.EPIC.ordinal()) t = Tier.EPIC;
            if (sinceRare >= 9 && t.ordinal() < Tier.RARE.ordinal()) t = Tier.RARE;
            int qi = (int) Math.round(b * t.share / 100.0);
            String item = null, keep = null;
            boolean rootUp = false;
            switch (t) {
                // Common and Uncommon always give their Qi Points, and one time in three an item on top: with the shares
                // scaled up (2026-11-22), an item given instead would have cost most of the tier, so the player chose this
                case COMMON -> {
                    if (random.nextInt(3) == 0) {
                        String[] c = consumables(random, at, qi / 2);
                        item = c[0];
                        keep = c[1];
                    }
                }
                case UNCOMMON -> {
                    if (random.nextInt(3) == 0) {
                        int kind = random.nextInt(3);
                        if (kind == 0) {
                            String[] c = consumables(random, at, qi / 2);
                            item = c[0];
                            keep = c[1];
                        } else if (kind == 1) {
                            keep = "a " + gearGrade(at) + " " + pick(random, GEAR);
                            item = keep + " (bound with a drop of his blood)";
                        } else {
                            keep = "a Focus Talisman";
                            item = keep + " (his next 3 training days count double)";
                        }
                    }
                }
                case RARE -> {
                    if (capped) {
                        keep = "a " + methodPast(Math.max(cap, at)) + " manual, low grade";
                    } else {
                        List<String> functions = FUNCTIONS.stream().filter(f -> !have.contains(f.toLowerCase(Locale.ROOT))).toList();
                        int kind = random.nextInt(4);
                        if (kind == 0) keep = "a " + rankArt(random, p.high());
                        else if (kind == 1) keep = "a " + p.high() + " " + pick(random, TREASURES);
                        else if (kind == 2 && !functions.isEmpty()) keep = "System function: " + pick(random, functions);
                        else keep = "one true answer (ask the System any one question, and it answers truly)";
                    }
                    item = keep;
                }
                case EPIC -> {
                    if (capped) {
                        keep = "a " + methodPast(Math.max(cap, at)) + " manual, " + pick(random, List.of("mid", "high")) + " grade";
                    } else {
                        String next = BODY.stream().filter(s -> !have.contains(s.toLowerCase(Locale.ROOT))).findFirst().orElse(null);
                        int kind = random.nextInt(4);
                        if (kind == 0) keep = "a " + rankArt(random, p.above());
                        else if (kind == 1) keep = "a " + p.above() + " " + pick(random, TREASURES);
                        else if (kind == 2 && next != null) keep = "body tempering: " + next;
                        else keep = "a map to a hidden place in this region (it shows itself when he studies it)";
                    }
                    item = keep;
                }
                case LEGENDARY -> {
                    if (p.aid() != null) {
                        keep = p.aid();
                    } else if (random.nextInt(2) == 0) {
                        keep = "spiritual root one step better (training and seclusion ×1.3)";
                        rootUp = true;
                    } else {
                        keep = "a " + p.above() + " " + pick(random, TREASURES);
                    }
                    item = keep;
                }
            }
            sinceRare = t.ordinal() >= Tier.RARE.ordinal() ? 0 : sinceRare + 1;
            sinceEpic = t.ordinal() >= Tier.EPIC.ordinal() ? 0 : sinceEpic + 1;
            out.add(new Result(t, qi, item, keep, rootUp));
        }
        return new Rolled(out, sinceRare, sinceEpic);
    }

    static Tier tier(double roll) {
        double edge = 0;
        for (Tier t : Tier.values()) {
            edge += t.odds;
            if (roll < edge) return t;
        }
        return Tier.LEGENDARY;
    }

    private static String pick(Random random, List<String> options) {
        return options.get(random.nextInt(options.size()));
    }

    // ----- The System's notice -----

    static final String BAR = "━━━━━━━━━━━━━━━━━━━━";

    /**
     * The spin's notice, written by the code, so it is always exactly what was rolled. A local play (2026-11-22) had the
     * narrator turn "+10 Qi Points" into "two Qi-Gathering Pills worth 20" and count pills as Qi Points on arrival.
     */
    static String block(Rolled rolled, int have, int left, int sinceRare) {
        StringBuilder out = new StringBuilder(BAR).append("\nDaily spin").append(rolled.results().size() > 1 ? " ×" + rolled.results().size() : "");
        if (rolled.results().size() > 10) {
            int[] counts = new int[Tier.values().length];
            for (Result r : rolled.results()) counts[r.tier().ordinal()]++;
            List<String> tiers = new ArrayList<>();
            for (Tier t : Tier.values()) if (counts[t.ordinal()] > 0) tiers.add(t.label + " ×" + counts[t.ordinal()]);
            out.append("\n").append(String.join(", ", tiers));
            for (Result r : rolled.results()) if (r.item() != null) out.append("\n- ").append(r.tier().label).append(": ").append(r.item());
        } else {
            int i = 1;
            for (Result r : rolled.results()) {
                out.append("\n").append(i++).append(". ").append(r.tier().label).append(": ");
                List<String> parts = new ArrayList<>();
                if (r.qi() > 0) parts.add("+" + r.qi() + " Qi Points");
                if (r.item() != null) parts.add(r.item());
                out.append(String.join(", and ", parts));
            }
        }
        int total = rolled.totalQi();
        if (total > 0) out.append("\nQi Points: ").append(have).append(" + ").append(total).append(" = ").append(have + total);
        if (rolled.results().stream().anyMatch(r -> r.keep() != null)) out.append("\nStored in the System's inventory.");
        out.append("\nDaily spin: ").append(left > 0 ? "ready (" + left + " saved)" : "none ready (next with the next day)")
                .append(" | Rare within ").append(Math.max(1, 10 - sinceRare)).append("\n").append(BAR);
        return out.toString();
    }

    static String noneReadyBlock(int sinceRare) {
        return BAR + "\nNo spin saved. The next comes with the next day.\nDaily spin: none ready | Rare within "
                + Math.max(1, 10 - sinceRare) + "\n" + BAR;
    }

    /** Beside every message in a spin world: the panel's spin line, and that there are no missions. */
    static String status(int saved, int sinceRare) {
        int rare = Math.max(1, 10 - sinceRare);
        return "Their System gives no missions, only a daily spin. A panel, when shown, has the line \"Daily spin: "
                + (saved > 0 ? "ready (" + saved + " saved)" : "none ready (next with the next day)") + " | Rare within " + rare
                + "\" where a mission would be, and never a mission or a reward scale. Only a panel shows that line: never write it in a story reply or a time skip.";
    }

    /** A world that sets its own shop prices keeps them; only one that doesn't gets prices as shares of the cost. */
    private static final Pattern OWN_PRICES = Pattern.compile("(?is)shop.{0,800}\\b(costs?|prices?)\\b.{0,200}\\d");

    static boolean ownShopPrices(String world) {
        return world != null && OWN_PRICES.matcher(world).find();
    }

    /** The shop's prices as shares of the next breakthrough's cost, from the hero's realm. */
    static String shopPrices(int b, int at) {
        Pool p = pool(at);
        return "The shop suits his realm: " + p.pills() + ", " + p.stones() + ", " + p.low() + " to " + p.high()
                + "-rank arts, methods and gear, and now and then one " + p.above() + "-rank piece. Prices follow the next "
                + "breakthrough's cost (" + b + "): Common " + pct(b, 3) + " to " + pct(b, 6) + ", Uncommon " + pct(b, 10) + " to "
                + pct(b, 15) + ", Rare " + pct(b, 30) + " to " + pct(b, 40) + ", Epic " + pct(b, 70) + " to " + pct(b, 90)
                + " Qi Points.";
    }

    private static long pct(int b, int share) {
        return Math.round(b * share / 100.0);
    }

    /**
     * How many spins are saved after the story reached today: one for each new day since the last counted, one for a
     * breakthrough. The first day counted gives one.
     */
    static int accrue(int saved, String lastDay, String today, boolean rose) {
        int out = saved;
        Integer now = StoryServiceImpl.dayNumber(today);
        Integer then = StoryServiceImpl.dayNumber(lastDay);
        if (now != null) {
            if (then == null) out += 1;
            else if (now > then) out += now - then;
        }
        if (rose) out += 1;
        return out;
    }
}
