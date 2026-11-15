package com.cerouno.mythrift.games.xianxia.grid;

/** A tile on the board: x is the column (0 = the player's edge), y the row. Distance counts 8 directions (prototype/grid-combat.md). */
public record Pos(int x, int y) {

    /** Tiles apart, a diagonal step counting 1 (a square, not a diamond). */
    public int dist(Pos o) {
        return Math.max(Math.abs(x - o.x), Math.abs(y - o.y));
    }

    public Pos plus(int dx, int dy) {
        return new Pos(x + dx, y + dy);
    }

    /** One step from this tile towards (or, with a negative sign, away from) another: each axis moves by at most 1. */
    public Pos stepToward(Pos o, int sign) {
        return new Pos(x + sign * Integer.signum(o.x - x), y + sign * Integer.signum(o.y - y));
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
