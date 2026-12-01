package com.cerouno.mythrift.games.ng.world;

import com.cerouno.mythrift.games.ng.world.World.Alias;
import com.cerouno.mythrift.games.ng.world.World.Event;
import com.cerouno.mythrift.games.ng.world.World.Gift;
import com.cerouno.mythrift.games.ng.world.World.Holding;
import com.cerouno.mythrift.games.ng.world.World.Know;
import com.cerouno.mythrift.games.ng.world.World.Member;
import com.cerouno.mythrift.games.ng.world.World.Move;
import com.cerouno.mythrift.games.ng.world.World.Owed;
import com.cerouno.mythrift.games.ng.world.World.Thing;
import com.cerouno.mythrift.games.ng.world.World.Trait;
import com.cerouno.mythrift.games.ng.world.World.Until;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static com.cerouno.mythrift.games.ng.world.World.*;

/**
 * The eleven general rules (the paper test, 1 Dec), written once on the blocks. Every change, from the code, the narrator's
 * change lines, the memory step or space chat, goes through {@link #apply}; nothing else changes a {@link World}.
 *
 * <ol>
 * <li>R1 Selling and giving: only an owner gives, sells or pawns; a thief may sell what he stole like his own (the user's
 * rule), the victim keeping a claim; a co-owned thing needs every owner's agreement.</li>
 * <li>R2 Using: needs owns, manages or a live use; a use ends with its condition, and the thing goes back.</li>
 * <li>R3 Amounts move once: a second report of an event already recorded is the same event, never a second transfer.</li>
 * <li>R4 Only what happened changes the game: a promise is owed, a claim or rumour is believed, the imagined changes nothing.</li>
 * <li>R5 Knowledge comes from presence or a telling; no one tells what they don't know.</li>
 * <li>R6 Names: a name said becomes the name; a title stays a label; a false name is a claimed alias.</li>
 * <li>R7 Life: the dead don't act; "believed dead" is knowledge, not a trait.</li>
 * <li>R8 Traits hold until an event with a cause changes them.</li>
 * <li>R9 Membership: joining, rising and leaving are events; leaving ends what the group lent and its gifts.</li>
 * <li>R10 Granting: only an owner, or whoever manages a thing for its group, lends it.</li>
 * <li>R11 The check each turn: {@link WorldCheck}.</li>
 * </ol>
 */
public final class WorldRules {

    private WorldRules() {
    }

    public static final String APPLIED = "applied";
    /** The same event as one already recorded (R3): nothing applied again. */
    public static final String SAME = "same";
    /** Against a rule: not applied; why says which. */
    public static final String REFUSED = "refused";
    /** Recorded, but it changes nothing (imagined, or a claim only believed). */
    public static final String NOTHING = "nothing";

    /**
     * Where and when changes are applied. source: code, narrator, memory or chat. matchFrom: the earliest moment (day × 1440
     * + minute) a recorded event may be the same as a report (R3): the turn's start, or a chat stay's when it is the stay
     * being reported. heroCopper and heroItems: what the hero has (his sheet), when known. scene: who is in the scene.
     */
    public record Ctx(int day, int minute, String source, int matchFrom, Long heroCopper, Map<String, Integer> heroItems,
                      List<String> scene, Set<String> consumed) {
        public Ctx {
            scene = scene == null ? List.of() : List.copyOf(scene);
            consumed = consumed == null ? new HashSet<>() : consumed;
        }

        public static Ctx at(int day, int minute, String source) {
            // R3: a report matches what was recorded on the same story day (the narrator re-listed the day's gifts a turn later)
            return new Ctx(day, minute, source, day * 1440, null, null, List.of(), new HashSet<>());
        }

        public Ctx since(int fromDay, int fromMinute) {
            return new Ctx(day, minute, source, fromDay * 1440 + fromMinute, heroCopper, heroItems, scene, consumed);
        }

        public Ctx withHero(Long copper, Map<String, Integer> items) {
            return new Ctx(day, minute, source, matchFrom, copper, items, scene, consumed);
        }

        public Ctx withScene(List<String> who) {
            return new Ctx(day, minute, source, matchFrom, heroCopper, heroItems, who, consumed);
        }

        int now() {
            return day * 1440 + minute;
        }
    }

    /** What one change did. heroMoves: what the hero's sheet must gain (+) or lose (−), for the code that keeps it. */
    public record Step(World world, String status, String line, List<Move> heroMoves, String why, String event) {
        public boolean applied() {
            return APPLIED.equals(status);
        }
    }

    /** Several changes, in order. */
    public record Batch(World world, List<Step> steps, List<Change> changes) {
        public List<String> lines() {
            return steps.stream().filter(s -> s.line() != null && (s.applied() || NOTHING.equals(s.status()))).map(Step::line).toList();
        }

        public List<Step> refused() {
            return steps.stream().filter(s -> REFUSED.equals(s.status())).toList();
        }

        public List<Move> heroMoves() {
            List<Move> out = new ArrayList<>();
            for (Step s : steps) out.addAll(s.heroMoves());
            return out;
        }
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(WorldRules.class);

    public static Batch applyAll(World world, List<Change> changes, Ctx ctx) {
        int before = world.seq();
        List<Step> steps = new ArrayList<>();
        World w = world;
        Long copper = ctx.heroCopper();
        Map<String, Integer> items = ctx.heroItems() == null ? null : new HashMap<>(ctx.heroItems());
        for (Change c : changes) {
            Ctx now = new Ctx(ctx.day(), ctx.minute(), ctx.source(), ctx.matchFrom(), copper, items, ctx.scene(), ctx.consumed());
            Step s = apply(w, c, now, before);
            steps.add(s);
            w = s.world();
            for (Move m : s.heroMoves()) {
                if (m.thing() == null && copper != null && m.copper() != null) copper += m.copper();
                if (m.thing() != null && items != null) items.merge(w.called(m.thing()), m.count() == null ? 0 : m.count(), Integer::sum);
            }
        }
        return new Batch(w, steps, List.copyOf(changes));
    }

    public static Step apply(World world, Change c, Ctx ctx) {
        return apply(world, c, ctx, world.seq());
    }

    /** firstNew: the world's seq before this batch; events after it are this batch's own and never matched (R3). */
    static Step apply(World world, Change c, Ctx ctx, int firstNew) {
        Work w = new Work(world, ctx, firstNew);
        String op = c.op() == null ? "" : c.op().trim().toLowerCase(Locale.ROOT);
        try {
            if (IMAGINED.equals(c.kindNow())) return w.imagined(c);
            String actor = w.actorOf(op, c);
            if (actor != null && w.deadNow(actor) && !op.equals("appear")) {
                return w.refuse(c, w.world.called(actor) + " is dead; the dead don't act (R7)");
            }
            return switch (op) {
                case "give" -> w.give(c, false);
                case "steal" -> w.give(c, true);
                case "lend" -> w.lend(c);
                case "return" -> w.giveBack(c);
                case "join" -> w.join(c);
                case "rise" -> w.join(c);
                case "leave" -> w.leave(c);
                case "stipend" -> w.stipend(c);
                case "manage" -> w.manage(c);
                case "move" -> w.move(c);
                case "name" -> w.name(c);
                case "label" -> w.label(c);
                case "trait" -> w.trait(c);
                case "die" -> w.die(c);
                case "appear" -> w.appear(c);
                case "tell" -> w.tell(c);
                case "promise" -> w.promise(c);
                case "settle" -> w.settle(c);
                case "break" -> w.breakThing(c);
                case "learn" -> w.learn(c);
                case "happen" -> w.happen(c);
                case "note" -> w.note(c);
                default -> w.refuse(c, "no such change: " + c.op());
            };
        } catch (Refused r) {
            return new Work(world, ctx, firstNew).refuse(c, r.getMessage());
        } catch (RuntimeException e) {
            // one change the rules can't read never stops the turn: it is refused, the rest go on (story 78, 2 Dec: a note on
            // "The world" stopped the memory step, so his /leave never took him out of the house)
            log.warn("A change the rules couldn't apply, left out: {} ({})", c, e.toString());
            return new Work(world, ctx, firstNew).refuse(c, "it couldn't be read: " + e.getClass().getSimpleName());
        }
    }

