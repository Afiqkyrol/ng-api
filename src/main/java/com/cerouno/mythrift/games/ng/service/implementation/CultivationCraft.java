package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Crafting, building and the market (phase 2 step 3 of docs/games/cultivation/01-design.md, §12–13): a fixed recipe list by
 * grade step, the success and quality rolls, craft levels, facilities built for stones and days, and a market whose stock
 * fits his realm and changes each month. All code; the AI never prices or rolls.
 */
final class CultivationCraft {

    private CultivationCraft() {
    }

    static final String ALCHEMY = "alchemy", FORGING = "forging", TALISMANS = "talismans", FORMATIONS = "formations";
    private static final String[] SUB = {"", "Greater ", "Superior ", "Supreme "};
    private static final String[] FINE = {"", "Fine ", "Superior ", "Supreme "};

    // Materials: one family per grade
    static final String[] HERB = {"Spirit Grass", "Earth Lotus", "Heaven Ginseng", "Immortal Fruit"};
    static final String[] ORE = {"Iron Ore", "Spirit Iron", "Star Iron", "Immortal Jade"};
    static final String[] PAPER = {"Yellow Talisman Paper", "Spirit Talisman Paper", "Gold Talisman Paper", "Immortal Silk"};
    static final String[] CORE = {"Lesser Beast Core", "Spirit Beast Core", "Heaven Beast Core", "Immortal Beast Core"};
    private static final String[] METAL = {"Iron", "Spirit Steel", "Star Iron", "Immortal Jade"};

    /**
     * One recipe. craft: alchemy, forging, talismans or formations. kind: what it makes (an Item kind, gear:weapon,
     * gear:armour, gear:accessory, or facility:<name> for a formation). step: its grade step. level: the craft level it needs.
     */
    record Recipe(String name, String craft, String kind, int step, int level, Map<String, Integer> materials, double hours) {
    }

    static final List<Recipe> RECIPES = recipes();

    /** The craft level a grade step needs: Mortal 1–2, Earth 3–4, Heaven 5–6, Immortal 7–9. */
    static int levelFor(int step) {
        int g = step / 4, sub = step % 4;
        if (g < 3) return g * 2 + (sub >= 2 ? 2 : 1);
        return sub == 0 ? 7 : sub == 1 ? 8 : 9;
    }

    /** Hours one batch takes: Mortal 4, Earth 24, Heaven 72, Immortal 240. */
    static double hoursFor(int step) {
        double[] h = {4, 24, 72, 240};
        return h[Math.max(0, Math.min(15, step)) / 4];
    }

