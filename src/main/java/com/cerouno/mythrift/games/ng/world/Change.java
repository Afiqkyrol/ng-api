package com.cerouno.mythrift.games.ng.world;

import java.util.List;

/**
 * One change the story made, in the blocks' words: what the narrator's change lines, the memory step and the code all write,
 * and the only thing {@link WorldRules#apply} takes. A new situation is a new combination of these, never a new field.
 *
 * <p>op, and the fields it reads:
 * <ul>
 * <li>give: from → to, a thing (with count) or copper. from "world": found, looted, a reward; to "world": used up, lost.</li>
 * <li>steal: to takes from from (a thing, count or copper). The thief carries it as his own; the victim keeps a claim.</li>
 * <li>lend: from lets to use a thing (a cave, a room, a sword); group: whose it is when from manages it for a group;
 * whileMember, untilDay, untilReturned, whileAllowed: when the use ends.</li>
 * <li>return: from gives back a thing lent to him (or its owner takes it back).</li>
 * <li>join, rise, leave: who, group, rank; how for leave (left, expelled).</li>
 * <li>stipend: group gives who copper (or count of thing) every so many days while a member.</li>
 * <li>manage: who now manages a thing for group.</li>
 * <li>move: who is now at place.</li>
 * <li>name: who (as now called) has the name; claimed: a false name. label: a way of calling who that is not a name.</li>
 * <li>trait: who's trait is value; cause: what changed it (needed once the trait is set).</li>
 * <li>die: who died (cause). appear: who is seen alive (after a death, cause needed).</li>
 * <li>tell: who tells to (and present) about a fact or an event id; kind claimed: a lie, rumoured: a rumour.</li>
 * <li>promise: from owes to a thing or copper, due a day, when a condition; why: loan, rent, bet, pawn, promise.</li>
 * <li>settle: from pays to what he owed (how paid) or to forgives it (how forgiven).</li>
 * <li>break: who broke a thing (cause).</li>
 * <li>learn: who learned an art (thing); how: study, teacher, system, insight; hours of study.</li>
 * <li>happen: what happened, who was present, where: for knowledge.</li>
 * <li>note: a note on who (anything no block holds).</li>
 * </ul>
 * kind: happened (the default), promised, claimed, rumoured or imagined. present: who was there, beyond the parties.
 */
public record Change(String op, String kind, String who, String from, String to, String thing, String thingKind, Integer count,
                     Long copper, Long value, String group, String rank, String name, Boolean claimed, String trait,
                     String val, String cause, String whileMember, Integer untilDay, Boolean untilReturned, Boolean whileAllowed,
                     List<String> present, String about, Integer due, String when, String why, String how, Double hours,
                     List<String> agreed, String place, String what, String grade, String sort) {

    public Change {
        present = present == null ? List.of() : List.copyOf(present);
        agreed = agreed == null ? List.of() : List.copyOf(agreed);
    }

    public String kindNow() {
        return kind == null || kind.isBlank() ? World.HAPPENED : kind.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public int countNow() {
        return count == null || count < 1 ? 1 : count;
    }

    // ----- Builders, for the code and the tests -----

    public static Change give(String from, String to, String thing, Integer count) {
        return new Builder("give").from(from).to(to).thing(thing).count(count).build();
    }

    public static Change pay(String from, String to, long copper) {
        return new Builder("give").from(from).to(to).copper(copper).build();
    }

    public static Builder of(String op) {
        return new Builder(op);
    }

    /** A change built field by field. */
    public static final class Builder {
        private final String op;
        private String kind, who, from, to, thing, thingKind, group, rank, name, trait, val, cause, whileMember, about, when, why, how,
                place, what, grade, sort;
        private Integer count, untilDay, due;
        private Long copper, value;
        private Boolean claimed, untilReturned, whileAllowed;
        private List<String> present, agreed;
        private Double hours;

        Builder(String op) {
            this.op = op;
        }

        public Builder kind(String v) { kind = v; return this; }
        public Builder who(String v) { who = v; return this; }
        public Builder from(String v) { from = v; return this; }
        public Builder to(String v) { to = v; return this; }
        public Builder thing(String v) { thing = v; return this; }
        public Builder thingKind(String v) { thingKind = v; return this; }
        public Builder count(Integer v) { count = v; return this; }
        public Builder copper(Long v) { copper = v; return this; }
        public Builder copper(long v) { copper = v; return this; }
        public Builder value(long v) { value = v; return this; }
        public Builder group(String v) { group = v; return this; }
        public Builder rank(String v) { rank = v; return this; }
        public Builder name(String v) { name = v; return this; }
        public Builder claimed(boolean v) { claimed = v; return this; }
        public Builder trait(String t, String v) { trait = t; val = v; return this; }
        public Builder cause(String v) { cause = v; return this; }
        public Builder whileMember(String v) { whileMember = v; return this; }
        public Builder untilDay(int v) { untilDay = v; return this; }
        public Builder untilReturned() { untilReturned = true; return this; }
        public Builder whileAllowed() { whileAllowed = true; return this; }
        public Builder present(String... v) { present = List.of(v); return this; }
        public Builder about(String v) { about = v; return this; }
        public Builder due(int v) { due = v; return this; }
        public Builder when(String v) { when = v; return this; }
        public Builder why(String v) { why = v; return this; }
        public Builder how(String v) { how = v; return this; }
        public Builder hours(double v) { hours = v; return this; }
        public Builder agreed(String... v) { agreed = List.of(v); return this; }
        public Builder place(String v) { place = v; return this; }
        public Builder what(String v) { what = v; return this; }
        public Builder grade(String v) { grade = v; return this; }
        public Builder sort(String v) { sort = v; return this; }

        public Change build() {
            return new Change(op, kind, who, from, to, thing, thingKind, count, copper, value, group, rank, name, claimed, trait, val,
                    cause, whileMember, untilDay, untilReturned, whileAllowed, present, about, due, when, why, how, hours, agreed,
                    place, what, grade, sort);
        }
    }
}