    /**
     * What the passing of days does (R2, R4, R9): uses past their day end and go back; open debts past due are marked
     * overdue once (nothing automatic: the lender minds and the narrator is told, the user's rule); a pawn past due is
     * the shop's; groups give their gifts. Lines for the log and the narrator; overdue: debts that just went overdue.
     */
    public record Tick(World world, List<String> lines, List<Owed> overdue, List<Move> heroMoves) {
    }

    public static Tick tick(World world, int day) {
        Work w = new Work(world, Ctx.at(day, 0, "code"), world.seq());
        List<String> lines = new ArrayList<>();
        List<Owed> overdue = new ArrayList<>();
        List<Move> moves = new ArrayList<>();
        for (Holding h : List.copyOf(w.holdings)) {
            if (!h.how().equals(USES) || h.until() == null || h.until().day() == null || day <= h.until().day()) continue;
            w.holdings.remove(h);
            lines.add(w.world.called(h.holder()) + "'s use of " + w.world.called(h.thing()) + " ended on Day " + h.until().day()
                    + "; it is " + w.world.called(h.from()) + "'s again.");
        }
        for (int i = 0; i < w.owed.size(); i++) {
            Owed o = w.owed.get(i);
            if (!"open".equals(o.state()) || o.due() == null || day <= o.due()) continue;
            if ("pawn".equals(o.why())) {
                w.owed.set(i, o.withState("void"));
                lines.add(w.world.called(o.thing()) + " was not redeemed by Day " + o.due() + "; it is " + w.world.called(o.from()) + "'s now.");
                continue;
            }
            Owed late = o.withState("overdue");
            w.owed.set(i, late);
            overdue.add(late);
            lines.add(w.world.called(o.from()) + " owes " + w.world.called(o.to()) + " " + w.owedWhat(o) + ", due Day " + o.due()
                    + " and not paid; " + w.world.called(o.to()) + " minds.");
        }
        for (int i = 0; i < w.members.size(); i++) {
            Member m = w.members.get(i);
            if (!m.live() || m.gifts().isEmpty()) continue;
            List<Gift> gifts = new ArrayList<>();
            for (Gift g : m.gifts()) {
                int every = g.every() == null || g.every() < 1 ? 30 : g.every();
                int last = g.last() == null ? (m.since() == null ? day : m.since()) : g.last();
                Gift now = g;
                while (day - last >= every) {
                    last += every;
                    now = new Gift(g.what(), g.copper(), g.count(), g.every(), last);
                    if (m.person().equals(HERO)) {
                        if (g.copper() != null) moves.add(new Move(m.group(), HERO, null, null, g.copper()));
                        else if (g.what() != null) moves.add(new Move(m.group(), HERO, w.thingId(g.what(), ITEM), g.count(), null));
                    }
                    lines.add(w.world.called(m.group()) + " gave " + w.world.called(m.person()) + " " + giftWhat(g) + " (Day " + last + ").");
                }
                gifts.add(now);
            }
            w.members.set(i, new Member(m.person(), m.group(), m.rank(), m.since(), m.event(), gifts, m.ended(), m.endedHow()));
        }
        return new Tick(w.build(), lines, overdue, moves);
    }

    private static String giftWhat(Gift g) {
        if (g.copper() != null) return Money.say(g.copper());
        return (g.count() == null ? "" : g.count() + " × ") + g.what();
    }

    // ----- Names (R6) -----

    /** Words that address or describe someone and are never a name on their own ("Lady", "Young Master", "Senior Brother"). */
    static final Set<String> ADDRESS = Set.of("lady", "young", "master", "miss", "madam", "madame", "sir", "lord", "senior",
            "junior", "brother", "sister", "elder", "uncle", "aunt", "auntie", "granny", "grandpa", "grandma", "old", "man",
            "woman", "girl", "boy", "fellow", "hero", "benefactor", "patriarch", "matriarch", "disciple", "teacher", "mistress",
            "maiden", "young lady", "little", "big", "eldest", "second", "third", "boss", "shopkeeper", "innkeeper", "guard",
            "stranger", "your", "excellency", "highness", "majesty", "immortal", "fairy", "sect", "leader", "head", "clerk",
            "merchant", "servant", "maid", "child", "kid", "lad", "lass", "friend", "cousin", "father", "mother", "son",
            "daughter", "husband", "wife", "mr", "mrs", "ms");

    /** A title or description, not a name: every word an address word, or no word starting in a capital, or "the …". */
    public static boolean labelOnly(String said) {
        if (said == null || said.isBlank()) return true;
        String s = said.trim();
        if (s.matches("(?i)^(the|a|an|some|that|this)\\s.*") && !s.matches("^The\\s+\\p{Lu}.*")) return true;
        String[] words = s.split("[\\s-]+");
        boolean capital = false;
        boolean allAddress = true;
        for (String word : words) {
            String bare = word.replaceAll("[^\\p{L}]", "");
            if (bare.isEmpty()) continue;
            if (Character.isUpperCase(bare.charAt(0))) capital = true;
            if (!ADDRESS.contains(bare.toLowerCase(Locale.ROOT))) allAddress = false;
        }
        return !capital || allAddress;
    }

    private static final java.util.regex.Pattern GROUP_WORDS = java.util.regex.Pattern.compile(
            "(?i)\\b(sect|clan|family|guild|order|brotherhood|sisterhood|alliance|society|league|gang|household)$");
    private static final java.util.regex.Pattern PLACE_WORDS = java.util.regex.Pattern.compile(
            "(?i)\\b(cave|cavern|grotto|hut|house|home|room|courtyard|abode|inn|shop|estate|garden|chamber|residence|cottage|manor|villa|shack|cabin|dwelling|quarters|tower)$");

    private static final java.util.regex.Pattern REALMS = java.util.regex.Pattern.compile(
            "(?i)^\\s*(the\\s+)?(mortal|qi condensation|qi refining|foundation establishment|core formation|golden core|nascent soul|"
                    + "spirit severing|soul formation|void refinement|body integration|mahayana|tribulation transcendence|immortal)\\b");

    private static final java.util.regex.Pattern TIER_TAIL = java.util.regex.Pattern.compile("(?i)[\\s,;:\\-–—]*\\btier\\s*\\d\\s*$");

    /**
     * A place kept twice under a name with its tier written after it ("Spirit-Gathering Cave (Third Peak), tier 3", story 76)
     * is folded into the place of the bare name: its holdings go, and it does; with no such place, it just loses the tier.
     */
    public static World tidyPlaces(World w) {
        if (w == null) return null;
        List<World.Thing> things = new ArrayList<>(w.things());
        List<World.Holding> holdings = new ArrayList<>(w.holdings());
        boolean changed = false;
        for (World.Thing t : w.things()) {
            if (!World.PLACE.equals(t.kind()) || t.name() == null || !TIER_TAIL.matcher(t.name()).find()) continue;
            String bare = TIER_TAIL.matcher(t.name()).replaceAll("").trim();
            World.Thing other = w.things().stream().filter(x -> x != t && World.PLACE.equals(x.kind()) && x.name() != null
                    && World.key(x.name()).equals(World.key(bare))).findFirst().orElse(null);
            changed = true;
            if (other == null) {
                things.set(things.indexOf(t), t.withName(bare));
            } else {
                things.remove(t);
                holdings.removeIf(h -> t.id().equals(h.thing()));
            }
        }
        return changed ? new World(things, holdings, w.members(), w.events(), w.knows(), w.owed(), w.seq(), w.mark()) : w;
    }

