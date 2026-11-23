package com.cerouno.mythrift.games.ng.service.implementation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The retriever (the player asked, 2026-11-23: every turn is a fresh call, so bring back what matters from a long story).
 * Plain code, no AI call: each archive record is scored against the moment, from the people in the player's message or
 * around him, the places and things he names, the plain words he uses, open deals, importance and age; the best go to the
 * narrator within a budget. Walked through in docs/games/story/03-archive.md.
 */
final class StoryRecall {

    private StoryRecall() {
    }

    /** One archive record as the retriever reads it. */
    record Row(int seq, String date, Integer day, String summary, List<String> people, List<String> places,
               List<String> things, List<String> words, String kind, int importance) {
    }

    /**
     * The moment: the player's message, the last reply (the scene he is in), the people present (by name or label), and the
     * people with an open deal with him.
     */
    record Moment(String input, String scene, List<String> present, List<String> dealPeople, Integer today, boolean question) {
        Moment(String input, String scene, List<String> present, List<String> dealPeople, Integer today) {
            this(input, scene, present, dealPeople, today, false);
        }
    }

    /** thing: the message named a thing in it (an item, a group, a treasure). */
    record Scored(Row row, int score, List<String> why, boolean thing) {
        Scored(Row row, int score, List<String> why) {
            this(row, score, why, false);
        }
    }

    static final int PERSON_NAMED = 10;
    static final int PERSON_HERE = 8;
    static final int PERSON_IN_SCENE = 5;
    static final int THING_NAMED = 6;
    static final int PLACE_NAMED = 4;
    static final int WORD_USED = 4;
    static final int THING_IN_SCENE = 2;
    static final int DEAL = 5;
    static final int PER_IMPORTANCE = 2;
    static final int MIN_SCORE = 8;
    static final int MAX_RECORDS = 12;
    /** About 800 tokens. */
    static final int BUDGET_CHARS = 3200;

    /** The records that matter now, best first, within the budget. Records seq at or after skipFrom are in the history already. */
    static List<Scored> recall(List<Row> rows, Moment m, int skipFrom) {
        List<Scored> scored = new ArrayList<>();
        for (Row r : rows) {
            Scored s = score(r, m);
            // A recent record is in the history already, unless the message names a thing in it: then it is pointed at
            // beside the message (story 66: a whetstone stolen 9 messages earlier was given away)
            if (r.seq() >= skipFrom && !s.thing()) continue;
            if (s.score() >= MIN_SCORE) scored.add(s);
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed().thenComparing(s -> -s.row().seq()));
        List<Scored> out = new ArrayList<>();
        int used = 0;
        for (Scored s : scored) {
            if (out.size() >= MAX_RECORDS) break;
            int size = s.row().summary().length() + 30;
            if (used + size > BUDGET_CHARS) continue;
            out.add(s);
            used += size;
        }
        return out;
    }

    static Scored score(Row r, Moment m) {
        int score = 0;
        // Only something of the moment itself (not a thing merely seen in the last scene) lets importance count
        boolean real = false, thing = false;
        List<String> why = new ArrayList<>();
        String input = m.input() == null ? "" : m.input();
        String scene = m.scene() == null ? "" : m.scene();
        // A question to the inner mind is about what it asks, not who stands nearby (story 66: the people around topped every
        // answer, even one about a drunk on the road)
        int here = m.question() ? 3 : PERSON_HERE, inScene = m.question() ? 2 : PERSON_IN_SCENE, deal = m.question() ? 2 : DEAL;
        for (String p : r.people()) {
            if (callsBy(input, p)) {
                score += PERSON_NAMED;
                real = true;
                why.add(p);
            } else if (m.present().stream().anyMatch(h -> samePerson(h, p))) {
                score += here;
                real = true;
                why.add(p + " (here)");
            } else if (callsBy(scene, p)) {
                score += inScene;
                real = true;
                why.add(p + " (in the scene)");
            }
            if (m.dealPeople().stream().anyMatch(d -> samePerson(d, p))) {
                score += deal;
                why.add("deal with " + p);
            }
        }
        for (String t : r.things()) {
            if (named(input, t)) {
                score += THING_NAMED;
                real = true;
                thing = true;
                why.add(t);
            } else if (named(scene, t)) {
                score += THING_IN_SCENE;
            }
        }
        for (String p : r.places()) {
            if (named(input, p)) {
                score += PLACE_NAMED;
                real = true;
                why.add(p);
            }
        }
        for (String w : r.words()) {
            if (named(input, w)) {
                score += WORD_USED;
                real = true;
                why.add("\"" + w + "\"");
            }
        }
        // Nothing of the moment in it: importance alone never brings it back
        if (!real) return new Scored(r, 0, why);
        score += PER_IMPORTANCE * Math.max(1, Math.min(5, r.importance()));
        if (m.today() != null && r.day() != null && m.today() > r.day()) {
            int age = (m.today() - r.day()) / 10;
            score = Math.max(score / 2, score - age);
        }
        return new Scored(r, score, why, thing);
    }

