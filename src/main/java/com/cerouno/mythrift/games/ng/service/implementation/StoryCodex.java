package com.cerouno.mythrift.games.ng.service.implementation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The world codex (docs/games/story/04-world-codex.md; the player, 2026-11-23: a world that lives in the database, grows
 * as the story goes and stays consistent). The creator's world is split into its sections; each turn the narrator gets the
 * sections every scene needs and those the scene touches, with the entries the story and the director added. Plain code,
 * no AI call: the sections are tagged once when the story starts.
 */
final class StoryCodex {

    private StoryCodex() {
    }

    /** The one-time tagging of the sections: whether each is core, and the words a scene would touch it by. */
    record Labels(List<Label> sections) {
    }

    record Label(Integer index, Boolean core, List<String> tags) {
    }

    /** A section of the creator's world, in its place. */
    record Section(String title, String body, int position) {
    }

    /** One piece the narrator may get: a section (kind "section") or an added entry, with what finds it. */
    record Piece(String entry, String kind, List<String> tags, String body, boolean core, int position, int seq) {
    }

    /** The moment the pieces are chosen for: the player's message, the last scene, his role and the places he knows. */
    record Moment(String input, String scene, String role, String where) {
    }

    private static final Pattern HEADING = Pattern.compile("^[A-Z][A-Z0-9 ,&’'()\\-:/]{2,58}$");
    private static final Pattern BAR = Pattern.compile("^\\s*━+\\s*$");
    static final String INTRO = "OPENING";
    /** A world with no headings is cut into pieces of about this size, at paragraph breaks. */
    private static final int CHUNK = 2500;

    /** The world's sections by its own capital headings; with none, paragraphs grouped into pieces. */
    static List<Section> split(String world) {
        List<Section> out = new ArrayList<>();
        if (world == null || world.isBlank()) return out;
        String[] lines = world.replace("\r\n", "\n").split("\n");
        String title = INTRO;
        StringBuilder body = new StringBuilder();
        boolean headed = false;
        for (String line : lines) {
            if (BAR.matcher(line).matches()) continue;
            if (HEADING.matcher(line.trim()).matches() && line.trim().chars().anyMatch(Character::isLetter)) {
                if (!body.toString().isBlank()) out.add(new Section(title, body.toString().trim(), out.size()));
                title = line.trim();
                body.setLength(0);
                headed = true;
                continue;
            }
            body.append(line).append("\n");
        }
        if (!body.toString().isBlank()) out.add(new Section(title, body.toString().trim(), out.size()));
        if (headed) return out;
        // No headings: paragraphs grouped into pieces, each titled by its first words
        out.clear();
        StringBuilder piece = new StringBuilder();
        for (String para : world.replace("\r\n", "\n").split("\n\\s*\n")) {
            if (para.isBlank() || BAR.matcher(para).matches()) continue;
            if (piece.length() > 0 && piece.length() + para.length() > CHUNK) {
                out.add(new Section(firstWords(piece.toString()), piece.toString().trim(), out.size()));
                piece.setLength(0);
            }
            piece.append(para.trim()).append("\n\n");
        }
        if (!piece.toString().isBlank()) out.add(new Section(firstWords(piece.toString()), piece.toString().trim(), out.size()));
        return out;
    }