    /** A realm's name ("Foundation Establishment"), never a group's. */
    public static boolean realmName(String name) {
        return name != null && REALMS.matcher(name).find();
    }

    /** What a new name likely is: "Azure Mist Sect" a group, "Black Lotus Cave" a place, whatever the change took it for. */
    static String kindGuess(String name, String asked) {
        if (name == null) return asked;
        String n = name.trim();
        if (GROUP_WORDS.matcher(n).find()) return GROUP;
        if (PLACE_WORDS.matcher(n).find()) return PLACE;
        return asked;
    }

    // ----- The working copy -----

    private static final class Refused extends RuntimeException {
        Refused(String why) {
            super(why);
        }
    }

    private static final class Work {
        World world;
        final Ctx ctx;
        final int firstNew;
        final List<Thing> things;
        final List<Holding> holdings;
        final List<Member> members;
        final List<Event> events;
        final List<Know> knows;
        final List<Owed> owed;
        int seq;
        final List<Move> heroMoves = new ArrayList<>();

        Work(World w, Ctx ctx, int firstNew) {
            this.world = w;
            this.ctx = ctx;
            this.firstNew = firstNew;
            things = new ArrayList<>(w.things());
            holdings = new ArrayList<>(w.holdings());
            members = new ArrayList<>(w.members());
            events = new ArrayList<>(w.events());
            knows = new ArrayList<>(w.knows());
            owed = new ArrayList<>(w.owed());
            seq = w.seq();
        }

        World build() {
            return new World(things, holdings, members, events, knows, owed, seq, world.mark());
        }

        /** The view of the world as it stands mid-change, for lookups. */
        World now() {
            world = build();
            return world;
        }

        String next(String prefix) {
            seq++;
            return prefix + seq;
        }

        Step done(String line, String eventId) {
            return new Step(build(), APPLIED, line, List.copyOf(heroMoves), null, eventId);
        }

        Step refuse(Change c, String why) {
            return new Step(world, REFUSED, null, List.of(), why, null);
        }

        Step same(Event e) {
            ctx.consumed().add(e.id());
            return new Step(world, SAME, null, List.of(), "already recorded as " + e.id() + ": " + e.what(), e.id());
        }

        // ----- Parties -----

        boolean heroWord(String said) {
            String k = World.key(said);
            if (Set.of("hero", "he", "him", "himself", "player", "you", "i", "me", "myself", "protagonist", "mc").contains(k)) return true;
            Thing hero = world.hero();
            if (hero.name() != null && World.key(hero.name()).equals(k)) return true;
            for (Alias a : hero.aliases()) if (World.key(a.name()).equals(k)) return true;
            return false;
        }

        boolean nobody(String said) {
            String k = World.key(said);
            return k.isEmpty() || Set.of("world", "nobody", "no one", "nowhere", "found", "ground", "loot", "none", "unknown").contains(k);
        }

        /** The thing a name means, made when new (a title only as a label, R6). */
        String party(String said, String kindIfNew) {
            if (said == null || said.isBlank()) return null;
            if (heroWord(said)) return HERO;
            if (nobody(said)) return NOBODY;
            Optional<Thing> t = now().find(said);
            if (t.isPresent()) return t.get().id();
            String id = next("t");
            String s = said.trim();
            boolean label = labelOnly(s);
            things.add(new Thing(id, kindGuess(s, kindIfNew == null ? PERSON : kindIfNew), label ? null : s, List.of(), label ? List.of(s) : List.of(),
                    Map.of(), List.of(), null, null, null));
            now();
            return id;
        }

        String thingId(String said, String kindIfNew) {
            return party(said, kindIfNew);
        }

        String kindOf(String id) {
            return now().thing(id).map(Thing::kind).orElse(null);
        }

        boolean deadNow(String id) {
            return now().thing(id).map(Thing::dead).orElse(false);
        }

        /** Who acts in a change, for R7: the giver, the teller, the one who moves. */
        String actorOf(String op, Change c) {
            String said = switch (op) {
                case "give", "lend", "promise", "settle", "return" -> c.from();
                case "steal" -> c.to();
                case "move", "tell", "join", "rise", "learn", "break", "manage", "appear" -> c.who();
                default -> null;
            };
            if (said == null || heroWord(said) || nobody(said)) return heroWord(said == null ? "" : said) ? HERO : null;
            return now().find(said).map(Thing::id).orElse(null);
        }

        List<String> presentIds(Change c, String... parties) {
            List<String> out = new ArrayList<>();
            for (String p : parties) if (p != null && !NOBODY.equals(p) && !out.contains(p) && kindOf(p) != null && PERSON.equals(kindOf(p))) out.add(p);
            for (String said : c.present()) {
                String id = party(said, PERSON);
                if (id != null && !NOBODY.equals(id) && !out.contains(id)) out.add(id);
            }
            for (String said : ctx.scene()) {
                String id = party(said, PERSON);
                if (id != null && !NOBODY.equals(id) && !out.contains(id)) out.add(id);
            }
            out.removeIf(this::deadNow);
            return out;
        }

        String record(String verb, String kind, String what, List<String> present, List<Move> moves, String place) {
            String id = next("e");
            events.add(new Event(id, ctx.day(), ctx.minute(), kind, verb, what, present, place, moves, ctx.source()));
            return id;
        }

        /** An event already recorded that this report repeats (R3): same verb and parties, same thing and amount, since matchFrom. */
        Optional<Event> sameAs(String verb, List<Move> moves) {
            for (Event e : events) {
                if (!verb.equals(e.verb()) || ctx.consumed().contains(e.id())) continue;
                // recorded since the last story turn ended (a chat, the market, the code settling this turn), or since matchFrom
                if (e.at() < ctx.matchFrom() && number(e.id()) <= world.mark()) continue;
                if (number(e.id()) > firstNew) continue;
                if (sameMoves(e.moves(), moves, t -> PLACE.equals(kindOf(t)))) return Optional.of(e);
            }
            return Optional.empty();
        }

