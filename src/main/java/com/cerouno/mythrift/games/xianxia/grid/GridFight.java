package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.grid.Board.Cloud;
import com.cerouno.mythrift.games.xianxia.grid.Board.Ground;
import com.cerouno.mythrift.games.xianxia.grid.Board.Tile;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Ai;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Status;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

/**
 * A fight on the board (prototype/grid-combat.md): rounds of turns in initiative order, one action at a time. Costs are AP and
 * cooldowns only; there's no Qi in fights. Realm 1 of Water, Spear and Lightning is built, with their upgrades by level.
 */
public final class GridFight {

    public static final int MAX_ROUNDS = 40;

    public final Board board;
    public final List<GFighter> fighters;
    private final Random rng;
    public final List<String> log = new ArrayList<>();
    public int round;
    private List<GFighter> order = List.of();
    private int turn;
    /** The side that won, or null while the fight goes on. */
    public Integer winner;

    public GridFight(Board board, List<GFighter> fighters, long seed) {
        this.board = board;
        this.fighters = List.copyOf(fighters);
        this.rng = new Random(seed);
        startRound();
        updateSight();
    }

    public GFighter current() {
        return order.get(turn);
    }

    public List<GFighter> order() {
        return order;
    }

    public GFighter fighter(int id) {
        for (GFighter f : fighters) if (f.id == id) return f;
        throw new IllegalArgumentException("No fighter " + id);
    }

    public GFighter occupant(Pos p) {
        for (GFighter f : fighters) if (f.alive() && f.pos.equals(p)) return f;
        return null;
    }

    private void say(String line) {
        sayAs("LOG", null, null, null, null, line);
    }

    // ---- Events: what happened, step by step, for the board to replay ----

    /**
     * One step of what happened: a turn starting, a tile walked or slid, a shot, a hit, a heal, a fall, a log line. Each
     * carries the fighters as they are just after it (hidden enemies without a position) and, when the board changed,
     * its tiles, so the screen can replay a turn instead of jumping to its end.
     */
    public record Event(int seq, String kind, Integer actor, Integer target, List<Pos> path, Integer amount, String text,
                        List<Snap> fighters, List<TileSnap> tiles) {
    }

    public record Snap(int id, Integer x, Integer y, int hp, int barrier, List<String> statuses) {
    }

    public record TileSnap(int x, int y, String ground, boolean charged, String cloud, boolean cloudCharged) {
    }

    public final List<Event> events = new ArrayList<>();
    private int seq;
    private int boardVersion;
    private int snappedVersion = -1;

    public int lastSeq() {
        return seq;
    }

    private void boardChanged() {
        boardVersion++;
    }

    /** Logs a line (when it has text) and records the event. */
    private void sayAs(String kind, GFighter actor, GFighter target, List<Pos> path, Integer amount, String line) {
        line = english(line);
        if (line != null && !line.isEmpty()) log.add("R" + round + " · " + line);
        event(kind, actor, target, path, amount, line);
    }

    private static final java.util.regex.Pattern YOU_VERB = java.util.regex.Pattern.compile("^You (\\w+)\\b");

    /**
     * The player's fighter is "You": lines written for a third person get the second person ("You hits" → "You hit",
     * "You is" → "You are"), and "You" inside a line is "you".
     */
    static String english(String line) {
        if (line == null || line.isEmpty()) return line;
        String out = line;
        java.util.regex.Matcher m = YOU_VERB.matcher(out);
        if (m.find()) {
            String verb = m.group(1);
            String fixed = verb.equals("is") ? "are"
                    : verb.matches(".*(sh|ch|ss|x)es") ? verb.substring(0, verb.length() - 2)
                    : verb.endsWith("s") && !verb.endsWith("ss") ? verb.substring(0, verb.length() - 1) : verb;
            out = "You " + fixed + out.substring(m.end());
        }
        return out.replace(" You ", " you ").replace(" You.", " you.").replace(" You,", " you,").replace(": You ", ": you ");
    }

    private void event(String kind, GFighter actor, GFighter target, List<Pos> path, Integer amount, String text) {
        List<Snap> snaps = new ArrayList<>();
        for (GFighter f : fighters) {
            boolean seen = f.side == 0 || !f.alive() || order.isEmpty() || sees(0, f);
            List<String> st = new ArrayList<>();
            f.status.keySet().forEach(k -> st.add(k.name()));
            if (f.paralyzeLoss > 0) st.add("PARALYZED");
            if (f.knockLoss > 0) st.add("KNOCKED_DOWN");
            snaps.add(new Snap(f.id, seen ? f.pos.x() : null, seen ? f.pos.y() : null, f.hp, f.barrier, st));
        }
        List<TileSnap> tiles = null;
        if (boardVersion != snappedVersion) {
            snappedVersion = boardVersion;
            tiles = new ArrayList<>();
            for (int x = 0; x < Board.WIDTH; x++) for (int y = 0; y < Board.HEIGHT; y++) {
                Tile t = board.tile(new Pos(x, y));
                tiles.add(new TileSnap(x, y, t.ground.name(), t.charged(), t.cloud.name(), t.cloudCharged()));
            }
        }
        events.add(new Event(++seq, kind, actor == null ? null : actor.id, target == null ? null : target.id,
                path == null ? null : List.copyOf(path), amount, text == null ? "" : text, snaps, tiles));
        if (events.size() > 3000) events.subList(0, events.size() - 2000).clear();
    }

    // ---- Rounds and turns ----

    private void startRound() {
        round++;
        List<GFighter> alive = new ArrayList<>(fighters.stream().filter(GFighter::alive).toList());
        Map<GFighter, Double> roll = new HashMap<>();
        for (GFighter f : alive) roll.put(f, f.initiative * (1 + rng.nextDouble() * 0.2));
        alive.sort(Comparator.<GFighter>comparingDouble(roll::get).reversed().thenComparingInt(f -> f.side));
        order = alive;
        turn = 0;
        begin(current());
    }

