package com.cerouno.mythrift.games.ng.world;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Cultivation Life v2's building blocks (the paper test and build plan of 1 Dec): every change the story makes is written
 * with these few pieces, so a new situation is a new combination of them, never new code. Kept in the story's ledger, so
 * every message's snapshot holds it and a rewind undoes it.
 *
 * <ul>
 * <li>{@link Thing}: a person, place, item or group, with its name, other names and labels ("Lady"), fixed traits and notes;
 * a person's {@code at} is the Location block.</li>
 * <li>{@link Holding}: how a holder stands to a thing: owns, manages (for a group), uses (lent, rented, borrowed) or carries.</li>
 * <li>{@link Member}: a person in a group, with a rank, since a day, and the group's gifts.</li>
 * <li>{@link Event}: what happened, its kind (happened, promised, claimed, rumoured, imagined), who was present and the
 * amounts it moved ({@link Move}: the Amount block, each transfer recorded once).</li>
 * <li>{@link Know}: what someone knows beyond what they were present for: told, a rumour, a claim (a lie heard).</li>
 * <li>{@link Owed}: what one owes another: a promise, a loan, rent, a broken borrowed thing, a claim on stolen goods.</li>
 * </ul>
 */
public record World(List<Thing> things, List<Holding> holdings, List<Member> members, List<Event> events, List<Know> knows,
                    List<Owed> owed, Integer seq, Integer mark) {

    public static final String HERO = "hero";
    /** The world itself as a party: what is found, looted, used up or lost comes from or goes to it. */
    public static final String NOBODY = "world";

    public static final String PERSON = "person";
    public static final String PLACE = "place";
    public static final String ITEM = "item";
    public static final String GROUP = "group";

    public static final String OWNS = "owns";
    public static final String MANAGES = "manages";
    public static final String USES = "uses";
    public static final String CARRIES = "carries";

    public static final String HAPPENED = "happened";
    public static final String PROMISED = "promised";
    public static final String CLAIMED = "claimed";
    public static final String RUMOURED = "rumoured";
    public static final String IMAGINED = "imagined";

    public static final World EMPTY = new World(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), 0, 0);

    /** A new world with the hero in it, by name (and the cast card, when he has one). */
    public static World start(String heroName) {
        Thing hero = new Thing(HERO, PERSON, heroName, List.of(), List.of(), Map.of(), List.of(), null, null, null);
        return new World(List.of(hero), List.of(), List.of(), List.of(), List.of(), List.of(), 0, 0);
    }

    public World {
        things = things == null ? List.of() : List.copyOf(things);
        holdings = holdings == null ? List.of() : List.copyOf(holdings);
        members = members == null ? List.of() : List.copyOf(members);
        events = events == null ? List.of() : List.copyOf(events);
        knows = knows == null ? List.of() : List.copyOf(knows);
        owed = owed == null ? List.of() : List.copyOf(owed);
        seq = seq == null ? 0 : seq;
        mark = mark == null ? 0 : mark;
    }

    // ----- The blocks -----

    /**
     * kind: person, place, item or group. name: the true name, null while only a label is known. aliases: other names it
     * goes by, a claimed one being a false name it gave. labels: ways it is called that are never names ("Lady", "the old
     * hermit"). traits: fixed facts once stated (hair, eyes, root, life: alive, dead or missing). value: what it is worth in
     * copper, when known (a debt for a broken borrowed sword). at: where a person is (a place's id).
     */
    public record Thing(String id, String kind, String name, List<Alias> aliases, List<String> labels, Map<String, Trait> traits,
                        List<String> notes, String at, Long cardId, Long value) {
        public Thing {
            aliases = aliases == null ? List.of() : List.copyOf(aliases);
            labels = labels == null ? List.of() : List.copyOf(labels);
            traits = traits == null ? Map.of() : Map.copyOf(traits);
            notes = notes == null ? List.of() : List.copyOf(notes);
        }

        /** What the story calls it: the name, else a claimed name, else the first label. */
        public String called() {
            if (name != null) return name;
            for (Alias a : aliases) return a.name();
            return labels.isEmpty() ? id : labels.get(0);
        }

        public String trait(String key) {
            Trait t = traits.get(key);
            return t == null ? null : t.value();
        }

        public boolean dead() {
            return "dead".equals(trait("life"));
        }

        Thing withName(String n) {
            return new Thing(id, kind, n, aliases, labels, traits, notes, at, cardId, value);
        }

        Thing withAliases(List<Alias> a) {
            return new Thing(id, kind, name, a, labels, traits, notes, at, cardId, value);
        }

        Thing withLabels(List<String> l) {
            return new Thing(id, kind, name, aliases, l, traits, notes, at, cardId, value);
        }

        Thing withTraits(Map<String, Trait> t) {
            return new Thing(id, kind, name, aliases, labels, t, notes, at, cardId, value);
        }

        Thing withNotes(List<String> n) {
            return new Thing(id, kind, name, aliases, labels, traits, n, at, cardId, value);
        }

        Thing withAt(String place) {
            return new Thing(id, kind, name, aliases, labels, traits, notes, place, cardId, value);
        }

        Thing withValue(Long v) {
            return new Thing(id, kind, name, aliases, labels, traits, notes, at, cardId, v);
        }

        public Thing withCard(Long card) {
            return new Thing(id, kind, name, aliases, labels, traits, notes, at, card, value);
        }
    }

    /** Another name a thing goes by; claimed: a name it gave that isn't its own (a false name). */
    public record Alias(String name, Boolean claimed) {
        public boolean claimedNow() {
            return Boolean.TRUE.equals(claimed);
        }
    }

    /** A fixed fact and what made it so (dyed, scarred, born with it, set by the code). */
    public record Trait(String value, String cause, Integer day) {
    }

    /**
     * How a holder stands to a thing. how: owns, manages, uses or carries. from: whose it is, for uses and carries. count: for
     * things counted in a stack (7 pills), else null. stolen: he took it; it sells like his own but its owner keeps a claim
     * (the user's rule, 1 Dec). until: when a use ends.
     */
    public record Holding(String id, String holder, String thing, String how, String from, Until until, Integer count,
                          Integer day, String event, Boolean stolen) {
        public int countNow() {
            return count == null ? 1 : count;
        }

        public boolean stolenNow() {
            return Boolean.TRUE.equals(stolen);
        }

        Holding withCount(int n) {
            return new Holding(id, holder, thing, how, from, until, n, day, event, stolen);
        }
    }

    /**
     * When a use ends (R2): member, while a member of this group; day, on that day (paid to, rented to); returned, until
     * given back or asked back; allowed, while the owner allows. All null: no end.
     */
    public record Until(String member, Integer day, Boolean returned, Boolean allowed) {
        public static Until whileMember(String group) {
            return new Until(group, null, null, null);
        }

        public static Until toDay(int day) {
            return new Until(null, day, null, null);
        }

        public static Until untilReturned() {
            return new Until(null, null, true, null);
        }

        public static Until whileAllowed() {
            return new Until(null, null, null, true);
        }
    }

    /** A person in a group. ended and endedHow (left, expelled, died) once it is over; gifts: what the group gives while it lasts. */
    public record Member(String person, String group, String rank, Integer since, String event, List<Gift> gifts, Integer ended,
                         String endedHow) {
        public Member {
            gifts = gifts == null ? List.of() : List.copyOf(gifts);
        }

        public boolean live() {
            return ended == null;
        }
    }

    /** What a group gives a member every so many days: copper, or a count of a thing. last: the day it was last given. */
    public record Gift(String what, Long copper, Integer count, Integer every, Integer last) {
    }

    /**
     * Something that happened in the story. kind: happened, promised, claimed, rumoured or imagined. verb: the change it
     * was (give, lend, join, happen …). present: who was there (thing ids). moves: the amounts it moved, each once.
     * source: who reported it (code, narrator, memory, chat), so two reports of one event can be told apart.
     */
    public record Event(String id, Integer day, Integer minute, String kind, String verb, String what, List<String> present,
                        String place, List<Move> moves, String source) {
        public Event {
            present = present == null ? List.of() : List.copyOf(present);
            moves = moves == null ? List.of() : List.copyOf(moves);
        }

        public int at() {
            return (day == null ? 0 : day) * 1440 + (minute == null ? 0 : minute);
        }
    }

    /** One amount moved: from one holder to another (or the world). thing: an item's id, null for money; copper: money. */
    public record Move(String from, String to, String thing, Integer count, Long copper) {
    }

    /**
     * Something a person knows beyond what they were present for. event: the event known of, or fact: a plain fact. how:
     * told, rumour, claim (they were told something false and believe it) or guess. from: who told them.
     */
    public record Know(String person, String event, String fact, String how, String from, Integer day) {
    }

    /**
     * What one owes another. thing (an id) and count, or copper. due: the day it is due, null for none. when: the condition
     * it waits on ("if Lin Feng wins the duel"). why: promise, loan, rent, broke, stolen, pawn or bet. state: open, paid,
     * forgiven, overdue (the lender has been told and minds) or void.
     */
    public record Owed(String id, String from, String to, String thing, Integer count, Long copper, Integer due, String when,
                       String why, String event, String state) {
        public boolean open() {
            return "open".equals(state) || "overdue".equals(state);
        }

        Owed withState(String s) {
            return new Owed(id, from, to, thing, count, copper, due, when, why, event, s);
        }
    }

    // ----- Looking things up -----

    public Optional<Thing> thing(String id) {
        if (id == null) return Optional.empty();
        for (Thing t : things) if (t.id().equals(id)) return Optional.of(t);
        return Optional.empty();
    }

    public Thing hero() {
        return thing(HERO).orElseThrow();
    }

    /** What a thing is called, by id ("the world" for nobody). */
    public String called(String id) {
        if (id == null || NOBODY.equals(id)) return "the world";
        return thing(id).map(Thing::called).orElse(id);
    }

    /**
     * The thing a name means: its name or an alias, else a label held by one thing only. "the", "his", "her" and the like
     * are ignored, and "the sect" means the one group of the hero's whose name ends with that word.
     */
    public Optional<Thing> find(String said) {
        String key = key(said);
        if (key.isEmpty()) return Optional.empty();
        for (Thing t : things) if (t.name() != null && key(t.name()).equals(key)) return Optional.of(t);
        for (Thing t : things) for (Alias a : t.aliases()) if (key(a.name()).equals(key)) return Optional.of(t);
        List<Thing> labelled = things.stream().filter(t -> t.labels().stream().anyMatch(l -> key(l).equals(key))).toList();
        if (labelled.size() == 1) return Optional.of(labelled.get(0));
        // A name said without the note in brackets after it: "Spirit-Gathering Cave" is "Spirit-Gathering Cave (Third Peak)"
        // when only one thing is called so (the change lines drop the brackets)
        List<Thing> bracketed = things.stream().filter(t -> t.name() != null && t.name().matches(".*\\([^)]*\\)\\s*$")
                && key(t.name().replaceAll("\\s*\\([^)]*\\)\\s*$", "")).equals(key)).toList();
        if (bracketed.size() == 1) return Optional.of(bracketed.get(0));
        if (!key.contains(" ")) {
            List<Thing> mine = memberships(HERO).stream().map(m -> thing(m.group()).orElse(null))
                    .filter(g -> g != null && g.name() != null && key(g.name()).endsWith(" " + key)).toList();
            if (mine.size() == 1) return Optional.of(mine.get(0));
        }
        return Optional.empty();
    }

    /** A name made comparable: lower case, no leading "the", "his", "her", "my" or "a", no punctuation. */
    public static String key(String said) {
        if (said == null) return "";
        String s = said.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}' -]", " ").replaceAll("\\s+", " ").trim();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String w : List.of("the ", "his ", "her ", "my ", "a ", "an ", "their ")) {
                if (s.startsWith(w)) {
                    s = s.substring(w.length());
                    changed = true;
                }
            }
        }
        return s;
    }

    public List<Holding> holdingsOf(String holder) {
        return holdings.stream().filter(h -> h.holder().equals(holder)).toList();
    }

    public List<Holding> holdingsOn(String thing) {
        return holdings.stream().filter(h -> h.thing().equals(thing)).toList();
    }

    public Optional<Holding> holding(String holder, String thing, String how) {
        return holdings.stream().filter(h -> h.holder().equals(holder) && h.thing().equals(thing) && h.how().equals(how)).findFirst();
    }

    /** Who owns a thing (several for a shared house; none for a thing nobody owns). */
    public List<String> owners(String thing) {
        return holdingsOn(thing).stream().filter(h -> h.how().equals(OWNS)).map(Holding::holder).distinct().toList();
    }

    public boolean owns(String holder, String thing) {
        return holding(holder, thing, OWNS).isPresent();
    }

    /** Live memberships of a person. */
    public List<Member> memberships(String person) {
        return members.stream().filter(m -> m.person().equals(person) && m.live()).toList();
    }

    public Optional<Member> membership(String person, String group) {
        return members.stream().filter(m -> m.person().equals(person) && m.group().equals(group) && m.live()).findFirst();
    }

    public Optional<Event> event(String id) {
        for (Event e : events) if (e.id().equals(id)) return Optional.of(e);
        return Optional.empty();
    }

    /** May this person enter, live in or use the thing now (R2): owns, manages or a live use. */
    public boolean mayUse(String person, String thing, int day) {
        for (Holding h : holdingsOn(thing)) {
            if (!h.holder().equals(person)) continue;
            if (h.how().equals(OWNS) || h.how().equals(MANAGES) || h.how().equals(CARRIES)) return true;
            if (h.how().equals(USES) && liveUse(h, day)) return true;
        }
        return false;
    }

    boolean liveUse(Holding h, int day) {
        Until u = h.until();
        if (u == null) return true;
        if (u.member() != null && membership(h.holder(), u.member()).isEmpty()) return false;
        return u.day() == null || day <= u.day();
    }

    /**
     * What a person knows of (R5): the events they were present for that happened, and those they were told of, plus
     * told facts. Each line says how they know.
     */
    public List<String> knowledgeOf(String person) {
        Set<String> out = new LinkedHashSet<>();
        for (Event e : events) {
            if (IMAGINED.equals(e.kind())) continue;
            if (e.present().contains(person)) out.add(e.what() + " (was there)");
        }
        for (Know k : knows) {
            if (!k.person().equals(person)) continue;
            String what = k.event() != null ? event(k.event()).map(Event::what).orElse(k.fact()) : k.fact();
            if (what == null) continue;
            String how = switch (k.how() == null ? "" : k.how()) {
                case "claim" -> " (was told so by " + called(k.from()) + "; believes it)";
                case "rumour" -> " (a rumour)";
                case "guess" -> " (a guess)";
                default -> k.from() == null ? " (was told)" : " (told by " + called(k.from()) + ")";
            };
            out.add(what + how);
        }
        return new ArrayList<>(out);
    }

    private static final Set<String> NOTABLE = Set.of("give", "steal", "lend", "join", "rise", "leave", "die", "happen", "fight", "break", "learn");

    /**
     * What a person could give away by knowing (R5, the build plan's phase 5): the latest things that happened to the hero
     * (he was there) that this person neither saw nor was told of, newest first. Only what matters: gifts, thefts, places
     * lent, joining or leaving, deaths, fights, things broken, arts learned; not names, moves or tellings.
     */
    public List<Event> unknownTo(String person, int limit) {
        List<Event> out = new ArrayList<>();
        if (person == null || HERO.equals(person)) return out;
        for (int i = events.size() - 1; i >= 0 && out.size() < limit; i--) {
            Event e = events.get(i);
            if (!HAPPENED.equals(e.kind()) || e.what() == null || e.what().isBlank()) continue;
            if (!NOTABLE.contains(e.verb()) || !e.present().contains(HERO)) continue;
            if (knowsOf(person, e.id())) continue;
            out.add(e);
        }
        return out;
    }

    /** Does this person know of the event: present for it, or told of it. */
    public boolean knowsOf(String person, String eventId) {
        Event e = event(eventId).orElse(null);
        if (e == null) return false;
        if (e.present().contains(person)) return true;
        return knows.stream().anyMatch(k -> k.person().equals(person) && eventId.equals(k.event()));
    }

    /** Does this person know this fact: told it (in any way) or present for an event that says it. */
    public boolean knowsFact(String person, String fact) {
        String f = key(fact);
        return knows.stream().anyMatch(k -> k.person().equals(person) && k.fact() != null && key(k.fact()).equals(f));
    }

    /** The end of a story turn: what was recorded up to now may be reported again by the next turn's reads (R3). */
    public World marked() {
        return new World(things, holdings, members, events, knows, owed, seq, seq);
    }

    World with(List<Thing> t, List<Holding> h, List<Member> m, List<Event> e, List<Know> k, List<Owed> o, int s) {
        return new World(t, h, m, e, k, o, s, mark);
    }
}
