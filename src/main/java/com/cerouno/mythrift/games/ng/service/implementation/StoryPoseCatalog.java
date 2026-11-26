package com.cerouno.mythrift.games.ng.service.implementation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Explicit positions with their tested tags (the player, 2026-11-26): 19 positions, each with variants (shared holds such
 * as hands on hips, hair pull, breast grab) and the views that drew them right. The picture menu names the closest
 * position and variant for an explicit moment, and their tags replace whatever pose the menu writer wrote, so the picture
 * draws what was tested. Read from resources/story/pose-catalog.json.
 */
@Component
public class StoryPoseCatalog {

    private static final Logger log = LoggerFactory.getLogger(StoryPoseCatalog.class);
    static final String FILE = "story/pose-catalog.json";

    public record Variant(String id, String tags, boolean pov) {
    }

    /** face: "outOfFrame" when "head out of frame" hid the player's face in the tests; "none" otherwise. */
    public record Pose(String id, String name, String base, String neg, String sex, List<String> views, String face,
                       Map<String, Variant> variants) {
        public Variant variant(String id) {
            if (id != null && variants.containsKey(id.trim())) return variants.get(id.trim());
            if (variants.containsKey("base")) return variants.get("base");
            return variants.values().iterator().next();
        }
    }

    private final Map<String, Pose> poses;

    public StoryPoseCatalog() {
        this(read());
    }

    StoryPoseCatalog(List<Pose> poses) {
        Map<String, Pose> m = new LinkedHashMap<>();
        for (Pose p : poses) m.put(p.id(), p);
        this.poses = m;
    }

    public Pose pose(String id) {
        return id == null ? null : poses.get(id.trim());
    }

    public List<Pose> poses() {
        return List.copyOf(poses.values());
    }

    /** The catalog as the menu writer reads it: each position's id, name and variant ids. */
    public String menuList() {
        StringBuilder out = new StringBuilder();
        for (Pose p : poses.values()) {
            out.append("- ").append(p.id()).append(": ").append(p.name()).append(" (holds: ")
                    .append(String.join(", ", p.variants().keySet())).append(")\n");
        }
        return out.toString().trim();
    }

    /** Every tag the catalog uses for a position or a view, so the menu writer's own position tags can be taken out. */
    Set<String> positionWords() {
        Set<String> out = new LinkedHashSet<>();
        for (Pose p : poses.values()) {
            addWords(out, p.base());
            for (String v : p.views()) addWords(out, v);
            for (Variant v : p.variants().values()) addWords(out, v.tags());
        }
        return out;
    }

    static void addWords(Set<String> out, String tags) {
        if (tags == null) return;
        for (String t : tags.split(",")) {
            String w = bare(t);
            if (!w.isEmpty()) out.add(w);
        }
    }

    /** "(doggystyle:1.2)" as "doggystyle". */
    static String bare(String tag) {
        String t = tag.trim();
        if (t.startsWith("(") && t.endsWith(")") && t.contains(":")) t = t.substring(1, t.lastIndexOf(':'));
        return t.trim().toLowerCase(Locale.ROOT);
    }

    private static List<Pose> read() {
        try (InputStream in = StoryPoseCatalog.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                log.warn("Pose catalog {} not found: explicit pictures keep the menu writer's own pose tags", FILE);
                return List.of();
            }
            return parse(JsonMapper.builder().build().readTree(in));
        } catch (Exception e) {
            log.warn("Pose catalog {} unreadable: {}", FILE, e.getMessage());
            return List.of();
        }
    }

    static List<Pose> parse(JsonNode root) {
        List<Pose> out = new ArrayList<>();
        for (JsonNode n : root.path("positions")) {
            String id = n.path("id").asText("").trim();
            if (id.isEmpty()) continue;
            List<String> views = new ArrayList<>();
            for (JsonNode v : n.path("views")) if (!v.asText("").isBlank()) views.add(v.asText().trim());
            Map<String, Variant> variants = new LinkedHashMap<>();
            for (Map.Entry<String, JsonNode> e : n.path("variants").properties()) {
                variants.put(e.getKey(), new Variant(e.getKey(), e.getValue().path("tags").asText("").trim(),
                        e.getValue().path("pov").asBoolean(false)));
            }
            if (variants.isEmpty()) continue;
            out.add(new Pose(id, n.path("name").asText(id), n.path("base").asText("").trim(), n.path("neg").asText("").trim(),
                    n.path("sex").asText("").trim(), List.copyOf(views), n.path("face").asText("none"), variants));
        }
        return out;
    }
}