    /** The start of a fighter's own turn: its own buffs end, Burn and the surface under it bite, then its AP. */
    private void begin(GFighter f) {
        f.status.remove(Status.SPEAR_WALL);
        f.status.remove(Status.AFTERIMAGE);
        if (f.status.remove(Status.BARRIER) != null) f.barrierHits = 0;
        f.revealed = false;
        f.cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (f.has(Status.BURN)) {
            say(f.name + " burns.");
            hurt(f, f.burnPower, null);
        }
        if (f.alive()) standOn(f);
        int ap = f.apPerTurn + Math.min(2, f.reactionAp) - f.paralyzeLoss - f.knockLoss;
        if (f.paralyzeLoss > 0) say(f.name + (f.name.equals("You") ? " are" : " is") + " paralyzed: −" + f.paralyzeLoss + " AP.");
        if (f.knockLoss > 0) say(f.name + " gets back up: −" + f.knockLoss + " AP.");
        f.ap = Math.max(0, ap);
        f.paralyzeLoss = 0;
        f.knockLoss = 0;
        f.reactionAp = 0;
        f.freeWaterSteps = 0;
        if (!f.alive()) {
            checkEnd();
            return;
        }
        sayAs("TURN", f, null, null, f.ap, (f.name.equals("You") ? "Your" : f.name + "'s") + " turn: " + f.ap + " AP.");
    }

    /** Ends the current fighter's turn: its AP left becomes reaction AP, timed statuses on it count down. */
    public void endTurn() {
        if (winner != null) return;
        GFighter f = current();
        f.reactionAp = f.ap;
        f.ap = 0;
        for (Status s : new ArrayList<>(f.status.keySet())) {
            if (s == Status.SPEAR_WALL || s == Status.BARRIER || s == Status.AFTERIMAGE) continue;
            int left = f.status.get(s) - 1;
            if (left <= 0) f.status.remove(s);
            else f.status.put(s, left);
        }
        advance();
    }

    private void advance() {
        while (winner == null) {
            turn++;
            if (turn >= order.size()) {
                endRound();
                if (winner != null || round > MAX_ROUNDS) {
                    if (winner == null) {
                        winner = -1;
                        say("The fight drags on too long. It ends with no winner.");
                    }
                    return;
                }
                startRound();
            } else {
                begin(current());
            }
            if (current().alive() && winner == null) {
                updateSight();
                return;
            }
        }
    }

    /** The end of a round: every surface and cloud counts down. */
    private void endRound() {
        boardChanged();
        for (int x = 0; x < Board.WIDTH; x++) for (int y = 0; y < Board.HEIGHT; y++) {
            Tile t = board.tile(new Pos(x, y));
            if (t.chargeRounds > 0) t.chargeRounds--;
            if (t.cloudChargeRounds > 0) t.cloudChargeRounds--;
            if (t.ground != Ground.NONE && t.ground != Ground.BLOOD && --t.groundRounds <= 0) {
                t.ground = Ground.NONE;
                t.chargeRounds = 0;
            }
            if (t.cloud != Cloud.NONE && --t.cloudRounds <= 0) {
                t.cloud = Cloud.NONE;
                t.cloudChargeRounds = 0;
            }
        }
    }

    private void checkEnd() {
        boolean player = fighters.stream().anyMatch(f -> f.side == 0 && f.alive());
        boolean enemy = fighters.stream().anyMatch(f -> f.side == 1 && f.alive());
        if (!player) winner = 1;
        else if (!enemy) winner = 0;
        if (winner != null) say(winner == 0 ? "Victory." : "Defeat.");
    }

    /** The AI plays every turn until it's a player-controlled fighter's turn, or the fight is over. */
    public void runAi() {
        int guard = 0;
        while (winner == null && current().ai != Ai.PLAYER && guard++ < 500) {
            GridAi.takeTurn(this, current());
            endTurn();
        }
    }

    // ---- Sight (prototype/grid-combat.md, Line of sight and fog) ----

    /** Whether a fighter hides from the other side: in tall grass or steam, unless it attacked or someone stands next to it. */
    private boolean hidden(GFighter t, int side) {
        Tile tile = board.tile(t.pos);
        boolean cover = tile.obstacle == Board.Obstacle.GRASS || tile.cloud == Cloud.STEAM;
        if (!cover || t.revealed) return false;
        for (GFighter a : fighters) if (a.alive() && a.side == side && a.pos.dist(t.pos) <= 1) return false;
        return true;
    }

    /** Whether a side sees this fighter: its own always; the other's if any of its fighters has sight and it isn't hidden. */
    public boolean sees(int side, GFighter t) {
        if (!t.alive()) return false;
        if (t.side == side) return true;
        if (hidden(t, side)) return false;
        for (GFighter a : fighters) {
            if (!a.alive() || a.side != side) continue;
            if (a.pos.dist(t.pos) <= 1 || board.sight(a.pos, t.pos)) return true;
        }
        return false;
    }

    public boolean seesTile(int side, Pos p) {
        for (GFighter a : fighters) {
            if (!a.alive() || a.side != side) continue;
            if (a.pos.dist(p) <= 1 || board.sight(a.pos, p)) return true;
        }
        return false;
    }

    private void updateSight() {
        for (GFighter t : fighters) if (t.alive() && sees(1 - t.side, t)) t.lastSeen = t.pos;
    }

    // ---- Moving (prototype/grid-combat.md, Moving) ----

    private boolean hazard(GFighter f, Pos p) {
        Tile t = board.tile(p);
        if (t.ground == Ground.FIRE) return true;
        if (t.charged() && !f.flowing() && !f.conduit()) return true;
        return t.cloudCharged() && !f.conduit();
    }