        static int number(String id) {
            try {
                return Integer.parseInt(id.replaceAll("\\D", ""));
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        static boolean sameMoves(List<Move> a, List<Move> b, java.util.function.Predicate<String> strict) {
            if (a.size() != b.size()) return false;
            for (int i = 0; i < a.size(); i++) {
                Move x = a.get(i), y = b.get(i);
                // his side of it is what counts: the other party is named differently by each reader ("the market", "the
                // herb seller"), but the same thing or sum to or from him on the same day is the same event
                boolean toHim = HERO.equals(x.to()) && HERO.equals(y.to()), fromHim = HERO.equals(x.from()) && HERO.equals(y.from());
                boolean exact = Objects.equals(x.from(), y.from()) && Objects.equals(x.to(), y.to());
                boolean parties = exact || (toHim || fromHim) && (x.thing() == null || !strict.test(x.thing()));
                if (!parties || !Objects.equals(x.thing(), y.thing())) return false;
                if (!Objects.equals(x.copper(), y.copper())) return false;
                if (x.thing() != null && !Objects.equals(x.count() == null ? 1 : x.count(), y.count() == null ? 1 : y.count())) return false;
            }
            return true;
        }

        // ----- R4: kinds that change nothing -----

        Step imagined(Change c) {
            String what = describe(c);
            String id = record(c.op(), IMAGINED, what, List.of(), List.of(), null);
            return new Step(build(), NOTHING, "Imagined, so nothing changes: " + what + ".", List.of(), null, id);
        }

        /** A claim or rumour of a change: those present believe it; the truth is unchanged (R4, R5). */
        Step believed(Change c) {
            String what = describe(c);
            String subject = c.who() == null ? null : party(c.who(), PERSON);
            String teller = c.op().equals("die") || c.op().equals("join") || c.op().equals("leave") || c.op().equals("trait") ? null : subject;
            List<String> heard = presentIds(c);
            if (c.to() != null && !c.op().equals("give")) heard.add(party(c.to(), PERSON));
            String how = CLAIMED.equals(c.kindNow()) ? "claim" : "rumour";
            String id = record(c.op(), c.kindNow(), what, heard, List.of(), null);
            for (String p : heard) if (p != null && !p.equals(teller)) knows.add(new Know(p, null, what, how, teller, ctx.day()));
            return new Step(build(), NOTHING, (CLAIMED.equals(c.kindNow()) ? "Claimed" : "Rumoured") + ", not known to be true: " + what + ".",
                    List.of(), null, id);
        }

        // ----- R1, R3: give, sell, steal -----

        Step give(Change c, boolean steal) {
            if (PROMISED.equals(c.kindNow())) return promise(c);
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            boolean money = c.thing() == null || c.thing().isBlank();
            if (money && (c.copper() == null || c.copper() <= 0)) throw new Refused("nothing to give: no thing and no money");
            String from = party(c.from(), PERSON);
            String to = party(c.to(), PERSON);
            if (from == null) from = NOBODY;
            if (to == null) throw new Refused("given to no one");
            if (from.equals(to)) throw new Refused("given to himself");
            if (money) return giveMoney(c, from, to, steal);
            String thing = thingId(c.thing(), c.thingKind() == null ? ITEM : c.thingKind());
            String kind = kindOf(thing);
            if (PERSON.equals(kind) || GROUP.equals(kind)) throw new Refused(world.called(thing) + " is not a thing to give");
            Integer count = PLACE.equals(kind) ? null : c.count();
            List<Move> moves = List.of(new Move(from, to, thing, count, null));
            Optional<Event> same = sameAs(steal ? "steal" : "give", moves);
            if (same.isPresent()) return same(same.get());
            if (c.value() != null) replaceThing(now().thing(thing).orElseThrow().withValue(c.value()));
            if (!steal && !NOBODY.equals(from)) mayGive(from, thing, c);
            if (!steal && "share".equalsIgnoreCase(c.how())) {
                if (now().owns(to, thing)) return new Step(world, SAME, null, List.of(), "already a co-owner", null);
                add(to, thing, count, OWNS, null);
                String line = world.called(to) + " now owns " + world.called(thing) + " together with " + world.called(from) + ".";
                return done(line, record("give", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, from, to), moves, c.place()));
            }
            if (!steal) {
                for (String a : c.agreed()) {
                    String other = party(a, PERSON);
                    for (Holding h : List.copyOf(holdings)) if (h.holder().equals(other) && h.thing().equals(thing) && h.how().equals(OWNS)) holdings.remove(h);
                }
            }
            take(from, thing, c.countNow(), steal);
            String line;
            String stolenFrom = null;
            if (steal) {
                holdings.add(new Holding(next("h"), to, thing, CARRIES, NOBODY.equals(from) ? null : from, null, count, ctx.day(), null, true));
                stolenFrom = from;
                line = world.called(to) + " took " + amount(thing, count) + " from " + world.called(from)
                        + (to.equals(HERO) ? "; he may use or sell it like his own, but " + world.called(from) + " keeps a claim." : ".");
            } else {
                add(to, thing, count, OWNS, null);
                line = world.called(from) + (NOBODY.equals(from) ? " gave up " : " gave ") + amount(thing, count) + (NOBODY.equals(to) ? " (gone)" : " to " + world.called(to)) + ".";
                if (NOBODY.equals(from)) line = world.called(to) + " got " + amount(thing, count) + ".";
                if (NOBODY.equals(to)) line = world.called(from) + " used up or lost " + amount(thing, count) + ".";
            }
            heroMove(from, to, thing, count, null);
            String id = record(steal ? "steal" : "give", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, from, to), moves, c.place());
            if (stolenFrom != null && !NOBODY.equals(stolenFrom)) {
                Long worth = now().thing(thing).map(Thing::value).orElse(null);
                owed.add(new Owed(next("o"), to, stolenFrom, thing, count, worth, null, null, "stolen", id, "open"));
            }
            return done(line, id);
        }

        Step giveMoney(Change c, String from, String to, boolean steal) {
            long copper = c.copper();
            List<Move> moves = List.of(new Move(from, to, null, null, copper));
            Optional<Event> same = sameAs(steal ? "steal" : "give", moves);
            if (same.isPresent()) return same(same.get());
            if (from.equals(HERO) && ctx.heroCopper() != null && ctx.heroCopper() < copper) {
                throw new Refused("he hasn't " + Money.say(copper) + " (he has " + Money.say(ctx.heroCopper()) + ")");
            }
            heroMove(from, to, null, null, copper);
            String line = steal ? world.called(to) + " took " + Money.say(copper) + " from " + world.called(from) + "."
                    : NOBODY.equals(from) ? world.called(to) + " got " + Money.say(copper) + "."
                    : NOBODY.equals(to) ? world.called(from) + " spent or lost " + Money.say(copper) + "."
                    : world.called(from) + " paid " + world.called(to) + " " + Money.say(copper) + ".";
            String id = record(steal ? "steal" : "give", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, from, to), moves, c.place());
            if (steal && !NOBODY.equals(from)) owed.add(new Owed(next("o"), to, from, null, null, copper, null, null, "stolen", id, "open"));
            return done(line, id);
        }

        /** R1: may this holder give the thing away? */
        void mayGive(String from, String thing, Change c) {
            List<Holding> mine = holdings.stream().filter(h -> h.holder().equals(from) && h.thing().equals(thing)).toList();
            boolean owns = mine.stream().anyMatch(h -> h.how().equals(OWNS));
            boolean stolen = mine.stream().anyMatch(h -> h.how().equals(CARRIES) && h.stolenNow());
            if (owns || stolen) {
                List<String> others = now().owners(thing).stream().filter(o -> !o.equals(from)).toList();
                if (owns && !others.isEmpty()) {
                    List<String> agreed = c.agreed().stream().map(a -> party(a, PERSON)).toList();
                    for (String o : others) {
                        if (!agreed.contains(o)) throw new Refused(world.called(thing) + " is also " + world.called(o) + "'s; a sale needs both owners (R1)");
                    }
                }
                return;
            }
            Optional<Holding> used = mine.stream().filter(h -> h.how().equals(USES)).findFirst();
            if (used.isPresent()) throw new Refused(world.called(thing) + " is lent to " + world.called(from) + " by "
                    + world.called(used.get().from()) + "; not his to give or sell (R1)");
            if (mine.stream().anyMatch(h -> h.how().equals(MANAGES))) {
                throw new Refused(world.called(from) + " manages " + world.called(thing) + " for " + ownersSaid(thing) + "; he may lend it, not give it (R1, R10)");
            }
            if (mine.stream().anyMatch(h -> h.how().equals(CARRIES))) {
                throw new Refused(world.called(from) + " only carries " + world.called(thing) + " for " + ownersSaid(thing) + " (R1)");
            }
            List<String> owners = now().owners(thing);
            if (from.equals(HERO)) {
                Integer has = ctx.heroItems() == null ? null : countIn(ctx.heroItems(), world.called(thing));
                if (has != null && has >= (c.count() == null ? 1 : c.count())) return;
                if (!owners.isEmpty()) throw new Refused(world.called(thing) + " is " + ownersSaid(thing) + "'s, not his (R1)");
                throw new Refused("he doesn't have " + world.called(thing));
            }
            if (!owners.isEmpty()) throw new Refused(world.called(thing) + " is " + ownersSaid(thing) + "'s, not " + world.called(from) + "'s (R1)");
            // someone in the story giving what the game never saw them get: theirs until shown otherwise
        }

