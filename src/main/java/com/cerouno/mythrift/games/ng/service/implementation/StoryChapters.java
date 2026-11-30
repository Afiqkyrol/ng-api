package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Act;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterArc;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterReward;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Opening;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Chapters the player chooses (docs/games/story/09-chosen-chapters.md; the player, 2026-11-29). The world offers a few
 * openings, invitations only. One the player takes becomes a chapter, written once in five acts, that moves only on the
 * exchanges they spend on it: story time alone never moves it (the clocks the player rewound did, 2026-11-27). A dated
 * chapter keeps its date: its day comes whether they are ready or not, and passes without them if they stay away. The
 * narrator sees only the act in play, and the hidden turn only from the climax on.
 */
final class StoryChapters {

    private static final Logger log = LoggerFactory.getLogger(StoryChapters.class);

    /** Exchanges an act takes at least, so it can't be rushed through, and at most, so it can't drag. */
    static final int MIN_PER_ACT = 2;
    static final int MAX_PER_ACT = 6;
    /** The act a dated chapter's day brings it to. */
    static final int CLIMAX = 4;
    /** Days after a dated chapter's day before it counts as missed, for an event that lasts some days. */
    static final int GRACE_DAYS = 2;
    /**
     * A dated opening comes at least this many days ahead, so acts 1 to 3 have time to happen before its day (the 29 Nov
     * Campus test: trials four days off sent the chapter from its build-up straight to the climax). The writer is asked for ten.
     */
    static final int MIN_DAYS_AHEAD = 7;
    /** Openings kept on offer at once, and the fewest before more are written. */
    static final int OPENINGS_MAX = 3;
    static final int OPENINGS_MIN = 2;
    /** The first openings come once the story has settled in; then no sooner than this many messages apart. */
    static final int FIRST_AT_SEQ = 6;
    static final int GAP_SEQ = 10;
    private static final int PAST_KEPT = 12;

    private StoryChapters() {
    }

    /** Whether more openings should be written: no chapter under way, fewer than two on offer, and not too soon. */
    static boolean wantsOpenings(Chapters c, int seq) {
        if (c.active() != null || c.openingsOrEmpty().size() >= OPENINGS_MIN) return false;
        return c.madeSeq() == null ? seq >= FIRST_AT_SEQ : seq - c.madeSeq() >= GAP_SEQ;
    }

    /** How many openings the writer should add. */
    static int openingsWanted(Chapters c) {
        return Math.max(0, OPENINGS_MAX - c.openingsOrEmpty().size());
    }

    /** The chapters with new openings added, each cut to size, those too thin to use or already on offer left out. */
    static Chapters withOpenings(Chapters c, List<Opening> fresh, Integer today, int seq) {
        List<Opening> all = new ArrayList<>(c.openingsOrEmpty());
        if (fresh != null) {
            for (Opening o : fresh) {
                if (all.size() >= OPENINGS_MAX) break;
                if (o == null || blank(o.title()) || blank(o.hook())) continue;
                if (all.stream().anyMatch(a -> same(a.title(), o.title()))) continue;
                Integer day = blank(o.date()) ? null : StoryServiceImpl.dayNumber(o.date());
                if (day != null && today != null && day < today + MIN_DAYS_AHEAD) {
                    log.info("Opening \"{}\" dropped: its day {} is too close", o.title(), o.date());
                    continue;
                }
                all.add(new Opening(cut(o.title().trim(), 100), cut(o.hook().trim(), 400), blank(o.date()) ? null : o.date().trim(),
                        blank(o.ifIgnored()) ? null : cut(o.ifIgnored().trim(), 300), false, seq));
            }
        }
        return new Chapters(all, c.active(), c.news(), c.past(), c.number(), seq);
    }

    /** A chapter from the writer's reply for the opening taken, or null when it gave too little to use. */
    static ChapterArc written(Opening o, String title, String truth, List<Act> acts, int number, int seq) {
        return written(o, title, truth, acts, number, seq, null);
    }