    private int stepCost(GFighter f, Pos to, int freeUsed) {
        if (f.flowing() && board.tile(to).ground == Ground.WATER && freeUsed < 2) return 0;
        return f.has(Status.SLOWED) ? 2 : 1;
    }

    /**
     * The cheapest path to a tile (steps, without the start), through allies but not enemies, or null. With
     * {@code avoid}, fire and electrified tiles count 3 more, for the AI.
     */
    public List<Pos> path(GFighter f, Pos dest, boolean avoid) {
        if (!board.open(dest)) return null;
        GFighter there = occupant(dest);
        if (there != null && there != f) return null;
        // Among routes of equal cost, the one nearest the straight line wins: a tiny extra per tile for how far it
        // strays from the line between start and end (never enough to outweigh a step)
        Map<Pos, Double> dist = new HashMap<>();
        Map<Pos, Pos> prev = new HashMap<>();
        PriorityQueue<Pos> queue = new PriorityQueue<>(Comparator.comparingDouble(dist::get));
        Pos start = f.pos;
        double len = Math.max(1e-9, Math.hypot(dest.x() - start.x(), dest.y() - start.y()));
        dist.put(f.pos, 0.0);
        queue.add(f.pos);
        while (!queue.isEmpty()) {
            Pos p = queue.poll();
            if (p.equals(dest)) break;
            for (Pos n : board.neighbours(p)) {
                if (!board.stepAllowed(p, n)) continue;
                GFighter o = occupant(n);
                if (o != null && o.side != f.side) continue;
                double stray = Math.abs((dest.x() - start.x()) * (start.y() - n.y()) - (start.x() - n.x()) * (dest.y() - start.y())) / len;
                double c = dist.get(p) + Math.max(1, stepCost(f, n, 0)) + (avoid && hazard(f, n) ? 3 : 0) + 0.001 * stray;
                if (c < dist.getOrDefault(n, Double.MAX_VALUE)) {
                    dist.put(n, c);
                    prev.put(n, p);
                    queue.remove(n);
                    queue.add(n);
                }
            }
        }
        if (!dist.containsKey(dest) || dest.equals(f.pos)) return null;
        List<Pos> steps = new ArrayList<>();
        for (Pos p = dest; !p.equals(f.pos); p = prev.get(p)) steps.addFirst(p);
        return steps;
    }

    /** What walking a path costs in AP, with Slowed and Flowing Steps' free water steps. */
    public int pathCost(GFighter f, List<Pos> steps) {
        int free = f.freeWaterSteps;
        int cost = 0;
        for (Pos p : steps) {
            int c = stepCost(f, p, free);
            if (c == 0) free++;
            cost += c;
        }
        return cost;
    }

