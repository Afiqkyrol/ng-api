package com.cerouno.mythrift.games.ng.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The two reads of a turn compared (build plan, step 6): what the narrator's change lines and the memory step both name is
 * applied; a change only one names becomes a yes-or-no question, asked of the reply in one small call. The replay of 1 Dec
 * showed one reader alone drops or invents a change at random; two must now agree.
 */
public final class Compare {

    private Compare() {
    }

    /** both: named by both reads (the narrator's version kept); doubts: named by one only, to ask about. */
    public record Result(List<Change> both, List<Doubt> doubts) {
    }

    /** A change only one read named, with its question. by: narrator or memory. */
    public record Doubt(Change change, String by, String ask) {
    }

    /** What to do with a change only one read named: take it, drop it, or ask. */
    public enum Settle { TAKE, DROP, ASK }

    /**
     * Questions only for what moves the game (the player, 2 Dec: story 75 asked 69 questions in 14 turns, most about notes
     * and who stands where). A note or where someone stands changes no number: taken from either read. A telling is taken
     * as the narrator, who wrote the scene, declared it; the memory step's alone is dropped. A place's tier is a judgment:
     * taken. Things, money, places, groups, names, promises, deaths and traits are asked.
     */
    public static Settle settle(Doubt d) {
        Change c = d.change();
        String op = c.op() == null ? "" : c.op();
        return switch (op) {
            case "note", "move", "happen" -> Settle.TAKE;
            case "tell" -> "narrator".equals(d.by()) ? Settle.TAKE : Settle.DROP;
            case "trait" -> "tier".equalsIgnoreCase(c.trait()) ? Settle.TAKE : Settle.ASK;
            default -> Settle.ASK;
        };
    }

    /**
     * Phase 5: for the people in the scene (by card), a question on each of the latest things he did that they neither saw
     * nor were told of, at most max in all: does the passage show them knowing it? A yes is a leak (R5), never knowledge.
     */
    public static List<Doubt> leakDoubts(World w, List<Long> presentCards, int max) {
        List<Doubt> out = new ArrayList<>();
        if (w == null || presentCards == null) return out;
        for (Long card : presentCards) {
            World.Thing t = w.things().stream().filter(x -> card.equals(x.cardId()) && World.PERSON.equals(x.kind())).findFirst().orElse(null);
            if (t == null || t.dead()) continue;
            for (World.Event e : w.unknownTo(t.id(), 2)) {
                if (out.size() >= max) return out;
                String who = t.called();
                Change c = Change.of("note").who(who).what("spoke of what they couldn't know: " + e.what()).build();
                out.add(new Doubt(c, "leak", "Does " + who + " say or show in this passage that they know this: \"" + e.what()
                        + "\"? Only their own words or acts, as something they know; a guess, a question, a rumour they say they heard, or what is in front of them now is a no."));
            }
        }
        return out;
    }

    /** What the narrator hears of a leak, the turn after: they don't know it, so it's at most a guess they made. */
    public static String leakNews(Doubt d) {
        String what = d.change().what() == null ? "" : d.change().what().replaceFirst("^spoke of what they couldn't know: ", "");
        return d.change().who() + " spoke as if they knew that " + what + ", though they weren't there and no one told them: they don't know it."
                + " Treat it as a guess they made at most, and don't let them act on it as fact.";
    }

    public static Result compare(World w, List<Change> narrator, List<Change> memory) {
        List<Change> both = new ArrayList<>();
        List<Doubt> doubts = new ArrayList<>();
        List<Change> left = new ArrayList<>(memory == null ? List.of() : memory);
        for (Change n : narrator == null ? List.<Change>of() : narrator) {
            Change match = null;
            for (Change m : left) {
                if (same(w, n, m)) {
                    match = m;
                    break;
                }
            }
            if (match != null) {
                left.remove(match);
                both.add(merged(n, match));
            } else {
                doubts.add(new Doubt(n, "narrator", ask(w, n)));
            }
        }
        for (Change m : left) doubts.add(new Doubt(m, "memory", ask(w, m)));
        return new Result(both, dedupe(w, doubts));
    }

