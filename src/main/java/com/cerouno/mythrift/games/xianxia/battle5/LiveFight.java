package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * A fight played by a person (30-engine-switch.md, G1 and G2). The live game keeps a fight as its {@link Setup} (the
 * fighters as they stood, a seed) and the player's moves so far; {@link #play} replays it from the start each time and
 * stops where the player must choose. Every chance comes from the fight's seeded random source and the planner has none
 * of its own, so the same setup and moves always give the same fight.
 *
 * <p>The player's fighter acts by its moves; everyone else (enemies, companions, puppets) by the {@link Planner}. The
 * player may also hand the rest of the fight to the planner ({@link #play(Setup, List, boolean)} with {@code auto}).
 */
public final class LiveFight {

    private LiveFight() {
    }

    /** A move the player makes. */
    public record Move(Kind kind, String skill, int target, String item) {
        public enum Kind { SKILL, GUARD, ITEM, FLEE, END }

        public static Move skill(String id, int target) {
            return new Move(Kind.SKILL, id, target, null);
        }

        public static Move guard() {
            return new Move(Kind.GUARD, null, -1, null);
        }

        public static Move item(String id, int target) {
            return new Move(Kind.ITEM, null, target, id);
        }

        public static Move flee() {
            return new Move(Kind.FLEE, null, -1, null);
        }

        /** Ends the turn with AP left. */
        public static Move end() {
            return new Move(Kind.END, null, -1, null);
        }
    }

    /**
     * A fight as it starts: the fighters as they stood (copied on every replay, never changed), which one the player
     * is, the seed, the planner's beam, whether fleeing is allowed, and the fight items there are.
     */
    public record Setup(List<Fighter> fighters, int playerId, long seed, int beam, boolean fleeAllowed, Map<String, FightItem> items) {
        public Setup {
            fighters = List.copyOf(fighters);
            items = Map.copyOf(items);
        }
    }

    public enum Phase {
        /** Waiting for the player's next move. */
        PLAYER_TURN,
        WON, LOST, DRAW, FLED
    }

    /** One choice the player has now: the move, a label, its AP, and whether it's aimed (its target is the move's). */
    public record Option(Move move, String label, int ap) {
    }

    /**
     * Where the fight stands after the moves: the phase; the fight itself (for views: fighters, round, log, statuses);
     * the player's AP left and its options when it's the player's turn; how many moves were used.
     */
    public record State(Phase phase, Fight fight, Fighter player, int ap, List<Option> options, int movesUsed) {
        public List<String> log() {
            return fight.log;
        }

        public List<StatusView> statuses(Fighter f) {
            return StatusView.of(fight, f);
        }
    }

    /** Thrown to stop a replay where the player must choose. */
    private static final class Pause extends RuntimeException {
        final int ap;

        Pause(int ap) {
            super(null, null, false, false);
            this.ap = ap;
        }
    }

    /** Replays the fight with these moves; stops at the player's next choice, or plays to the end. */
    public static State play(Setup s, List<Move> moves) {
        return play(s, moves, false);
    }

    /**
     * @param auto when the moves run out, the planner plays the player's fighter to the end (AUTO_FIGHT)
     * @throws IllegalArgumentException for a move that isn't allowed where it's made (the message says why)
     */
    public static State play(Setup s, List<Move> moves, boolean auto) {
        List<Fighter> fs = new ArrayList<>();
        for (Fighter f : s.fighters()) fs.add(f.fresh());
        Fight fight = new Fight(fs, s.seed(), true);
        // The player always has Strike among its options (set once the fight has given out the ids)
        Fighter player = fight.get(s.playerId());
        if (player != null) player.strikeAlways = true;
        fight.fleeAllowed = s.fleeAllowed();
        fight.items = s.items();
        Planner planner = new Planner(s.beam());
        Script script = new Script(moves, auto ? planner : null);
        try {
            fight.run(f -> f.id == s.playerId() ? script : planner);
        } catch (Pause p) {
            Fighter me = fight.get(s.playerId());
            return new State(Phase.PLAYER_TURN, fight, me, p.ap, options(fight, me, p.ap), script.used);
        }
        if (script.used < moves.size()) throw new IllegalArgumentException("The fight is over; " + (moves.size() - script.used) + " move(s) left unplayed");
        Fighter me = fight.get(s.playerId());
        Phase phase;
        if (fight.fled == me.side) phase = Phase.FLED;
        else {
            int w = fight.winner();
            phase = w == me.side ? Phase.WON : w < 0 ? Phase.DRAW : Phase.LOST;
        }
        return new State(phase, fight, me, 0, List.of(), script.used);
    }

    /** The player's brain: its moves in order; when they run out, a pause (or the planner, in auto). */
    private static final class Script implements Fight.Brain {
        final List<Move> moves;
        final Planner auto;
        final Iterator<Move> it;
        int used;

        Script(List<Move> moves, Planner auto) {
            this.moves = moves;
            this.auto = auto;
            this.it = moves.iterator();
        }

        @Override
        public Planner.Action choose(Fight fight, Fighter me, int ap) {
            if (!it.hasNext()) {
                if (auto != null) return auto.choose(fight, me, ap);
                throw new Pause(ap);
            }
            Move m = it.next();
            used++;
            return action(fight, me, ap, m, used);
        }
    }

    /** Turns a move into an action, if it's allowed now. */
    static Planner.Action action(Fight fight, Fighter me, int ap, Move m, int n) {
        String at = "Move " + n + ": ";
        switch (m.kind()) {
            case END:
                return null;
            case GUARD:
                if (me.guard) throw new IllegalArgumentException(at + "already guarding this turn");
                return new Planner.Action(Fight.GUARD, me.id);
            case FLEE:
                if (!fight.fleeAllowed) throw new IllegalArgumentException(at + "there's no fleeing this fight");
                if (ap < Fight.FLEE.ap()) throw new IllegalArgumentException(at + "fleeing takes " + Fight.FLEE.ap() + " AP; " + ap + " left");
                return new Planner.Action(Fight.FLEE, me.id);
            case ITEM: {
                FightItem it = fight.items.get(m.item());
                if (it == null) throw new IllegalArgumentException(at + "no such fight item: " + m.item());
                if (me.pack.getOrDefault(m.item(), 0) <= 0) throw new IllegalArgumentException(at + "you carry no " + it.name());
                Fighter t = fight.get(m.target());
                if (it.onAllies()) {
                    if (t == null) t = me;
                    if (!t.alive || t.side != me.side) throw new IllegalArgumentException(at + it.name() + " is for you or an ally");
                } else if (!it.area()) {
                    if (t == null || !fight.targetableEnemies(me).contains(t)) throw new IllegalArgumentException(at + it.name() + " needs an enemy in reach");
                }
                return new Planner.Action(Fight.ITEM, t == null ? me.id : t.id, m.item());
            }
            case SKILL: {
                Planner planner = new Planner(1);
                for (Planner.Action a : planner.legal(fight, me, ap)) {
                    if (a.skill() != Fight.GUARD && (key(me, a.skill()).equals(m.skill()) || a.skill().id().equals(m.skill())) && a.targetId() == m.target()) return a;
                }
                throw new IllegalArgumentException(at + "can't use " + m.skill() + " on " + fight.get(m.target()) + " now (AP, cooldown, target, or not learned)");
            }
            default:
                throw new IllegalArgumentException(at + "unknown move");
        }
    }

    /**
     * A skill's key in a move: {@code art:skill} for a fighter with several arts (arts share skill ids: Fire and Corpse
     * both have "palm"), its bare id otherwise.
     */
    static String key(Fighter me, Skill s) {
        if (s == Fight.STRIKE) return s.id();
        return me.kit instanceof MultiKit m ? m.artOf(s) + ":" + s.id() : s.id();
    }

    /** Everything the player can do now, for the fight screen. */
    static List<Option> options(Fight fight, Fighter me, int ap) {
        List<Option> out = new ArrayList<>();
        for (Planner.Action a : new Planner(1).legal(fight, me, ap)) {
            Fighter t = fight.get(a.targetId());
            // Under the Guard rule it spends all the AP left
            if (a.skill() == Fight.GUARD) out.add(new Option(Move.guard(), "Guard", Fight.GUARD_PER_AP > 0 ? Math.max(1, ap) : Fight.GUARD.ap()));
            else out.add(new Option(Move.skill(key(me, a.skill()), a.targetId()), a.skill().name() + (t != null && t != me ? " → " + t : ""), me.kit.ap(me, a.skill())));
        }
        if (ap >= Fight.ITEM.ap()) {
            for (Map.Entry<String, Integer> e : me.pack.entrySet()) {
                FightItem it = fight.items.get(e.getKey());
                if (it == null || e.getValue() <= 0) continue;
                String label = it.name() + " (" + e.getValue() + ")";
                if (it.onAllies()) {
                    for (Fighter a : fight.alliesOf(me)) if (!a.summon) out.add(new Option(Move.item(it.id(), a.id), label + (a != me ? " → " + a : ""), 1));
                } else if (it.area()) out.add(new Option(Move.item(it.id(), -1), label + " → every enemy", 1));
                else for (Fighter e2 : fight.targetableEnemies(me)) out.add(new Option(Move.item(it.id(), e2.id), label + " → " + e2, 1));
            }
        }
        if (fight.fleeAllowed && ap >= Fight.FLEE.ap()) {
            out.add(new Option(Move.flee(), "Flee (" + Math.round(100 * fight.fleeChance(me)) + "%)", Fight.FLEE.ap()));
        }
        out.add(new Option(Move.end(), "End turn", 0));
        return out;
    }
}
