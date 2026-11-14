package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The infinite frontier (docs/games/xianxia/21-ai-discovery.md): uncharted exits at the map's edges that become new
 * regions when first travelled into. The engine rolls the skeleton (tier, terrain, enemies, materials, levels, the next
 * exits); the AI may name it and write its line, and a generated name stands in when it can't. Pure rules; the service
 * saves the result in the world's state.
 */
public final class Frontier {

    private Frontier() {
    }

    /** An uncharted exit: where it leaves from, the tiers it can lead to, and where it sits on the map. */
    public static class Slot {
        public String id;
        public String from;
        public int lo;
        public int hi;
        public int days;
        public int x;
        public int y;
        /** The region it became, once travelled into. */
        public String region;
        /** A dead end: an impassable range or a sealed ruin. */
        public boolean deadEnd;
        public String deadEndText;
        /** A coast: the way on is a sea voyage to a new continent. */
        public boolean coast;
        /** The continent it leads into (null: the first). */
        public String continent;

        public Slot() {
        }

        static Slot of(String id, String from, int lo, int hi, int days, int x, int y) {
            Slot s = new Slot();
            s.id = id;
            s.from = from;
            s.lo = lo;
            s.hi = hi;
            s.days = days;
            s.x = x;
            s.y = y;
            return s;
        }

        public boolean open() {
            return region == null && !deadEnd;
        }
    }

    /** A continent's size budget: past it, the frontier's exits stop opening new ones (the coasts come later). */
    public static final int CONTINENT_BUDGET = 30;
    /** About 1 in 6 exits is a dead end. */
    public static final int DEAD_END_IN = 6;

    /** The first continent's five uncharted exits (21-ai-discovery.md, The infinite frontier). */
    public static List<Slot> anchors() {
        List<Slot> out = new ArrayList<>();
        out.add(Slot.of("frontier_1", "misty_pine_hills", 1, 2, 3, -6, 92));
        out.add(Slot.of("frontier_2", "old_iron_mine", 1, 2, 3, 106, 92));
        out.add(Slot.of("frontier_3", "black_wind_forest", 2, 3, 3, 2, 62));
        out.add(Slot.of("frontier_4", "red_sand_desert", 3, 4, 4, 110, 58));
        out.add(Slot.of("frontier_5", "ancient_battlefield", 5, 6, 5, 24, 14));
        return out;
    }

    public enum Terrain {
        ISLES("Isles", "Archipelago", "Reefs"),
        TUNDRA("Wastes", "Tundra", "Icefields"),
        DUNES("Dunes", "Sands", "Wastes"),
        FLOATING("Sky Islands", "Floating Peaks", "Cloud Reaches"),
        FOREST("Woods", "Forest", "Thicket"),
        MOUNTAINS("Peaks", "Ridge", "Crags"),
        MARSH("Mire", "Fens", "Marsh"),
        PLAINS("Steppe", "Plain", "Grasslands"),
        CAVES("Caverns", "Hollows", "Deeps"),
        VALLEY("Valley", "Vale", "Gorge"),
        RUINS("Ruins", "Remnant", "Fallen Halls");

        private final String[] nouns;

        Terrain(String... nouns) {
            this.nouns = nouns;
        }
    }

    private static final String[] ADJECTIVES = {"Ashen", "Silent", "Withered", "Jade", "Crimson", "Hollow", "Nine-Coil",
            "Frostbound", "Drifting", "Broken", "Thousand-Echo", "Sunless", "Bitter", "Golden", "Weeping", "Iron", "Moonlit",
            "Coiled", "Pale", "Sleeping"};

    /** The four continent templates (21-ai-discovery.md, Continents): their name and the land they're made of. */
    public enum ContinentTemplate {
        ISLANDS("The Sea of Ten Thousand Isles", "An ocean of islands, each with its own sect and its own storms.",
                List.of(Terrain.ISLES, Terrain.MARSH, Terrain.FOREST, Terrain.CAVES),
                "The Drowned Gate", "A whirlpool that turns the wrong way, and the sky reflected in it is a different sky."),
        NORTH("The Frozen North", "A continent of ice and long nights, where Qi freezes in the lungs.",
                List.of(Terrain.TUNDRA, Terrain.MOUNTAINS, Terrain.CAVES, Terrain.VALLEY),
                "The Frozen Gate", "Northern lights that never set, hanging over a crack in the ice that goes up, not down."),
        DESERT("The Endless Dunes", "Sand over the bones of an empire that fell when the sky broke.",
                List.of(Terrain.DUNES, Terrain.RUINS, Terrain.VALLEY, Terrain.CAVES),
                "The Sun Gate", "A ring of black pillars where the sun stands still at noon, and the heavens lean close."),
        FLOATING("The Floating Mountains", "Mountains torn loose in the Sky War, still drifting on rivers of Qi.",
                List.of(Terrain.FLOATING, Terrain.MOUNTAINS, Terrain.RUINS, Terrain.FOREST),
                "The Sky Gate", "The highest island, where the sky is close enough to touch and something on the other side touches back.");

