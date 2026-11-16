package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.grid.legacy.content.Content;
import com.cerouno.mythrift.games.xianxia.grid.legacy.model.AttackType;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.grid.GFighter.Ai;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.ActRequest;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.FighterView;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.GridView;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.NewRequest;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.Options;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.Preview;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.SkillView;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.TileView;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.XY;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;

/**
 * The grid simulator (prototype/grid-combat.md): one practice fight per user, kept in memory, to try the grid rules before
 * they replace the game's fights. Nothing is saved; a restart forgets it.
 */
@Service
public class GridService {

    private final Content content = Content.load();
    private final Map<Long, GridFight> fights = new ConcurrentHashMap<>();

    private static int or(Integer v, int d) {
        return v == null ? d : v;
    }

    public GridView create(Long userId, NewRequest r) {
        long seed = r.seed() == null || r.seed() == 0 ? ThreadLocalRandom.current().nextLong(1, 1_000_000) : r.seed();
        GridSetup.Spec spec = new GridSetup.Spec(or(r.qi(), 5), or(r.body(), 0), or(r.water(), 5), or(r.spear(), 0),
                or(r.lightning(), 0), r.weapon() == null ? "NONE" : r.weapon(), r.allies(), r.enemies(), or(r.enemyLevel(), 0),
                seed, or(r.obstacles(), 20));
        GridFight fight = GridSetup.create(spec, content);
        fights.put(userId, fight);
        return view(fight, 0);
    }

    private GridFight fight(Long userId) {
        GridFight f = fights.get(userId);
        if (f == null) throw new IllegalStateException("There's no practice fight. Start one.");
        return f;
    }

    public GridView get(Long userId) {
        GridFight f = fights.get(userId);
        return f == null ? null : view(f, f.lastSeq());
    }

    public synchronized GridView act(Long userId, ActRequest r) {
        GridFight fight = fight(userId);
        GFighter me = fight.current();
        if (me.ai != Ai.PLAYER) throw new IllegalStateException("It isn't your turn.");
        int from = fight.lastSeq();
        String type = r.type() == null ? "" : r.type();
        switch (type) {
            case "MOVE" -> fight.move(me, new Pos(or(r.x(), -1), or(r.y(), -1)));
            case "SKILL" -> fight.use(me, r.skill(), r.x() == null ? null : new Pos(r.x(), r.y()));
            case "END_TURN" -> {
                fight.endTurn();
                fight.runAi();
            }
            case "AI_TURN" -> {
                // The AI plays your turn (AI vs AI, or one turn handed over), then everyone else's until yours comes back
                GridAi.takeTurn(fight, me);
                fight.endTurn();
                fight.runAi();
            }
            default -> throw new IllegalStateException("Unknown action " + type + ".");
        }
        return view(fight, from);
    }

    public Preview preview(Long userId, String skill, int x, int y) {
        GridFight fight = fight(userId);
        GFighter me = fight.current();
        Pos target = new Pos(x, y);
        if (me.ai != Ai.PLAYER) return new Preview("It isn't your turn.", List.of(), null, null, List.of(), List.of(), null);
        if (skill == null || skill.isBlank()) {
            String why = fight.whyNotMove(me, target);
            List<Pos> path = fight.path(me, target, false);
            return new Preview(why, path == null ? List.of() : path.stream().map(XY::of).toList(),
                    path == null ? null : fight.pathCost(me, path), null, List.of(), List.of(), null);
        }
        String why = fight.whyNot(me, skill, target);
        GSkill s = fight.skill(me, skill);
        GFighter t = fight.occupant(target);
        boolean seen = t != null && fight.sees(me.side, t);
        Double chance = s.projectile() && seen ? fight.hitChance(me, s, target) : null;
        List<XY> stray = s.projectile() && seen ? fight.strayTiles(target).stream().map(XY::of).toList() : List.of();
        Integer dmg = seen ? damage(fight, me, skill, t) : null;
        return new Preview(why, List.of(), null, chance, fight.area(me, skill, target).stream().map(XY::of).toList(), stray, dmg);
    }

