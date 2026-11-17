package com.cerouno.mythrift.games.xianxia.world.art;

import com.cerouno.mythrift.games.xianxia.common.Element;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The combat arts of the live game on the v0.5 rules (docs/games/xianxia/30-engine-switch.md, stage 3), read from
 * {@code arts.json}: the arts the battle5 engine has kits for (12 with Blood), their 8 battle skills (ids shared with the kits) and
 * the reward of every level (from each art's doc). The old engine's {@code branches.json} and {@code skills.json} stay
 * for the grid prototype only.
 */
public final class ArtCatalog {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ArtSkill(String id, String name, String kind, int ap, int cooldown, int level, boolean targetsEnemy, String effect) {
        /** A battle skill (one of the art's eight); "upgrade" actions (Corpse's Grasping Dead) come with an upgrade level. */
        public boolean battle() {
            return !"upgrade".equals(kind);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ArtLevel(int level, String type, String text) {
    }

    /**
     * An art: its id (the battle5 kit's), name, root ({@code qi_refining} or {@code body_refining}), element (null for
     * none: the root rule caps an element art at Lv 30 without the matching spirit root), attack, role and mechanic.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ArtDef(String id, String name, String root, Element element, String attack, String role, String mechanic,
                         String doc, List<ArtSkill> skills, List<ArtLevel> levels) {
        /** The skills learned at an art level, in the order they're learned. */
        public List<ArtSkill> skillsAt(int level) {
            List<ArtSkill> out = new ArrayList<>();
            for (ArtSkill s : skills) if (s.level() <= level) out.add(s);
            return out;
        }

        public ArtSkill skill(String id) {
            for (ArtSkill s : skills) if (s.id().equals(id)) return s;
            return null;
        }
    }

    record File(List<ArtDef> arts) {
    }

    private final Map<String, ArtDef> arts = new LinkedHashMap<>();

    private ArtCatalog(List<ArtDef> list) {
        for (ArtDef a : list) arts.put(a.id(), a);
    }

    private static volatile ArtCatalog shared;

    /** The catalog, loaded once (it is static data). */
    public static ArtCatalog shared() {
        ArtCatalog c = shared;
        if (c == null) shared = c = load();
        return c;
    }

    public static ArtCatalog load() {
        return new ArtCatalog(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "arts.json", new TypeReference<File>() {
        }).arts());
    }

    public List<ArtDef> all() {
        return List.copyOf(arts.values());
    }

    /** The art, or null when the id isn't one of the arts. */
    public ArtDef find(String id) {
        return id == null ? null : arts.get(id);
    }

    public ArtDef get(String id) {
        ArtDef a = find(id);
        if (a == null) throw new IllegalArgumentException("Unknown art " + id);
        return a;
    }

    public boolean isArt(String id) {
        return find(id) != null;
    }

    /** The art a skill id belongs to (skill ids are unique within an art; the first art that has it otherwise). */
    public ArtDef artOfSkill(String artColonSkill) {
        int c = artColonSkill.indexOf(':');
        return c < 0 ? null : find(artColonSkill.substring(0, c));
    }

    /**
     * The nearest of the arts for an old art id (30-engine-switch.md, The mapping), used for NPCs, enemies, sects and
     * kept insights that named a removed art, until it's remade. A new art's own id maps to itself.
     */
    public static String nearest(String old) {
        if (old == null) return null;
        return switch (old) {
            case "lightning", "thunder" -> "thunder";
            case "ghost", "corpse" -> "corpse";
            case "sword" -> "sword";
            case "fire" -> "fire";
            case "water", "wood" -> "water";
            case "fist" -> "fist";
            case "iron_body", "iron", "earth", "shield", "bloodline" -> "iron";
            case "spear", "staff" -> "spear";
            case "shadow", "wind", "hidden_weapons", "archery" -> "shadow";
            case "saber" -> "saber";
            case "blood" -> "blood";
            case "ice" -> "ice";
            case "metal" -> "sword";
            case "light", "sound", "illusion" -> "water";
            case "dark", "beast" -> "thunder";
            default -> null;
        };
    }
}