        public final String name;
        public final String line;
        public final List<Terrain> terrains;
        /** Its fixed feature: a gate to the heavens, its own Heaven's Rift. */
        public final String gateName;
        public final String gateLine;

        ContinentTemplate(String name, String line, List<Terrain> terrains, String gateName, String gateLine) {
            this.name = name;
            this.line = line;
            this.terrains = terrains;
            this.gateName = gateName;
            this.gateLine = gateLine;
        }
    }

    /** The controller of a region that is a gate to the heavens: Ascension can be attempted there. */
    public static final String GATE = "heavens_gate";

    /** A continent found by voyage: its id, template and name. */
    public static class Continent {
        public String id;
        public ContinentTemplate template;
        public String name;
        public String line;
        /** Its gate to the heavens has been found. */
        public boolean gate;

        public Continent() {
        }
    }

    /** A sea voyage's length in days. */
    public static final int VOYAGE_DAYS = 12;

    /** The continent the n-th voyage reaches (1 = the first new one): the templates in turn. */
    public static Continent continent(int n) {
        Continent c = new Continent();
        c.id = "continent_" + n;
        c.template = ContinentTemplate.values()[(n - 1) % ContinentTemplate.values().length];
        c.name = c.template.name + (n > ContinentTemplate.values().length ? " " + roman(1 + (n - 1) / ContinentTemplate.values().length) : "");
        c.line = c.template.line;
        return c;
    }

