package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.grid.Board.Cloud;
import com.cerouno.mythrift.games.xianxia.grid.Board.Ground;
import com.cerouno.mythrift.games.xianxia.grid.Board.Tile;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Ai;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Status;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The grid AI (29-grid-combat.md, Enemies on a grid). Rule-based, no language model: each step it weighs three kinds
 * of plan and takes the best.
 *
 * <ul>
 *   <li><b>Act here:</b> the best skill from where it stands.</li>
 *   <li><b>Move, then act:</b> every tile it can reach, with the best skill from there on the AP left.</li>
 *   <li><b>Reposition:</b> a better tile for next turn, when nothing is worth doing now.</li>
 * </ul>
 *
 * A skill's worth is its expected effect, not just damage: finishing a fighter (no worth in overkill), Shock and
 * Paralyze (AP the target loses), wetting a target when its side has lightning, lightning running through water and
 * steam, rooting or slowing a charger before it arrives, pushes into walls and hazards, healing who needs it, and harm
 * to its own side (×1.5 against). Tiles are judged by danger: which enemies could reach or shoot it next turn. It keeps
 * a reaction AP when its last action would be weak and enemies are close. Companions use the same rules.
 */
final class GridAi {

    /** Worth below this per AP isn't worth spending the last AP on when an AP kept could dodge or strike. */
    private static final double RESERVE_SHARE = 0.35;

    private GridAi() {
    }

    private record Choice(String skill, Pos target, Pos moveTo, double perAp, double value) {
    }

    static void takeTurn(GridFight fight, GFighter f) {
        if (f.ai == Ai.DUMMY) return;
        for (int i = 0; i < 20 && f.ap > 0 && fight.winner == null && f.alive(); i++) {
            Choice c = plan(fight, f);
            if (c == null) break;
            if (f.ap == 1 && keepReaction(fight, f, c)) break;
            if (c.moveTo() != null) {
                if (fight.whyNotMove(f, c.moveTo()) != null) break;
                fight.move(f, c.moveTo());
                continue;
            }
            try {
                fight.use(f, c.skill(), c.target());
            } catch (IllegalStateException e) {
                break;
            }
        }
    }

    // ---- Planning ----

    private static Choice plan(GridFight fight, GFighter f) {
        double scale = scale(fight, f);
        Map<Pos, Integer> reach = fight.reachable(f, true);
        // Standing in fire or charged water: keep the AP to step out, or step out first if there isn't enough for both
        int keep = 0;
        if (hazard(fight, f, f.pos) > 0) {
            Pos out = null;
            int outCost = Integer.MAX_VALUE;
            for (Map.Entry<Pos, Integer> e : reach.entrySet()) {
                if (hazard(fight, f, e.getKey()) == 0 && e.getValue() < outCost) {
                    out = e.getKey();
                    outCost = e.getValue();
                }
            }
            if (out != null) {
                if (f.ap <= outCost) return new Choice(null, null, out, 0, 0);
                keep = outCost;
            }
        }
        Choice here = bestSkill(fight, f, f.ap - keep);
        Choice best = here != null && here.value() > 0.02 * scale ? here : null;
        double dangerHere = danger(fight, f, f.pos);
        // Move, then act: a tile it can reach and the best skill from there with the AP left
        Pos home = f.pos;
        int ap = f.ap;
        for (Map.Entry<Pos, Integer> e : reach.entrySet()) {
            int left = ap - e.getValue();
            if (left < 1) continue;
            f.pos = e.getKey();
            f.ap = left;
            try {
                Choice there = bestSkill(fight, f, left);
                if (there == null || there.value() <= 0.02 * scale) continue;
                double risk = (danger(fight, f, e.getKey()) - dangerHere) * riskWeight(f);
                double value = there.value() - risk - e.getValue() * 0.01 * scale;
                double perAp = value / (e.getValue() + fight.skill(f, there.skill()).ap());
                if (best == null || perAp > best.perAp() * 1.05) best = new Choice(null, null, e.getKey(), perAp, value);
            } finally {
                f.pos = home;
                f.ap = ap;
            }
        }
        if (best != null) return best;
        // Nothing worth doing from here or anywhere in reach this turn: get into a better place for the next
        Pos tile = reposition(fight, f, reach);
        return tile == null ? null : new Choice(null, null, tile, 0, 0);
    }

