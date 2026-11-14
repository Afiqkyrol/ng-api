package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.ShopCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Hidden sites and settlements found while exploring (docs/games/xianxia/21-ai-discovery.md, What can be discovered):
 * places inside a region that weren't hand-written. The engine rolls what kind of place it is and what it holds; the AI
 * may name it and write its line. Pure rules; the service saves them in the world's state.
 */
public final class Sites {

    private Sites() {
    }

    public enum Kind {
        RUIN(false), CAVE(false), CAVE_DWELLING(false), SHRINE(false), SPIRIT_VEIN(false),
        VILLAGE(true), HIDDEN_MARKET(true), ROGUE_CAMP(true);

        private final boolean settlement;

        Kind(boolean settlement) {
            this.settlement = settlement;
        }

        public boolean settlement() {
            return settlement;
        }

        public String label() {
            return name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
    }

    public static class Site {
        public String id;
        public String region;
        public Kind kind;
        public int tier;
        public String name;
        public String line;
        public int foundDay;
        /** A ruin, cave or dwelling whose treasure is taken. */
        public boolean looted;

        public Site() {
        }
    }

    /** The most places a region can hide. */
    public static final int PER_REGION = 3;
    /** A discovery result's chance of being a new place (else an event, as before). */
    public static final double NEW_PLACE_CHANCE = 0.35;
    /** A known spirit vein's meditation bonus in its region. */
    public static final double SPIRIT_VEIN = 1.3;

    /** Common sites, uncommon settlements: ruin 20, cave 18, dwelling 14, shrine 14, spirit vein 10; village 10, market 7, camp 7. */
    public static Kind rollKind(Rng rng) {
        int r = rng.nextInt(100);
        if (r < 20) return Kind.RUIN;
        if (r < 38) return Kind.CAVE;
        if (r < 52) return Kind.CAVE_DWELLING;
        if (r < 66) return Kind.SHRINE;
        if (r < 76) return Kind.SPIRIT_VEIN;
        if (r < 86) return Kind.VILLAGE;
        if (r < 93) return Kind.HIDDEN_MARKET;
        return Kind.ROGUE_CAMP;
    }

    public static Site create(String id, String region, int tier, Kind kind, int day, Rng rng) {
        Site s = new Site();
        s.id = id;
        s.region = region;
        s.kind = kind;
        s.tier = tier;
        s.name = fallbackName(kind, rng);
        s.line = fallbackLine(kind, rng);
        s.foundDay = day;
        return s;
    }

    private static final String[] WORDS = {"Ashen", "Willow", "Silent", "Broken", "Jade", "Crane", "Moss", "Red Lantern",
            "Hollow", "Nine Stones", "Cold Spring", "Old Pine", "White Bone", "Drifting Cloud", "Lotus", "Iron Bell"};

    static String fallbackName(Kind kind, Rng rng) {
        String w = WORDS[rng.nextInt(WORDS.length)];
        return switch (kind) {
            case RUIN -> "The " + w + " Ruin";
            case CAVE -> w + " Cave";
            case CAVE_DWELLING -> "A Forgotten Cave Dwelling";
            case SHRINE -> "The " + w + " Shrine";
            case SPIRIT_VEIN -> w + " Spring";
            case VILLAGE -> w + " Village";
            case HIDDEN_MARKET -> "The " + w + " Market";
            case ROGUE_CAMP -> "The " + w + " Camp";
        };
    }

    private static final Map<Kind, String> LINES = Map.of(
            Kind.RUIN, "Broken walls of a sect that didn't survive the last war. Something still guards them.",
            Kind.CAVE, "A cave mouth behind a waterfall, warm with Qi, and not empty.",
            Kind.CAVE_DWELLING, "A cultivator lived and died here. Their formations are faded, not gone.",
            Kind.SHRINE, "A roadside shrine to a god nobody names anymore. The incense is still warm.",
            Kind.SPIRIT_VEIN, "A thread of spirit Qi rising through the stone. Sitting here, meditation comes easier.",
            Kind.VILLAGE, "A village the maps forgot, trading herbs and rumours with whoever finds it.",
            Kind.HIDDEN_MARKET, "A market that only opens to those who know the knock. Prices are high; questions aren't welcome.",
            Kind.ROGUE_CAMP, "Rogue cultivators camped round a fire, selling what they took from the dead.");

    static String fallbackLine(Kind kind, Rng rng) {
        return LINES.get(kind);
    }

    /** A settlement's shop: a village sells pills and materials, a hidden market fight items and breakthrough items, a camp gear. */
    public static ShopCatalog.Shop shop(Site s) {
        List<Integer> tiers = List.of(s.tier);
        List<ShopCatalog.Line> lines = new ArrayList<>();
        switch (s.kind) {
            case VILLAGE -> {
                lines.add(new ShopCatalog.Line(null, List.of(ItemCatalog.Kind.CULT_PILL, ItemCatalog.Kind.HEAL_PILL,
                        ItemCatalog.Kind.CLEANSE_PILL), tiers, List.of(ItemCatalog.Grade.LOW, ItemCatalog.Grade.MID)));
                lines.add(new ShopCatalog.Line(null, List.of(ItemCatalog.Kind.MATERIAL), tiers,
                        List.of(ItemCatalog.Grade.LOW, ItemCatalog.Grade.MID, ItemCatalog.Grade.HIGH)));
            }
            case HIDDEN_MARKET -> {
                lines.add(new ShopCatalog.Line(null, List.of(ItemCatalog.Kind.FIGHT_ITEM, ItemCatalog.Kind.BREAKTHROUGH,
                        ItemCatalog.Kind.FLAG), tiers, List.of(ItemCatalog.Grade.MID, ItemCatalog.Grade.HIGH, ItemCatalog.Grade.PEAK)));
                lines.add(new ShopCatalog.Line(null, List.of(ItemCatalog.Kind.ACCESSORY), tiers,
                        List.of(ItemCatalog.Grade.HIGH, ItemCatalog.Grade.PEAK)));
            }
            case ROGUE_CAMP -> lines.add(new ShopCatalog.Line(null, List.of(ItemCatalog.Kind.WEAPON, ItemCatalog.Kind.FOCUS,
                    ItemCatalog.Kind.ARMOUR, ItemCatalog.Kind.ACCESSORY), tiers,
                    List.of(ItemCatalog.Grade.LOW, ItemCatalog.Grade.MID, ItemCatalog.Grade.HIGH)));
            default -> {
                return null;
            }
        }
        return new ShopCatalog.Shop("site_" + s.id, s.name, s.region, lines, 1);
    }

    // ---- The AI's card ----

    public static final String ROLE = "xianxia.discovery";

    public static String prompt(Site s, String regionName, Set<String> usedNames) {
        return "A newly found " + s.kind.label() + " inside " + regionName + " (danger tier " + s.tier + " of 6).\n"
                + "Names already used in this world (don't repeat or echo them): " + String.join(", ", usedNames) + ".\n"
                + "Write its card.";
    }
}
