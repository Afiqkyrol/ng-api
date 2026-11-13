package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Enemy templates, read from {@code bestiary.json} (docs/games/xianxia/22-bestiary.md). */
public final class Bestiary {

    public enum Kind { BEAST, PERSON, UNDEAD }

    /**
     * @param root     QI, BODY or ANY (the picked branch's root)
     * @param element  the element, or ANY (the branch's own element, else random)
     * @param levels   the root level range at spawn, [min, max]
     * @param branches one is picked at spawn
     * @param depth    HALF: the branch at half the root level; FULL: at the root level
     * @param focus    stat weights, or null for a random pair
     * @param skills   taken while the branch level reaches them; null: the branch's own skills
     * @param group    how many spawn together, [min, max]
     * @param drop     the family material a beast leaves, or null
     */
    public record Template(String id, String name, Kind kind, String root, String element, int tier, List<Integer> levels,
                           List<String> branches, String depth, Map<Stat, Integer> focus, List<String> skills,
                           List<Integer> group, String drop) {
        public int minLevel() {
            return levels.get(0);
        }

        public int maxLevel() {
            return levels.get(1);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Template> templates) {
    }

    private final Map<String, Template> templates = new LinkedHashMap<>();

    private Bestiary(File file, Content content) {
        for (Template t : file.templates()) {
            templates.put(t.id(), t);
            t.branches().forEach(content::branch);
            if (t.skills() != null) t.skills().forEach(content::skill);
        }
    }

    public static Bestiary load(Content content) {
        return new Bestiary(Content.read(Content.mapper(), "bestiary.json", new TypeReference<File>() {
        }), content);
    }

    public Template template(String id) {
        Template t = templates.get(id);
        if (t == null) throw new IllegalArgumentException("Unknown enemy template " + id);
        return t;
    }

    public List<Template> templates() {
        return List.copyOf(templates.values());
    }
}