    /** The narrator's change, with what it left out filled from the memory step's. */
    static Change merged(Change n, Change m) {
        return new Change(n.op(), n.kind() != null ? n.kind() : m.kind(), or(n.who(), m.who()), or(n.from(), m.from()), or(n.to(), m.to()),
                or(n.thing(), m.thing()), n.thingKind() != null ? n.thingKind() : m.thingKind(), m.count() != null ? m.count() : n.count(),
                n.copper() != null ? n.copper() : m.copper(), n.value() != null ? n.value() : m.value(), or(n.group(), m.group()),
                or(n.rank(), m.rank()), or(n.name(), m.name()), n.claimed() != null ? n.claimed() : m.claimed(), or(n.trait(), m.trait()),
                or(n.val(), m.val()), or(n.cause(), m.cause()), or(n.whileMember(), m.whileMember()),
                n.untilDay() != null ? n.untilDay() : m.untilDay(), n.untilReturned() != null ? n.untilReturned() : m.untilReturned(),
                n.whileAllowed() != null ? n.whileAllowed() : m.whileAllowed(), n.present().isEmpty() ? m.present() : n.present(),
                or(n.about(), m.about()), n.due() != null ? n.due() : m.due(), or(n.when(), m.when()), or(n.why(), m.why()),
                or(n.how(), m.how()), n.hours() != null ? n.hours() : m.hours(), n.agreed().isEmpty() ? m.agreed() : n.agreed(),
                or(n.place(), m.place()), or(n.what(), m.what()), or(n.grade(), m.grade()), or(n.sort(), m.sort()));
    }

    private static String or(String a, String b) {
        return a != null && !a.isBlank() ? a : b;
    }

    /** Two doubts that are the same change asked twice (two memory entries for one gift) are asked once. */
    private static List<Doubt> dedupe(World w, List<Doubt> doubts) {
        List<Doubt> out = new ArrayList<>();
        for (Doubt d : doubts) if (out.stream().noneMatch(o -> same(w, o.change(), d.change()))) out.add(d);
        return out;
    }

    // ----- Are two changes the same change? -----

    static boolean same(World w, Change a, Change b) {
        String op = op(a);
        if (!op.equals(op(b))) return false;
        return switch (op) {
            case "give", "steal" -> {
                if (a.copper() != null || b.copper() != null) {
                    yield Objects.equals(a.copper(), b.copper()) && party(w, a.to()).equals(party(w, b.to()))
                            && (party(w, a.from()).equals(party(w, b.from())) || hero(w, a.to()));
                }
                // the same gift whatever count each wrote: the memory step's count is kept (it reads the page; the lines are quick)
                yield party(w, a.to()).equals(party(w, b.to())) && sameGift(a.thing(), b.thing());
            }
            case "use" -> party(w, a.from()).equals(party(w, b.from())) && thing(a.thing(), b.thing());
            case "lend", "return" -> (party(w, a.to()).equals(party(w, b.to())) || party(w, a.from()).equals(party(w, b.from())))
                    && thing(a.thing(), b.thing());
            case "join", "leave" -> party(w, a.who()).equals(party(w, b.who())) && thing(a.group(), b.group());
            case "name" -> thing(a.name(), b.name());
            case "trait" -> party(w, a.who()).equals(party(w, b.who())) && Objects.equals(key(a.trait()), key(b.trait()));
            case "die" -> party(w, a.who()).equals(party(w, b.who()));
            case "tell" -> party(w, a.who()).equals(party(w, b.who())) && party(w, a.to()).equals(party(w, b.to()));
            case "promise" -> party(w, a.from()).equals(party(w, b.from())) && party(w, a.to()).equals(party(w, b.to()));
            case "move" -> party(w, a.who()).equals(party(w, b.who())) && thing(a.place(), b.place());
            case "note" -> party(w, a.who()).equals(party(w, b.who())) && thing(a.what(), b.what());
            default -> false;
        };
    }

    private static String op(Change c) {
        String op = c.op() == null ? "" : c.op().toLowerCase(Locale.ROOT);
        if (op.equals("give") && World.NOBODY.equals(c.to())) return "use";
        if (op.equals("rise")) return "join";
        return op;
    }

