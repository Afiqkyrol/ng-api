package com.cerouno.mythrift.games.xianxia.grid;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A grid skill (prototype/grid-combat.md, First arts): what it costs and where it can be aimed. What it does is in
 * {@link GridFight}'s effects, by id, so the upgrades an art's level brings can change it.
 *
 * @param art      the art it belongs to ("water", "spear", "lightning"), or "basic" / "enemy"
 * @param level    the art level it's learned at
 * @param target   what a click may choose
 * @param minRange the nearest tile it reaches (0: yourself)
 * @param maxRange its reach
 * @param bandMin  a projectile's best band (0 when it isn't a projectile)
 */
public record GSkill(String id, String name, String art, int level, int ap, int cooldown, Target target,
                     int minRange, int maxRange, int bandMin, int bandMax, boolean needsSight, String about) {

    public enum Target {
        /** An enemy fighter. */
        ENEMY,
        /** You or an ally. */
        ALLY,
        /** A fighter or an empty tile. */
        FIGHTER_OR_TILE,
        /** Any tile in range (the centre of an area, or where to land). */
        TILE,
        /** No target: it acts on you or around you. */
        SELF,
        /** A direction from you: the clicked tile picks the line. */
        LINE
    }

    public boolean projectile() {
        return bandMin > 0;
    }

    private static final Map<String, GSkill> ALL = new LinkedHashMap<>();

    private static void add(GSkill s) {
        ALL.put(s.id(), s);
    }

    static {
        // Water (realm 1)
        add(new GSkill("water_bullet", "Water Bullet", "water", 1, 1, 0, Target.FIGHTER_OR_TILE, 1, 8, 3, 5, true,
                "70% Spell, Wet. On an empty tile, or where a miss lands: a puddle"));
        add(new GSkill("undertow", "Undertow", "water", 2, 2, 2, Target.ENEMY, 1, 5, 0, 0, true,
                "40% Spell to an enemy that is Wet or in water; pulls it 2 tiles towards you"));
        add(new GSkill("tidal_wave", "Tidal Wave", "water", 4, 3, 2, Target.TILE, 1, 4, 0, 0, true,
                "3 × 3: 70% Spell to everyone, Wet, push 1 outwards; leaves a 3 × 3 puddle"));
        add(new GSkill("spring_water", "Spring Water", "water", 6, 2, 2, Target.ALLY, 0, 5, 0, 0, true,
                "Heals 15% of max HP, removes Burn; puts out fire around the target (into steam)"));
        add(new GSkill("water_prison", "Water Prison", "water", 8, 2, 3, Target.ENEMY, 1, 5, 0, 0, true,
                "60% Spell; Rooted 1 turn if Wet or in water, otherwise Slowed"));
        // Spear (realm 1)
        add(new GSkill("thrust", "Thrust", "spear", 1, 1, 0, Target.ENEMY, 1, 2, 0, 0, true,
                "85% Physical, ignores 25% of defense"));
        add(new GSkill("hold_back", "Hold Back", "spear", 2, 1, 1, Target.ENEMY, 1, 2, 0, 0, true,
                "60% Physical, push 1"));
        add(new GSkill("piercing_thrust", "Piercing Thrust", "spear", 4, 2, 2, Target.LINE, 1, 1, 0, 0, false,
                "A line of 2 tiles: 110% Physical to everyone on it, ignores 40% of defense"));
        add(new GSkill("spear_wall", "Spear Wall", "spear", 6, 2, 3, Target.SELF, 0, 0, 0, 0, false,
                "Until your next turn, enemies stepping within 2 of you are struck for 60% and stopped"));
        add(new GSkill("sweeping_spear", "Sweeping Spear", "spear", 8, 3, 2, Target.SELF, 0, 0, 0, 0, false,
                "The 8 tiles around you: 80% Physical, push 1, 20% Knocked down"));
        // Lightning (realm 1)
        add(new GSkill("spark", "Spark", "lightning", 1, 1, 0, Target.FIGHTER_OR_TILE, 1, 7, 3, 5, true,
                "70% Spell; Shocks a Wet target; electrifies water or steam it lands on"));
        add(new GSkill("arc", "Arc", "lightning", 2, 2, 1, Target.ENEMY, 1, 4, 0, 0, true,
                "80% Spell; the lightning then leaps from the target to the nearest enemy within 3 of it, for 50% (an ally only if no enemy is in reach). You stay where you are"));
        add(new GSkill("lightning_bolt", "Lightning Bolt", "lightning", 4, 3, 2, Target.FIGHTER_OR_TILE, 1, 6, 0, 0, true,
                "140% Spell to the fighter there; electrifies water or steam there"));
        add(new GSkill("thunder_step", "Thunder Step", "lightning", 6, 1, 2, Target.TILE, 1, 3, 0, 0, true,
                "Teleport up to 3 tiles; doesn't provoke; electrifies the water you leave and land in"));
        add(new GSkill("lightning_barrier", "Lightning Barrier", "lightning", 8, 2, 3, Target.SELF, 0, 0, 0, 0, false,
                "The next 2 hits on you deal −40%; melee attackers take 40% Spell"));
        // Test enemies
        add(new GSkill("gore", "Gore", "enemy", 1, 2, 2, Target.ENEMY, 1, 1, 0, 0, true,
                "130% Physical, push 1"));
        add(new GSkill("fire_spit", "Fire Spit", "enemy", 1, 1, 1, Target.FIGHTER_OR_TILE, 1, 6, 2, 4, true,
                "60% Spell, Burn; sets the tile it lands on alight"));
    }

    public static GSkill get(String id) {
        GSkill s = ALL.get(id);
        if (s == null) throw new IllegalArgumentException("Unknown skill " + id);
        return s;
    }

    /** The skills an art gives up to a level, in level order. */
    public static List<String> ofArt(String art, int level) {
        List<String> out = new ArrayList<>();
        for (GSkill s : ALL.values()) if (s.art().equals(art) && s.level() <= level) out.add(s.id());
        return out;
    }

    /** A weapon's basic attack (05-combat.md, Basic attack): 1 AP, the weapon's range. */
    public static GSkill basic(String weapon) {
        return switch (weapon) {
            case "SPEAR" -> new GSkill("basic", "Spear attack", "basic", 0, 1, 0, Target.ENEMY, 1, 2, 0, 0, true, "100% Physical");
            case "BOW" -> new GSkill("basic", "Bow attack", "basic", 0, 1, 0, Target.ENEMY, 1, 10, 2, 7, true, "100% Physical; best at 2–7");
            case "SWORD" -> new GSkill("basic", "Sword attack", "basic", 0, 1, 0, Target.ENEMY, 1, 1, 0, 0, true, "100% Sword Qi or Physical");
            default -> new GSkill("basic", "Unarmed attack", "basic", 0, 1, 0, Target.ENEMY, 1, 1, 0, 0, true, "100% Physical");
        };
    }
}