        String ownersSaid(String thing) {
            List<String> o = now().owners(thing);
            if (o.isEmpty()) return "someone else";
            return String.join(" and ", o.stream().map(world::called).toList());
        }

        static Integer countIn(Map<String, Integer> items, String name) {
            for (Map.Entry<String, Integer> e : items.entrySet()) if (World.key(e.getKey()).equals(World.key(name))) return e.getValue();
            // the same thing written a little differently ("Qi Gathering Pills", "Qi-Gathering Pill (low)")
            for (Map.Entry<String, Integer> e : items.entrySet()) if (Compare.thing(e.getKey(), name)) return e.getValue();
            return null;
        }

        /** Takes count of the thing from the holder's owns or carries (a whole thing: every holding of it). */
        void take(String holder, String thing, int count, boolean steal) {
            if (NOBODY.equals(holder)) return;
            for (Holding h : List.copyOf(holdings)) {
                if (!h.holder().equals(holder) || !h.thing().equals(thing)) continue;
                if (!(h.how().equals(OWNS) || h.how().equals(CARRIES) || (steal && h.how().equals(USES)))) continue;
                if (h.count() == null || h.countNow() <= count) holdings.remove(h);
                else holdings.set(holdings.indexOf(h), h.withCount(h.countNow() - count));
                return;
            }
        }

        void add(String holder, String thing, Integer count, String how, String from) {
            if (NOBODY.equals(holder)) return;
            Optional<Holding> have = holdings.stream().filter(h -> h.holder().equals(holder) && h.thing().equals(thing) && h.how().equals(how)
                    && Objects.equals(h.from(), from) && !h.stolenNow()).findFirst();
            if (have.isPresent() && count != null && have.get().count() != null) {
                holdings.set(holdings.indexOf(have.get()), have.get().withCount(have.get().countNow() + count));
                return;
            }
            if (have.isPresent() && count == null) return;
            holdings.add(new Holding(next("h"), holder, thing, how, from, null, count, ctx.day(), null, null));
        }

        void heroMove(String from, String to, String thing, Integer count, Long copper) {
            if (!HERO.equals(from) && !HERO.equals(to)) return;
            if (thing != null && PLACE.equals(kindOf(thing))) return;
            int sign = HERO.equals(to) ? 1 : -1;
            if (thing == null) heroMoves.add(new Move(from, to, null, null, sign * copper));
            else heroMoves.add(new Move(from, to, thing, sign * (count == null ? 1 : count), null));
        }

        String amount(String thing, Integer count) {
            String name = world.called(thing);
            return count == null || count == 1 ? name : count + " × " + name;
        }

        void replaceThing(Thing t) {
            for (int i = 0; i < things.size(); i++) if (things.get(i).id().equals(t.id())) things.set(i, t);
            now();
        }

        // ----- R2, R10: lending -----

        Step lend(Change c) {
            if (PROMISED.equals(c.kindNow())) return promise(c);
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            String granter = party(c.from(), PERSON);
            String to = party(c.to(), PERSON);
            if (to == null || NOBODY.equals(to)) throw new Refused("lent to no one");
            String thing = thingId(c.thing(), c.thingKind() == null ? PLACE : c.thingKind());
            String group = c.group() == null || c.group().isBlank() ? null : party(c.group(), GROUP);
            if (group != null && !GROUP.equals(kindOf(group))) group = null;
            List<String> owners = now().owners(thing);
            String owner;
            if (owners.isEmpty()) {
                owner = group != null ? group : granter;
                if (owner == null || NOBODY.equals(owner)) throw new Refused("lent by no one");
                holdings.add(new Holding(next("h"), owner, thing, OWNS, null, null, null, ctx.day(), null, null));
                if (group != null && granter != null && !NOBODY.equals(granter) && !granter.equals(group)) {
                    holdings.add(new Holding(next("h"), granter, thing, MANAGES, group, null, null, ctx.day(), null, null));
                }
            } else {
                owner = owners.get(0);
                boolean may = granter != null && (owners.contains(granter) || now().holding(granter, thing, MANAGES).isPresent());
                if (!may && granter != null && group != null && owners.contains(group) && !now().owns(HERO, thing)) {
                    // someone of the owning group lending its place: they manage it for the group (R10)
                    holdings.add(new Holding(next("h"), granter, thing, MANAGES, group, null, null, ctx.day(), null, null));
                    may = true;
                }
                if (!may) throw new Refused(world.called(granter) + " can't lend " + world.called(thing) + ": it is "
                        + ownersSaid(thing) + "'s, and " + world.called(granter) + " doesn't manage it (R10)");
                if (owners.contains(granter)) owner = granter;
            }
            if (now().owns(to, thing)) throw new Refused(world.called(thing) + " is already " + world.called(to) + "'s own");
            Until until = untilOf(c, owner);
            Optional<Holding> have = now().holding(to, thing, USES);
            if (have.isPresent() && Objects.equals(have.get().until(), until)) {
                return new Step(world, SAME, null, List.of(), world.called(to) + " already uses " + world.called(thing), have.get().event());
            }
            have.ifPresent(holdings::remove);
            String line = world.called(granter) + " lent " + world.called(thing) + " to " + world.called(to)
                    + (owner.equals(granter) ? "" : ", as " + world.called(owner) + "'s") + untilSaid(until) + ".";
            String id = record("lend", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, granter, to), List.of(), c.place());
            holdings.add(new Holding(next("h"), to, thing, USES, owner, until, null, ctx.day(), id, null));
            return done(line, id);
        }

        /** When the use ends: as the change says; a place lent from a group's own lasts while he is its member (R2, R9). */
        Until untilOf(Change c, String owner) {
            if (c.whileMember() != null && !c.whileMember().isBlank()) return Until.whileMember(party(c.whileMember(), GROUP));
            if (c.untilDay() != null) return Until.toDay(c.untilDay());
            if (Boolean.TRUE.equals(c.untilReturned())) return Until.untilReturned();
            if (Boolean.TRUE.equals(c.whileAllowed())) return Until.whileAllowed();
            if (owner != null && GROUP.equals(kindOf(owner))) return Until.whileMember(owner);
            return Until.whileAllowed();
        }

        String untilSaid(Until u) {
            if (u == null) return "";
            if (u.member() != null) return ", while he is of " + world.called(u.member());
            if (u.day() != null) return ", until Day " + u.day();
            if (Boolean.TRUE.equals(u.returned())) return ", until given back";
            if (Boolean.TRUE.equals(u.allowed())) return ", while allowed";
            return "";
        }