    /** The damage a single hit would do before crits and barriers, for the tooltip. */
    private static Integer damage(GridFight fight, GFighter me, String id, GFighter t) {
        record P(double power, AttackType type, Element element, double ignore) {
        }
        P p = switch (id) {
            case "basic" -> new P(1.0, GridFight.basicType(me), null, 0);
            case "water_bullet" -> new P(0.7, AttackType.SPELL, Element.WATER, 0);
            case "undertow" -> new P(0.4, AttackType.SPELL, Element.WATER, 0);
            case "tidal_wave" -> new P(0.7, AttackType.SPELL, Element.WATER, 0);
            case "water_prison" -> new P(0.6, AttackType.SPELL, Element.WATER, 0);
            case "thrust" -> new P(me.art("spear") >= 9 ? 0.95 : 0.85, AttackType.PHYSICAL, null, 0.25);
            case "hold_back" -> new P(0.6, AttackType.PHYSICAL, null, 0);
            case "piercing_thrust" -> new P(1.1, AttackType.PHYSICAL, null, 0.4);
            case "sweeping_spear" -> new P(0.8, AttackType.PHYSICAL, null, 0);
            case "spark" -> new P(0.7, AttackType.SPELL, Element.LIGHTNING, 0);
            case "arc" -> new P(0.8, AttackType.SPELL, Element.LIGHTNING, 0);
            case "lightning_bolt" -> new P(1.4, AttackType.SPELL, Element.LIGHTNING, 0);
            default -> null;
        };
        if (p == null || t.side == me.side) return null;
        return fight.estimate(me, t, p.power(), p.type(), p.element(), p.ignore());
    }

    /** The fight as it stands, with the events after {@code since} for the screen to replay. */
    private GridView view(GridFight fight, int since) {
        List<TileView> tiles = new ArrayList<>();
        for (int x = 0; x < Board.WIDTH; x++) for (int y = 0; y < Board.HEIGHT; y++) {
            Board.Tile t = fight.board.tile(new Pos(x, y));
            tiles.add(new TileView(x, y, t.obstacle.name(), t.ground.name(), t.groundRounds, t.charged(), t.cloud.name(),
                    t.cloudRounds, t.cloudCharged()));
        }
        GFighter cur = fight.winner == null ? fight.current() : null;
        List<FighterView> fighters = new ArrayList<>();
        for (GFighter f : fight.fighters) {
            boolean visible = f.side == 0 || fight.sees(0, f) || !f.alive();
            Map<String, Integer> st = new LinkedHashMap<>();
            f.status.forEach((k, v) -> st.put(k.name(), v));
            if (f.paralyzeLoss > 0) st.put("PARALYZED", f.paralyzeLoss);
            if (f.knockLoss > 0) st.put("KNOCKED_DOWN", f.knockLoss);
            fighters.add(new FighterView(f.id, f.name, f.side, visible ? f.pos.x() : null, visible ? f.pos.y() : null, visible,
                    f.lastSeen == null ? null : f.lastSeen.x(), f.lastSeen == null ? null : f.lastSeen.y(),
                    visible ? f.hp : 0, f.maxHp, visible ? f.barrier : 0, f.maxBarrier, f.ap, f.apPerTurn, f.reactionAp, st,
                    f.weapon, f.arts, f.ai == Ai.PLAYER, f == cur, f.ai.name()));
        }
        List<SkillView> skills = new ArrayList<>();
        GFighter me = fight.fighters.stream().filter(f -> f.ai == Ai.PLAYER).findFirst().orElseThrow();
        for (String id : fight.skillsOf(me)) {
            GSkill s = fight.skill(me, id);
            int cd = me.cooldowns.getOrDefault(id, 0);
            String blocked = cur != me ? "Not your turn" : me.ap < s.ap() ? "Needs " + s.ap() + " AP"
                    : cd > 0 ? "Cooling down (" + cd + ")"
                    : s.art().equals("spear") && !me.weapon.equals("SPEAR") ? "Needs a spear" : null;
            skills.add(new SkillView(id, s.name(), s.ap(), s.cooldown(), cd, s.target().name(), s.minRange(), s.maxRange(),
                    s.bandMin(), s.bandMax(), s.projectile(), s.about(), blocked));
        }
        List<String> log = fight.log.subList(Math.max(0, fight.log.size() - 80), fight.log.size());
        return new GridView(fight.round, fight.winner, cur == null ? 0 : cur.id, cur == me,
                fight.order().stream().map(f -> f.id).toList(), tiles, fighters, skills, List.copyOf(log),
                new Options(GridSetup.ENEMIES, GridSetup.ALLIES, GridSetup.WEAPONS),
                fight.events.stream().filter(e -> e.seq() > since).toList(),
                cur == me ? fight.reachable(me, false).entrySet().stream()
                        .map(e -> new GridDtos.ReachTile(e.getKey().x(), e.getKey().y(), e.getValue())).toList() : List.of());
    }
}