    /** Spends the last AP only if it's worth more than keeping it to dodge or strike back. */
    private static boolean keepReaction(GridFight fight, GFighter f, Choice c) {
        boolean threatened = fight.fighters.stream().anyMatch(o -> o.alive() && o.side != f.side && o.pos.dist(f.pos) <= 3);
        return threatened && c.perAp() < RESERVE_SHARE * scale(fight, f);
    }

    /** A fighter's typical hit, the unit values are measured in. */
    private static double scale(GridFight fight, GFighter f) {
        return Math.max(1, Math.max(f.attack(AttackType.SPELL), Math.max(f.attack(AttackType.PHYSICAL), f.attack(AttackType.SWORD_QI))));
    }

    private static double riskWeight(GFighter f) {
        return f.role() == Ai.SKIRMISHER ? 1.0 : 0.35;
    }

    private static List<GFighter> visibleEnemies(GridFight fight, GFighter f) {
        List<GFighter> out = new ArrayList<>();
        for (GFighter o : fight.fighters) if (o.alive() && o.side != f.side && fight.sees(f.side, o)) out.add(o);
        return out;
    }

    /** The best skill and target from where the fighter stands now, by worth per AP. */
    private static Choice bestSkill(GridFight fight, GFighter f, int ap) {
        Choice best = null;
        List<GFighter> enemies = visibleEnemies(fight, f);
        for (String id : fight.skillsOf(f)) {
            GSkill s = fight.skill(f, id);
            if (s.ap() > ap) continue;
            for (Pos target : candidates(fight, f, s, enemies)) {
                if (fight.whyNot(f, id, target) != null) continue;
                double v = value(fight, f, id, s, target);
                if (v <= 0) continue;
                double perAp = v / Math.max(1, s.ap());
                if (best == null || perAp > best.perAp()) best = new Choice(id, target, null, perAp, v);
            }
        }
        return best;
    }

    private static List<Pos> candidates(GridFight fight, GFighter f, GSkill s, List<GFighter> enemies) {
        Set<Pos> out = new HashSet<>();
        switch (s.target()) {
            case SELF -> out.add(f.pos);
            case ALLY -> {
                for (GFighter o : fight.fighters) if (o.alive() && o.side == f.side) out.add(o.pos);
            }
            case LINE -> out.addAll(fight.board.neighbours(f.pos));
            case TILE -> {
                if (s.id().equals("thunder_step")) out.addAll(fight.board.square(f.pos, 3));
                else for (GFighter e : enemies) out.addAll(fight.board.square(e.pos, 1));
            }
            case FIGHTER_OR_TILE -> {
                for (GFighter e : enemies) out.add(e.pos);
                // Water and steam near enemies: lightning can light it, a puddle can be laid where they'll walk
                for (GFighter e : enemies) for (Pos p : fight.board.square(e.pos, 2)) {
                    Tile t = fight.board.tile(p);
                    if (t.ground == Ground.WATER || t.cloud == Cloud.STEAM) out.add(p);
                }
            }
            default -> {
                for (GFighter e : enemies) out.add(e.pos);
            }
        }
        return new ArrayList<>(out);
    }

    // ---- What an action is worth ----

    /** What a fighter would deal in a turn: the yardstick for how much a lost AP, a root or a kill matters. */
    private static double threat(GridFight fight, GFighter e, GFighter victim) {
        AttackType type = e.attack(AttackType.SPELL) > e.attack(AttackType.PHYSICAL) && !e.skills.isEmpty()
                ? AttackType.SPELL : GridFight.basicType(e);
        return fight.estimate(e, victim, 0.8, type, null, 0) * Math.max(1, e.apPerTurn);
    }

    private static boolean ourLightning(GridFight fight, GFighter f) {
        for (GFighter o : fight.fighters) {
            if (o.alive() && o.side == f.side && o.art("lightning") > 0) return true;
        }
        return false;
    }