        Step giveBack(Change c) {
            String user = party(c.from(), PERSON);
            String thing = now().find(c.thing()).map(Thing::id).orElseThrow(() -> new Refused("no such thing: " + c.thing()));
            Optional<Holding> use = holdings.stream().filter(h -> h.holder().equals(user) && h.thing().equals(thing)
                    && (h.how().equals(USES) || (h.how().equals(CARRIES) && !h.stolenNow()))).findFirst();
            if (use.isEmpty()) {
                Optional<Holding> stolen = holdings.stream().filter(h -> h.holder().equals(user) && h.thing().equals(thing) && h.stolenNow()).findFirst();
                if (stolen.isEmpty()) throw new Refused(world.called(user) + " has nothing of " + world.called(thing) + " to give back");
                holdings.remove(stolen.get());
                String to = stolen.get().from();
                if (to != null) add(to, thing, stolen.get().count(), OWNS, null);
                for (int i = 0; i < owed.size(); i++) {
                    Owed o = owed.get(i);
                    if (o.open() && "stolen".equals(o.why()) && thing.equals(o.thing()) && o.from().equals(user)) owed.set(i, o.withState("paid"));
                }
                heroMove(user, to, thing, stolen.get().count(), null);
                String line = world.called(user) + " gave " + world.called(thing) + " back to " + world.called(to) + ".";
                return done(line, record("return", HAPPENED, line, presentIds(c, user, to), List.of(), c.place()));
            }
            holdings.remove(use.get());
            String line = world.called(user) + " gave " + world.called(thing) + " back to " + world.called(use.get().from()) + ".";
            return done(line, record("return", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, user, use.get().from()), List.of(), c.place()));
        }

        // ----- R9: membership -----

        Step join(Change c) {
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            String who = party(c.who(), PERSON);
            // a realm is a level, not a group one joins (story 75: "Foundation Establishment" became a group of his)
            if (c.group() != null && REALMS.matcher(c.group()).find()) throw new Refused(c.group() + " is a realm, not a group");
            String group = party(c.group(), GROUP);
            if (who == null || group == null) throw new Refused("no one, or no group");
            if (!GROUP.equals(kindOf(group))) throw new Refused(world.called(group) + " is not a group");
            Optional<Member> m = now().membership(who, group);
            String rank = c.rank() == null || c.rank().isBlank() ? null : c.rank().trim();
            if (m.isPresent()) {
                if (rank == null || rank.equalsIgnoreCase(m.get().rank() == null ? "" : m.get().rank())) {
                    return new Step(world, SAME, null, List.of(), world.called(who) + " is already of " + world.called(group), m.get().event());
                }
                members.remove(m.get());
                String line = world.called(who) + " is now " + rank + " of " + world.called(group) + ".";
                String id = record("rise", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place());
                members.add(new Member(who, group, rank, m.get().since(), m.get().event(), m.get().gifts(), null, null));
                return done(line, id);
            }
            String line = world.called(who) + " joined " + world.called(group) + (rank == null ? "" : " as " + rank) + ".";
            String id = record("join", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place());
            members.add(new Member(who, group, rank, ctx.day(), id, List.of(), null, null));
            return done(line, id);
        }

        Step leave(Change c) {
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            String who = party(c.who(), PERSON);
            String group = now().find(c.group()).map(Thing::id).orElse(null);
            if (group == null) throw new Refused("no such group: " + c.group());
            Optional<Member> m = now().membership(who, group);
            if (m.isEmpty()) {
                if (members.stream().anyMatch(x -> x.person().equals(who) && x.group().equals(group))) {
                    return new Step(world, SAME, null, List.of(), world.called(who) + " has already left " + world.called(group), null);
                }
                throw new Refused(world.called(who) + " is not of " + world.called(group));
            }
            String how = c.how() == null || c.how().isBlank() ? "left" : c.how().trim().toLowerCase(Locale.ROOT);
            members.remove(m.get());
            members.add(new Member(who, group, m.get().rank(), m.get().since(), m.get().event(), m.get().gifts(), ctx.day(), how));
            StringBuilder line = new StringBuilder(world.called(who) + ("expelled".equals(how) ? " was expelled from " : " left ") + world.called(group) + ".");
            for (Holding h : List.copyOf(holdings)) {
                if (!h.holder().equals(who) || !h.how().equals(USES) || h.until() == null || !group.equals(h.until().member())) continue;
                holdings.remove(h);
                line.append(" ").append(world.called(h.thing())).append(" goes back to ").append(world.called(h.from())).append(", with what is in it.");
            }
            for (Holding h : List.copyOf(holdings)) {
                if (h.holder().equals(who) && h.how().equals(MANAGES) && group.equals(h.from())) holdings.remove(h);
            }
            String id = record("leave", HAPPENED, line.toString(), presentIds(c, who), List.of(), c.place());
            return done(line.toString(), id);
        }

        Step stipend(Change c) {
            String who = party(c.who() == null ? c.to() : c.who(), PERSON);
            String group = party(c.group() == null ? c.from() : c.group(), GROUP);
            Optional<Member> m = now().membership(who, group);
            if (m.isEmpty()) throw new Refused(world.called(who) + " is not of " + world.called(group) + "; a group gives only to its members (R9)");
            Gift g = new Gift(c.thing(), c.copper(), c.count(), c.untilDay() == null ? 30 : c.untilDay(), ctx.day());
            if (m.get().gifts().stream().anyMatch(x -> Objects.equals(x.what(), g.what()) && Objects.equals(x.copper(), g.copper()))) {
                return new Step(world, SAME, null, List.of(), "already given", null);
            }
            List<Gift> gifts = new ArrayList<>(m.get().gifts());
            gifts.add(g);
            members.set(members.indexOf(m.get()), new Member(who, group, m.get().rank(), m.get().since(), m.get().event(), gifts, null, null));
            String line = world.called(group) + " gives " + world.called(who) + " " + giftWhat(g) + " every " + g.every() + " days while he is a member.";
            return done(line, record("stipend", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
        }

        Step manage(Change c) {
            String who = party(c.who(), PERSON);
            String thing = thingId(c.thing(), c.thingKind() == null ? PLACE : c.thingKind());
            String group = party(c.group(), GROUP);
            if (now().owners(thing).isEmpty()) holdings.add(new Holding(next("h"), group, thing, OWNS, null, null, null, ctx.day(), null, null));
            if (now().holding(who, thing, MANAGES).isPresent()) return new Step(world, SAME, null, List.of(), "already manages it", null);
            holdings.add(new Holding(next("h"), who, thing, MANAGES, group, null, null, ctx.day(), null, null));
            String line = world.called(who) + " now manages " + world.called(thing) + " for " + world.called(group) + ".";
            return done(line, record("manage", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
        }

        // ----- Location -----

        Step move(Change c) {
            String who = party(c.who(), PERSON);
            String place = party(c.place() == null ? c.to() : c.place(), PLACE);
            Thing t = now().thing(who).orElseThrow();
            if (place.equals(t.at())) return new Step(world, SAME, null, List.of(), "already there", null);
            replaceThing(t.withAt(place));
            String line = world.called(who) + " is at " + world.called(place) + ".";
            return done(line, record("move", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), place));
        }

        // ----- R6: names -----

        Step name(Change c) {
            String said = c.name() == null ? "" : c.name().trim();
            if (said.isEmpty()) throw new Refused("no name");
            if (labelOnly(said)) return label(c);
            String who = c.who() == null ? null : now().find(c.who()).map(Thing::id).orElse(null);
            if (who == null) {
                Optional<Thing> byName = now().find(said);
                if (byName.isPresent()) return new Step(world, SAME, null, List.of(), "already known as " + said, null);
                who = party(c.who() == null ? said : c.who(), c.thingKind() == null ? PERSON : c.thingKind());
            }
            Thing t = now().thing(who).orElseThrow();
            boolean claimed = Boolean.TRUE.equals(c.claimed());
            if (claimed) {
                if (t.aliases().stream().anyMatch(a -> World.key(a.name()).equals(World.key(said)))) return new Step(world, SAME, null, List.of(), "already so called", null);
                List<Alias> a = new ArrayList<>(t.aliases());
                a.add(new Alias(said, true));
                replaceThing(t.withAliases(a));
                String line = t.called().equals(said) ? said + " gave a false name." : world.called(who) + " gave the name " + said + ", which is not her own.";
                return done(line, record("name", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
            }
            if (t.name() != null && World.key(t.name()).equals(World.key(said))) return new Step(world, SAME, null, List.of(), "already named " + said, null);
            String was = t.called();
            List<Alias> aliases = new ArrayList<>(t.aliases());
            aliases.removeIf(a -> World.key(a.name()).equals(World.key(said)));
            if (t.name() != null) aliases.add(new Alias(t.name(), false));
            replaceThing(t.withName(said).withAliases(aliases));
            String line = was.equals(said) ? said + " is named." : was + " is " + said + ".";
            return done(line, record("name", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
        }

        Step label(Change c) {
            String said = (c.name() == null ? "" : c.name()).trim();
            String who = party(c.who() == null ? said : c.who(), c.thingKind() == null ? PERSON : c.thingKind());
            Thing t = now().thing(who).orElseThrow();
            if (t.labels().stream().anyMatch(l -> World.key(l).equals(World.key(said))) || World.key(t.called()).equals(World.key(said))) {
                return new Step(world, SAME, null, List.of(), "already so called", null);
            }
            List<String> labels = new ArrayList<>(t.labels());
            labels.add(said);
            replaceThing(t.withLabels(labels));
            String line = world.called(who) + " is called \"" + said + "\" (a title, not a name).";
            return done(line, null);
        }

        // ----- R7, R8: life and traits -----

        Step trait(Change c) {
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            String who = party(c.who(), c.thingKind() == null ? PERSON : c.thingKind());
            String key = c.trait() == null ? null : c.trait().trim().toLowerCase(Locale.ROOT);
            if (key == null || key.isEmpty() || c.val() == null || c.val().isBlank()) throw new Refused("no trait or value");
            if (key.equals("life")) {
                if ("dead".equalsIgnoreCase(c.val())) return die(c);
                return appear(c);
            }
            Thing t = now().thing(who).orElseThrow();
            Trait old = t.traits().get(key);
            if (old != null && World.key(old.value()).equals(World.key(c.val()))) return new Step(world, SAME, null, List.of(), "already so", null);
            if (old != null && (c.cause() == null || c.cause().isBlank())) {
                throw new Refused(world.called(who) + "'s " + key + " is " + old.value() + "; nothing in the story changed it (R8)");
            }
            if (old != null && "code".equals(old.cause()) && !"code".equals(ctx.source())) {
                throw new Refused(world.called(who) + "'s " + key + " is " + old.value() + ", set by the game; the story can't change it (R8)");
            }
            Map<String, Trait> traits = new LinkedHashMap<>(t.traits());
            String cause = c.cause() == null || c.cause().isBlank() ? null : c.cause().trim();
            if ("code".equals(ctx.source()) && cause == null) cause = "code";
            traits.put(key, new Trait(c.val().trim(), cause, ctx.day()));
            replaceThing(t.withTraits(traits));
            String line = world.called(who) + "'s " + key + ": " + c.val().trim() + (old == null || cause == null ? "" : " (was " + old.value() + "; " + cause + ")") + ".";
            return done(line, record("trait", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
        }

        Step die(Change c) {
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            String who = party(c.who(), PERSON);
            Thing t = now().thing(who).orElseThrow();
            if (t.dead()) return new Step(world, SAME, null, List.of(), "already dead", null);
            Map<String, Trait> traits = new LinkedHashMap<>(t.traits());
            traits.put("life", new Trait("dead", c.cause(), ctx.day()));
            replaceThing(t.withTraits(traits));
            for (int i = 0; i < members.size(); i++) {
                Member m = members.get(i);
                if (m.person().equals(who) && m.live()) members.set(i, new Member(m.person(), m.group(), m.rank(), m.since(), m.event(), m.gifts(), ctx.day(), "died"));
            }
            String line = world.called(who) + " died" + (c.cause() == null ? "" : " (" + c.cause() + ")") + ".";
            List<String> present = presentIds(c);
            if (!present.contains(who)) present.add(0, who);
            return done(line, record("die", HAPPENED, line.substring(0, line.length() - 1), present, List.of(), c.place()));
        }

        /** Seen alive again: fine if he was only missing or believed dead; back from death needs a cause (R7). */
        Step appear(Change c) {
            String who = party(c.who(), PERSON);
            Thing t = now().thing(who).orElseThrow();
            if (!t.dead()) {
                Map<String, Trait> traits = new LinkedHashMap<>(t.traits());
                boolean missing = "missing".equals(t.trait("life"));
                traits.put("life", new Trait("alive", null, ctx.day()));
                replaceThing(t.withTraits(traits));
                String line = world.called(who) + (missing ? " was missing, and is back." : " is alive.");
                return done(line, record("appear", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
            }
            if (c.cause() == null || c.cause().isBlank()) {
                throw new Refused(world.called(who) + " died on Day " + t.traits().get("life").day() + "; the dead don't come back without a cause (R7)");
            }
            Map<String, Trait> traits = new LinkedHashMap<>(t.traits());
            traits.put("life", new Trait("alive", c.cause(), ctx.day()));
            replaceThing(t.withTraits(traits));
            String line = world.called(who) + " is alive again (" + c.cause() + ").";
            return done(line, record("appear", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
        }

        // ----- R5: knowledge -----

        Step tell(Change c) {
            String teller = party(c.who(), PERSON);
            List<String> listeners = new ArrayList<>();
            if (c.to() != null) listeners.add(party(c.to(), PERSON));
            for (String p : presentIds(c)) if (!listeners.contains(p)) listeners.add(p);
            listeners.remove(teller);
            listeners.removeIf(Objects::isNull);
            if (listeners.isEmpty()) throw new Refused("told to no one");
            String about = c.about() == null ? "" : c.about().trim();
            Optional<Event> ev = now().event(about);
            String how = CLAIMED.equals(c.kindNow()) ? "claim" : RUMOURED.equals(c.kindNow()) ? "rumour" : "told";
            if (ev.isPresent()) {
                if (!HERO.equals(teller) && "told".equals(how) && !now().knowsOf(teller, ev.get().id())) {
                    throw new Refused(world.called(teller) + " wasn't there for \"" + ev.get().what() + "\" and was never told of it; "
                            + world.called(teller) + " can't tell it (R5)");
                }
                for (String l : listeners) if (!now().knowsOf(l, ev.get().id())) knows.add(new Know(l, ev.get().id(), null, how, teller, ctx.day()));
                String line = world.called(teller) + " told " + names(listeners) + " of: " + ev.get().what() + ".";
                return done(line, record("tell", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, teller), List.of(), c.place()));
            }
            if (about.isEmpty()) throw new Refused("told nothing");
            for (String l : listeners) if (!now().knowsFact(l, about)) knows.add(new Know(l, null, about, how, teller, ctx.day()));
            String line = world.called(teller) + ("claim".equals(how) ? " claimed to " : " told ") + names(listeners) + ": " + about
                    + ("claim".equals(how) ? " (not true; they believe it)" : "") + ".";
            return done(line, record("tell", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, teller), List.of(), c.place()));
        }

        String names(List<String> ids) {
            return String.join(", ", ids.stream().map(world::called).toList());
        }

        // ----- R4: promises and debts -----

        Step promise(Change c) {
            String from = party(c.from() == null ? c.who() : c.from(), PERSON);
            String to = party(c.to(), PERSON);
            if (from == null || to == null) throw new Refused("a promise needs who owes and to whom");
            String thing = c.thing() == null || c.thing().isBlank() ? null : thingId(c.thing(), c.thingKind() == null ? ITEM : c.thingKind());
            String why = c.why() == null || c.why().isBlank() ? "promise" : c.why().trim().toLowerCase(Locale.ROOT);
            for (Owed o : owed) {
                if (o.open() && o.from().equals(from) && o.to().equals(to) && Objects.equals(o.thing(), thing) && Objects.equals(o.copper(), c.copper())
                        && Objects.equals(o.when(), c.when())) {
                    return new Step(world, SAME, null, List.of(), "already promised", o.event());
                }
            }
            String what = thing != null ? amount(thing, c.count()) : c.copper() != null ? Money.say(c.copper()) : (c.what() == null ? "something" : c.what());
            String line = world.called(from) + " owes " + world.called(to) + " " + what
                    + (c.when() == null ? "" : ", " + c.when()) + (c.due() == null ? "" : ", by Day " + c.due()) + " (" + why + ").";
            String id = record("promise", PROMISED, line.substring(0, line.length() - 1), presentIds(c, from, to), List.of(), c.place());
            owed.add(new Owed(next("o"), from, to, thing, c.count(), c.copper(), c.due(), c.when(), why, id, "open"));
            return done(line, id);
        }

        Step settle(Change c) {
            String from = party(c.from(), PERSON);
            String to = party(c.to(), PERSON);
            String how = c.how() == null ? "paid" : c.how().trim().toLowerCase(Locale.ROOT);
            Owed found = null;
            for (Owed o : owed) {
                if (!o.open() || !o.from().equals(from) || !o.to().equals(to)) continue;
                if (c.thing() != null && o.thing() != null && !o.thing().equals(now().find(c.thing()).map(Thing::id).orElse(""))) continue;
                found = o;
                break;
            }
            if (found == null) throw new Refused(world.called(from) + " owes " + world.called(to) + " nothing");
            owed.set(owed.indexOf(found), found.withState(how.startsWith("forg") ? "forgiven" : "paid"));
            if (how.startsWith("forg")) {
                String line = world.called(to) + " forgave what " + world.called(from) + " owed (" + owedWhat(found) + ").";
                return done(line, record("settle", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, from, to), List.of(), c.place()));
            }
            World mid = build();
            Change pay = found.thing() != null
                    ? Change.of("give").from(c.from()).to(c.to()).thing(mid.called(found.thing())).count(found.count()).present(c.present().toArray(String[]::new)).build()
                    : Change.of("give").from(c.from()).to(c.to()).copper(found.copper() == null ? (c.copper() == null ? 0 : c.copper()) : found.copper())
                    .present(c.present().toArray(String[]::new)).build();
            Step paid = apply(mid, pay, ctx, firstNew);
            if (!paid.applied() && !SAME.equals(paid.status())) throw new Refused(paid.why());
            String line = world.called(from) + " paid what he owed " + world.called(to) + " (" + owedWhat(found) + ").";
            return new Step(paid.world(), APPLIED, line, paid.heroMoves(), null, paid.event());
        }

        String owedWhat(Owed o) {
            if (o.thing() != null) return amount(o.thing(), o.count());
            if (o.copper() != null) return Money.say(o.copper());
            return "a promise" + (o.when() == null ? "" : " (" + o.when() + ")");
        }

        // ----- R8: breaking; the user's rule: a borrowed thing broken is a debt of its value -----

        Step breakThing(Change c) {
            String who = party(c.who(), PERSON);
            String thing = now().find(c.thing()).map(Thing::id).orElseGet(() -> thingId(c.thing(), ITEM));
            Thing t = now().thing(thing).orElseThrow();
            if ("broken".equals(t.trait("condition"))) return new Step(world, SAME, null, List.of(), "already broken", null);
            Map<String, Trait> traits = new LinkedHashMap<>(t.traits());
            traits.put("condition", new Trait("broken", c.cause() == null ? "broken" : c.cause(), ctx.day()));
            replaceThing(t.withTraits(traits));
            String line = world.called(who) + " broke " + world.called(thing) + ".";
            String id = record("break", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place());
            Optional<Holding> borrowed = now().holding(who, thing, USES);
            if (borrowed.isPresent() && borrowed.get().from() != null) {
                Long worth = c.value() != null ? c.value() : t.value();
                owed.add(new Owed(next("o"), who, borrowed.get().from(), null, null, worth, null, null, "broke", id, "open"));
                line += " It was " + world.called(borrowed.get().from()) + "'s; he owes its worth" + (worth == null ? "" : " (" + Money.say(worth) + ")") + ".";
            }
            return done(line, id);
        }

        // ----- Learning: holding a manual is not knowing its art (R3, R4) -----

        Step learn(Change c) {
            String who = party(c.who(), PERSON);
            String how = c.how() == null ? "" : c.how().trim().toLowerCase(Locale.ROOT);
            boolean taught = Set.of("teacher", "taught", "system", "insight", "inheritance", "gift", "epiphany", "transmission").contains(how);
            boolean studied = c.hours() != null && c.hours() > 0;
            if (!taught && !studied) {
                throw new Refused(world.called(who) + " got " + (c.thing() == null ? "it" : c.thing()) + " but hasn't studied it; learning takes study hours, a teacher or the System");
            }
            String line = world.called(who) + " learned " + c.thing() + (studied ? " (" + trim(c.hours()) + " hours of study)" : " (" + how + ")") + ".";
            return done(line, record("learn", HAPPENED, line.substring(0, line.length() - 1), presentIds(c, who), List.of(), c.place()));
        }

        static String trim(double d) {
            return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
        }

        // ----- Events for knowledge, and notes -----

        Step happen(Change c) {
            if (CLAIMED.equals(c.kindNow()) || RUMOURED.equals(c.kindNow())) return believed(c);
            String what = c.what() == null || c.what().isBlank() ? c.about() : c.what();
            if (what == null || what.isBlank()) throw new Refused("nothing happened");
            List<String> present = presentIds(c, c.who() == null ? null : party(c.who(), PERSON));
            String place = c.place() == null ? null : party(c.place(), PLACE);
            String id = record("happen", HAPPENED, what.trim(), present, List.of(), place);
            return done(what.trim() + ".", id);
        }

        Step note(Change c) {
            String who = party(c.who(), c.thingKind() == null ? PERSON : c.thingKind());
            String text = c.what() == null ? c.about() : c.what();
            if (text == null || text.isBlank()) throw new Refused("an empty note");
            // a note on the world itself, or on no one, belongs to no thing: nothing to keep it on
            Thing t = who == null ? null : now().thing(who).orElse(null);
            if (t == null) throw new Refused("a note on no one in particular");
            if (t.notes().stream().anyMatch(n -> World.key(n).equals(World.key(text)))) return new Step(world, SAME, null, List.of(), "already noted", null);
            List<String> notes = new ArrayList<>(t.notes());
            notes.add(text.trim());
            while (notes.size() > 12) notes.remove(0);
            replaceThing(t.withNotes(notes));
            return done("Noted of " + world.called(who) + ": " + text.trim() + ".", null);
        }

        String describe(Change c) {
            if (c.what() != null && !c.what().isBlank()) return c.what().trim();
            String op = c.op() == null ? "" : c.op();
            String thing = c.thing() != null ? c.thing() : c.copper() != null ? Money.say(c.copper()) : "";
            return switch (op) {
                case "give" -> (c.from() == null ? "" : c.from() + " gave ") + thing + (c.to() == null ? "" : " to " + c.to());
                case "die" -> c.who() + " died";
                case "join" -> c.who() + " joined " + c.group();
                case "trait" -> c.who() + "'s " + c.trait() + " is " + c.val();
                default -> (c.who() == null ? "" : c.who() + " ") + op + " " + thing;
            };
        }
    }
}