    private static List<Recipe> recipes() {
        List<Recipe> out = new ArrayList<>();
        String[] cult = {"Qi Gathering Pill", "Earth Essence Pill", "Heaven Origin Pill", "Immortal Marrow Pill"};
        String[] heal = {"Wound Mending Pill", "Bone Knitting Pill", "Life Restoring Pill", "Immortal Renewal Pill"};
        String[] fight = {"Rage Pill", "Blood Burning Pill", "Heaven Fury Pill", "Immortal Wrath Pill"};
        String[] talisman = {"Fire Talisman", "Thunder Talisman", "Heaven Fire Talisman", "Immortal Sword Talisman"};
        for (int step = 0; step < 16; step++) {
            int g = step / 4, sub = step % 4;
            Map<String, Integer> herbs = mats(HERB[g], 2 + sub, sub >= 2 ? CORE[g] : null);
            out.add(new Recipe(SUB[sub] + cult[g], ALCHEMY, "pill:cultivation", step, levelFor(step), herbs, hoursFor(step)));
            out.add(new Recipe(SUB[sub] + heal[g], ALCHEMY, "pill:healing", step, levelFor(step), herbs, hoursFor(step)));
            out.add(new Recipe(SUB[sub] + fight[g], ALCHEMY, "pill:fight", step, levelFor(step), mats(HERB[g], 3 + sub, CORE[g]), hoursFor(step)));
            Map<String, Integer> ore = mats(ORE[g], 2 + sub, sub >= 2 ? CORE[g] : null);
            for (String w : List.of("Sword", "Saber", "Spear")) {
                out.add(new Recipe(FINE[sub] + METAL[g] + " " + w, FORGING, "gear:weapon", step, levelFor(step), ore, hoursFor(step)));
            }
            out.add(new Recipe(FINE[sub] + METAL[g] + " Armour", FORGING, "gear:armour", step, levelFor(step), mats(ORE[g], 3 + sub, sub >= 2 ? CORE[g] : null), hoursFor(step)));
            out.add(new Recipe(FINE[sub] + METAL[g] + " Ring", FORGING, "gear:accessory", step, levelFor(step), mats(ORE[g], 1 + sub, CORE[g]), hoursFor(step)));
            out.add(new Recipe(SUB[sub] + talisman[g], TALISMANS, "talisman", step, levelFor(step), mats(PAPER[g], 1 + sub, sub == 3 ? CORE[g] : null), hoursFor(step) / 2));
        }
        // The realm gates' key pills (CultivationRules.keyPill)
        int[][] gates = {{2, 3}, {3, 7}, {4, 9}, {5, 11}, {6, 12}, {7, 13}, {8, 14}, {9, 15}};
        for (int[] gt : gates) {
            int step = gt[1], g = step / 4;
            out.add(new Recipe(CultivationRules.keyPill(gt[0]), ALCHEMY, "pill:breakthrough", step, levelFor(step),
                    mats(HERB[g], 6, CORE[g]), hoursFor(step) * 2));
        }
        out.add(new Recipe("Storage Ring", FORGING, "gear:accessory", 2, levelFor(2), mats(ORE[0], 4, CORE[0]), 8));
        // Formations set into the place itself
        out.add(new Recipe("Qi Gathering Formation", FORMATIONS, "facility:gathering formation", 4, 3, mats(ORE[1], 8, CORE[1]), 72));
        out.add(new Recipe("Concealment Formation", FORMATIONS, "facility:concealment formation", 5, 3, mats(ORE[1], 6, CORE[1]), 48));
        out.add(new Recipe("Defensive Formation", FORMATIONS, "facility:defensive formation:1", 2, 2, mats(ORE[0], 6, CORE[0]), 24));
        out.add(new Recipe("Greater Defensive Formation", FORMATIONS, "facility:defensive formation:2", 7, 4, mats(ORE[1], 10, CORE[1]), 96));
        out.add(new Recipe("Supreme Defensive Formation", FORMATIONS, "facility:defensive formation:3", 11, 6, mats(ORE[2], 10, CORE[2]), 240));
        return List.copyOf(out);
    }

    private static Map<String, Integer> mats(String main, int n, String core) {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put(main, n);
        if (core != null) m.put(core, 1);
        return m;
    }

    static Recipe recipe(String name) {
        if (name == null) return null;
        String key = name.replaceFirst("(?i)^recipe:\\s*", "").trim();
        for (Recipe r : RECIPES) if (r.name().equalsIgnoreCase(key)) return r;
        return null;
    }

    /** The recipes he holds: a recipe item ("Recipe: Qi Gathering Pill") is kept, never used up. */
    static List<Recipe> known(Sheet h) {
        List<Recipe> out = new ArrayList<>();
        for (Item i : h.itemsOrEmpty()) {
            if (i.kind() == null || !i.kind().startsWith("recipe")) continue;
            Recipe r = recipe(i.name());
            if (r != null && !out.contains(r)) out.add(r);
        }
        return out;
    }

    // ----- Craft levels -----

    static int level(Sheet h, String craft) {
        Integer l = h.crafts() == null ? null : h.crafts().get(craft);
        return l == null ? 1 : Math.max(1, Math.min(9, l));
    }

    static int xp(Sheet h, String craft) {
        Integer x = h.crafts() == null ? null : h.crafts().get(craft + ".xp");
        return x == null ? 0 : x;
    }

    /** XP a level takes: 50 × level² to leave it. */
    static int xpToLeave(int level) {
        return 50 * level * level;
    }

    // ----- One batch -----

    /** The chance of success, %: 50 + 8 a level above the recipe's + facility (+5/10/15, none −20) + the place, 5–95. */
    static int chance(Sheet h, Recipe r, Space s) {
        int lvl = level(h, r.craft());
        int c = 50 + 8 * (lvl - r.level()) + facilityBonus(s, r.craft()) + (s == null ? 0 : CultivationSpace.craftBonus(s));
        return Math.max(5, Math.min(95, c));
    }