    private static final Set<String> HERO_WORDS = Set.of("hero", "he", "him", "player", "you", "i", "me", "protagonist");

    private static boolean hero(World w, String said) {
        return World.HERO.equals(party(w, said));
    }

    /** Who a name means: the world's thing id when known, else the name made comparable. */
    static String party(World w, String said) {
        if (said == null) return "";
        String k = World.key(said);
        if (HERO_WORDS.contains(k)) return World.HERO;
        if (w != null) {
            World.Thing hero = w.hero();
            if (hero.name() != null && (World.key(hero.name()).equals(k) || World.key(hero.name()).split(" ")[0].equals(k))) return World.HERO;
            var t = w.find(said);
            if (t.isPresent()) return t.get().id();
        }
        if (Set.of("world", "nobody", "ground", "found").contains(k)) return World.NOBODY;
        return k;
    }

    static String key(String s) {
        if (s == null) return "";
        String k = World.key(s.replaceAll("\\([^)]*\\)", " ")).replaceAll("[^\\p{L}\\p{N} ]", " ").replaceAll("\\s+", " ").trim();
        if (k.endsWith("s") && k.length() > 3) k = k.substring(0, k.length() - 1);
        return k;
    }

    /** The same thing by name: equal, or one name inside the other ("Black Lotus Cave", "the Black Lotus cave abode"). */
    static boolean thing(String a, String b) {
        String x = key(a), y = key(b);
        if (x.isEmpty() || y.isEmpty()) return x.equals(y);
        return x.equals(y) || x.contains(y) || y.contains(x);
    }

    /**
     * The same thing as two readers named it: by name as {@link #thing}, or the same head noun ("Midnight-blue core
     * robes", "Azure Mist Sect white robes"); only for a gift between the same two people in one turn.
     */
    static boolean sameGift(String a, String b) {
        if (thing(a, b)) return true;
        String x = key(a), y = key(b);
        if (x.isEmpty() || y.isEmpty()) return false;
        String hx = x.substring(x.lastIndexOf(' ') + 1), hy = y.substring(y.lastIndexOf(' ') + 1);
        return hx.length() > 2 && hx.equals(hy);
    }

    // ----- The questions -----

    /** The yes-or-no question for one change, in plain words. */
    public static String ask(World w, Change c) {
        String op = op(c);
        String thing = c.copper() != null ? Money.say(c.copper()) : (c.count() != null && c.count() > 1 ? c.count() + " × " : "") + c.thing();
        String kind = c.kindNow();
        String q = switch (op) {
            case "give" -> "Did " + name(c.from()) + " give " + name(c.to()) + " " + thing + "?";
            case "use" -> "Did " + name(c.from()) + " use up " + thing + "?";
            case "steal" -> "Did " + name(c.to()) + " steal " + thing + " from " + name(c.from()) + "?";
            case "lend" -> "Did " + name(c.from()) + " let " + name(c.to()) + " use " + c.thing() + " while it stays "
                    + (c.group() != null ? "the " + c.group().trim().replaceFirst("(?i)^the\\s+", "") + "'s" : name(c.from()) + "'s") + "?";
            case "return" -> "Did " + name(c.from()) + " give " + c.thing() + " back to " + name(c.to()) + "?";
            case "join" -> "Did " + name(c.who()) + " join the " + c.group() + (c.rank() == null ? "" : " as " + c.rank()) + "?";
            case "leave" -> "Did " + name(c.who()) + " leave the " + c.group() + "?";
            case "name" -> "Is the person the story called \"" + c.who() + "\" named " + c.name() + (Boolean.TRUE.equals(c.claimed()) ? " (a false name)" : "") + "?";
            case "trait" -> "Is " + name(c.who()) + "'s " + c.trait() + " " + c.val() + "?";
            case "die" -> "Did " + name(c.who()) + " die?";
            case "tell" -> "Did " + name(c.who()) + " tell " + name(c.to()) + ": " + c.about() + "?";
            case "promise" -> "Did " + name(c.from()) + " promise " + name(c.to()) + " " + (c.copper() != null ? Money.say(c.copper()) : c.thing() != null ? c.thing() : c.what()) + "?";
            case "move" -> "Is " + name(c.who()) + " now at " + c.place() + "?";
            case "note" -> "Is it so that " + c.what() + "?";
            default -> "Did this happen: " + c + "?";
        };
        if (!World.HAPPENED.equals(kind)) q = q.substring(0, q.length() - 1) + " (as " + kind + ", not as fact)?";
        return q;
    }

