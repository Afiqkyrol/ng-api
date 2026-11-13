package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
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
     * @param encounters weights per {@link Encounters.Result}
     * @param x          where it sits on the map, 0–100 from the west (null: placed by tier)
     * @param y          0–100 from the north
     */
    public record Region(String id, String name, int tier, String controller, String line, Map<String, Integer> encounters,
                         List<FightEntry> fights, List<GatherEntry> gather, Integer x, Integer y) {
        public Region {
            encounters = encounters == null ? Map.of() : Map.copyOf(encounters);
            fights = fights == null ? List.of() : List.copyOf(fights);
            gather = gather == null ? List.of() : List.copyOf(gather);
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