    /**
     * A hit's worth to the attacker: the damage that counts (no more than the target has left), a bonus for a kill,
     * Shock on a Wet target hit by lightning, and −1.5× when it lands on its own side.
     */
    private static double hit(GridFight fight, GFighter f, GFighter t, double power, AttackType type, Element el, double ign) {
        double dmg = fight.estimate(f, t, power, type, el, ign);
        double left = t.hp + t.barrier;
        double v = Math.min(dmg, left);
        if (dmg >= left) v += 0.6 * threat(fight, t, f);
        else v *= 1 + 0.4 * (1 - left / Math.max(1.0, t.maxHp + t.maxBarrier));
        if (el == Element.LIGHTNING && t.has(Status.WET) && t.paralyzeLoss < 2) v += apWorth(fight, t, f) * 2;
        return t.side == f.side ? -1.5 * v : v;
    }

    /** The damage one AP of this fighter is worth. */
    private static double apWorth(GridFight fight, GFighter t, GFighter vs) {
        return threat(fight, t, vs) / Math.max(1, t.apPerTurn);
    }

    /** Lightning reaching a tile: every fighter in the connected water or steam takes the charge and risks Paralyze. */
    private static double electrifyWorth(GridFight fight, GFighter f, Pos p) {
        Tile t = fight.board.tile(p);
        Set<Pos> pool = new HashSet<>();
        if (t.ground == Ground.WATER) pool.addAll(fight.board.connected(p, x -> x.ground == Ground.WATER));
        if (t.cloud == Cloud.STEAM) pool.addAll(fight.board.connected(p, x -> x.cloud == Cloud.STEAM));
        if (pool.isEmpty()) return 0;
        double charge = (f.art("lightning") >= 5 ? 0.45 : 0.30) * f.attack(AttackType.SPELL);
        double v = 0;
        for (Pos q : pool) {
            GFighter o = fight.occupant(q);
            if (o == null) continue;
            boolean immune = o.conduit() || (fight.board.tile(q).ground == Ground.WATER && o.flowing() && fight.board.tile(q).cloud != Cloud.STEAM);
            if (immune) continue;
            double w = charge * 2 + 0.3 * apWorth(fight, o, f) * 2;
            v += o.side == f.side ? -1.5 * w : w;
        }
        return v;
    }

    /** Stopping a fighter from moving: worth a lot against a charger still on its way, little against one already there. */
    private static double holdWorth(GridFight fight, GFighter f, GFighter t, double share) {
        if (t.side == f.side) return 0;
        boolean melee = t.role() == Ai.CHARGER;
        boolean arrived = fight.fighters.stream().anyMatch(o -> o.alive() && o.side == f.side && o.pos.dist(t.pos) <= 1);
        double w = threat(fight, t, f) * share;
        return melee && !arrived ? w : w * 0.25;
    }

    /** A push's worth: a wall or a fighter behind (collision) or a hazard to land in. */
    private static double pushWorth(GridFight fight, GFighter f, Pos from, GFighter t, int n) {
        if (t.side == f.side || t.pos.equals(from)) return 0;
        int dx = Integer.signum(t.pos.x() - from.x());
        int dy = Integer.signum(t.pos.y() - from.y());
        Pos p = t.pos;
        for (int i = 0; i < n; i++) {
            Pos next = p.plus(dx, dy);
            if (!fight.board.open(next) || fight.occupant(next) != null) return t.maxHp * 0.10 * (n - i);
            p = next;
            Tile tile = fight.board.tile(p);
            if (tile.ground == Ground.FIRE || tile.charged() || tile.cloudCharged()) return 0.25 * threat(fight, t, f);
        }
        // Pushed further from the pusher: worth something to a fighter that wants distance
        return f.role() == Ai.SKIRMISHER ? 0.15 * threat(fight, t, f) : 0;
    }