    /** An alchemy room for alchemy, a forge for forging; talismans and formations need no room. */
    static int facilityBonus(Space s, String craft) {
        String room = craft.equals(ALCHEMY) ? "alchemy room" : craft.equals(FORGING) ? "forge" : null;
        if (room == null) return 0;
        int lvl = s == null ? 0 : s.facility(room);
        return lvl <= 0 ? -20 : 5 * Math.min(3, lvl);
    }

    record Batch(boolean success, String quality, int count, int step, int xp) {
    }

    /** Rolls one batch: success, then quality (Low 40 / Mid 35 / High 20 / Perfect 5, 5% toward High a level above the recipe's). */
    static Batch roll(Sheet h, Recipe r, Space s, Random rnd) {
        int chance = chance(h, r, s);
        int above = Math.max(0, level(h, r.craft()) - r.level());
        if (rnd.nextInt(100) >= chance) return new Batch(false, null, 0, r.step(), 5 * r.level());
        double shift = 5.0 * above;
        double low = Math.max(5, 40 - shift), perfect = 5 + shift / 4, high = 20 + shift / 2;
        double mid = Math.max(5, 100 - low - high - perfect);
        double x = rnd.nextDouble() * (low + mid + high + perfect);
        int q = x < low ? 0 : x < low + mid ? 1 : x < low + mid + high ? 2 : 3;
        String[] names = {"low", "mid", "high", "perfect"};
        int count, step = r.step();
        if (r.kind().startsWith("pill")) count = q + 1;
        else if (r.kind().startsWith("talisman")) count = q + 2;
        else {
            count = 1;
            if (q >= 2 && r.kind().startsWith("gear")) step = Math.min(15, step + 1);
        }
        return new Batch(true, names[q], count, step, (int) Math.round(10 * r.level() * (1 + 0.5 * q)));
    }

    /** Adds XP; a level that fills rises (at most 9). Returns {level, xp}. */
    static int[] gain(int level, int xp, int add) {
        int l = level, x = xp + add;
        while (l < 9 && x >= xpToLeave(l)) {
            x -= xpToLeave(l);
            l++;
        }
        return new int[]{l, l >= 9 ? Math.min(x, xpToLeave(9)) : x};
    }

    /** Takes the recipe's materials, or returns null when he lacks some. */
    static List<Item> takeMaterials(List<Item> items, Recipe r) {
        List<Item> out = new ArrayList<>(items);
        for (Map.Entry<String, Integer> m : r.materials().entrySet()) {
            Item have = null;
            for (Item i : out) if (i.name() != null && i.name().equalsIgnoreCase(m.getKey())) have = i;
            if (have == null || have.countNow() < m.getValue()) return null;
            int at = out.indexOf(have);
            if (have.countNow() == m.getValue()) out.remove(at);
            else out.set(at, new Item(have.name(), have.kind(), have.step(), have.quality(), have.countNow() - m.getValue()));
        }
        return out;
    }

