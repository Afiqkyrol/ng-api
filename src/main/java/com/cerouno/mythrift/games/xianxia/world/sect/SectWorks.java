package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Crafting;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.item.Jobs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * A sect's production chain (29-abodes-founding-and-lords.md, Sect v2): the Spirit Fields grow the seat region's herbs
 * and the Mine its ore; the Pill Hall's alchemists and the Forge's smiths craft real recipes from them with their own
 * job levels; what's made is sold or kept (pills fed to disciples, gear given out); what's left raw is sold. Pure rules
 * over {@link OwnSect}; the catalogue and recipes come from the game's {@link Items} and {@link Crafting}.
 */
public final class SectWorks {

    /** A raw material sells at this share of its price; goods the halls made at this share (a crafter's price). */
    public static final double SELL_RAW = 0.6;
    public static final double SELL_GOODS = Double.parseDouble(System.getProperty("xianxia.sellGoods", "0.18"));
    /** Attempts a month for each alchemist (pills) and each smith (gear); ×1.5 with an Elder heading the hall. */
    public static final double PILL_ATTEMPTS = Double.parseDouble(System.getProperty("xianxia.pillAttempts", "1")),
            GEAR_ATTEMPTS = Double.parseDouble(System.getProperty("xianxia.gearAttempts", "1"));
    /** The hall's own furnace or forge counts as a Mid tool; an Elder heading it adds as much again. */
    public static final int HALL_BONUS = 10, ELDER_BONUS = 10;
    /** The quality bonus a Pill Hall or Forge level above 1 adds to the roll. */
    public static final double HALL_Q = Double.parseDouble(System.getProperty("xianxia.hallQ", "10"));

    private final Items items;
    private final Crafting crafting;
    /** Materials any Alchemy recipe uses (herbs), and those any Craft recipe uses (ore); a material used by both counts as a herb. */
    private final Set<String> herbs = new TreeSet<>(), ores = new TreeSet<>();

    public SectWorks(Items items, Crafting crafting) {
        this.items = items;
        this.crafting = crafting;
        for (Crafting.Recipe r : crafting.recipes()) {
            boolean alchemy = Jobs.ALCHEMY.equals(Crafting.job(r));
            for (String m : r.materials().keySet()) (alchemy ? herbs : ores).add(m);
        }
        ores.removeAll(herbs);
    }

    /** Whether a material is ore (the Mine), else a herb (the Fields). */
    public boolean isOre(String material) {
        return ores.contains(material);
    }

    /** The region's gather entries the Fields grow (everything but ore), and those the Mine digs. */
    public List<RegionCatalog.GatherEntry> fieldsOf(RegionCatalog.Region region) {
        List<RegionCatalog.GatherEntry> out = new ArrayList<>();
        if (region != null) for (RegionCatalog.GatherEntry g : region.gather()) if (!isOre(g.item())) out.add(g);
        return out;
    }

    public List<RegionCatalog.GatherEntry> mineOf(RegionCatalog.Region region) {
        List<RegionCatalog.GatherEntry> out = new ArrayList<>();
        if (region != null) for (RegionCatalog.GatherEntry g : region.gather()) if (isOre(g.item())) out.add(g);
        return out;
    }

    /** A seat can have a Mine only when its region has ore. */
    public boolean hasOre(RegionCatalog.Region region) {
        return !mineOf(region).isEmpty();
    }

    /** One unit's full price, by its item key. */
    public long unitPrice(String key) {
        ItemCatalog.ItemDef def = items.catalog().find(key);
        return def == null ? 0 : items.price(def, ItemCatalog.gradeOf(key), 1);
    }

    /**
     * Grows {@code value} stones' worth of materials from these entries into the stock (each unit rolled Low 70%,
     * Mid 25%, High 5%, valued at its Low price). Returns the units grown.
     */
    public int grow(OwnSect s, List<RegionCatalog.GatherEntry> from, double value, Rng rng) {
        if (from.isEmpty() || value <= 0) return 0;
        int total = from.stream().mapToInt(RegionCatalog.GatherEntry::weight).sum();
        int units = 0;
        double left = value;
        // Never more than 200 units a month from one building: keeps a cheap herb from flooding the store
        while (left > 0 && units < 200) {
            int pick = rng.nextInt(Math.max(1, total));
            RegionCatalog.GatherEntry chosen = from.get(0);
            for (RegionCatalog.GatherEntry g : from) {
                pick -= g.weight();
                if (pick < 0) {
                    chosen = g;
                    break;
                }
            }
            long price = Math.max(1, unitPrice(chosen.item() + "@LOW"));
            int roll = rng.nextInt(100);
            String key = chosen.item() + "@" + (roll < 70 ? "LOW" : roll < 95 ? "MID" : "HIGH");
            s.stock.merge(key, 1, Integer::sum);
            left -= price;
            units++;
        }
        return units;
    }

    /** What a hall made in a month: the item keys and counts, the stones spent buying missing materials, and the job XP. */
    public record Made(Map<String, Integer> items, long bought, long value) {
    }