    /** What a skill at a tile is worth to the fighter using it. */
    private static double value(GridFight fight, GFighter f, String id, GSkill s, Pos target) {
        GFighter t = fight.occupant(target);
        double chance = s.projectile() && t != null ? fight.hitChance(f, s, target) : 1;
        boolean lightningFriend = ourLightning(fight, f);
        return switch (id) {
            case "basic" -> t == null ? 0 : chance * hit(fight, f, t, 1.0, GridFight.basicType(f), null, 0);
            case "water_bullet" -> {
                if (t == null) yield 0;
                double v = hit(fight, f, t, 0.7, AttackType.SPELL, Element.WATER, 0);
                if (t.side != f.side && !t.has(Status.WET) && lightningFriend) v += apWorth(fight, t, f);
                yield chance * v;
            }
            case "undertow" -> t == null ? 0 : hit(fight, f, t, 0.4, AttackType.SPELL, Element.WATER, 0)
                    + (f.role() == Ai.CHARGER ? 0.3 * threat(fight, t, f) : 0) + (f.art("water") >= 5 ? holdWorth(fight, f, t, 0.3) : 0);
            case "water_prison" -> {
                if (t == null) yield 0;
                boolean root = t.has(Status.WET) || fight.board.tile(t.pos).ground == Ground.WATER;
                yield hit(fight, f, t, 0.6, AttackType.SPELL, Element.WATER, 0) + holdWorth(fight, f, t, root ? 0.9 : 0.4);
            }
            case "tidal_wave" -> {
                double v = 0;
                for (Pos p : fight.board.square(target, 1)) {
                    GFighter o = fight.occupant(p);
                    if (o == null) continue;
                    v += hit(fight, f, o, 0.7, AttackType.SPELL, Element.WATER, 0);
                    if (o.side != f.side && lightningFriend && !o.has(Status.WET)) v += 0.6 * apWorth(fight, o, f);
                    if (!p.equals(target)) v += pushWorth(fight, f, target, o, 1);
                }
                yield v;
            }
            case "spring_water" -> {
                if (t == null || t.side != f.side) yield 0;
                double missing = t.maxHp - t.hp;
                double heal = Math.min(missing, t.maxHp * 0.15);
                double urgency = t.hp < t.maxHp * 0.35 ? 2.5 : t.hp < t.maxHp * 0.6 ? 1.3 : 0.4;
                yield heal * urgency + (t.has(Status.BURN) ? t.burnPower * 2 : 0);
            }
            case "thrust" -> t == null ? 0 : hit(fight, f, t, f.art("spear") >= 9 ? 0.95 : 0.85, AttackType.PHYSICAL, null, 0.25);
            case "hold_back" -> t == null ? 0 : hit(fight, f, t, 0.6, AttackType.PHYSICAL, null, 0) + pushWorth(fight, f, f.pos, t, 1)
                    + (f.weapon.equals("SPEAR") && t.pos.dist(f.pos) == 1 ? 0.25 * threat(fight, t, f) : 0);
            case "piercing_thrust" -> {
                double v = 0;
                for (Pos p : fight.area(f, id, target)) {
                    GFighter o = fight.occupant(p);
                    if (o != null) v += hit(fight, f, o, 1.1, AttackType.PHYSICAL, null, 0.4);
                }
                yield v;
            }
            case "spear_wall" -> {
                double v = 0;
                for (GFighter o : fight.fighters) {
                    if (!o.alive() || o.side == f.side || o.role() != Ai.CHARGER) continue;
                    int d = o.pos.dist(f.pos);
                    if (d > 2 && d <= 2 + o.apPerTurn) v += fight.estimate(f, o, f.art("spear") >= 7 ? 0.8 : 0.6, AttackType.PHYSICAL, null, 0) + 0.3 * threat(fight, o, f);
                }
                yield v;
            }
            case "sweeping_spear" -> {
                double v = 0;
                for (Pos p : fight.board.neighbours(f.pos)) {
                    GFighter o = fight.occupant(p);
                    if (o == null) continue;
                    v += hit(fight, f, o, 0.8, AttackType.PHYSICAL, null, 0) + pushWorth(fight, f, f.pos, o, 1);
                    if (o.side != f.side) v += 0.2 * 2 * apWorth(fight, o, f);
                }
                yield v;
            }
            case "spark" -> t == null ? electrifyWorth(fight, f, target)
                    : chance * hit(fight, f, t, 0.7, AttackType.SPELL, Element.LIGHTNING, 0) + electrifyWorth(fight, f, target);
            case "arc" -> {
                if (t == null) yield 0;
                double v = hit(fight, f, t, 0.8, AttackType.SPELL, Element.LIGHTNING, 0);
                Set<Integer> done = new HashSet<>(List.of(f.id, t.id));
                GFighter from = t;
                double[] jumps = f.art("lightning") >= 9 ? new double[]{0.5, 0.25} : new double[]{0.5};
                for (double power : jumps) {
                    GFighter next = null;
                    for (GFighter o : fight.fighters) {
                        if (!o.alive() || done.contains(o.id)) continue;
                        int r = f.art("lightning") >= 3 && (o.has(Status.WET) || fight.board.tile(o.pos).ground == Ground.WATER) ? 3 : 2;
                        if (o.pos.dist(from.pos) > r) continue;
                        if (next == null || o.pos.dist(from.pos) < next.pos.dist(from.pos)) next = o;
                    }
                    if (next == null) break;
                    v += hit(fight, f, next, power, AttackType.SPELL, Element.LIGHTNING, 0);
                    done.add(next.id);
                    from = next;
                }
                yield v;
            }
            case "lightning_bolt" -> (t == null ? 0 : hit(fight, f, t, 1.4, AttackType.SPELL, Element.LIGHTNING, 0)) + electrifyWorth(fight, f, target);
            case "thunder_step" -> {
                // An escape: worth the danger it leaves behind, for a fighter that wants distance
                if (f.role() != Ai.SKIRMISHER) yield 0;
                double now = danger(fight, f, f.pos);
                Pos home = f.pos;
                f.pos = target;
                double then;
                try {
                    then = danger(fight, f, target);
                } finally {
                    f.pos = home;
                }
                yield Math.max(0, now - then) * 0.8;
            }
            case "lightning_barrier" -> 0.4 * danger(fight, f, f.pos)
                    + fight.fighters.stream().filter(o -> o.alive() && o.side != f.side && o.role() == Ai.CHARGER && o.pos.dist(f.pos) <= 2)
                    .mapToDouble(o -> fight.estimate(f, o, 0.4, AttackType.SPELL, Element.LIGHTNING, 0)).sum();
            case "gore" -> t == null ? 0 : hit(fight, f, t, 1.3, AttackType.PHYSICAL, null, 0) + pushWorth(fight, f, f.pos, t, 1);
            case "fire_spit" -> {
                if (t == null) {
                    // Fire on water makes steam; fire where enemies will walk burns them
                    Tile tile = fight.board.tile(target);
                    yield tile.ground == Ground.WATER ? 0.2 * scale(fight, f) : 0;
                }
                yield chance * (hit(fight, f, t, 0.6, AttackType.SPELL, Element.FIRE, 0) + (t.side != f.side ? 0.4 * f.attack(AttackType.SPELL) : 0));
            }
            default -> 0;
        };
    }