    private static String firstWords(String text) {
        String[] w = text.trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(6, w.length); i++) out.append(i == 0 ? "" : " ").append(w[i]);
        return out.toString().replaceAll("[^\\p{L}\\p{N} ]", "").toUpperCase();
    }

    static final int TITLE_IN_INPUT = 6;
    static final int TAG_IN_INPUT = 5;
    static final int TAG_IN_ROLE = 4;
    static final int TAG_IN_SCENE = 3;
    static final int TAG_WHERE = 3;
    /** About 3,000 tokens of the sections and entries the scene touches, beside the core. */
    static final int BUDGET_CHARS = 12000;

    /** How much a piece matters to the moment: its name and tags against the message, the scene, the role and the places. */
    static int score(Piece p, Moment m) {
        int score = 0;
        String input = m.input() == null ? "" : m.input();
        if (StoryRecall.named(input, p.entry())) score += TITLE_IN_INPUT;
        for (String t : p.tags()) {
            if (StoryRecall.named(input, t)) score += TAG_IN_INPUT;
            else if (StoryRecall.named(m.role(), t)) score += TAG_IN_ROLE;
            else if (StoryRecall.named(m.scene(), t)) score += TAG_IN_SCENE;
            else if (StoryRecall.named(m.where(), t)) score += TAG_WHERE;
        }
        return score;
    }

    /**
     * The world the narrator gets: every core section in the creator's order first, always the same, then the sections and
     * entries the moment touches most, within the budget. The unchanging start lets Gemini cache it: with the scene's
     * sections mixed in, a local play (2026-11-23) sent 30% less but paid 38% more, its cached part falling from 16k to 3k
     * tokens.
     */
    static String select(List<Piece> pieces, Moment m) {
        List<Piece> core = new ArrayList<>();
        List<Piece> rest = new ArrayList<>();
        for (Piece p : merged(pieces)) (p.core() ? core : rest).add(p);
        record Scored(Piece piece, int score) {
        }
        List<Scored> scored = new ArrayList<>();
        for (Piece p : rest) {
            int s = score(p, m);
            if (s > 0) scored.add(new Scored(p, s));
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed());
        List<Piece> extra = new ArrayList<>();
        int used = 0;
        for (Scored s : scored) {
            if (used + s.piece().body().length() > BUDGET_CHARS) continue;
            extra.add(s.piece());
            used += s.piece().body().length();
        }
        Comparator<Piece> order = Comparator.comparing((Piece p) -> !"section".equals(p.kind())).thenComparingInt(Piece::position);
        core.sort(order);
        extra.sort(order);
        StringBuilder out = new StringBuilder();
        append(out, core);
        if (!extra.isEmpty()) {
            out.append("\n\nMORE OF THE WORLD, FOR THIS SCENE");
            append(out, extra);
        }
        return out.toString();
    }

    private static void append(StringBuilder out, List<Piece> pieces) {
        for (Piece p : pieces) {
            if (!out.isEmpty()) out.append("\n\n");
            if (!INTRO.equals(p.entry())) out.append(p.entry()).append("\n");
            out.append(p.body());
        }
    }

    /** Added entries with the same name read as one: their facts joined, their tags together. */
    static List<Piece> merged(List<Piece> pieces) {
        Map<String, Piece> byName = new LinkedHashMap<>();
        List<Piece> out = new ArrayList<>();
        for (Piece p : pieces) {
            if ("section".equals(p.kind())) {
                out.add(p);
                continue;
            }
            String key = p.entry().trim().toLowerCase();
            Piece was = byName.get(key);
            if (was == null) {
                byName.put(key, p);
                continue;
            }
            List<String> tags = new ArrayList<>(was.tags());
            for (String t : p.tags()) if (tags.stream().noneMatch(x -> x.equalsIgnoreCase(t))) tags.add(t);
            byName.put(key, new Piece(was.entry(), was.kind(), tags, was.body() + "\n" + p.body(), was.core() || p.core(),
                    Math.min(was.position(), p.position()), Math.max(was.seq(), p.seq())));
        }
        out.addAll(byName.values());
        return out;
    }

    /** The names of the added entries, for the memory step and the director to add to rather than repeat. */
    static List<String> entryNames(List<Piece> pieces) {
        return merged(pieces).stream().filter(p -> !"section".equals(p.kind())).map(Piece::entry).toList();
    }

    /**
     * What the labeller sees of a section: the start of every paragraph, not only the first, so a rule that sits further down
     * (story 48: the System panel, shop and inventory under TRIBULATIONS) still makes its section core.
     */
    static String gist(String body) {
        StringBuilder out = new StringBuilder();
        for (String para : body.split("\n\s*\n")) {
            String p = para.replaceAll("\s+", " ").trim();
            if (p.isEmpty() || BAR.matcher(p).matches()) continue;
            if (out.length() > 0) out.append(" / ");
            out.append(p.length() > 180 ? p.substring(0, 180) + "…" : p);
            if (out.length() > 1500) break;
        }
        return out.toString();
    }
}