    private static String name(String said) {
        return said == null ? "someone" : said;
    }

    /** The yes-or-no call's instructions. */
    public static final String ASK_SYSTEM = """
            You check a story's bookkeeping. Read the passage, then answer every numbered question, in order: n (its             number), quote (the words of the passage that show it happening, copied exactly; empty when there are none) and             yes. yes needs a quote. An act shown taking effect counts even when not said in so many words: things handed             over and taken are given; a cave or room an elder or a sect brings someone to as theirs to live or cultivate in             is lent to them; a name entered in a sect's registry, or robes or a token of rank received, is joining. No when             it is only planned, feared, offered and not taken, imagined, only remembered from before this passage, or not             in the passage at all. A title such as "Lady" or "Young Master" is not a name. The people may be called             differently in the passage and in the questions: the who-is-who list says who is who. A question that gives \
            his role in the story is about the story so far, not only this passage: answer it from that role and the \
            passage, and quote the role.""";

    /** The answers' form: for each question its number, the words that show it, and yes or no. */
    public static Map<String, Object> answerSchema() {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("n", Map.of("type", "integer"));
        item.put("quote", Map.of("type", "string"));
        item.put("yes", Map.of("type", "boolean"));
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("answers", Map.of("type", "array", "items", Map.of("type", "object", "properties", item,
                "required", List.of("n", "quote", "yes"), "propertyOrdering", List.of("n", "quote", "yes"))));
        return Map.of("type", "object", "properties", props, "required", List.of("answers"));
    }

    public record Answer(Integer n, String quote, Boolean yes) {
        public Answer(Integer n, Boolean yes) {
            this(n, "(given)", yes);
        }
    }

    public record Answers(List<Answer> answers) {
    }

    /** The question call's text: the passage and the numbered questions. */
    public static String askText(String passage, List<Doubt> doubts) {
        return askText(passage, doubts, List.of());
    }

    /**
     * whoIsWho: the people a question may name, each with the other ways they are called ("Lady: the purple-haired woman,
     * Mu Rong"), since the passage may say "the woman" where the question says "Lady".
     */
    public static String askText(String passage, List<Doubt> doubts, List<String> whoIsWho) {
        StringBuilder sb = new StringBuilder();
        if (whoIsWho != null && !whoIsWho.isEmpty()) {
            sb.append("# Who is who (one person may be called several ways)\n");
            whoIsWho.forEach(x -> sb.append("- ").append(x).append('\n'));
            sb.append('\n');
        }
        sb.append("# Passage\n").append(passage == null ? "" : passage.trim()).append("\n\n# Questions\n");
        for (int i = 0; i < doubts.size(); i++) sb.append(i + 1).append(". ").append(doubts.get(i).ask()).append('\n');
        return sb.toString();
    }

    /** The changes a yes confirmed. */
    public static List<Change> confirmed(List<Doubt> doubts, Answers answers) {
        List<Change> out = new ArrayList<>();
        if (answers == null || answers.answers() == null) return out;
        // numbered from 0 by mistake: read as 1, 2, ...
        boolean fromZero = answers.answers().stream().anyMatch(a -> a != null && a.n() != null && a.n() == 0);
        for (Answer a : answers.answers()) {
            if (a == null || a.n() == null || !Boolean.TRUE.equals(a.yes())) continue;
            // a yes with nothing on the page to show for it is a no
            if (a.quote() == null || a.quote().isBlank()) continue;
            int i = fromZero ? a.n() : a.n() - 1;
            if (i >= 0 && i < doubts.size()) out.add(doubts.get(i).change());
        }
        return out;
    }
}