    /** Tiles the fighter could stop on with its AP, and the AP each costs. */
    public Map<Pos, Integer> reachable(GFighter f, boolean avoid) {
        // One search from where it stands: AP spent along the way (Slowed, Flowing Steps' free water steps), with
        // hazards weighing more when avoid is set; only tiles it can end on, within its AP.
        record Node(Pos pos, int ap, int free, int weight) {
        }
        Map<Pos, Integer> out = new LinkedHashMap<>();
        if (f.has(Status.ROOTED)) return out;
        Map<Pos, Integer> best = new HashMap<>();
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingInt(Node::weight));
        queue.add(new Node(f.pos, 0, f.freeWaterSteps, 0));
        best.put(f.pos, 0);
        while (!queue.isEmpty()) {
            Node n = queue.poll();
            if (n.weight() > best.getOrDefault(n.pos(), Integer.MAX_VALUE)) continue;
            GFighter there = occupant(n.pos());
            if (!n.pos().equals(f.pos) && there == null) out.merge(n.pos(), n.ap(), Math::min);
            for (Pos next : board.neighbours(n.pos())) {
                if (!board.stepAllowed(n.pos(), next)) continue;
                GFighter o = occupant(next);
                if (o != null && o.side != f.side) continue;
                int c = stepCost(f, next, n.free());
                int ap = n.ap() + c;
                if (ap > f.ap) continue;
                int w = n.weight() + Math.max(1, c) + (avoid && hazard(f, next) ? 3 : 0);
                if (w < best.getOrDefault(next, Integer.MAX_VALUE)) {
                    best.put(next, w);
                    queue.add(new Node(next, ap, c == 0 ? n.free() + 1 : n.free(), w));
                }
            }
        }
        return out;
    }

    public String whyNotMove(GFighter f, Pos dest) {
        if (winner != null) return "The fight is over.";
        if (f != current()) return "It isn't " + f.name + "'s turn.";
        if (f.has(Status.ROOTED)) return f.name + " is Rooted and can't move.";
        if (!board.inside(dest)) return "That's off the board.";
        List<Pos> steps = path(f, dest, false);
        if (steps == null) return "There's no way there.";
        int cost = pathCost(f, steps);
        if (cost > f.ap) return "That costs " + cost + " AP; " + f.name + " has " + f.ap + ".";
        return null;
    }

    /** Walks to a tile, step by step: opportunity strikes on leaving, Spear Wall on entering, surfaces underfoot. */
    public void move(GFighter f, Pos dest) {
        String why = whyNotMove(f, dest);
        if (why != null) throw new IllegalStateException(why);
        List<Pos> steps = path(f, dest, false);
        Set<Integer> struck = new HashSet<>();
        int walked = 0;
        for (Pos next : steps) {
            int c = stepCost(f, next, f.freeWaterSteps);
            if (c == 0) f.freeWaterSteps++;
            f.ap -= c;
            for (GFighter e : fighters) {
                if (!e.alive() || e.side == f.side || struck.contains(e.id) || e.reactionAp < 1) continue;
                if (e.ai == Ai.DUMMY || e.weapon.equals("BOW")) continue;
                int reach = e.weapon.equals("SPEAR") && e.art("spear") >= 10 ? 2 : 1;
                if (f.pos.dist(e.pos) <= reach && next.dist(e.pos) > reach) {
                    struck.add(e.id);
                    e.reactionAp--;
                    say(e.name + " strikes at " + f.name + " as it steps away.");
                    damage(e, f, 1.0, basicType(e), null, 0, true);
                }
            }
            if (!f.alive()) break;
            Pos from = f.pos;
            f.pos = next;
            walked++;
            if (f.side == 0 || sees(0, f)) event("STEP", f, null, List.of(from, next), null, "");
            enter(f);
            if (!f.alive()) break;
            if (spearWall(f)) break;
        }
        if (walked > 0) say(f.name + " moves to " + f.pos + ".");
        updateSight();
        checkEnd();
    }

    /** Spear Wall (Spear Lv 6): the first step of each enemy into a tile within 2 is struck and stopped. */
    private boolean spearWall(GFighter f) {
        for (GFighter w : fighters) {
            if (!w.alive() || w.side == f.side || !w.has(Status.SPEAR_WALL) || w.wallStruck.contains(f.id)) continue;
            if (f.pos.dist(w.pos) > 2) continue;
            w.wallStruck.add(f.id);
            say(w.name + "'s Spear Wall catches " + f.name + ".");
            damage(w, f, w.art("spear") >= 7 ? 0.8 : 0.6, AttackType.PHYSICAL, null, 0, true);
            return true;
        }
        return false;
    }

    // ---- Surfaces (prototype/grid-combat.md, Tile surfaces) ----

    /** Stepping onto a tile (walking or sliding). */
    private void enter(GFighter f) {
        standOn(f);
    }

    /** The surface and cloud under a fighter take effect. */
    private void standOn(GFighter f) {
        Tile t = board.tile(f.pos);
        if (t.ground == Ground.WATER) {
            if (!f.flowing()) wet(f, 2);
            if (t.charged() && !f.flowing() && !f.conduit()) {
                say("The water around " + f.name + " is alive with lightning.");
                hurt(f, t.chargePower, Element.LIGHTNING);
                if (rng.nextDouble() < 0.3) paralyze(f);
            }
        } else if (t.ground == Ground.FIRE) {
            burn(f, Math.max(1, t.firePower));
        }
        if (t.cloud == Cloud.STEAM && f.alive()) {
            if (!f.flowing()) wet(f, 2);
            if (t.cloudCharged() && !f.conduit()) {
                say("Charged steam crackles around " + f.name + ".");
                hurt(f, t.cloudChargePower, Element.LIGHTNING);
                if (rng.nextDouble() < 0.3) paralyze(f);
            }
        }
    }

    private int waterRounds(GFighter owner) {
        return owner != null && owner.art("water") >= 9 ? 4 : 3;
    }

    /** Water on a tile: it puts out fire (into steam), otherwise lies there as a puddle. */
    public void addWater(Pos p, GFighter owner) {
        if (!board.open(p)) return;
        Tile t = board.tile(p);
        if (t.ground == Ground.FIRE) {
            putOut(p);
            return;
        }
        if (t.ground == Ground.ICE) return;
        t.ground = Ground.WATER;
        t.groundRounds = Math.max(t.groundRounds, waterRounds(owner));
        boardChanged();
    }

    private void putOut(Pos p) {
        Tile t = board.tile(p);
        if (t.ground != Ground.FIRE) return;
        t.ground = Ground.NONE;
        t.firePower = 0;
        t.cloud = Cloud.STEAM;
        t.cloudRounds = Math.max(t.cloudRounds, 2);
        boardChanged();
        say("Fire at " + p + " hisses into steam.");
    }

    /** Fire on a tile: on water, every connected water tile becomes steam; otherwise the tile burns 3 rounds. */
    public void addFire(Pos p, int power) {
        if (!board.open(p)) return;
        Tile t = board.tile(p);
        if (t.ground == Ground.WATER) {
            Set<Pos> pool = board.connected(p, x -> x.ground == Ground.WATER);
            for (Pos q : pool) {
                Tile w = board.tile(q);
                w.ground = Ground.NONE;
                w.chargeRounds = 0;
                w.cloud = Cloud.STEAM;
                w.cloudRounds = 2;
            }
            boardChanged();
            say("Fire meets the water: " + pool.size() + (pool.size() == 1 ? " tile turns" : " tiles turn") + " to steam.");
            return;
        }
        if (t.ground == Ground.ICE) {
            t.ground = Ground.WATER;
            t.groundRounds = 3;
            return;
        }
        t.ground = Ground.FIRE;
        t.groundRounds = 3;
        t.firePower = Math.max(t.firePower, power);
        boardChanged();
    }

    /** Lightning on water or steam: every connected tile of it is charged for 2 rounds. */
    public void electrify(Pos p, GFighter owner) {
        if (!board.inside(p)) return;
        int power = Math.max(1, (int) Math.round((owner.art("lightning") >= 5 ? 0.45 : 0.30) * owner.attack(AttackType.SPELL)));
        Tile t = board.tile(p);
        if (t.ground == Ground.WATER) {
            Set<Pos> pool = board.connected(p, x -> x.ground == Ground.WATER);
            for (Pos q : pool) {
                board.tile(q).chargeRounds = 2;
                board.tile(q).chargePower = Math.max(board.tile(q).chargePower, power);
            }
            boardChanged();
            say("Lightning runs through the water: " + pool.size() + (pool.size() == 1 ? " tile" : " tiles") + " electrified.");
        }
        if (t.cloud == Cloud.STEAM) {
            Set<Pos> cloud = board.connected(p, x -> x.cloud == Cloud.STEAM);
            for (Pos q : cloud) {
                board.tile(q).cloudChargeRounds = 2;
                board.tile(q).cloudChargePower = Math.max(board.tile(q).cloudChargePower, power);
            }
            boardChanged();
            say("Lightning fills the steam: " + cloud.size() + (cloud.size() == 1 ? " tile" : " tiles") + " charged.");
        }
    }

    // ---- Statuses ----

    private void wet(GFighter f, int rounds) {
        f.status.merge(Status.WET, rounds, Math::max);
    }

    private void burn(GFighter f, int power) {
        if (f.has(Status.WET)) {
            f.status.remove(Status.WET);
            say(f.name + " steams dry.");
            return;
        }
        f.status.merge(Status.BURN, 2, Math::max);
        f.burnPower = Math.max(f.burnPower, power);
    }

    /** Paralyze: −2 AP on the next turn, and never more than 2 AP a turn from any number of sources. */
    private void paralyze(GFighter f) {
        if (f.paralyzeLoss >= 2) return;
        f.paralyzeLoss = 2;
        say(f.name + " is paralyzed.");
    }

    private void knockDown(GFighter f) {
        f.knockLoss = 2;
        say(f.name + " is knocked down.");
    }

    // ---- Damage (05-combat.md, Damage) ----

    static double elementMultiplier(Element attack, Element defend) {
        if (attack == null || defend == null) return 1;
        if (attack == defend) return 0.8;
        if (counters(attack, defend)) return 1.3;
        if (counters(defend, attack)) return 0.75;
        return 1;
    }

    private static boolean counters(Element a, Element d) {
        return switch (a) {
            case WOOD -> d == Element.EARTH;
            case EARTH -> d == Element.WATER;
            case WATER -> d == Element.FIRE;
            case FIRE -> d == Element.METAL;
            case METAL -> d == Element.WOOD;
            case LIGHTNING -> d == Element.WATER || d == Element.METAL;
            case ICE -> d == Element.WOOD || d == Element.WIND;
            case WIND -> d == Element.EARTH;
            case LIGHT -> d == Element.DARK;
            case DARK -> d == Element.LIGHT;
        };
    }

    static AttackType basicType(GFighter f) {
        if (f.weapon.equals("SWORD")) return f.attack(AttackType.SWORD_QI) >= f.attack(AttackType.PHYSICAL) ? AttackType.SWORD_QI : AttackType.PHYSICAL;
        return AttackType.PHYSICAL;
    }

    /** A hit's damage before it lands: power × attack, defense, element, Storm Conduit; no crit and no barrier. */
    public int estimate(GFighter a, GFighter t, double power, AttackType type, Element element, double ignoreDef) {
        double atk = Math.max(1, a.attack(type));
        double def = (type == AttackType.SPELL ? t.spellDef : t.physDef) * (1 - ignoreDef);
        double dmg = power * atk * (1 - def / (def + 1.5 * atk)) * elementMultiplier(element, t.element);
        Tile tile = board.tile(t.pos);
        if (element == Element.LIGHTNING && a.conduit() && (tile.ground == Ground.WATER || tile.cloud == Cloud.STEAM)) dmg *= 1.2;
        return (int) Math.max(1, Math.round(dmg));
    }

    /** A hit landing: crit, Lightning Barrier, then protective Qi and HP. Lightning on Wet is Shock; fire dries Wet. */
    void damage(GFighter a, GFighter t, double power, AttackType type, Element element, double ignoreDef, boolean melee) {
        if (!t.alive()) return;
        double dmg = estimate(a, t, power, type, element, ignoreDef);
        boolean crit = rng.nextDouble() < a.crit;
        if (crit) dmg *= 1.5;
        if (t.barrierHits > 0) {
            dmg *= 0.6;
            t.barrierHits--;
            if (melee && a.alive()) {
                say(t.name + "'s Lightning Barrier lashes back.");
                hurt(a, estimate(t, a, 0.4, AttackType.SPELL, Element.LIGHTNING, 0), Element.LIGHTNING);
                if (a.has(Status.WET)) shock(a);
            }
        }
        int d = (int) Math.max(1, Math.round(dmg));
        boolean died = absorb(t, d);
        sayAs("HIT", a, t, null, d, a.name + " hits " + t.name + " for " + d + (crit ? " (crit)" : "") + ".");
        if (died) {
            fall(t);
            return;
        }
        if (element == Element.LIGHTNING && t.has(Status.WET)) shock(t);
        if (element == Element.FIRE && t.has(Status.WET)) t.status.remove(Status.WET);
    }

    private void shock(GFighter t) {
        t.status.remove(Status.WET);
        say("Shock: " + t.name + " is wet, and the lightning locks its muscles.");
        paralyze(t);
    }

    /** Damage that skips defense (surfaces, Burn, collisions): protective Qi first, then HP. */
    private void hurt(GFighter t, int amount, Element element) {
        if (!t.alive() || amount <= 0) return;
        boolean died = absorb(t, amount);
        event("HURT", null, t, null, amount, "");
        if (died) fall(t);
    }

    /** Takes damage off protective Qi, then HP; true when that brought the fighter down. */
    private boolean absorb(GFighter t, int amount) {
        int left = amount;
        if (t.barrier > 0) {
            int soak = Math.min(t.barrier, left);
            t.barrier -= soak;
            left -= soak;
        }
        t.hp = Math.max(0, t.hp - left);
        return !t.alive();
    }

    private void fall(GFighter t) {
        Tile tile = board.tile(t.pos);
        if (tile.ground == Ground.NONE) {
            tile.ground = Ground.BLOOD;
            boardChanged();
        }
        sayAs("FALL", null, t, null, null, t.name + " falls.");
        checkEnd();
    }

    private void heal(GFighter t, double share) {
        int amount = (int) Math.round(t.maxHp * share);
        int before = t.hp;
        t.hp = Math.min(t.maxHp, t.hp + amount);
        sayAs("HEAL", null, t, null, t.hp - before, t.name + " heals " + (t.hp - before) + ".");
    }

    // ---- Push and pull (prototype/grid-combat.md, Pushing and pulling) ----

    /** Slides a fighter n tiles one way; a stop against a wall or a fighter hurts both 10% of max HP per tile left. */
    private boolean slide(GFighter t, int dx, int dy, int n) {
        boolean crossedWater = false;
        for (int i = 0; i < n && t.alive(); i++) {
            Pos next = t.pos.plus(dx, dy);
            GFighter other = board.inside(next) ? occupant(next) : null;
            if (!board.open(next) || other != null) {
                int lost = n - i;
                say(t.name + " slams into " + (other != null ? other.name : "an obstacle") + ".");
                hurt(t, (int) Math.round(t.maxHp * 0.10 * lost), null);
                if (other != null) hurt(other, (int) Math.round(other.maxHp * 0.10 * lost), null);
                lastCollided = true;
                return crossedWater;
            }
            Pos from = t.pos;
            t.pos = next;
            event("SLIDE", null, t, List.of(from, next), null, "");
            if (board.tile(next).ground == Ground.WATER) crossedWater = true;
            enter(t);
        }
        return crossedWater;
    }

    private boolean lastCollided;

    private boolean push(Pos from, GFighter t, int n) {
        if (t.pos.equals(from)) return false;
        lastCollided = false;
        return slide(t, Integer.signum(t.pos.x() - from.x()), Integer.signum(t.pos.y() - from.y()), n);
    }

    /** Pulls a fighter towards another, stopping next to it. */
    private boolean pull(GFighter toward, GFighter t, int n) {
        boolean water = false;
        lastCollided = false;
        for (int i = 0; i < n && t.alive() && t.pos.dist(toward.pos) > 1; i++) {
            water |= slide(t, Integer.signum(toward.pos.x() - t.pos.x()), Integer.signum(toward.pos.y() - t.pos.y()), 1);
            if (lastCollided) break;
        }
        return water;
    }

    // ---- Skills ----

    public GSkill skill(GFighter f, String id) {
        return id.equals("basic") ? GSkill.basic(f.weapon) : GSkill.get(id);
    }

    /** The skills a fighter can choose from: its basic attack first. */
    public List<String> skillsOf(GFighter f) {
        List<String> out = new ArrayList<>();
        if (f.ai != Ai.DUMMY) out.add("basic");
        out.addAll(f.skills);
        return out;
    }

    /** The share of a projectile that hits: −10% per tile outside its band, tall grass, steam on the way. */
    public double hitChance(GFighter f, GSkill s, Pos target) {
        int d = f.pos.dist(target);
        int outside = d < s.bandMin() ? s.bandMin() - d : d > s.bandMax() ? d - s.bandMax() : 0;
        double chance = 1 - 0.1 * outside;
        if (board.tile(target).obstacle == Board.Obstacle.GRASS) chance -= 0.2;
        if (board.throughSteam(f.pos, target)) chance -= 0.3;
        return Math.max(0.05, Math.min(1, chance));
    }

    /** Why a skill can't be used at a tile now, or null. */
    public String whyNot(GFighter f, String id, Pos target) {
        if (winner != null) return "The fight is over.";
        if (f != current()) return "It isn't " + f.name + "'s turn.";
        if (!skillsOf(f).contains(id)) return f.name + " doesn't know that.";
        GSkill s = skill(f, id);
        if (f.ap < s.ap()) return s.name() + " needs " + s.ap() + " AP.";
        if (f.cooldowns.getOrDefault(id, 0) > 0) return s.name() + " is cooling down (" + f.cooldowns.get(id) + ").";
        if (s.art().equals("spear") && !f.weapon.equals("SPEAR")) return "Spear skills need a spear in hand.";
        if (s.target() == GSkill.Target.SELF) return null;
        if (target == null || !board.inside(target)) return "Choose a tile.";
        int d = f.pos.dist(target);
        if (s.target() == GSkill.Target.LINE) return d >= 1 ? null : "Choose a direction.";
        if (d < s.minRange() || d > s.maxRange()) return "Out of range (" + s.minRange() + "–" + s.maxRange() + ").";
        if (s.needsSight() && d > 1 && !seesTile(f.side, target)) return "You can't see that tile.";
        if (s.needsSight() && d > 1 && !board.sight(f.pos, target)) return "Something is in the way.";
        GFighter o = occupant(target);
        if (o != null && o.side != f.side && !sees(f.side, o) && s.target() != GSkill.Target.TILE) return "You can't see anyone there.";
        switch (s.target()) {
            case ENEMY -> {
                if (o == null || o.side == f.side) return "Choose an enemy.";
                if (id.equals("undertow") && !o.has(Status.WET) && board.tile(o.pos).ground != Ground.WATER) {
                    return "Undertow needs a target that is Wet or standing in water.";
                }
            }
            case ALLY -> {
                if (o == null || o.side != f.side) return "Choose yourself or an ally.";
            }
            case FIGHTER_OR_TILE -> {
                if (o == null && !board.open(target)) return "Choose a fighter or open ground.";
            }
            case TILE -> {
                if (id.equals("thunder_step") && (!board.open(target) || o != null)) return "Choose an empty tile.";
            }
            default -> {
            }
        }
        return null;
    }

    /** The tiles a skill would touch if used at a tile: the area preview. */
    public List<Pos> area(GFighter f, String id, Pos target) {
        return switch (id) {
            case "tidal_wave" -> board.square(target, 1);
            case "sweeping_spear" -> board.neighbours(f.pos);
            case "spear_wall" -> board.square(f.pos, 2);
            case "lightning_barrier" -> List.of(f.pos);
            case "piercing_thrust" -> line(f, target, f.art("spear") >= 5 ? 3 : 2);
            default -> target == null ? List.of() : List.of(target);
        };
    }

    private List<Pos> line(GFighter f, Pos target, int length) {
        List<Pos> out = new ArrayList<>();
        if (target == null) return out;
        int dx = Integer.signum(target.x() - f.pos.x());
        int dy = Integer.signum(target.y() - f.pos.y());
        Pos p = f.pos;
        for (int i = 0; i < length; i++) {
            p = p.plus(dx, dy);
            if (!board.inside(p) || board.tile(p).obstacle.blocksMove) break;
            out.add(p);
        }
        return out;
    }

    /**
     * Where Arc jumps next (Lightning Lv 2): the nearest enemy of the caster within 3 tiles of the last fighter hit
     * (4 with Conductive, Lv 3, when that fighter is Wet or in water); an ally only when no enemy is in reach
     * (decided 16 November 2026). Null when nobody is.
     */
    public GFighter arcJump(GFighter caster, GFighter from, Set<Integer> done) {
        GFighter enemy = null;
        GFighter ally = null;
        for (GFighter o : fighters) {
            if (!o.alive() || done.contains(o.id)) continue;
            int reach = caster.art("lightning") >= 3 && (o.has(Status.WET) || board.tile(o.pos).ground == Ground.WATER) ? 4 : 3;
            int d = o.pos.dist(from.pos);
            if (d > reach) continue;
            if (o.side != caster.side) {
                if (enemy == null || d < enemy.pos.dist(from.pos)) enemy = o;
            } else if (ally == null || d < ally.pos.dist(from.pos)) {
                ally = o;
            }
        }
        return enemy != null ? enemy : ally;
    }

    /** The tiles a missed projectile could land on: within 2 of the target, not the target's own. */
    public List<Pos> strayTiles(Pos target) {
        List<Pos> out = new ArrayList<>(board.square(target, 2));
        out.remove(target);
        return out;
    }

    /** Uses a skill at a tile (ignored for skills on yourself). */
    public void use(GFighter f, String id, Pos target) {
        String why = whyNot(f, id, target);
        if (why != null) throw new IllegalStateException(why);
        GSkill s = skill(f, id);
        f.ap -= s.ap();
        if (s.cooldown() > 0) f.cooldowns.put(id, s.cooldown());
        f.revealed = true;
        sayAs("SKILL", f, target == null ? null : occupant(target), target == null ? null : List.of(target), null,
                f.name + " uses " + s.name() + ".");
        effect(f, id, s, target);
        updateSight();
        checkEnd();
    }

    private interface OnHit {
        void apply(GFighter t);
    }

    private interface OnTile {
        void apply(Pos p);
    }

    /** A projectile: a hit roll, then the target's dodge; a miss lands on a random tile within 2 (prototype/grid-combat.md). */
    private void projectile(GFighter f, GSkill s, Pos target, OnHit onHit, OnTile onTile) {
        GFighter t = occupant(target);
        if (t == null) {
            event("SHOT", f, null, List.of(f.pos, target), 0, "");
            onTile.apply(target);
            return;
        }
        double chance = hitChance(f, s, target);
        boolean hit = rng.nextDouble() < chance;
        if (hit && !dodged(t)) {
            event("SHOT", f, t, List.of(f.pos, target), 1, "");
            onHit.apply(t);
            return;
        }
        if (!hit) say("It misses " + t.name + " (" + Math.round(chance * 100) + "% to hit).");
        List<Pos> stray = strayTiles(target);
        Pos land = stray.get(rng.nextInt(stray.size()));
        event("SHOT", f, null, List.of(f.pos, land), 0, "");
        if (!board.open(land)) {
            say("The stray shot breaks on an obstacle at " + land + ".");
            return;
        }
        GFighter other = occupant(land);
        if (other != null) {
            say("The stray shot hits " + other.name + " instead.");
            onHit.apply(other);
        } else {
            say("The stray shot lands at " + land + ".");
            onTile.apply(land);
        }
    }

    /** The dodge reaction: 1 reaction AP, the fighter's dodge chance (+25% with Afterimage). */
    private boolean dodged(GFighter t) {
        if (t.reactionAp < 1 || t.ai == Ai.DUMMY) return false;
        t.reactionAp--;
        double chance = Math.min(0.85, t.dodge + (t.has(Status.AFTERIMAGE) ? 0.25 : 0));
        if (rng.nextDouble() < chance) {
            say(t.name + " dodges.");
            return true;
        }
        return false;
    }

    private void effect(GFighter f, String id, GSkill s, Pos target) {
        GFighter t = occupant(target == null ? f.pos : target);
        switch (id) {
            case "basic" -> {
                if (s.projectile()) projectile(f, s, target, x -> damage(f, x, 1.0, AttackType.PHYSICAL, null, 0, false), p -> { });
                else if (!dodged(t)) damage(f, t, 1.0, basicType(f), null, 0, true);
            }
            case "water_bullet" -> projectile(f, s, target, x -> {
                // An elemental projectile also does to the target's tile what it does to a tile (prototype/grid-combat.md)
                Pos under = x.pos;
                damage(f, x, 0.7, AttackType.SPELL, Element.WATER, 0, false);
                if (x.alive()) wet(x, f.art("water") >= 3 ? 3 : 2);
                addWater(under, f);
            }, p -> {
                addWater(p, f);
                say("A puddle spreads at " + p + ".");
            });
            case "undertow" -> {
                if (dodged(t)) return;
                damage(f, t, 0.4, AttackType.SPELL, Element.WATER, 0, false);
                if (!t.alive()) return;
                boolean water = pull(f, t, 2);
                water |= board.tile(t.pos).ground == Ground.WATER;
                if (f.art("water") >= 5 && water) {
                    t.status.merge(Status.SLOWED, 1, Math::max);
                    say("Riptide: " + t.name + " is Slowed.");
                }
            }
            case "tidal_wave" -> {
                List<GFighter> hit = new ArrayList<>();
                for (Pos p : board.square(target, 1)) {
                    GFighter o = occupant(p);
                    if (o != null) hit.add(o);
                }
                for (GFighter o : hit) {
                    damage(f, o, 0.7, AttackType.SPELL, Element.WATER, 0, false);
                    if (o.alive()) wet(o, 3);
                }
                hit.sort(Comparator.comparingInt((GFighter o) -> -o.pos.dist(target)));
                for (GFighter o : hit) if (o.alive()) push(target, o, 1);
                for (Pos p : board.square(target, 1)) addWater(p, f);
                say("A 3 × 3 puddle floods around " + target + ".");
            }
            case "spring_water" -> {
                heal(t, 0.15);
                t.status.remove(Status.BURN);
                for (Pos p : board.square(t.pos, 1)) putOut(p);
                if (f.art("water") >= 7) {
                    for (GFighter o : fighters) {
                        if (o != t && o.alive() && o.side == f.side && o.pos.dist(t.pos) <= 2
                                && board.tile(o.pos).ground == Ground.WATER) heal(o, 0.075);
                    }
                }
            }
            case "water_prison" -> {
                if (dodged(t)) return;
                damage(f, t, 0.6, AttackType.SPELL, Element.WATER, 0, false);
                if (!t.alive()) return;
                if (t.has(Status.WET) || board.tile(t.pos).ground == Ground.WATER) {
                    t.status.merge(Status.ROOTED, 1, Math::max);
                    say(t.name + " is Rooted.");
                } else {
                    t.status.merge(Status.SLOWED, 1, Math::max);
                    say(t.name + " is Slowed.");
                }
            }
            case "thrust" -> {
                if (!dodged(t)) damage(f, t, f.art("spear") >= 9 ? 0.95 : 0.85, AttackType.PHYSICAL, null, 0.25, true);
            }
            case "hold_back" -> {
                if (dodged(t)) return;
                damage(f, t, 0.6, AttackType.PHYSICAL, null, 0, true);
                if (!t.alive()) return;
                push(f.pos, t, 1);
                if (lastCollided && f.art("spear") >= 3 && t.alive()) {
                    t.status.merge(Status.SLOWED, 1, Math::max);
                    say("Off Balance: " + t.name + " is Slowed.");
                }
            }
            case "piercing_thrust" -> {
                for (Pos p : line(f, target, f.art("spear") >= 5 ? 3 : 2)) {
                    GFighter o = occupant(p);
                    if (o != null) damage(f, o, 1.1, AttackType.PHYSICAL, null, 0.4, true);
                }
            }
            case "spear_wall" -> {
                f.status.put(Status.SPEAR_WALL, 1);
                f.wallStruck.clear();
            }
            case "sweeping_spear" -> {
                List<GFighter> around = new ArrayList<>();
                for (Pos p : board.neighbours(f.pos)) {
                    GFighter o = occupant(p);
                    if (o != null) around.add(o);
                }
                for (GFighter o : around) {
                    damage(f, o, 0.8, AttackType.PHYSICAL, null, 0, true);
                    if (!o.alive()) continue;
                    push(f.pos, o, 1);
                    if (o.alive() && rng.nextDouble() < 0.2) knockDown(o);
                }
            }
            case "spark" -> projectile(f, s, target, x -> {
                Pos under = x.pos;
                damage(f, x, 0.7, AttackType.SPELL, Element.LIGHTNING, 0, false);
                electrify(under, f);
            }, p -> electrify(p, f));
            case "arc" -> {
                // ARC events draw the bolt: caster to target, then each jump
                event("ARC", f, t, List.of(f.pos, t.pos), 1, "");
                if (dodged(t)) return;
                damage(f, t, 0.8, AttackType.SPELL, Element.LIGHTNING, 0, false);
                Set<Integer> done = new HashSet<>(List.of(f.id, t.id));
                GFighter from = t;
                double[] jumps = f.art("lightning") >= 9 ? new double[]{0.5, 0.25} : new double[]{0.5};
                for (double power : jumps) {
                    GFighter next = arcJump(f, from, done);
                    if (next == null) break;
                    event("ARC", from, next, List.of(from.pos, next.pos), 1, "");
                    say("The lightning leaps from " + from.name + " to " + next.name + ".");
                    damage(f, next, power, AttackType.SPELL, Element.LIGHTNING, 0, false);
                    done.add(next.id);
                    from = next;
                }
            }
            case "lightning_bolt" -> {
                if (t != null && !dodged(t)) damage(f, t, 1.4, AttackType.SPELL, Element.LIGHTNING, 0, false);
                electrify(target, f);
            }
            case "thunder_step" -> {
                Pos from = f.pos;
                electrify(from, f);
                f.pos = target;
                electrify(target, f);
                enter(f);
                if (f.art("lightning") >= 7) f.status.put(Status.AFTERIMAGE, 1);
                sayAs("BLINK", f, null, List.of(from, target), null, f.name + " flashes to " + target + ".");
            }
            case "lightning_barrier" -> {
                f.barrierHits = 2;
                f.status.put(Status.BARRIER, 1);
            }
            case "gore" -> {
                if (dodged(t)) return;
                damage(f, t, 1.3, AttackType.PHYSICAL, null, 0, true);
                if (t.alive()) push(f.pos, t, 1);
            }
            case "fire_spit" -> projectile(f, s, target, x -> {
                Pos under = x.pos;
                damage(f, x, 0.6, AttackType.SPELL, Element.FIRE, 0, false);
                if (x.alive()) burn(x, Math.max(1, (int) Math.round(0.2 * f.attack(AttackType.SPELL))));
                addFire(under, Math.max(1, (int) Math.round(0.2 * f.attack(AttackType.SPELL))));
            }, p -> {
                addFire(p, Math.max(1, (int) Math.round(0.2 * f.attack(AttackType.SPELL))));
                say("Fire catches at " + p + ".");
            });
            default -> throw new IllegalStateException("No effect for " + id);
        }
    }
}