    // ---- Where to stand ----

    /**
     * How much harm could come to a tile next turn: every visible enemy that could walk into reach of it, or shoot it
     * from where it stands or a short step, adds the damage it would do.
     */
    static double danger(GridFight fight, GFighter f, Pos p) {
        double d = 0;
        for (GFighter e : fight.fighters) {
            if (!e.alive() || e.side == f.side || !fight.sees(f.side, e)) continue;
            int dist = e.pos.dist(p);
            int reach = 1;
            boolean ranged = false;
            for (String id : fight.skillsOf(e)) {
                GSkill s = fight.skill(e, id);
                if (s.target() == GSkill.Target.SELF || s.target() == GSkill.Target.ALLY || id.equals("thunder_step")) continue;
                reach = Math.max(reach, s.projectile() ? s.bandMax() : s.maxRange());
                ranged |= s.projectile();
            }
            int steps = ranged ? Math.max(1, e.apPerTurn / 3) : Math.max(1, e.apPerTurn - 1);
            if (dist > reach + steps) continue;
            if (ranged && dist > 1 && !fight.board.sight(e.pos, p) && dist > reach) continue;
            double share = ranged ? 0.6 : 1.0;
            if (!ranged && dist > reach) share *= 0.7;
            d += threat(fight, e, f) * share;
        }
        // Water under you when the enemy has lightning; fire and electrified ground at what they really cost
        Tile t = fight.board.tile(p);
        boolean enemyLightning = fight.fighters.stream().anyMatch(o -> o.alive() && o.side != f.side && o.art("lightning") > 0);
        if (enemyLightning && (t.ground == Ground.WATER || t.cloud == Cloud.STEAM) && !f.conduit()) d += 0.3 * scale(fight, f);
        if (t.obstacle == Board.Obstacle.GRASS) d *= 0.8;
        d += hazard(fight, f, p);
        return d;
    }

