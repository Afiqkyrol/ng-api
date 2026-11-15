package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.grid.Board.Ground;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Ai;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Status;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The grid AI (29-grid-combat.md, Enemies on a grid): it picks the best skill it can use from where it stands, by
 * expected damage (or healing) per AP; when nothing is worth it, it moves to a better tile and tries again. Chargers
 * close in; skirmishers keep their best range. Companions use the same rules.
 */
final class GridAi {

    private GridAi() {
    }

    private record Choice(String skill, Pos target, double value) {
    }

    static void takeTurn(GridFight fight, GFighter f) {
        if (f.ai == Ai.DUMMY) return;
        for (int i = 0; i < 16 && f.ap > 0 && fight.winner == null && f.alive(); i++) {
            Choice best = bestSkill(fight, f);
            if (best != null && best.value() > 0) {
                try {
                    fight.use(f, best.skill(), best.target());
                    continue;
                } catch (IllegalStateException e) {
                    // fall through to moving
                }
            }
            if (!moveSomewhere(fight, f)) break;
        }
    }

    private static List<GFighter> visibleEnemies(GridFight fight, GFighter f) {
        List<GFighter> out = new ArrayList<>();
        for (GFighter o : fight.fighters) if (o.alive() && o.side != f.side && fight.sees(f.side, o)) out.add(o);
        return out;
    }

    /** The best skill and target from here, by value per AP. */
    private static Choice bestSkill(GridFight fight, GFighter f) {
        Choice best = null;
        List<GFighter> enemies = visibleEnemies(fight, f);
        for (String id : fight.skillsOf(f)) {
            GSkill s = fight.skill(f, id);
            for (Pos target : candidates(fight, f, s, enemies)) {
                if (fight.whyNot(f, id, target) != null) continue;
                double v = value(fight, f, id, s, target) / Math.max(1, s.ap());
                if (best == null || v > best.value()) best = new Choice(id, target, v);
            }
        }
        return best;
    }

    private static List<Pos> candidates(GridFight fight, GFighter f, GSkill s, List<GFighter> enemies) {
        List<Pos> out = new ArrayList<>();
        switch (s.target()) {
            case SELF -> out.add(f.pos);
            case ALLY -> {
                for (GFighter o : fight.fighters) if (o.alive() && o.side == f.side) out.add(o.pos);
            }
            case LINE -> out.addAll(fight.board.neighbours(f.pos));
            case TILE -> {
                if (s.id().equals("thunder_step")) {
                    if (enemies.stream().anyMatch(e -> e.pos.dist(f.pos) <= 1)) out.addAll(fight.board.square(f.pos, 3));
                } else {
                    for (GFighter e : enemies) out.addAll(fight.board.square(e.pos, 1));
                }
            }
            default -> {
                for (GFighter e : enemies) out.add(e.pos);
            }
        }
        return out;
    }

    private static double hit(GridFight fight, GFighter f, GFighter t, double power, AttackType type, Element el, double ign) {
        double v = fight.estimate(f, t, power, type, el, ign);
        return t.side == f.side ? -1.5 * v : v;
    }

    /** What a skill at a tile is worth: expected damage to enemies, less 1.5× what it does to allies, plus its control. */
    private static double value(GridFight fight, GFighter f, String id, GSkill s, Pos target) {
        GFighter t = fight.occupant(target);
        double chance = s.projectile() && t != null ? fight.hitChance(f, s, target) : 1;
        double spell = f.attack(AttackType.SPELL);
        return switch (id) {
            case "basic" -> t == null ? 0 : chance * hit(fight, f, t, 1.0, GridFight.basicType(f), null, 0);
            case "water_bullet" -> t == null ? 0 : chance * hit(fight, f, t, 0.7, AttackType.SPELL, Element.WATER, 0) * (t.has(Status.WET) ? 1 : 1.2);
            case "undertow" -> t == null ? 0 : hit(fight, f, t, 0.4, AttackType.SPELL, Element.WATER, 0) * 1.4;
            case "water_prison" -> t == null ? 0 : hit(fight, f, t, 0.6, AttackType.SPELL, Element.WATER, 0)
                    * (t.has(Status.WET) || fight.board.tile(t.pos).ground == Ground.WATER ? 1.8 : 1.3);
            case "tidal_wave" -> {
                double v = 0;
                for (Pos p : fight.board.square(target, 1)) {
                    GFighter o = fight.occupant(p);
                    if (o != null) v += hit(fight, f, o, 0.7, AttackType.SPELL, Element.WATER, 0);
                }
                yield v;
            }
            case "spring_water" -> t == null || t.hp > t.maxHp * 0.6 ? 0 : t.maxHp * 0.15 * (t.hp < t.maxHp * 0.35 ? 2 : 1);
            case "thrust" -> t == null ? 0 : hit(fight, f, t, f.art("spear") >= 9 ? 0.95 : 0.85, AttackType.PHYSICAL, null, 0.25);
            case "hold_back" -> t == null ? 0 : hit(fight, f, t, 0.6, AttackType.PHYSICAL, null, 0) * 1.2;
            case "piercing_thrust" -> {
                double v = 0;
                for (Pos p : fight.area(f, id, target)) {
                    GFighter o = fight.occupant(p);
                    if (o != null) v += hit(fight, f, o, 1.1, AttackType.PHYSICAL, null, 0.4);
                }
                yield v;
            }
            case "spear_wall" -> {
                long near = fight.fighters.stream().filter(o -> o.alive() && o.side != f.side && o.pos.dist(f.pos) > 2 && o.pos.dist(f.pos) <= 5).count();
                yield near * f.attack(AttackType.PHYSICAL) * 0.4;
            }
            case "sweeping_spear" -> {
                double v = 0;
                for (Pos p : fight.board.neighbours(f.pos)) {
                    GFighter o = fight.occupant(p);
                    if (o != null) v += hit(fight, f, o, 0.8, AttackType.PHYSICAL, null, 0);
                }
                yield v;
            }
            case "spark" -> t == null ? 0 : chance * hit(fight, f, t, 0.7, AttackType.SPELL, Element.LIGHTNING, 0) * (t.has(Status.WET) ? 2 : 1);
            case "arc" -> t == null ? 0 : hit(fight, f, t, 0.8, AttackType.SPELL, Element.LIGHTNING, 0) * (t.has(Status.WET) ? 2 : 1.2);
            case "lightning_bolt" -> t == null ? 0 : hit(fight, f, t, 1.4, AttackType.SPELL, Element.LIGHTNING, 0) * (t.has(Status.WET) ? 1.5 : 1);
            case "thunder_step" -> {
                double nearest = visibleEnemies(fight, f).stream().mapToInt(e -> e.pos.dist(target)).min().orElse(0);
                yield nearest >= 3 ? spell * 0.6 : 0;
            }
            case "lightning_barrier" -> fight.fighters.stream().anyMatch(o -> o.alive() && o.side != f.side && o.pos.dist(f.pos) <= 2) ? f.maxHp * 0.08 : 0;
            case "gore" -> t == null ? 0 : hit(fight, f, t, 1.3, AttackType.PHYSICAL, null, 0);
            case "fire_spit" -> t == null ? 0 : chance * hit(fight, f, t, 0.6, AttackType.SPELL, Element.FIRE, 0) * 1.3;
            default -> 0;
        };
    }