    private static String roman(int n) {
        return switch (n) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> String.valueOf(n);
        };
    }

    private static final Map<Terrain, String[]> LINES = Map.ofEntries(
            Map.entry(Terrain.ISLES, new String[]{"Islands strung across a grey sea, each one somebody's fortress.",
                    "Reefs and sea caves where the tide brings in more than fish."}),
            Map.entry(Terrain.TUNDRA, new String[]{"White silence to the horizon, and tracks in it that aren't wolves'.",
                    "Icefields where the cold is a kind of Qi, and it is hungry."}),
            Map.entry(Terrain.DUNES, new String[]{"Dunes that walk at night and bury whatever stops.",
                    "A sea of sand with the tops of towers showing through."}),
            Map.entry(Terrain.FLOATING, new String[]{"Islands of rock adrift in the clouds, chained together by old formations.",
                    "Peaks that float, and the long fall under them."}),
            Map.entry(Terrain.FOREST, new String[]{"Old trees grown so close the light comes through green and late.",
                    "A forest nobody has mapped, where the paths close behind you."}),
            Map.entry(Terrain.MOUNTAINS, new String[]{"Bare stone teeth above the clouds, and caves in every one.",
                    "Peaks where the wind carries Qi like snow."}),
            Map.entry(Terrain.MARSH, new String[]{"Still water, rotting reeds, and things that breathe under them.",
                    "A marsh that swallows roads, and the people who build them."}),
            Map.entry(Terrain.PLAINS, new String[]{"Grass to the horizon, and the bones of whatever crossed it last.",
                    "An open plain where you can see a storm, or a rider, a day off."}),
            Map.entry(Terrain.CAVES, new String[]{"A country underground, lit by glowing moss and older things.",
                    "Caverns that go down further than anyone has followed them."}),
            Map.entry(Terrain.VALLEY, new String[]{"A hidden valley with its own weather and its own rules.",
                    "A gorge so deep the river at its bottom is only a sound."}),
            Map.entry(Terrain.RUINS, new String[]{"The ruins of a sect that fell in the Sky War, still guarded.",
                    "Fallen halls under creeping vines; the formations are not all dead."}));

    private static final String[] DEAD_ENDS = {
            "The road ends at a range no road crosses: sheer, endless, and humming with an old killing formation.",
            "Beyond the last ridge, the land simply stops: a sealed ruin, its gate fused shut by heavenly fire.",
            "A forbidden zone. The air is wrong, the Qi is wrong, and something on the far side is watching. You turn back."};

    /** The skeleton of a new region, and the exits it opens. */
    public record Generated(RegionCatalog.Region region, Terrain terrain, List<RegionCatalog.Road> roads, List<Slot> slots) {
    }

    /** A new region's tier: its parent's −1, 0 or +1 (weights 15 / 45 / 40), within the exit's range and 1–6. */
    public static int tier(int parentTier, Slot slot, Rng rng) {
        int r = rng.nextInt(100);
        int t = parentTier + (r < 15 ? -1 : r < 60 ? 0 : 1);
        t = Math.max(slot.lo, Math.min(slot.hi, t));
        return Math.max(1, Math.min(6, t));
    }

    /**
     * Builds the region an exit leads to: its tier, terrain, enemies (bestiary templates of its tier), materials (of its
     * tier), enemy levels (the span of the hand-made regions of that tier), and 1–3 new exits beyond it unless the
     * continent is full.
     */
    public static Generated generate(Slot slot, RegionCatalog.Region parent, RegionCatalog catalog, Bestiary bestiary,
                                     ItemCatalog items, int index, int regionCount, Rng rng) {
        return generate(slot, parent, catalog, bestiary, items, index, regionCount, null, rng);
    }

    /**
     * As above, on a continent: {@code template} (null on the first) sets the terrains. {@code regionCount} is how many
     * regions the continent has; once it's full, the new region's far side is a coast.
     */
    public static Generated generate(Slot slot, RegionCatalog.Region parent, RegionCatalog catalog, Bestiary bestiary,
                                     ItemCatalog items, int index, int regionCount, ContinentTemplate template, Rng rng) {
        int tier = tier(parent.tier(), slot, rng);
        List<Terrain> terrains = template != null ? template.terrains
                : List.of(Terrain.FOREST, Terrain.MOUNTAINS, Terrain.MARSH, Terrain.PLAINS, Terrain.CAVES, Terrain.VALLEY, Terrain.RUINS);
        Terrain terrain = terrains.get(rng.nextInt(terrains.size()));
        String id = "gen_" + index;

        // Enemies: templates of the tier (or the nearest tier that has some)
        List<Bestiary.Template> pool = new ArrayList<>();
        for (int d = 0; d <= 5 && pool.isEmpty(); d++) {
            for (Bestiary.Template t : bestiary.templates()) {
                if (Math.abs(t.tier() - tier) == d && !t.id().equals("tribulation_lightning") && !t.id().equals("drowned_king")) pool.add(t);
            }
        }
        List<RegionCatalog.FightEntry> fights = new ArrayList<>();
        int kinds = Math.min(pool.size(), 3 + rng.nextInt(2));
        for (int i = 0; i < kinds; i++) {
            Bestiary.Template t = pool.remove(rng.nextInt(pool.size()));
            fights.add(new RegionCatalog.FightEntry(t.id(), 30 - i * 5, false, null));
        }
        if (!fights.isEmpty()) {
            RegionCatalog.FightEntry first = fights.getFirst();
            fights.add(new RegionCatalog.FightEntry(first.template(), 8, true, null));
        }

        // Materials of the tier
        List<String> materials = new ArrayList<>();
        for (ItemCatalog.ItemDef def : items.items()) {
            if (def.kind() == ItemCatalog.Kind.MATERIAL && def.tierOrOne() == tier && !def.id().endsWith("beast_core")) materials.add(def.id());
        }
        List<RegionCatalog.GatherEntry> gather = new ArrayList<>();
        int mats = Math.min(materials.size(), 2 + rng.nextInt(2));
        for (int i = 0; i < mats; i++) gather.add(new RegionCatalog.GatherEntry(materials.remove(rng.nextInt(materials.size())), 50 - i * 10));

        // Enemy levels: the span of the hand-made regions of this tier
        int lo = 60;
        int hi = 1;
        for (RegionCatalog.Region r : catalog.regions()) {
            if (r.tier() != tier || r.levels() == null) continue;
            lo = Math.min(lo, r.levels().get(0));
            hi = Math.max(hi, r.levels().get(1));
        }
        if (lo > hi) {
            lo = Math.max(1, (tier - 1) * 10 - 1);
            hi = Math.min(60, tier * 10 - 2);
        }

        Map<String, Integer> encounters = new LinkedHashMap<>(parent.encounters());
        if (encounters.isEmpty()) encounters = Map.of("FIGHT", 45, "GATHER", 30, "DISCOVERY", 15, "STORY", 10);
        encounters.put("MEETING", 0);

        String continent = slot.continent != null ? slot.continent : parent.continent();
        RegionCatalog.Region region = new RegionCatalog.Region(id, fallbackName(terrain, rng), tier, null,
                fallbackLine(terrain, rng), encounters, fights, gather, slot.x, slot.y, List.of(lo, hi), continent);
        List<RegionCatalog.Road> roads = List.of(new RegionCatalog.Road(slot.from, id, slot.coast ? VOYAGE_DAYS : slot.days));

        // New exits beyond it, away from the continent's heart
        List<Slot> slots = new ArrayList<>();
        if (regionCount >= CONTINENT_BUDGET) {
            // The continent is full: its far side is a coast, and the way on is the sea
            Slot coast = Slot.of(id + "_coast", id, Math.max(1, tier - 1), Math.min(6, tier + 1), VOYAGE_DAYS,
                    slot.x < 50 ? slot.x - 12 : slot.x + 12, slot.y);
            coast.coast = true;
            slots.add(coast);
        } else {
            int n = 1 + rng.nextInt(3);
            int dirX = slot.x < 50 ? -1 : 1;
            for (int i = 0; i < n; i++) {
                int x = slot.x + dirX * (10 + rng.nextInt(8));
                int y = Math.max(0, Math.min(100, slot.y + (i - n / 2) * 12 + rng.nextInt(7) - 3));
                int days = Math.min(6, slot.days + rng.nextInt(2));
                slots.add(Slot.of(id + "_" + (i + 1), id, Math.max(1, tier - 1), Math.min(6, tier + 1), days, x, y));
            }
        }
        return new Generated(region, terrain, roads, slots);
    }

    /** Whether this exit is a dead end (rolled when first travelled into). */
    public static boolean rollDeadEnd(Rng rng) {
        return rng.nextInt(DEAD_END_IN) == 0;
    }

    public static String deadEndText(Rng rng) {
        return DEAD_ENDS[rng.nextInt(DEAD_ENDS.length)];
    }

    public static String fallbackName(Terrain terrain, Rng rng) {
        return "The " + ADJECTIVES[rng.nextInt(ADJECTIVES.length)] + " " + terrain.nouns[rng.nextInt(terrain.nouns.length)];
    }

    public static String fallbackLine(Terrain terrain, Rng rng) {
        String[] lines = LINES.get(terrain);
        return lines[rng.nextInt(lines.length)];
    }

    // ---- The AI's card (21-ai-discovery.md, The discovery call) ----

    public static final String ROLE = "xianxia.discovery";

    public static final String SYSTEM = """
            You name newly discovered places in a dark xianxia world: the Broken Sky Continent, whose heavens were split \
            in an ancient war between immortals. Qi grows thinner every age; sects fight over ruins and spirit veins; \
            mortals live under them. Names are plain English renderings of Chinese-style names ("Withered Lotus Marsh", \
            "Nine-Coil Ridge"), never transliterated Chinese, never modern words, never names from existing novels. \
            You answer with one JSON object and nothing else: {"name": "...", "line": "..."}. \
            name: 2 to 4 words. line: one sentence of 8 to 25 words about what the place is like and what is dangerous \
            there. No numbers, no stats, no rewards.""";

    public static String prompt(Generated g, String parentName, Set<String> usedNames, List<String> enemyNames) {
        return "A new region, reached from " + parentName + ".\n"
                + "Terrain: " + g.terrain().name().toLowerCase(Locale.ROOT) + ". Danger tier " + g.region().tier() + " of 6.\n"
                + "What lives there: " + String.join(", ", enemyNames) + ".\n"
                + "Names already used in this world (don't repeat or echo them): " + String.join(", ", usedNames) + ".\n"
                + "Write its card.";
    }

    private static final Pattern NAME = Pattern.compile("[A-Za-z][A-Za-z' -]{2,38}[A-Za-z]");

    /** The card's name and line when they pass the rules, else null (the generated ones stand). */
    public static String[] validate(String name, String line, Set<String> usedNames) {
        if (name == null || line == null) return null;
        name = name.trim();
        line = line.trim();
        if (!NAME.matcher(name).matches()) return null;
        int words = name.split("\\s+").length;
        if (words < 2 || words > 5) return null;
        for (String used : usedNames) if (used.equalsIgnoreCase(name)) return null;
        if (line.length() < 20 || line.length() > 220 || line.matches(".*\\d.*")) return null;
        return new String[]{name, line};
    }
}
