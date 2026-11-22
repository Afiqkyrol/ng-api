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
        COMMON("Common", 55.0, 4), UNCOMMON("Uncommon", 30.0, 10), RARE("Rare", 11.0, 25), EPIC("Epic", 3.5, 50),
        LEGENDARY("Legendary", 0.5, 100);

        final String label;
        final double odds;
        final int share;

        Tier(String label, double odds, int share) {
            this.label = label;
            this.odds = odds;
            this.share = share;
        }
    }

    /** One spin: its tier, the Qi Points it gives (0 when items came instead), and the item, if any. */
    record Result(Tier tier, int qi, String item) {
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

    /**
     * Rolls n spins at position at with B the next breakthrough's cost. Pity: the 10th spin without a Rare or better is a
     * Rare, the 50th without an Epic is an Epic. When the methods stop at this layer or the next (cap), an item from a
     * Rare or better is a method that reaches further.
     */
    static Rolled roll(Random random, int n, int b, int at, Integer cap, int sinceRare, int sinceEpic) {
        List<Result> out = new ArrayList<>();
        Pool p = pool(at);
        boolean capped = cap != null && at >= cap - 1;
        for (int i = 0; i < n; i++) {
            Tier t = tier(random.nextDouble() * 100);
            if (sinceEpic >= 49 && t.ordinal() < Tier.EPIC.ordinal()) t = Tier.EPIC;
            if (sinceRare >= 9 && t.ordinal() < Tier.RARE.ordinal()) t = Tier.RARE;
            int qi = (int) Math.round(b * t.share / 100.0);
            String item = null;
            switch (t) {
                case COMMON -> {
                    if (random.nextInt(3) == 0) {
                        item = "2 consumables: " + p.pills() + " or " + p.stones() + ", worth about " + qi + " Qi Points together";
                        qi = 0;
                    }
                }
                case UNCOMMON -> {
                    if (random.nextInt(3) == 0) {
                        item = pick(random, List.of(
                                "a set of " + p.pills() + " worth about " + qi + " Qi Points together",
                                "a piece of " + p.low() + "-rank gear (a weapon or armour)",
                                "a Focus Talisman: his next 3 training days count double"));
                        qi = 0;
                    }
                }
                case RARE -> item = capped ? "a " + methodPast(cap) + ", low grade" : pick(random, List.of(
                        "a " + p.high() + "-rank combat art",
                        "a " + p.high() + "-rank treasure",
                        "a System function he lacks (Inspect, Appraise or Sell; if he has all three, one true answer instead)",
                        "one true answer: the System answers any one question truly"));
                case EPIC -> item = capped ? "a " + methodPast(cap) + ", mid or high grade" : pick(random, List.of(
                        "a " + p.above() + "-rank combat art",
                        "a " + p.above() + "-rank treasure",
                        "a body-tempering boost: one body stage (Copper Skin, Iron Bone, Jade Marrow)",
                        "a map to a hidden spirit vein or ruin in this region"));
                case LEGENDARY -> item = p.aid() != null ? p.aid() : pick(random, List.of(
                        "a spiritual root upgrade: one step (a triple root becomes a double: training and seclusion ×1.3)",
                        "a " + p.above() + "-rank treasure"));
            }
            sinceRare = t.ordinal() >= Tier.RARE.ordinal() ? 0 : sinceRare + 1;
            sinceEpic = t.ordinal() >= Tier.EPIC.ordinal() ? 0 : sinceEpic + 1;
            out.add(new Result(t, qi, item));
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

    // ----- What the narrator is told -----

    /** The spins rolled, for the narrator to show exactly. have is the Qi Points before; left the spins still saved. */
    static String directive(Rolled rolled, int have, int b, int left) {
        StringBuilder out = new StringBuilder("Don't continue the story, and let no time pass. The player takes ")
                .append(rolled.results().size() == 1 ? "their daily spin" : rolled.results().size() + " of their saved spins")
                .append(": the System's wheel turns. The code has rolled it; show exactly this, in a short System block:");
        int i = 1;
        for (Result r : rolled.results()) {
            out.append("\n").append(i++).append(". ").append(r.tier().label).append(": ");
            List<String> parts = new ArrayList<>();
            if (r.qi() > 0) parts.add("+" + r.qi() + " Qi Points");
            if (r.item() != null) parts.add(r.item());
            // Story preset test 2026-11-22: "+10 Qi Points" alone came out as "a Qi-Gathering Pill worth 10"
            out.append(String.join(", and ", parts)).append(r.item() == null ? " (Qi Points straight to his total; no item)" : "");
        }
        int total = rolled.totalQi();
        out.append("\nThen the total: Qi Points ").append(have).append(" + ").append(total).append(" = ").append(have + total)
                .append(", and \"Spins saved: ").append(left).append("\".");
        if (rolled.results().size() > 3) {
            out.append(" With this many, sum it up: the count of each tier, every item, and the total, not a block per spin.");
        }
        out.append(" Show each tier by its name only, never its odds, and add nothing that isn't listed here.");
        out.append(" Name each item as a fitting thing from this world: a real name, its rank and grade, and what it does as the "
                + "world's System gives it (a pill's or stone's worth in Qi Points, a talisman's or boost's effect). Items go to the "
                + "System's storage, unseen. If he already has an item, or it is for a realm he has passed, it becomes Qi Points "
                + "instead (Rare " + Math.round(b * 0.25) + ", Epic " + Math.round(b * 0.5) + ", Legendary " + b
                + "), shown in the block.");
        return out.toString();
    }

    static String noneReady() {
        return "Don't continue the story, and let no time pass. The player tries to spin, but no spin is saved: the System says "
                + "so in one cold line, and that the next comes with the next day.";
    }

    /** Beside every message in a spin world: the panel's spin line, and that there are no missions. */
    static String status(int saved, int sinceRare) {
        int rare = Math.max(1, 10 - sinceRare);
        return "Their System gives no missions, only a daily spin. A panel, when shown, has the line \"Daily spin: "
                + (saved > 0 ? "ready (" + saved + " saved)" : "none ready (next with the next day)") + " | Rare within " + rare
                + "\" where a mission would be, and never a mission or a reward scale.";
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