    /** The farthest a fighter can reach with its skills, and its best band for a projectile. */
    private static int[] preferred(GridFight fight, GFighter f) {
        int lo = 1;
        int hi = 1;
        for (String id : fight.skillsOf(f)) {
            GSkill s = fight.skill(f, id);
            if (s.target() == GSkill.Target.SELF || s.target() == GSkill.Target.ALLY || id.equals("thunder_step")) continue;
            if (s.projectile()) {
                lo = Math.max(lo, s.bandMin());
                hi = Math.max(hi, s.bandMax());
            } else {
                hi = Math.max(hi, s.maxRange());
            }
        }
        return new int[]{lo, hi};
    }

    /** Moves to the best tile it can reach; false when standing still is best. */
    private static boolean moveSomewhere(GridFight fight, GFighter f) {
        if (f.has(Status.ROOTED)) return false;
        List<GFighter> enemies = visibleEnemies(fight, f);
        List<Pos> goals = new ArrayList<>();
        for (GFighter e : enemies) goals.add(e.pos);
        if (goals.isEmpty()) {
            for (GFighter o : fight.fighters) if (o.alive() && o.side != f.side) goals.add(o.lastSeen != null ? o.lastSeen : new Pos(f.side == 0 ? Board.WIDTH - 1 : 0, o.pos.y()));
        }
        if (goals.isEmpty()) return false;
        int[] band = preferred(fight, f);
        boolean ranged = f.ai == Ai.SKIRMISHER;
        Map<Pos, Integer> reach = fight.reachable(f, true);
        Pos bestTile = f.pos;
        double bestScore = score(fight, f, f.pos, goals, band, ranged, 0);
        for (Map.Entry<Pos, Integer> e : reach.entrySet()) {
            int left = f.ap - e.getValue();
            double sc = score(fight, f, e.getKey(), goals, band, ranged, e.getValue()) - (left < 1 ? 3 : 0);
            if (sc > bestScore + 0.01) {
                bestScore = sc;
                bestTile = e.getKey();
            }
        }
        if (bestTile.equals(f.pos)) return false;
        if (fight.whyNotMove(f, bestTile) != null) return false;
        fight.move(f, bestTile);
        return true;
    }

    private static double score(GridFight fight, GFighter f, Pos p, List<Pos> goals, int[] band, boolean ranged, int cost) {
        int d = goals.stream().mapToInt(g -> g.dist(p)).min().orElse(99);
        boolean sight = goals.stream().anyMatch(g -> g.dist(p) <= 1 || fight.board.sight(p, g));
        double sc;
        if (ranged) {
            sc = d >= band[0] && d <= band[1] ? 20 : -Math.abs(d - (band[0] + band[1]) / 2.0) * 3;
            if (d <= 1) sc -= 15;
            if (sight) sc += 8;
        } else {
            sc = d <= band[1] ? 20 : -d * 3;
            if (sight) sc += 2;
        }
        if (fight.board.tile(p).ground == Ground.FIRE) sc -= 12;
        if (fight.board.tile(p).charged() && !f.flowing() && !f.conduit()) sc -= 12;
        return sc - cost * 0.5;
    }
}
