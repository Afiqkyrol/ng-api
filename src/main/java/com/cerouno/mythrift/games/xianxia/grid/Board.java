package com.cerouno.mythrift.games.xianxia.grid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The board (prototype/grid-combat.md, The board): 20 × 16 tiles, obstacles, and each tile's ground surface and cloud. Fighters
 * are kept by the fight, not here.
 */
public final class Board {

    public static final int WIDTH = 20;
    public static final int HEIGHT = 16;

    public enum Obstacle {
        NONE(false, false), ROCK(true, true), TREE(true, true), GRASS(false, true), CRATE(true, false);

        public final boolean blocksMove;
        public final boolean blocksSight;

        Obstacle(boolean blocksMove, boolean blocksSight) {
            this.blocksMove = blocksMove;
            this.blocksSight = blocksSight;
        }
    }

    public enum Ground { NONE, WATER, FIRE, ICE, BLOOD }

    public enum Cloud { NONE, STEAM }

    /** One tile: an obstacle, a ground surface with its rounds left, and a cloud. Charge is lightning in the water or steam. */
    public static final class Tile {
        public Obstacle obstacle = Obstacle.NONE;
        public Ground ground = Ground.NONE;
        public int groundRounds;
        /** Electrified water: rounds left, and the damage it deals (30% or 45% of the electrifier's Spell). */
        public int chargeRounds;
        public int chargePower;
        /** Fire: the damage its Burn deals each turn. */
        public int firePower;
        public Cloud cloud = Cloud.NONE;
        public int cloudRounds;
        public int cloudChargeRounds;
        public int cloudChargePower;

        public boolean charged() {
            return ground == Ground.WATER && chargeRounds > 0;
        }

        public boolean cloudCharged() {
            return cloud == Cloud.STEAM && cloudChargeRounds > 0;
        }
    }

    private final Tile[][] tiles = new Tile[WIDTH][HEIGHT];

    public Board() {
        for (int x = 0; x < WIDTH; x++) for (int y = 0; y < HEIGHT; y++) tiles[x][y] = new Tile();
    }

    public boolean inside(Pos p) {
        return p.x() >= 0 && p.y() >= 0 && p.x() < WIDTH && p.y() < HEIGHT;
    }

    public Tile tile(Pos p) {
        return tiles[p.x()][p.y()];
    }

    /** Whether a fighter can stand here (no blocking obstacle); who stands there is the fight's business. */
    public boolean open(Pos p) {
        return inside(p) && !tile(p).obstacle.blocksMove;
    }

    /** Whether this tile stops sight passing through it: a sight-blocking obstacle, or a cloud of steam. */
    public boolean blocksSight(Pos p) {
        Tile t = tile(p);
        return t.obstacle.blocksSight || t.cloud == Cloud.STEAM;
    }

    /** The tiles a straight line from a's centre to b's centre crosses, without a and b themselves. */
    public static List<Pos> between(Pos a, Pos b) {
        List<Pos> out = new ArrayList<>();
        int steps = Math.max(Math.abs(b.x() - a.x()), Math.abs(b.y() - a.y()));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            Pos p = new Pos((int) Math.round(a.x() + (b.x() - a.x()) * t), (int) Math.round(a.y() + (b.y() - a.y()) * t));
            if (!p.equals(a) && !p.equals(b) && (out.isEmpty() || !out.getLast().equals(p))) out.add(p);
        }
        return out;
    }

    /** Sight: no tile strictly between the two blocks it (prototype/grid-combat.md, Line of sight). */
    public boolean sight(Pos a, Pos b) {
        for (Pos p : between(a, b)) if (blocksSight(p)) return false;
        return true;
    }

    /** Whether a projectile between a and b passes through or comes out of steam (−30% to hit). */
    public boolean throughSteam(Pos from, Pos to) {
        if (tile(from).cloud == Cloud.STEAM) return true;
        for (Pos p : between(from, to)) if (tile(p).cloud == Cloud.STEAM) return true;
        return false;
    }

    public List<Pos> neighbours(Pos p) {
        List<Pos> out = new ArrayList<>(8);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                Pos n = p.plus(dx, dy);
                if (inside(n)) out.add(n);
            }
        }
        return out;
    }

    /** Every tile within r of the centre (a square), inside the board. */
    public List<Pos> square(Pos c, int r) {
        List<Pos> out = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            Pos p = c.plus(dx, dy);
            if (inside(p)) out.add(p);
        }
        return out;
    }

    /** The tiles connected to a start tile (touching, diagonals count) that match: a chain through a puddle or a cloud. */
    public Set<Pos> connected(Pos start, Predicate<Tile> match) {
        Set<Pos> seen = new LinkedHashSet<>();
        if (!inside(start) || !match.test(tile(start))) return seen;
        ArrayDeque<Pos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            Pos p = queue.poll();
            for (Pos n : neighbours(p)) if (!seen.contains(n) && match.test(tile(n))) {
                seen.add(n);
                queue.add(n);
            }
        }
        return seen;
    }

    /** A diagonal step can't squeeze between two blocking tiles. */
    public boolean stepAllowed(Pos from, Pos to) {
        if (!open(to)) return false;
        if (from.x() != to.x() && from.y() != to.y()) {
            return open(new Pos(from.x(), to.y())) || open(new Pos(to.x(), from.y()));
        }
        return true;
    }

    /**
     * A board for a fight: obstacles scattered over the middle columns, never on the two starting columns of
     * either side (prototype/grid-combat.md, Start).
     */
    public static Board generate(Random rng, int obstacles) {
        Board b = new Board();
        Obstacle[] kinds = {Obstacle.ROCK, Obstacle.TREE, Obstacle.GRASS, Obstacle.GRASS, Obstacle.CRATE};
        int placed = 0;
        for (int tries = 0; placed < obstacles && tries < 200; tries++) {
            Pos p = new Pos(2 + rng.nextInt(WIDTH - 4), rng.nextInt(HEIGHT));
            if (b.tile(p).obstacle != Obstacle.NONE) continue;
            b.tile(p).obstacle = kinds[rng.nextInt(kinds.length)];
            placed++;
        }
        return b;
    }
}