    static ChapterArc written(Opening o, String title, String truth, List<Act> acts, int number, int seq, ChapterReward reward) {
        if (acts == null) return null;
        List<Act> kept = acts.stream().filter(a -> a != null && !blank(a.about()))
                .map(a -> new Act(cut(nonNull(a.name()).trim(), 60), cut(a.about().trim(), 600), cut(nonNull(a.reveal()).trim(), 400),
                        cut(nonNull(a.endsWhen()).trim(), 300)))
                .limit(5).toList();
        if (kept.size() < 4) return null;
        return new ChapterArc(blank(title) ? o.title() : cut(title.trim(), 100), o.hook(), o.date(), o.ifIgnored(),
                blank(truth) ? null : cut(truth.trim(), 800), kept, 1, 0, number, seq, seq, false, rewardOf(reward));
    }

    /** The writer's reward, kept only when it names one of the kinds the code can give. */
    static ChapterReward rewardOf(ChapterReward r) {
        if (r == null || blank(r.kind()) || blank(r.name())) return null;
        String k = r.kind().trim().toLowerCase(java.util.Locale.ROOT);
        if (!REWARD_KINDS.contains(k)) return null;
        return new ChapterReward(k, cut(r.name().trim(), 80), blank(r.where()) ? null : cut(r.where().trim(), 200));
    }

    static final List<String> REWARD_KINDS = List.of("qi", "manual", "pill", "recipe", "gear", "stones", "blessing");

    static Chapters started(Chapters c, ChapterArc arc) {
        log.info("Chapter {} started: \"{}\"", arc.number(), arc.title());
        return new Chapters(c.openings(), arc, c.news(), c.past(), arc.number(), c.madeSeq());
    }

    /** The chapters after an exchange, the opening the player took in it, and a chapter it saw through (for its reward). */
    record After(Chapters chapters, Opening taken, ChapterArc finished) {
        After(Chapters chapters, Opening taken) {
            this(chapters, taken, null);
        }
    }

    /**
     * The chapters after the newest exchange (seq), by what the memory step saw (u) and the story's day count now (today).
     * The news the last reply was given is spent; openings it let him hear of are marked told; a dated opening whose day
     * has passed leaves as news; the chapter under way moves only if he worked on it; and an opening he took is returned.
     */
    static After after(Long storyId, Chapters c, ChapterUpdate u, Integer today, int seq) {
        List<String> news = new ArrayList<>(c.newsOrEmpty());
        if (!news.isEmpty()) news.remove(0);
        List<String> past = new ArrayList<>(c.pastOrEmpty());
        int number = c.number();
        List<String> heard = u == null || u.heard() == null ? List.of() : u.heard();
        List<Opening> openings = new ArrayList<>();
        for (Opening o : c.openingsOrEmpty()) {
            Integer day = StoryServiceImpl.dayNumber(o.date());
            if (day != null && today != null && today > day) {
                log.info("Story {}: the opening \"{}\" passed without him", storyId, o.title());
                if (!blank(o.ifIgnored())) news.add(o.title() + ": " + o.ifIgnored());
                continue;
            }
            boolean told = o.toldNow() || heard.stream().anyMatch(h -> same(h, o.title()));
            openings.add(told == o.toldNow() ? o : new Opening(o.title(), o.hook(), o.date(), o.ifIgnored(), true, o.madeSeq()));
        }
        ChapterArc arc = c.active();
        ChapterArc finished = null;
        boolean worked = u != null && Boolean.TRUE.equals(u.worked());
        if (arc != null) {
            if (u != null && Boolean.TRUE.equals(u.dropped())) {
                log.info("Story {}: chapter {} \"{}\" given up", storyId, arc.number(), arc.title());
                past.add("Chapter " + arc.number() + ": " + arc.title() + " (given up)");
                arc = null;
                number++;
            } else {
                int act = arc.actNow(), done = arc.workedNow();
                Integer lastSeq = arc.lastSeq();
                boolean dayCame = Boolean.TRUE.equals(arc.dayCame());
                if (worked) {
                    done++;
                    lastSeq = seq;
                    boolean closes = u != null && Boolean.TRUE.equals(u.actDone()) && done >= (act == arc.size() ? 1 : MIN_PER_ACT);
                    if (closes || done >= MAX_PER_ACT) {
                        log.info("Story {}: chapter {} act {} \"{}\" closed after {} exchanges{}", storyId, arc.number(), act,
                                arc.current() == null ? "" : arc.current().name(), done, closes ? "" : " (its longest)");
                        act++;
                        done = 0;
                    }
                }
                Integer day = StoryServiceImpl.dayNumber(arc.date());
                if (day != null && today != null && act <= arc.size()) {
                    if (today >= day && act < CLIMAX && !dayCame) {
                        log.info("Story {}: the day of chapter {} \"{}\" came at act {}", storyId, arc.number(), arc.title(), act);
                        act = CLIMAX;
                        // An exchange spent on it on the day itself counts towards the climax
                        done = worked ? 1 : 0;
                        dayCame = true;
                    } else if (today >= day) {
                        dayCame = true;
                    }
                    // Missed: the day and its grace have passed with no exchange spent on the climax
                    if (today > day + GRACE_DAYS && act <= CLIMAX && done == 0 && !worked) {
                        log.info("Story {}: chapter {} \"{}\" missed", storyId, arc.number(), arc.title());
                        if (!blank(arc.ifIgnored())) news.add(arc.title() + ": " + arc.ifIgnored());
                        past.add("Chapter " + arc.number() + ": " + arc.title() + " (missed)");
                        arc = null;
                        number++;
                    }
                }
                if (arc != null && act > arc.size()) {
                    log.info("Story {}: chapter {} \"{}\" closed", storyId, arc.number(), arc.title());
                    past.add("Chapter " + arc.number() + ": " + arc.title());
                    finished = arc;
                    arc = null;
                    number++;
                } else if (arc != null) {
                    arc = new ChapterArc(arc.title(), arc.hook(), arc.date(), arc.ifIgnored(), arc.truth(), arc.acts(), act, done,
                            arc.number(), arc.startedSeq(), lastSeq, dayCame, arc.reward());
                }
            }
        }
        Opening taken = null;
        if (c.active() == null && u != null && !blank(u.took())) {
            taken = openings.stream().filter(o -> same(o.title(), u.took())).findFirst().orElse(null);
            if (taken != null) {
                log.info("Story {}: he took the opening \"{}\"", storyId, taken.title());
                openings.remove(taken);
            } else {
                log.info("Story {}: took \"{}\", which isn't on offer", storyId, u.took());
            }
        }
        while (past.size() > PAST_KEPT) past.remove(0);
        while (news.size() > 3) news.remove(0);
        return new After(new Chapters(openings, arc, news, past, number, c.madeSeq()), taken, finished);
    }

