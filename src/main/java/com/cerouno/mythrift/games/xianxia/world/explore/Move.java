package com.cerouno.mythrift.games.xianxia.world.explore;

/**
 * One choice of the player in a fight, as the UI sends it (16-save-and-data.md, "Fights by replay"): a skill
 * ({@code art:skill}), Guard, an item (its carried key), flee, end the turn, or hand the rest to the AI. Fighters are
 * named by their index in the fight, which is the same on every replay.
 *
 * @param target the target's index in the fight, or null
 */
public record Move(Type type, String skill, Integer target) {

    public enum Type {
        SKILL, GUARD, FLEE,
        /** Uses a fight item: {@code skill} is its carried key. */
        ITEM,
        /** Ends the turn. */
        END,
        /** The rest of the fight is played by the AI. */
        AUTO
    }

    public static Move skill(String skill, Integer target) {
        return new Move(Type.SKILL, skill, target);
    }

    public static Move guard() {
        return new Move(Type.GUARD, null, null);
    }

    public static Move flee() {
        return new Move(Type.FLEE, null, null);
    }

    public static Move item(String key, Integer target) {
        return new Move(Type.ITEM, key, target);
    }

    public static Move end() {
        return new Move(Type.END, null, null);
    }

    public static Move auto() {
        return new Move(Type.AUTO, null, null);
    }
}