    /**
     * What standing on a tile at the start of the next turn costs: fire burns about twice its power (Burn lasts 2
     * rounds); electrified water or steam deals its charge and may Paralyze (2 AP). Zero for a safe tile, or one the
     * fighter is immune to (Flowing Steps, Storm Conduit).
     */
    static double hazard(GridFight fight, GFighter f, Pos p) {
        Tile t = fight.board.tile(p);
        double v = 0;
        if (t.ground == Ground.FIRE && !f.has(Status.WET)) v += 2.0 * Math.max(1, t.firePower) + 0.1 * scale(fight, f);
        double paralyze = 0.3 * 2 * scale(fight, f) * 0.8;
        if (t.charged() && !f.flowing() && !f.conduit()) v += t.chargePower + paralyze;
        if (t.cloudCharged() && !f.conduit()) v += t.cloudChargePower + paralyze;
        return v;
    }

    /** The best tile to end the turn on when there's nothing to do this turn: closer for a charger, in range and safe for a caster. */
    private static Pos reposition(GridFight fight, GFighter f, Map<Pos, Integer> reach) {
        if (f.has(Status.ROOTED) || reach.isEmpty()) return null;
        List<Pos> goals = new ArrayList<>();
        for (GFighter e : visibleEnemies(fight, f)) goals.add(e.pos);
        if (goals.isEmpty()) {
            for (GFighter o : fight.fighters) {
                if (o.alive() && o.side != f.side) goals.add(o.lastSeen != null ? o.lastSeen : new Pos(f.side == 0 ? Board.WIDTH - 1 : 0, o.pos.y()));
            }
        }
        if (goals.isEmpty()) return null;
        int[] band = preferred(fight, f);
        Pos best = null;
        double bestScore = place(fight, f, f.pos, goals, band, 0);
        for (Map.Entry<Pos, Integer> e : reach.entrySet()) {
            double sc = place(fight, f, e.getKey(), goals, band, e.getValue());
            if (sc > bestScore + 0.01) {
                bestScore = sc;
                best = e.getKey();
            }
        }
        return best;
    }

    private static double place(GridFight fight, GFighter f, Pos p, List<Pos> goals, int[] band, int cost) {
        int d = goals.stream().mapToInt(g -> g.dist(p)).min().orElse(99);
        boolean sight = goals.stream().anyMatch(g -> g.dist(p) <= 1 || fight.board.sight(p, g));
        double sc;
        if (f.role() == Ai.SKIRMISHER) {
            // Just outside what the enemy can reach next turn, but close enough to shoot the turn after
            sc = -Math.abs(d - (band[1] + 1)) * 2.0 + (sight ? 3 : 0);
        } else {
            sc = -d * 3.0 + (sight ? 1 : 0);
        }
        // Allies close by help; bunching up invites an area hit
        long near = fight.fighters.stream().filter(o -> o != f && o.alive() && o.side == f.side && o.pos.dist(p) <= 1).count();
        sc -= near * 1.5;
        double danger = danger(fight, f, p) / scale(fight, f);
        sc -= danger * (f.role() == Ai.SKIRMISHER ? 3.0 : 0.8);
        // Never end a turn in fire or charged water by choice: a turn standing there costs at least as much as the hazard
        sc -= hazard(fight, f, p) / scale(fight, f) * 6;
        return sc - cost * 0.2;
    }

    /** The fighter's best band to attack from: its longest projectile band, or its melee reach. */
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
}