    // ----- The narrator's note -----

    /**
     * The narrator's note from the chapters for the next reply, or null. lastExchange: the seq of the last reply, so a
     * chapter worked on in it stays in play; input: the player's message, which brings a chapter in when it speaks of it.
     */
    static String note(Chapters c, String input, int lastExchange, Integer today, String hero) {
        List<String> out = new ArrayList<>();
        if (!c.newsOrEmpty().isEmpty()) {
            out.add("News from the world that may reach " + hero + " where it fits, lightly, in a line or two (talk, a notice, "
                    + "someone mentions it): " + c.newsOrEmpty().get(0) + " It happened without him and asks nothing of him.");
        }
        Opening untold = c.openingsOrEmpty().stream().filter(o -> !o.toldNow()).findFirst().orElse(null);
        if (untold != null) {
            out.add("Something in the world " + hero + " may hear of where it fits this reply naturally (talk, a notice, "
                    + "someone mentions it), in a line or two; not in a fight or an intimate moment, then leave it for later: "
                    + untold.hook() + (blank(untold.date()) ? "" : " (on " + untold.date() + ")") + " It's an invitation he may "
                    + "take or ignore: never press it on him, never make it urgent, and never let it interrupt what he is doing.");
        }
        ChapterArc arc = c.active();
        if (arc != null && arc.current() != null && inPlay(arc, input, lastExchange, today)) out.add(arcNote(arc, today, hero));
        return out.isEmpty() ? null : String.join(" ", out);
    }

    /** Whether the chapter under way belongs in the next reply: worked on in the last exchange, spoken of, or its day. */
    static boolean inPlay(ChapterArc arc, String input, int lastExchange, Integer today) {
        if (arc.lastSeq() != null && arc.lastSeq() >= lastExchange) return true;
        Integer day = StoryServiceImpl.dayNumber(arc.date());
        if (day != null && today != null && today >= day && today <= day + GRACE_DAYS) return true;
        return mentions(input, arc);
    }