    private static final Set<String> STOP = Set.of("the", "and", "of", "a", "an", "to", "in", "on", "at", "for", "with", "his",
            "her", "their", "from", "into", "that", "this");

    /**
     * Whether a text names a tag: every real word of the tag appears in it, a word counting when it shares its first five
     * letters (or the whole of a shorter word), so "betrayal" finds "betrayed" and "seal" finds "seals".
     */
    static boolean named(String text, String tag) {
        if (text == null || tag == null || tag.isBlank()) return false;
        List<String> want = words(tag);
        want.removeIf(GENERIC::contains);
        if (want.isEmpty()) return false;
        List<String> have = words(text);
        for (String w : want) {
            String stem = w.substring(0, Math.min(5, w.length()));
            boolean found = false;
            for (String h : have) {
                if (h.length() >= stem.length() && h.startsWith(stem) && (w.length() >= 5 || h.length() <= w.length() + 2)) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    /**
     * Words everyone in a cultivation story uses, which tell nothing apart: a tag made only of them never matches, and they
     * never count (story 66: "outer" and "disciple" brought back the root test for "a drunk outer disciple").
     */
    private static final Set<String> GENERIC = Set.of("outer", "inner", "disciple", "disciples", "novice", "sect", "senior",
            "junior", "elder", "cultivator", "cultivation", "layer", "condensation", "man", "woman", "boy", "girl",
            "people", "someone", "day", "days", "time", "work", "thing");

    private static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}]+");

    private static List<String> words(String s) {
        List<String> out = new ArrayList<>();
        for (String w : SPLIT.split(s.toLowerCase(Locale.ROOT))) {
            if (w.length() >= 3 && !STOP.contains(w)) out.add(w);
        }
        return out;
    }

    /**
     * Whether a text names someone: a proper name by any part of it that isn't a title ("Bai" for "Bai Wanqing"), a label by
     * all its real words ("drunk" for "Drunken outer disciple", never "woman" alone for "Woman in a patched apron").
     */
    static boolean callsBy(String text, String who) {
        if (text == null || who == null) return false;
        String bare = who.replaceAll("\\(.*?\\)", " ").trim();
        return StoryCast.properName(bare) ? StoryServiceImpl.mentions(text, bare) : named(text, bare);
    }

    /** Two ways of writing one person: they share a word of their own name ("Bai" and "Senior Sister Bai Wanqing"). */
    static boolean samePerson(String a, String b) {
        if (a == null || b == null) return false;
        Set<String> x = nameWords(a), y = nameWords(b);
        x.retainAll(y);
        return !x.isEmpty();
    }

    private static Set<String> nameWords(String s) {
        Set<String> out = new LinkedHashSet<>();
        for (String w : SPLIT.split(s.replaceAll("\\(.*?\\)", " ").toLowerCase(Locale.ROOT))) {
            if (w.length() >= 2 && !StoryCast.isTitleWord(w)) out.add(w);
        }
        return out;
    }

    /** The section the narrator gets: one line per record, oldest first, so it reads as a memory of events. */
    static String section(String avatar, List<Scored> picked) {
        return section(avatar, picked, null);
    }

    /** header: the inner mind's own ("What you remember..."); null for the narrator's. */
    static String section(String avatar, List<Scored> picked, String header) {
        if (picked.isEmpty()) return null;
        List<Scored> byTime = new ArrayList<>(picked);
        byTime.sort(Comparator.comparingInt(s -> s.row().seq()));
        StringBuilder out = new StringBuilder(header != null ? header + ":" : "What " + avatar + " remembers that matters now (from "
                + "earlier in the story; true, use it where it fits, never retell it):");
        for (Scored s : byTime) {
            out.append("\n- ").append(s.row().date() == null ? "" : shortDate(s.row().date()) + ": ").append(s.row().summary());
        }
        return out.toString();
    }

    /** "Day 12, Month 3" from "Day 12, Month 3, Year 1". */
    private static String shortDate(String date) {
        return date.replaceAll(",\\s*Year \\d+\\s*$", "");
    }

    /** For the log: which records and why. */
    static String explain(List<Scored> picked) {
        List<String> parts = new ArrayList<>();
        for (Scored s : picked) parts.add("#" + s.row().seq() + " (" + s.score() + ": " + String.join(", ", s.why()) + ")");
        return String.join("; ", parts);
    }

    /** A stored list ("a | b | c") as a list. */
    static List<String> split(String joined) {
        if (joined == null || joined.isBlank()) return List.of();
        List<String> out = new ArrayList<>();
        for (String p : joined.split("\\|")) if (!p.isBlank()) out.add(p.trim());
        return out;
    }

    /** A list stored as "a | b | c", cut to fit its column. */
    static String join(List<String> list, int max) {
        if (list == null || list.isEmpty()) return null;
        StringBuilder out = new StringBuilder();
        for (String s : list) {
            if (s == null || s.isBlank()) continue;
            String t = s.replace("|", "/").trim();
            if (out.length() + t.length() + 3 > max) break;
            if (!out.isEmpty()) out.append(" | ");
            out.append(t);
        }
        return out.isEmpty() ? null : out.toString();
    }
}
