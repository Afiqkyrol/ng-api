package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Origins and the first life's fixed starts, read from {@code origins.json} (docs/games/xianxia/08-origins-and-roots.md,
 * 28-first-hour.md).
 */
public final class OriginCatalog {

    /** One origin: where a life starts, its +4 stats, which root starts at Lv 1, and what it carries. */
    public record Origin(String id, String name, String startRoot, String region, Map<Stat, Integer> stats,
                         Map<String, Integer> items, long stones, String sect, Map<String, Integer> manuals) {
        public Origin {
            stats = stats == null ? Map.of() : Map.copyOf(stats);
            items = items == null ? Map.of() : Map.copyOf(items);
            manuals = manuals == null ? Map.of() : Map.copyOf(manuals);
        }
    }

    /** A designed first-life start: an origin with fixed roots and constitution. */
    public record FirstLifeStart(String key, String title, String line, String origin, int rootCount,
                                 List<Element> elements, Constitution constitution) {
    }

    private record File(List<Origin> origins, List<FirstLifeStart> firstLife) {
    }

    private final Map<String, Origin> origins = new LinkedHashMap<>();
    private final List<FirstLifeStart> firstLife;

    private OriginCatalog(File file) {
        file.origins().forEach(o -> origins.put(o.id(), o));
        this.firstLife = List.copyOf(file.firstLife());
        for (FirstLifeStart start : firstLife) {
            if (!origins.containsKey(start.origin())) throw new IllegalStateException(start.key() + ": unknown origin " + start.origin());
            if (start.elements().size() != start.rootCount()) throw new IllegalStateException(start.key() + ": rootCount doesn't match elements");
        }
    }

    public static OriginCatalog load() {
        return new OriginCatalog(Content.read(Content.mapper(), "origins.json", new TypeReference<File>() {
        }));
    }

    public Origin origin(String id) {
        Origin origin = origins.get(id);
        if (origin == null) throw new IllegalArgumentException("Unknown origin " + id);
        return origin;
    }

    public List<Origin> origins() {
        return List.copyOf(origins.values());
    }

    public List<FirstLifeStart> firstLife() {
        return firstLife;
    }
}
