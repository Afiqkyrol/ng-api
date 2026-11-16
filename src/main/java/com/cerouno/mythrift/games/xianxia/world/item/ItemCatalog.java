package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every item, read from {@code items.json} (docs/games/xianxia/24-item-catalog.md). */
public final class ItemCatalog {

    /** TOOL: a crafting tool (furnace, forge, brush) for the art in {@code branch}; its grade helps the quality roll. */
    public enum Kind { CULT_PILL, BREAKTHROUGH, HEAL_PILL, CLEANSE_PILL, FIGHT_ITEM, WEAPON, FOCUS, ARMOUR, MATERIAL, MANUAL, KEY, TOOL, FLAG, BOOK }

    public enum Grade {
        LOW, MID, HIGH, PEAK;

        /** Price multiplier (17-economy.md, Grade multipliers). */
        public double priceFactor() {
            return switch (this) {
                case LOW -> 0.5;
                case MID -> 1;
                case HIGH -> 2;
                case PEAK -> 5;
            };
        }

        /** Gear's share of its tier's reference value (09-items-and-equipment.md). */
        public double gearShare() {
            return switch (this) {
                case LOW -> 0.6;
                case MID -> 0.8;
                case HIGH -> 1.0;
                case PEAK -> 1.25;
            };
        }
    }

    /**
     * @param root       QI or BODY, for cultivation pills and breakthrough items
     * @param values     per grade: cycles (cultivation pills), % of an injury's time (healing), impurities purged (cleansing)
     * @param impurities per grade, for cultivation pills
     * @param days       calendar days using it takes (a bath)
     * @param price      a multiple of D(tier) for materials and fight items
     * @param adds       the attack types a weapon or focus adds to
     * @param physical   armour: its share of the reference defense against physical attacks
     * @param spell      armour: against spells
     * @param impact     armour: its share of the reference attack added to Impact
     * @param branch     a manual's branch
     * @param sell       a key item's flat selling price in Low stones, or null (can't be sold)
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ItemDef(String id, String name, Kind kind, Integer tier, String root, List<Double> values,
                          List<Integer> impurities, Integer days, Double price, List<AttackType> adds, Double physical,
                          Double spell, Double impact, String branch, Integer sell, String weapon, String armour) {

        public int tierOrOne() {
            return tier == null ? 1 : tier;
        }

        public boolean graded() {
            return kind != Kind.KEY && kind != Kind.MANUAL && kind != Kind.BOOK;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<ItemDef> items) {
    }

    private final Map<String, ItemDef> items = new LinkedHashMap<>();

    private ItemCatalog(File file) {
        for (ItemDef item : file.items()) {
            if (items.put(item.id(), item) != null) throw new IllegalStateException("Duplicate item " + item.id());
        }
    }

    public static ItemCatalog load() {
        return new ItemCatalog(Content.read(Content.mapper(), "items.json", new TypeReference<File>() {
        }));
    }

    /** The item for an id with or without its grade ("wolf_pelt@MID"), or null when it's unknown. */
    public ItemDef find(String key) {
        int at = key.indexOf('@');
        return items.get(at < 0 ? key : key.substring(0, at));
    }

    public ItemDef item(String key) {
        ItemDef def = find(key);
        if (def == null) throw new IllegalArgumentException("Unknown item " + key);
        return def;
    }

    /** The grade of a carried key, or LOW when it has none. */
    public static Grade gradeOf(String key) {
        int at = key.indexOf('@');
        if (at < 0) return Grade.LOW;
        int tilde = key.indexOf('~', at);
        return Grade.valueOf(tilde < 0 ? key.substring(at + 1) : key.substring(at + 1, tilde));
    }

    /** A piece of gear's rolled bonus, carried after its grade ({@code cold_iron_sword@HIGH~crit}), or null. */
    public static String bonusOf(String key) {
        int tilde = key.indexOf('~');
        return tilde < 0 ? null : key.substring(tilde + 1);
    }

    public List<ItemDef> items() {
        return List.copyOf(items.values());
    }
}