    static String needsText(Recipe r, List<Item> items) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> m : r.materials().entrySet()) {
            int have = 0;
            for (Item i : items) if (i.name() != null && i.name().equalsIgnoreCase(m.getKey())) have += i.countNow();
            out.add(m.getValue() + " × " + m.getKey() + " (have " + have + ")");
        }
        return String.join(", ", out);
    }

    // ----- Facilities built for stones and days -----

    static final List<String> BUILT = List.of("alchemy room", "forge", "meditation chamber", "training ground", "herb garden", "beast pen", "vault");
    private static final long[] BUILD_LOW = {50, 500, 5000};
    private static final int[] BUILD_DAYS = {7, 30, 90};

    /** What the next level of a facility costs, in low-grade stones, and the days it takes; null past level 3. */
    static long[] buildCost(Space s, String facility) {
        int next = s.facility(facility) + 1;
        if (next > 3) return null;
        return new long[]{BUILD_LOW[next - 1], BUILD_DAYS[next - 1], next};
    }

    // ----- The market -----

    /** One thing on sale: price in low-grade stones (fractions are paid in coins). */
    record Offer(String name, String kind, int step, double price, int count) {
    }

    /**
     * The market's stock this month, fitting his realm: materials, pills, talismans, gear, recipes and manuals of the grade
     * steps around his norm, at prices that vary ±20% by the month. The same month gives the same list.
     */
    static List<Offer> stock(long storyId, int realm, int stage, Integer today) {
        int month = today == null ? 0 : (today - 1) / 30;
        Random rnd = CultivationRules.seeded(storyId * 1_000_003L + month);
        int norm = CultivationRules.normStep(realm, stage);
        List<Offer> out = new ArrayList<>();
        int lo = Math.max(0, norm - 1), hi = Math.min(15, norm + 1);
        // The 30 Nov playtest: steps 0 and 1 are both Mortal grade, so its materials came twice; each grade once
        java.util.Set<Integer> grades = new java.util.HashSet<>();
        for (int step = lo; step <= hi; step++) {
            int g = step / 4;
            double f = 0.8 + 0.4 * rnd.nextDouble();
            boolean materials = grades.add(g);
            if (materials) {
                out.add(new Offer(HERB[g], "material", g * 4, round(CultivationRules.price(g * 4, "material") * f), 5 + rnd.nextInt(16)));
                out.add(new Offer(ORE[g], "material", g * 4, round(CultivationRules.price(g * 4, "material") * f), 5 + rnd.nextInt(16)));
                out.add(new Offer(PAPER[g], "material", g * 4, round(CultivationRules.price(g * 4, "material") * f), 5 + rnd.nextInt(11)));
                out.add(new Offer(CORE[g], "material", g * 4, round(CultivationRules.price(g * 4 + 2, "material") * f), 1 + rnd.nextInt(4)));
            }
        }
        List<Recipe> pool = new ArrayList<>(RECIPES.stream().filter(r -> r.step() >= lo && r.step() <= hi && !r.kind().startsWith("facility")).toList());
        Collections.shuffle(pool, rnd);
        int goods = 0, recipes = 0;
        for (Recipe r : pool) {
            double f = 0.8 + 0.4 * rnd.nextDouble();
            if (goods < 8 && !r.kind().equals("pill:breakthrough")) {
                String kind = r.kind().startsWith("gear") ? "gear" : r.kind();
                out.add(new Offer(r.name(), r.kind(), r.step(), round(CultivationRules.price(r.step(), kind) * f), r.kind().startsWith("gear") ? 1 : 1 + rnd.nextInt(5)));
                goods++;
            } else if (recipes < 3) {
                out.add(new Offer("Recipe: " + r.name(), "recipe", r.step(), round(CultivationRules.price(r.step(), "recipe") * f), 1));
                recipes++;
            }
        }
        // A formation's recipe, rarely and dearly (the 1 Dec QA: they could only come from the story)
        if (rnd.nextInt(6) == 0) {
            List<Recipe> formations = RECIPES.stream().filter(r -> r.kind().startsWith("facility") && r.step() <= hi + 2).toList();
            if (!formations.isEmpty()) {
                Recipe f = formations.get(rnd.nextInt(formations.size()));
                out.add(new Offer("Recipe: " + f.name(), "recipe", f.step(), round(CultivationRules.price(f.step(), "recipe") * 2), 1));
            }
        }
        // A key pill for the gate ahead, rarely and dearly
        if (realm >= 1 && realm < CultivationRules.TOP_REALM && rnd.nextInt(4) == 0) {
            Recipe key = recipe(CultivationRules.keyPill(realm + 1));
            if (key != null) out.add(new Offer(key.name(), key.kind(), key.step(), round(CultivationRules.price(key.step(), "pill") * 3), 1));
        }
        String[][] manuals = {{"Flowing Cloud Steps", "movement"}, {"Iron Skin Art", "defence"}, {"Azure Wave Palm", "attack"},
                {"Crimson Flame Fist", "attack"}, {"Swift Wind Sword", "attack"}, {"Stone Turtle Guard", "defence"}};
        for (int i = 0; i < 2; i++) {
            String[] m = manuals[rnd.nextInt(manuals.length)];
            int step = lo + rnd.nextInt(hi - lo + 1);
            String name = "Manual: " + m[0] + " (" + m[1] + ", " + CultivationRules.gradeName(step) + ")";
            if (out.stream().noneMatch(o -> o.name().equals(name))) {
                out.add(new Offer(name, "manual", step, round(CultivationRules.price(step, "manual") * (0.8 + 0.4 * rnd.nextDouble())), 1));
            }
        }
        return out;
    }

    /** The market as the panel shows it: this month's stock, and what it would pay for each thing he carries. */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.MarketView market(long storyId, Sheet h, Integer today) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OfferView> offers = new ArrayList<>();
        for (Offer o : stock(storyId, h.realmNow(), Math.max(1, h.stageNow()), today)) {
            offers.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OfferView(o.name(), kindLabel(o.kind()),
                    CultivationRules.gradeName(o.step()), priceText(o.price()), o.price(), o.count()));
        }
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OfferView> buys = new ArrayList<>();
        for (Item i : h.itemsOrEmpty()) {
            double p = sellPrice(i);
            if (p <= 0 || i.kind() != null && i.kind().startsWith("recipe")) continue;
            buys.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OfferView(i.name(), kindLabel(i.kind()),
                    CultivationRules.gradeName(i.stepNow()), priceText(p), p, i.countNow()));
        }
        int month = today == null ? 1 : (today - 1) / 30 % 12 + 1;
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.MarketView("Month " + month, offers, buys);
    }

    /** What one purchase or sale did: the hero after it, a line for the log and the narrator, or why it couldn't be done. */
    record Deal(Sheet hero, String line, String why) {
    }

    /** Buys from this month's stock (what he already bought this month is no longer there) or sells what he carries. */
    static Deal trade(long storyId, Sheet h, Integer today, String action, String name, Integer count, List<String> boughtThisMonth) {
        return trade(storyId, h, today, action, name, count, boughtThisMonth, 0);
    }

    /** discount: what his fame takes off a purchase here (phase 5: 5% known, 10% famous, 15% legendary). */
    static Deal trade(long storyId, Sheet h, Integer today, String action, String name, Integer count, List<String> boughtThisMonth,
                      double discount) {
        String act = action == null ? "" : action.toLowerCase(Locale.ROOT).trim();
        if (!act.equals("buy") && !act.equals("sell")) return new Deal(null, null, "At the market he can buy or sell.");
        if (count != null && count < 1) return new Deal(null, null, "Say how many (at least one).");
        int n = count == null ? 1 : count;
        if ("sell".equalsIgnoreCase(action)) {
            Item i = Cultivation.itemNamed(h.itemsOrEmpty(), name);
            if (i == null) return new Deal(null, null, "He doesn't carry that.");
            if (i.kind() != null && i.kind().startsWith("recipe")) return new Deal(null, null, "A recipe is knowledge he keeps: it isn't sold.");
            double p = sellPrice(i);
            if (p <= 0) return new Deal(null, null, "The market won't buy that.");
            n = Math.min(n, i.countNow());
            List<Item> items = new ArrayList<>();
            for (Item x : h.itemsOrEmpty()) {
                if (x != i) items.add(x);
                else if (x.countNow() > n) items.add(new Item(x.name(), x.kind(), x.step(), x.quality(), x.countNow() - n));
            }
            Sheet after = Cultivation.withMoney(Cultivation.withItems(h, items), receive(h.moneyOrZero(), p * n));
            return new Deal(after, "Sold " + (n > 1 ? n + " × " : "") + i.name() + " at the market for " + priceText(p * n), null);
        }
        Offer o = stock(storyId, h.realmNow(), Math.max(1, h.stageNow()), today).stream()
                .filter(x -> x.name().equalsIgnoreCase(name == null ? "" : name.trim())).findFirst().orElse(null);
        if (o == null) return new Deal(null, null, "The market has none of that this month.");
        long already = boughtThisMonth == null ? 0 : boughtThisMonth.stream().filter(b -> b.equalsIgnoreCase(o.name())).count();
        if (already + n > o.count()) return new Deal(null, null, "Only " + Math.max(0, o.count() - already) + " left this month.");
        double each = round(o.price() * (1 - Math.max(0, Math.min(0.5, discount))));
        Money paid = pay(h.moneyOrZero(), each * n);
        if (paid == null) return new Deal(null, null, "He can't afford it: " + priceText(each * n) + ", and he has "
                + CultivationRules.moneyText(h.moneyOrZero()) + ".");
        List<Item> items = new ArrayList<>(h.itemsOrEmpty());
        String kind = o.kind().startsWith("gear") ? "gear" : o.kind();
        Item had = Cultivation.itemNamed(items, o.name());
        if (had != null && had.name().equalsIgnoreCase(o.name()) && !kind.equals("gear")) {
            items.set(items.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + n));
        } else {
            items.add(new Item(o.name(), kind, o.step(), null, n));
        }
        return new Deal(Cultivation.withMoney(Cultivation.withItems(h, items), paid),
                "Bought " + (n > 1 ? n + " × " : "") + o.name() + " at the market for " + priceText(each * n)
                        + (discount > 0 ? " (" + Math.round(discount * 100) + "% off: they know his name)" : ""), null);
    }

    /** A purchase at his sect's Exchange (§12): 80% of the market price, in contribution points (1 = 1 low-grade stone). */
    record Exchanged(Sheet hero, int spent, String line, String why) {
    }

    static Exchanged exchange(long storyId, Sheet h, Integer today, String name, Integer count, int points, String sect) {
        if (sect == null) return new Exchanged(null, 0, null, "He belongs to no sect: there's no Exchange for him.");
        int n = count == null ? 1 : count;
        if (n < 1) return new Exchanged(null, 0, null, "Say how many (at least one).");
        Offer o = stock(storyId, h.realmNow(), Math.max(1, h.stageNow()), today).stream()
                .filter(x -> x.name().equalsIgnoreCase(name == null ? "" : name.trim())).findFirst().orElse(null);
        if (o == null) return new Exchanged(null, 0, null, "The Exchange has none of that this month.");
        int cost = (int) Math.ceil(o.price() * 0.8 * n);
        if (cost > points) return new Exchanged(null, 0, null, "It costs " + cost + " contribution; he has " + points + ".");
        List<Item> items = new ArrayList<>(h.itemsOrEmpty());
        String kind = o.kind().startsWith("gear") ? "gear" : o.kind();
        Item had = Cultivation.itemNamed(items, o.name());
        if (had != null && had.name().equalsIgnoreCase(o.name()) && !kind.equals("gear")) {
            items.set(items.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + n));
        } else {
            items.add(new Item(o.name(), kind, o.step(), null, n));
        }
        return new Exchanged(Cultivation.withItems(h, items), cost, "Took " + (n > 1 ? n + " × " : "") + o.name() + " from the " + sect
                + " Exchange for " + cost + " contribution", null);
    }

    /** What the market pays for something: 60% of its base price. */
    static double sellPrice(Item i) {
        String kind = i.kind() == null ? "other" : i.kind();
        if (kind.startsWith("gear")) return round(CultivationRules.price(i.stepNow(), "gear") * 0.6);
        if (kind.startsWith("other") || kind.equals("food")) return 0;
        return round(CultivationRules.price(i.stepNow(), kind) * 0.6);
    }

    /** Pays a price in low-grade stones from all he holds; the change comes back as whole coins. Null when he can't. */
    static Money pay(Money m, double lowStones) {
        long cost = Math.round(lowStones * 100_000);
        long total = CultivationRules.copperValue(m);
        if (total < cost) return null;
        return coins(total - cost);
    }

    static Money receive(Money m, double lowStones) {
        return coins(CultivationRules.copperValue(m) + Math.round(lowStones * 100_000));
    }

    /** A value in copper as the fewest coins and stones. */
    static Money coins(long copper) {
        long low = 100_000L;
        long top = copper / (low * 1_000_000);
        copper -= top * low * 1_000_000;
        long high = copper / (low * 10_000);
        copper -= high * low * 10_000;
        long mid = copper / (low * 100);
        copper -= mid * low * 100;
        long l = copper / low;
        copper -= l * low;
        long gold = copper / 10_000;
        copper -= gold * 10_000;
        long silver = copper / 100;
        copper -= silver * 100;
        return new Money(copper, silver, gold, l, mid, high, top);
    }

    static String priceText(double lowStones) {
        if (lowStones >= 1) return round(lowStones) + " low-grade stones";
        long copper = Math.round(lowStones * 100_000);
        return CultivationRules.moneyText(coins(copper));
    }

    private static double round(double v) {
        return v >= 100 ? Math.round(v) : Math.round(v * 100) / 100.0;
    }

    static String kindLabel(String kind) {
        return kind == null ? "" : kind.toLowerCase(Locale.ROOT).replace("pill:", "").replace("gear:", "");
    }
}