    private static String arcNote(ChapterArc arc, Integer today, String hero) {
        Act a = arc.current();
        StringBuilder n = new StringBuilder("The chapter " + hero + " chose to take up: Chapter " + arc.number() + ", \"" + arc.title()
                + "\" (" + arc.hook() + "). He sought it, so its trouble and danger may come while he is at it, never when he is "
                + "elsewhere. Act " + arc.actNow() + " of " + arc.size() + (blank(a.name()) ? "" : ", " + a.name()) + ": " + a.about());
        if (!blank(a.reveal())) n.append(" What may come to light in this act, through what he does: ").append(a.reveal());
        if (!blank(a.endsWhen())) n.append(" The act closes when: ").append(a.endsWhen());
        n.append(" Build it with him over several replies: never reach the act's close in one reply, never jump ahead, and keep "
                + "to this act. If his message turns to something else, follow him; it waits.");
        if (arc.actNow() >= CLIMAX && !blank(arc.truth())) {
            n.append(" The truth behind it comes out in this act, shown through what happens, not told: ").append(arc.truth());
        }
        Integer day = StoryServiceImpl.dayNumber(arc.date());
        if (day != null && today != null) {
            if (today < day) n.append(" It takes place on ").append(arc.date()).append(": that date holds, and days pass only as his messages say.");
            else if (today <= day + GRACE_DAYS) n.append(" Its day has come (").append(arc.date()).append("): it takes place whether he is "
                    + "ready or not; he may go, or let it pass.");
        }
        if (arc.actNow() == arc.size() && arc.reward() != null) {
            n.append(" Hidden in this chapter, for its aftermath, since he saw it through: ").append(arc.reward().name())
                    .append(arc.reward().where() == null ? "" : " (" + arc.reward().where() + ")")
                    .append(". Bring it to him in this act as the story's own reward; say nothing of its numbers, the game gives its worth.");
        }
        if (arc.actNow() == arc.size()) {
            n.append(" When this reply settles the aftermath, end it with a last line on its own: — End of Chapter ")
                    .append(arc.number()).append(": ").append(arc.title()).append(" —");
        }
        return n.toString();
    }

    private static final Set<String> COMMON = Set.of("their", "there", "which", "where", "about", "after", "before", "under",
            "would", "could", "should", "being", "every", "other", "these", "those", "while", "story", "world", "great", "small",
            "first", "years", "people", "again", "still", "into", "through");

    /** Whether the message speaks of the chapter: a word of its title, or two of its hook (five letters or more). */
    static boolean mentions(String input, ChapterArc arc) {
        if (input == null || input.isBlank()) return false;
        Set<String> said = words(input);
        for (String w : words(arc.title())) if (said.contains(w)) return true;
        int hits = 0;
        for (String w : words(arc.hook())) if (said.contains(w) && ++hits >= 2) return true;
        return false;
    }

    private static Set<String> words(String s) {
        Set<String> out = new java.util.HashSet<>();
        if (s == null) return out;
        for (String w : s.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (w.length() >= 5 && !COMMON.contains(w)) out.add(w.length() > 6 ? w.substring(0, 6) : w);
        }
        return out;
    }

    // ----- The memory step's view -----

    /** What the memory step sees: the openings on offer and the act in play, never the hidden turn or later acts. */
    static String forKeeper(Chapters c) {
        StringBuilder out = new StringBuilder();
        if (!c.openingsOrEmpty().isEmpty()) {
            out.append("\n\n# Openings he may take (the world's offers)");
            for (Opening o : c.openingsOrEmpty()) {
                out.append("\n- ").append(o.title()).append(": ").append(o.hook()).append(blank(o.date()) ? "" : " (on " + o.date() + ")")
                        .append(o.toldNow() ? "" : " (not heard of yet)");
            }
        }
        ChapterArc arc = c.active();
        if (arc != null && arc.current() != null) {
            Act a = arc.current();
            out.append("\n\n# The chapter he took\n").append(arc.title()).append(": ").append(arc.hook())
                    .append("\nAct ").append(arc.actNow()).append(" of ").append(arc.size()).append(": ").append(a.about())
                    .append(blank(a.endsWhen()) ? "" : "\nThe act closes when: " + a.endsWhen());
        }
        return out.toString();
    }

    static boolean same(String a, String b) {
        if (a == null || b == null) return false;
        String x = norm(a), y = norm(b);
        return !x.isEmpty() && !y.isEmpty() && (x.equals(y) || x.contains(y) && y.length() >= 6 || y.contains(x) && x.length() >= 6);
    }

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N} ]", "").replaceAll("\\s+", " ").trim();
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max).trim();
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }
}
