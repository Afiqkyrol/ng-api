package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.grid.legacy.content.Content;
import com.cerouno.mythrift.games.xianxia.grid.legacy.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.grid.legacy.model.Build;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.grid.legacy.model.Profile;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Ai;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Builds a dev fight (the grid simulator): the player's build, up to 2 companions and the test enemies of
 * prototype/grid-combat.md, with numbers from the same stat profile the game uses.
 */
public final class GridSetup {

    public static final List<String> ENEMIES = List.of("boar", "wolf", "archer", "fire_toad", "thunder_eel", "dummy");
    public static final List<String> ALLIES = List.of("spear_ally", "water_ally", "lightning_ally");
    public static final List<String> WEAPONS = List.of("NONE", "SWORD", "SPEAR", "BOW");

    /** What the dev screen asks for. Art levels 0–10 (realm 1 is built); roots 0–10. */
    public record Spec(int qi, int body, int water, int spear, int lightning, String weapon, List<String> allies,
                       List<String> enemies, int enemyLevel, long seed, int obstacles) {
    }

    private GridSetup() {
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static GridFight create(Spec spec, Content content) {
        return create(spec, content, false);
    }

    /**
     * As above; with {@code aiPlayer}, the AI plays your fighter too (a charger with a spear art, otherwise a
     * skirmisher), so the fight plays out at once: the headless simulator.
     */
    public static GridFight create(Spec spec, Content content, boolean aiPlayer) {
        Random rng = new Random(spec.seed());
        Board board = Board.generate(rng, clamp(spec.obstacles(), 0, 60));
        List<GFighter> all = new ArrayList<>();
        int qi = clamp(spec.qi(), 0, 10);
        int body = clamp(spec.body(), 0, 10);
        if (qi == 0 && body == 0) body = 1;
        Map<String, Integer> arts = new LinkedHashMap<>();
        if (spec.water() > 0) arts.put("water", clamp(spec.water(), 0, qi));
        if (spec.lightning() > 0) arts.put("lightning", clamp(spec.lightning(), 0, qi));
        if (spec.spear() > 0) arts.put("spear", clamp(spec.spear(), 0, body));
        arts.values().removeIf(v -> v <= 0);
        Element root = arts.getOrDefault("lightning", 0) > arts.getOrDefault("water", 0) ? Element.LIGHTNING : Element.WATER;
        String weapon = WEAPONS.contains(spec.weapon()) ? spec.weapon() : "NONE";
        Ai you = !aiPlayer ? Ai.PLAYER : arts.getOrDefault("spear", 0) >= Math.max(arts.getOrDefault("water", 0), arts.getOrDefault("lightning", 0)) ? Ai.CHARGER : Ai.SKIRMISHER;
        GFighter player = fighter(1, "You", 0, you, weapon, root, qi, body, arts, new Pos(1, 7), content, 1);
        player.style = arts.getOrDefault("spear", 0) >= Math.max(arts.getOrDefault("water", 0), arts.getOrDefault("lightning", 0)) ? Ai.CHARGER : Ai.SKIRMISHER;
        all.add(player);

        int id = 2;
        List<Pos> allySpots = List.of(new Pos(1, 5), new Pos(1, 9), new Pos(0, 6), new Pos(0, 8));
        int level = Math.max(1, Math.max(qi, body));
        List<String> allies = spec.allies() == null ? List.of() : spec.allies().stream().filter(ALLIES::contains).limit(2).toList();
        for (int i = 0; i < allies.size(); i++) all.add(ally(id++, allies.get(i), level, allySpots.get(i), content));

        List<String> enemies = spec.enemies() == null || spec.enemies().isEmpty() ? List.of("boar")
                : spec.enemies().stream().filter(ENEMIES::contains).limit(5).toList();
        int el = clamp(spec.enemyLevel() <= 0 ? level : spec.enemyLevel(), 1, 10);
        List<Pos> enemySpots = List.of(new Pos(18, 7), new Pos(18, 9), new Pos(18, 5), new Pos(19, 8), new Pos(19, 6), new Pos(19, 10));
        Map<String, Integer> count = new LinkedHashMap<>();
        for (int i = 0; i < enemies.size(); i++) {
            String key = enemies.get(i);
            int n = count.merge(key, 1, Integer::sum);
            all.add(enemy(id++, key, n, el, enemySpots.get(i), content));
        }
        GridFight fight = new GridFight(board, all, spec.seed() * 31 + 7);
        fight.runAi();
        return fight;
    }

    private static GFighter fighter(int id, String name, int side, Ai ai, String weapon, Element root, int qi, int body,
                                    Map<String, Integer> arts, Pos pos, Content content, double hpScale) {
        Map<String, Integer> levels = new LinkedHashMap<>();
        levels.put(Realms.QI, qi);
        levels.put(Realms.BODY, body);
        arts.forEach((k, v) -> {
            if (content.branch(k) != null) levels.put(k, v);
        });
        Profile p = ProfileCalculator.compute(new Build(name, root, levels, Map.of(), Map.of(), List.of()), content);
        double total = Math.max(1, p.stats().physique() + p.stats().essence() + p.stats().divineSense() + p.stats().agility()
                + p.stats().comprehension() + p.stats().daoHeart());
        double agiShare = p.stats().agility() / total;
        List<String> skills = new ArrayList<>();
        for (String art : List.of("water", "spear", "lightning")) skills.addAll(GSkill.ofArt(art, arts.getOrDefault(art, 0)));
        return new GFighter(id, name, side, ai, weapon, root, arts, skills, pos, (int) Math.round(p.maxHp() * hpScale),
                p.barrier(), p.attack(), p.physDef(), p.spellDef(), p.crit(), Math.max(0.1, Math.min(0.6, 0.2 + 0.6 * agiShare)),
                p.ap(), p.stats().agility());
    }

    private static GFighter ally(int id, String key, int level, Pos pos, Content content) {
        int art = Math.min(10, level);
        return switch (key) {
            case "spear_ally" -> fighter(id, "Spear companion", 0, Ai.CHARGER, "SPEAR", Element.METAL, 0, level, Map.of("spear", art), pos, content, 1);
            case "lightning_ally" -> fighter(id, "Lightning companion", 0, Ai.SKIRMISHER, "NONE", Element.LIGHTNING, level, 0, Map.of("lightning", art), pos, content, 1);
            default -> fighter(id, "Water companion", 0, Ai.SKIRMISHER, "NONE", Element.WATER, level, 0, Map.of("water", art), pos, content, 1);
        };
    }

    private static GFighter enemy(int id, String key, int n, int level, Pos pos, Content content) {
        String suffix = n > 1 ? " " + n : "";
        GFighter base = switch (key) {
            case "wolf" -> fighter(id, "Wolf" + suffix, 1, Ai.CHARGER, "NONE", null, Math.max(1, level - 2), Math.max(1, level - 2), Map.of(), pos, content, 0.8);
            case "archer" -> fighter(id, "Bandit archer" + suffix, 1, Ai.SKIRMISHER, "BOW", null, Math.max(1, level - 1), Math.max(1, level - 1), Map.of(), pos, content, 0.9);
            case "fire_toad" -> fighter(id, "Fire toad" + suffix, 1, Ai.SKIRMISHER, "NONE", Element.FIRE, Math.max(1, level - 1), Math.max(1, level - 1), Map.of("fire", 1), pos, content, 1);
            case "thunder_eel" -> fighter(id, "Thunder eel" + suffix, 1, Ai.SKIRMISHER, "NONE", Element.LIGHTNING, Math.max(1, level - 1), Math.max(1, level - 1), Map.of("lightning", 1), pos, content, 1);
            case "dummy" -> fighter(id, "Training dummy" + suffix, 1, Ai.DUMMY, "NONE", null, 0, level, Map.of(), pos, content, 5);
            default -> fighter(id, "Boar" + suffix, 1, Ai.CHARGER, "NONE", Element.EARTH, level, level, Map.of(), pos, content, 1.2);
        };
        List<String> skills = switch (key) {
            case "boar" -> List.of("gore");
            case "fire_toad" -> List.of("fire_spit");
            case "thunder_eel" -> List.of("spark");
            default -> List.of();
        };
        return new GFighter(base.id, base.name, base.side, base.ai, base.weapon, base.element, base.arts, skills, base.pos,
                base.maxHp, base.maxBarrier, base.attack, base.physDef, base.spellDef, base.crit, base.dodge, base.apPerTurn, base.initiative);
    }
}
