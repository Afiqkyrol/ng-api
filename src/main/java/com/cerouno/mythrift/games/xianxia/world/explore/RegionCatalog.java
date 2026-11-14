package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The regions and roads of the map, read from {@code regions.json} (docs/games/xianxia/12-world-map.md). */
public final class RegionCatalog {

    /** A fight in a region's encounter table: a bestiary template, with a name for this place and whether it's elite. */
    public record FightEntry(String template, int weight, boolean elite, String name) {
    }

    public record GatherEntry(String item, int weight) {
    }

    /**
     * The levels of the enemies a region's encounters bring (12-world-map.md, Enemy levels): {@code lo} to {@code hi}, the
     * lower the likelier (weights hi − level + 1), and a small chance of one above the range.
     */
    public record LevelRange(int lo, int hi) {
        /** The chance an enemy comes from above the range, by 1 to 3 levels (weights 3, 2, 1). */
        public static final double ABOVE_CHANCE = 0.05;

        public LevelRange {
            if (lo < 1 || hi < lo || hi > Realms.MAX_LEVEL) throw new IllegalArgumentException("Bad level range " + lo + "-" + hi);
        }

        public int roll(Rng rng) {
            if (rng.chance(ABOVE_CHANCE)) {
                int r = rng.nextInt(6);
                return Math.min(Realms.MAX_LEVEL, hi + (r < 3 ? 1 : r < 5 ? 2 : 3));
            }
            int n = hi - lo + 1;
            int r = rng.nextInt(n * (n + 1) / 2);
            for (int level = lo; level <= hi; level++) {
                int weight = hi - level + 1;
                if (r < weight) return level;
                r -= weight;
            }
            return hi;
        }

        /** "Qi Condensation 1–5", or "Qi Condensation 8 – Foundation Establishment 4" across a breakthrough. */
        public String label() {
            int loRealm = Realms.realm(lo);
            int hiRealm = Realms.realm(hi);
            int loLayer = (lo - 1) % 10 + 1;
            int hiLayer = (hi - 1) % 10 + 1;
            if (loRealm == hiRealm) return Realms.qiName(loRealm) + " " + loLayer + "–" + hiLayer;
            return Realms.qiName(loRealm) + " " + loLayer + " – " + Realms.qiName(hiRealm) + " " + hiLayer;
        }
    }

    /**
     * @param encounters weights per {@link Encounters.Result}
     * @param x          where it sits on the map, 0–100 from the west (null: placed by tier)
     * @param y          0–100 from the north
     * @param levels     [lo, hi]: the levels its enemies come at (null: set against the player, the old rule)
     * @param continent  the continent it's on (null: the first, the Broken Sky Continent)
     */
    public record Region(String id, String name, int tier, String controller, String line, Map<String, Integer> encounters,
                         List<FightEntry> fights, List<GatherEntry> gather, Integer x, Integer y, List<Integer> levels,
                         String continent) {
        public static final String FIRST_CONTINENT = "broken_sky";

        public String continentOrFirst() {
            return continent == null ? FIRST_CONTINENT : continent;
        }

        public Region named(String newName, String newLine) {
            return new Region(id, newName, tier, controller, newLine, encounters, fights, gather, x, y, levels, continent);
        }

        public Region ruledBy(String sect) {
            return new Region(id, name, tier, sect, line, encounters, fights, gather, x, y, levels, continent);
        }

        public Region {
            encounters = encounters == null ? Map.of() : Map.copyOf(encounters);
            fights = fights == null ? List.of() : List.copyOf(fights);
            gather = gather == null ? List.of() : List.copyOf(gather);
            if (levels != null && levels.size() != 2) throw new IllegalArgumentException(id + ": levels is [lo, hi]");
            levels = levels == null ? null : List.copyOf(levels);
            if (levels != null) new LevelRange(levels.get(0), levels.get(1));
        }

        /** Its enemy levels, or null when it has none set. */
        public LevelRange levelRange() {
            return levels == null ? null : new LevelRange(levels.get(0), levels.get(1));
        }
    }

    /** A road both ways; {@link #roadsFrom} gives it with {@code from} set to where the traveller stands. */
    public record Road(String from, String to, int days) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Region> regions, List<Road> roads) {
    }

    private final Map<String, Region> regions = new LinkedHashMap<>();
    private final List<Road> roads;

    private RegionCatalog(File file, Bestiary bestiary) {
        file.regions().forEach(r -> regions.put(r.id(), r));
        this.roads = List.copyOf(file.roads());
        for (Road road : roads) {
            if (!regions.containsKey(road.from()) || !regions.containsKey(road.to())) {
                throw new IllegalStateException("Road " + road + " leads to an unknown region");
            }
        }
        for (Region region : regions.values()) {
            for (FightEntry fight : region.fights()) bestiary.template(fight.template());
        }
    }

    private RegionCatalog(Map<String, Region> regions, List<Road> roads) {
        this.regions.putAll(regions);
        this.roads = List.copyOf(roads);
    }

    /** This map with a world's discovered regions and roads added (21-ai-discovery.md). */
    public RegionCatalog with(List<Region> extra, List<Road> extraRoads) {
        if ((extra == null || extra.isEmpty()) && (extraRoads == null || extraRoads.isEmpty())) return this;
        Map<String, Region> all = new LinkedHashMap<>(regions);
        if (extra != null) extra.forEach(r -> all.put(r.id(), r));
        List<Road> allRoads = new ArrayList<>(roads);
        if (extraRoads != null) allRoads.addAll(extraRoads);
        return new RegionCatalog(all, allRoads);
    }

    public static RegionCatalog load(Bestiary bestiary) {
        return new RegionCatalog(Content.read(Content.mapper(), "regions.json", new TypeReference<File>() {
        }), bestiary);
    }

    public Region region(String id) {
        Region region = regions.get(id);
        if (region == null) throw new IllegalArgumentException("Unknown region " + id);
        return region;
    }

    public boolean has(String id) {
        return id != null && regions.containsKey(id);
    }

    public List<Region> regions() {
        return List.copyOf(regions.values());
    }

    public List<Road> roads() {
        return roads;
    }

    public List<Road> roadsFrom(String id) {
        List<Road> out = new ArrayList<>();
        for (Road road : roads) {
            if (road.from().equals(id)) out.add(road);
            else if (road.to().equals(id)) out.add(new Road(id, road.from(), road.days()));
        }
        return out;
    }

    public Optional<Road> road(String from, String to) {
        return roadsFrom(from).stream().filter(r -> r.to().equals(to)).findFirst();
    }
}