    /**
     * One crafter's month in a hall: {@code attempts} tries at the best recipe of its job it can make (tier up to its
     * job level and the seat's tier, no rare ones), using the store's materials first and buying the rest from the
     * treasury at their price. Each try rolls the real quality roll; the disciple gains its job XP.
     */
    public Made craft(OwnSect s, Npc crafter, String job, int attempts, boolean elder, Rng rng) {
        Map<String, Integer> made = new LinkedHashMap<>();
        long bought = 0, value = 0;
        int jobLevel = Jobs.npcLevel(crafter, job);
        int top = Math.min(Crafting.maxTier(jobLevel), s.tier);
        for (int i = 0; i < attempts; i++) {
            Crafting.Recipe r = best(s, job, top);
            if (r == null) break;
            long cost = 0;
            int lowest = 3;
            for (var m : r.materials().entrySet()) {
                int need = m.getValue();
                for (int g = 3; g >= 0 && need > 0; g--) {
                    String key = m.getKey() + "@" + ItemCatalog.Grade.values()[g].name();
                    int take = Math.min(need, s.stock.getOrDefault(key, 0));
                    if (take > 0) {
                        s.stock.merge(key, -take, Integer::sum);
                        if (s.stock.get(key) <= 0) s.stock.remove(key);
                        need -= take;
                        lowest = Math.min(lowest, g);
                    }
                }
                if (need > 0) {
                    cost += need * unitPrice(m.getKey() + "@LOW");
                    lowest = 0;
                }
            }
            if (cost > Math.max(0, s.treasury)) break;
            s.treasury -= cost;
            bought += cost;
            // Better furnaces and forges: +10 / +20 to the roll at a hall of level 2 / 3
            OwnSects.Building hall = Jobs.ALCHEMY.equals(job) ? OwnSects.Building.PILL_HALL : OwnSects.Building.FORGE;
            int bonus = HALL_BONUS + (elder ? ELDER_BONUS : 0) + new int[]{0, 5, 10, 15}[lowest] + hallQuality(OwnSects.level(s, hall));
            int score = Crafting.npcScore(jobLevel, r.tier(), bonus);
            ItemCatalog.Grade grade = Crafting.gradeFor(rng.nextInt(100) + 1 + score);
            ItemCatalog.ItemDef def = items.catalog().item(r.item());
            crafter.jobs.merge(job, Jobs.craftXp(r.tier(), Crafting.maxTier(jobLevel), grade), Integer::sum);
            if (grade == null) continue;
            String key = def.id() + "@" + grade.name();
            int count = crafting.batch(def);
            made.merge(key, count, Integer::sum);
            value += (long) count * items.price(def, grade, 1);
        }
        return new Made(made, bought, value);
    }

    /**
     * The recipe a crafter makes: of its job, up to {@code top} tier, not rare, worth the most after what the store
     * can't supply has been bought.
     */
    Crafting.Recipe best(OwnSect s, String job, int top) {
        Crafting.Recipe best = null;
        double bestGain = 0;
        for (Crafting.Recipe r : crafting.recipes()) {
            if (r.rare() || r.tier() > top || !job.equals(Crafting.job(r))) continue;
            ItemCatalog.ItemDef def = items.catalog().item(r.item());
            double out = crafting.batch(def) * items.price(def, ItemCatalog.Grade.LOW, 1) * SELL_GOODS;
            double cost = 0;
            for (var m : r.materials().entrySet()) {
                int have = 0;
                for (ItemCatalog.Grade g : ItemCatalog.Grade.values()) have += s.stock.getOrDefault(m.getKey() + "@" + g.name(), 0);
                int need = Math.max(0, m.getValue() - have);
                cost += need * unitPrice(m.getKey() + "@LOW");
                // Using the store's own materials gives up their sale
                cost += Math.min(have, m.getValue()) * unitPrice(m.getKey() + "@LOW") * SELL_RAW;
            }
            double gain = out - cost;
            if (gain > bestGain) {
                bestGain = gain;
                best = r;
            }
        }
        return best;
    }

    /** Sells what's in the store at month's end: raw materials at {@link #SELL_RAW}, goods at {@link #SELL_GOODS}. Returns the stones. */
    public long sellAll(OwnSect s, Map<String, Integer> goods) {
        long stones = 0;
        for (var e : s.stock.entrySet()) stones += Math.round(e.getValue() * unitPrice(e.getKey()) * SELL_RAW);
        s.stock.clear();
        for (var e : goods.entrySet()) stones += Math.round(e.getValue() * unitPrice(e.getKey()) * SELL_GOODS);
        return stones;
    }

    /** The value of goods (at their sale price), without selling them. */
    public long goodsValue(Map<String, Integer> goods) {
        long v = 0;
        for (var e : goods.entrySet()) v += Math.round(e.getValue() * unitPrice(e.getKey()) * SELL_GOODS);
        return v;
    }

    public Items items() {
        return items;
    }

    /** The D(tier) the sect's works are priced at: the top layer of the seat's realm (10 × tier). */
    public static double topD(int tier) {
        return com.cerouno.mythrift.games.xianxia.world.explore.Encounters.stonesPerDay(10 * Math.max(1, tier));
    }

    /** The quality bonus of a Pill Hall or Forge of this level: 0 / +10 / +20. */
    public static int hallQuality(int level) {
        return (int) Math.round(HALL_Q * Math.max(0, Math.min(3, level) - 1));
    }

    /** Unused: kept for symmetry with {@link Items#tierD}. */
    static double midD(int tier) {
        return Items.tierD(tier);
    }
}
