package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Grade;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.ItemDef;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Kind;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The shops of each region and what they sell, read from {@code shops.json} (24-item-catalog.md, Shop stock). */
public final class ShopCatalog {

    /** A line of stock: items by id, or every item of some kinds and tiers, in some grades. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Line(List<String> items, List<Kind> kinds, List<Integer> tiers, List<Grade> grades) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Shop(String id, String name, String region, List<Line> sells, Integer manualVolumes) {
        /** How far its manual copies go: it sells the next volume up to this one (1 by default). */
        public int volumeCap() {
            return manualVolumes == null ? 1 : manualVolumes;
        }
    }

    /** One thing on a shop's shelf: the carried key ("pine_bow@MID", or a manual's id) and its item. */
    public record Offer(String key, ItemDef item, Grade grade) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Shop> shops) {
    }

    private final Map<String, Shop> shops = new LinkedHashMap<>();
    private final Map<String, List<Offer>> stock = new LinkedHashMap<>();

    private final ItemCatalog items;

    private ShopCatalog(File file, ItemCatalog items) {
        this.items = items;
        for (Shop shop : file.shops()) {
            shops.put(shop.id(), shop);
            Set<String> seen = new LinkedHashSet<>();
            List<Offer> offers = new ArrayList<>();
            for (Line line : shop.sells()) {
                List<ItemDef> defs = new ArrayList<>();
                if (line.items() != null) for (String id : line.items()) defs.add(items.item(id));
                if (line.kinds() != null) {
                    for (ItemDef def : items.items()) {
                        if (line.kinds().contains(def.kind()) && (line.tiers() == null || line.tiers().contains(def.tierOrOne()))) defs.add(def);
                    }
                }
                for (ItemDef def : defs) {
                    if (!def.graded()) {
                        if (seen.add(def.id())) offers.add(new Offer(def.id(), def, Grade.LOW));
                        continue;
                    }
                    for (Grade grade : line.grades()) {
                        String key = def.id() + "@" + grade.name();
                        if (seen.add(key)) offers.add(new Offer(key, def, grade));
                    }
                }
            }
            stock.put(shop.id(), List.copyOf(offers));
        }
    }

    /** These shops with a world's own added (the shops of settlements it discovered). */
    public ShopCatalog with(List<Shop> extra) {
        if (extra == null || extra.isEmpty()) return this;
        List<Shop> all = new ArrayList<>(shops.values());
        all.addAll(extra);
        return new ShopCatalog(new File(all), items);
    }

    public static ShopCatalog load(ItemCatalog items) {
        return new ShopCatalog(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "shops.json", new TypeReference<File>() {
        }), items);
    }

    public List<Shop> all() {
        return List.copyOf(shops.values());
    }

    public List<Shop> inRegion(String region) {
        return shops.values().stream().filter(s -> s.region().equals(region)).toList();
    }

    public Shop shop(String id) {
        Shop shop = shops.get(id);
        if (shop == null) throw new IllegalArgumentException("Unknown shop " + id);
        return shop;
    }

    public List<Offer> stock(String shopId) {
        return stock.getOrDefault(shopId, List.of());
    }
}
