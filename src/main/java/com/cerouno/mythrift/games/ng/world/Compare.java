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
                or(n.thing(), m.thing()), n.thingKind() != null ? n.thingKind() : m.thingKind(), n.count() != null ? n.count() : m.count(),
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
                yield party(w, a.to()).equals(party(w, b.to())) && thing(a.thing(), b.thing())
                        && Objects.equals(a.count() == null ? 1 : a.count(), b.count() == null ? 1 : b.count());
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
        String k = World.key(s).replaceAll("[^\\p{L}\\p{N} ]", "").replaceAll("\\s+", " ").trim();
        if (k.endsWith("s") && k.length() > 3) k = k.substring(0, k.length() - 1);
        return k;
    }

    /** The same thing by name: equal, or one name inside the other ("Black Lotus Cave", "the Black Lotus cave abode"). */
    static boolean thing(String a, String b) {
        String x = key(a), y = key(b);
        if (x.isEmpty() || y.isEmpty()) return x.equals(y);
        return x.equals(y) || x.contains(y) || y.contains(x);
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
            You check a story's bookkeeping. Read the passage, then answer each numbered question with yes or no: yes only \
            when the passage itself shows it happening (said or done on the page), no when it is only planned, feared, \
            offered and not taken, imagined, or not in the passage at all. A sect's or family's place assigned to someone \
            is lent, not given. A title such as "Lady" or "Young Master" is not a name.""";

    /** The answers' form: one boolean per question, in order. */
    public static Map<String, Object> answerSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("answers", Map.of("type", "array", "items", Map.of("type", "object",
                "properties", Map.of("n", Map.of("type", "integer"), "yes", Map.of("type", "boolean")),
                "required", List.of("n", "yes"))));
        return Map.of("type", "object", "properties", props, "required", List.of("answers"));
    }

    public record Answer(Integer n, Boolean yes) {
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
        for (Answer a : answers.answers()) {
            if (a == null || a.n() == null || !Boolean.TRUE.equals(a.yes())) continue;
            int i = a.n() - 1;
            if (i >= 0 && i < doubts.size()) out.add(doubts.get(i).change());
        }
        return out;
    }
}
