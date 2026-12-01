package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatLine;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatPerson;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatThreadView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson;
import com.cerouno.mythrift.games.ng.entity.DtStoryChat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chat in his personal space (phase 3, docs/games/cultivation/01-design.md §10): a group thread with everyone here and
 * private threads with people he picks, or with someone far away by a sound-transmission talisman. One AI call a message,
 * however many answer; what was said reaches the cards through his /leave's memory step.
 */
final class CultivationChat {

    private CultivationChat() {
    }

    static final String GROUP = "group";
    static final int MAX_TEXT = 1000;
    private static final int HISTORY = 30;

    /** The key of a private talk with these people ("p:3,7"), or of a sound transmission to one far away ("s:9"). */
    static String privateKey(List<Long> ids, boolean far) {
        List<Long> sorted = new ArrayList<>(new LinkedHashSet<>(ids));
        sorted.sort(Long::compareTo);
        return (far ? "s:" : "p:") + String.join(",", sorted.stream().map(String::valueOf).toList());
    }

    static List<Long> idsOf(String key) {
        List<Long> out = new ArrayList<>();
        if (key == null || !(key.startsWith("p:") || key.startsWith("s:"))) return out;
        for (String p : key.substring(2).split(",")) {
            try {
                out.add(Long.parseLong(p.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    /** People in a private talk this stay: they don't answer in the group thread. */
    static Set<Long> inPrivate(List<DtStoryChat> stay) {
        Set<Long> out = new LinkedHashSet<>();
        for (DtStoryChat r : stay) if (r.getThread().startsWith("p:")) out.addAll(idsOf(r.getThread()));
        return out;
    }

    /** Who is in a thread: the group is everyone here but those in a private talk; a private thread is its people. */
    static List<SpacePerson> participants(String key, List<SpacePerson> here, Set<Long> inPrivate, List<StoryCast.Card> cards) {
        List<SpacePerson> out = new ArrayList<>();
        if (key == null || key.equals(GROUP)) {
            for (SpacePerson p : here) if (p.cardId() != null && !inPrivate.contains(p.cardId())) out.add(p);
            return out;
        }
        for (Long id : idsOf(key)) {
            SpacePerson p = here.stream().filter(x -> id.equals(x.cardId())).findFirst().orElse(null);
            if (p == null && key.startsWith("s:")) {
                StoryCast.Card c = cards.stream().filter(x -> id.equals(x.id)).findFirst().orElse(null);
                if (c != null) p = new SpacePerson(c.id, StoryCast.display(c), c.role, "far away", "far away, heard by sound transmission");
            }
            if (p != null) out.add(p);
        }
        return out;
    }

    private static final Pattern MENTION = Pattern.compile("@([\\p{L}][\\p{L}'\\- ]{0,40})");

    /** Who his message calls on, in order: names after @ that match someone in the thread, or everyone for @all. */
    static List<SpacePerson> mentioned(String text, List<SpacePerson> in) {
        List<SpacePerson> out = new ArrayList<>();
        if (text == null) return out;
        if (text.toLowerCase(Locale.ROOT).matches("(?s).*@(all|everyone)\\b.*")) return new ArrayList<>(in);
        Matcher m = MENTION.matcher(text);
        while (m.find()) {
            String said = m.group(1).toLowerCase(Locale.ROOT).trim();
            SpacePerson best = null;
            int bestLen = 0;
            for (SpacePerson p : in) {
                String full = p.name().toLowerCase(Locale.ROOT);
                // "@Wei Ruo, look" and "@Ruo" both find Wei Ruo: the longest name the words start with, or any one of its words
                for (String n : candidates(full)) {
                    if ((said.startsWith(n) && (said.length() == n.length() || !Character.isLetter(said.charAt(n.length())))) && n.length() > bestLen) {
                        best = p;
                        bestLen = n.length();
                    }
                }
            }
            if (best != null && !out.contains(best)) out.add(best);
        }
        return out;
    }

    private static List<String> candidates(String full) {
        List<String> out = new ArrayList<>();
        out.add(full);
        for (String w : full.split("\\s+")) if (w.length() >= 2) out.add(w);
        return out;
    }

    /** What his body lets him say (the 30 Nov playtest: a newborn walked; he doesn't talk either). */
    static String speech(double ageYears) {
        if (ageYears < 1) return "He is a baby and can't talk: whatever the player writes for him comes out as a baby's sounds, cries, "
                + "gurgles and looks (his adult mind thinks the words, nobody hears them). The others answer a baby.";
        if (ageYears < 3) return "He is a toddler: he says single words and short broken phrases, whatever the player writes; "
                + "the others hear a small child.";
        if (ageYears < 6) return "He is a small child and talks like one.";
        return null;
    }

    /** The talisman he would burn to reach someone far away, or null. */
    static Item transmissionTalisman(CultState c) {
        for (Item i : c.hero().itemsOrEmpty()) {
            String n = i.name() == null ? "" : i.name().toLowerCase(Locale.ROOT);
            if (i.countNow() > 0 && (n.contains("transmission") || n.contains("sound talisman") || n.contains("message talisman"))) return i;
        }
        return null;
    }

    /** The minutes a message takes: 2, and a minute for each who answers, up to 5 (§6). */
    static int minutes(int answers) {
        return Math.max(2, Math.min(5, 2 + answers));
    }

    /** The answers kept: only people in the thread, the ones called on first, at most all of them, at most 2 unprompted. */
    static List<ChatAnswer> kept(List<ChatAnswer> replies, List<SpacePerson> in, List<SpacePerson> called) {
        List<ChatAnswer> out = new ArrayList<>();
        if (replies == null) return out;
        int max = called.isEmpty() ? 2 : Math.max(called.size(), 1) + 1;
        Set<String> said = new LinkedHashSet<>();
        for (ChatAnswer a : replies) {
            if (a == null || a.name() == null || a.text() == null || a.text().isBlank()) continue;
            SpacePerson p = personNamed(in, a.name());
            if (p == null) continue;
            String key = p.name() + "|" + a.text().trim();
            if (!said.add(key)) continue;
            out.add(new ChatAnswer(p.name(), a.text().trim()));
            if (out.size() >= max) break;
        }
        return out;
    }

    static SpacePerson personNamed(List<SpacePerson> in, String name) {
        if (name == null) return null;
        String n = name.toLowerCase(Locale.ROOT).replaceAll("^@", "").trim();
        for (SpacePerson p : in) if (p.name().equalsIgnoreCase(n)) return p;
        for (SpacePerson p : in) if (p.name().toLowerCase(Locale.ROOT).contains(n) || n.contains(p.name().toLowerCase(Locale.ROOT))) return p;
        return null;
    }

    /** The chat call's input: the place and time, him, the people in the thread, what was said, and his message. */
    static String input(CultState c, String hero, String place, String time, double ageYears, List<SpacePerson> in, List<StoryCast.Card> cards,
                        String key, List<DtStoryChat> history, String text, List<SpacePerson> called, String lately) {
        return input(c, hero, place, time, ageYears, in, cards, key, history, text, called, lately, null, List.of());
    }

    /**
     * arrival: he has just come home and these are the reasons someone may remark (text is null then); asking: the people
     * his message asks to come along with him, each to answer yes or no.
     */
    static String input(CultState c, String hero, String place, String time, double ageYears, List<SpacePerson> in, List<StoryCast.Card> cards,
                        String key, List<DtStoryChat> history, String text, List<SpacePerson> called, String lately,
                        List<String> arrival, List<SpacePerson> asking) {
        return input(c, hero, place, time, ageYears, in, cards, key, history, text, called, lately, arrival, asking, null);
    }

    /** moveTo: he asks them to come and live at that place of his, not to come along now. */
    static String input(CultState c, String hero, String place, String time, double ageYears, List<SpacePerson> in, List<StoryCast.Card> cards,
                        String key, List<DtStoryChat> history, String text, List<SpacePerson> called, String lately,
                        List<String> arrival, List<SpacePerson> asking, String moveTo) {
        StringBuilder b = head(c, hero, place, time, ageYears, in, cards, key, history, lately);
        if (arrival != null) {
            b.append("\n# He has just come home\n").append(hero).append(" steps in")
                    .append(c.space() != null && !c.space().guestsOrEmpty().isEmpty() ? " with guests" : "").append(". What they may notice: ")
                    .append(String.join("; ", arrival)).append(".\n\n# Who answers\n")
                    .append("Only those who would remark on it, as they would (a welcome, a worried question, a complaint about the hour, ")
                    .append("a glance and nothing more); from what they know, never what they couldn't. Nobody at all is fine: then no replies.");
            return b.toString();
        }
        return message(b, hero, text, called, asking, moveTo);
    }

    /**
     * Something happens with no message from him (B, the player, 2 Dec): a guest he just let in, or someone whose ask he
     * turns away from. what: what happens now; who: who answers and how.
     */
    static String occasion(CultState c, String hero, String place, String time, double ageYears, List<SpacePerson> in, List<StoryCast.Card> cards,
                           String key, List<DtStoryChat> history, String lately, String what, String who) {
        StringBuilder b = head(c, hero, place, time, ageYears, in, cards, key, history, lately);
        b.append("\n# What happens now (no message from him)\n").append(what).append("\n\n# Who answers\n").append(who);
        return b.toString();
    }

    private static StringBuilder head(CultState c, String hero, String place, String time, double ageYears, List<SpacePerson> in,
                                      List<StoryCast.Card> cards, String key, List<DtStoryChat> history, String lately) {
        StringBuilder b = new StringBuilder();
        b.append("# Where and when\n").append(place).append(", ").append(time).append(".");
        if (key.startsWith("s:")) b.append(" He speaks by sound transmission to someone far away: only they hear him.");
        else if (key.startsWith("p:")) b.append(" A quiet talk aside: only the people in it hear it.");
        else b.append(" Everyone here can hear.");
        b.append("\n\n# ").append(hero).append(", the player's character\n")
                .append(CultivationRules.realmName(c.hero().realmNow(), c.hero().stageNow())).append(", age ")
                .append(Cultivation.ageText(ageYears)).append(".");
        String speech = speech(ageYears);
        if (speech != null) b.append(" ").append(speech);
        b.append("\n\n# The people in this talk (only they may answer)\n");
        for (SpacePerson p : in) {
            StoryCast.Card card = cards.stream().filter(x -> x.id != null && x.id.equals(p.cardId())).findFirst().orElse(null);
            b.append("- ").append(card == null ? p.name() : StoryCast.hereCard(card, cards, hero));
            if (p.role() != null && p.role().startsWith("his ")) b.append(" To him: ").append(p.role().split(" · ")[0]).append(".");
            if (p.doing() != null) b.append(" Right now: ").append(p.doing()).append(".");
            b.append("\n");
        }
        if (lately != null && !lately.isBlank()) b.append("\n# Lately in the story (for what they know; don't retell it)\n").append(lately).append("\n");
        List<DtStoryChat> mine = history.stream().filter(r -> r.getThread().equals(key)).toList();
        if (!mine.isEmpty()) {
            b.append("\n# What was said in this talk so far\n");
            for (DtStoryChat r : mine.subList(Math.max(0, mine.size() - HISTORY), mine.size())) {
                if (gameRow(r)) continue;
                b.append(r.getSpeaker()).append(": ").append(r.getContent()).append("\n");
            }
        }
        // B: what people here asked of him and he hasn't answered yet
        var open = openAsks(history).stream().filter(a -> personNamed(in, a.name()) != null).toList();
        if (!open.isEmpty()) {
            b.append("\n# Waiting for his answer\n");
            for (var a : open) b.append("- ").append(a.name()).append(": ").append(a.what()).append("\n");
        }
        return b;
    }

    private static String message(StringBuilder b, String hero, String text, List<SpacePerson> called, List<SpacePerson> asking, String moveTo) {
        b.append("\n# His message now\n").append(hero).append(": ").append(text).append("\n\n# Who answers\n");
        if (!asking.isEmpty() && moveTo != null) {
            b.append("He is asking ").append(String.join(", ", asking.stream().map(SpacePerson::name).toList()))
                    .append(" to leave where they live and come to live with him at ").append(moveTo).append(". Each of them answers, and ")
                    .append("in going says yes or no as they would decide in character: their ties to this place and the people in it, ")
                    .append("how they feel about him, their work, what the new place is to them. A move is a big thing; a yes may come with a ")
                    .append("condition. A parent may refuse to leave their own house.");
            return b.toString();
        }
        if (!asking.isEmpty()) {
            b.append("He is asking ").append(String.join(", ", asking.stream().map(SpacePerson::name).toList()))
                    .append(" to come along with him. Each of them answers, and in going says yes or no as they would decide in ")
                    .append("character: what they are doing now, how they feel about him, their duties, health and fears, where he is ")
                    .append("going and the hour. A yes may come with a condition (\"back before dark\"). A parent of a small child may ")
                    .append("insist on going, or not let him go at all.");
            return b.toString();
        }
        if (!called.isEmpty()) {
            b.append("He called on ").append(String.join(", ", called.stream().map(SpacePerson::name).toList()))
                    .append(": they answer, in that order. One other may add a line only if it truly fits.");
        } else {
            b.append("Whoever the moment fits: one, at most two. Someone asleep or away doesn't answer unless he calls on them.");
        }
        return b.toString();
    }

    /** The threads of this stay for the screen: the group first, then each private talk and transmission. */
    static ChatView view(List<DtStoryChat> stay, List<SpacePerson> here, List<StoryCast.Card> cards, String hero, CultState c, double ageYears) {
        return view(stay, here, cards, hero, c, ageYears, Map.of(), Map.of());
    }

    /** pictures, clips: the newest of each line, by its id. */
    static ChatView view(List<DtStoryChat> stay, List<SpacePerson> here, List<StoryCast.Card> cards, String hero, CultState c, double ageYears,
                         Map<Long, Long> pictures, Map<Long, Long> clips) {
        Set<Long> priv = inPrivate(stay);
        Map<String, List<DtStoryChat>> byThread = new LinkedHashMap<>();
        byThread.put(GROUP, new ArrayList<>());
        for (DtStoryChat r : stay) byThread.computeIfAbsent(r.getThread(), k -> new ArrayList<>()).add(r);
        List<ChatThreadView> threads = new ArrayList<>();
        for (var e : byThread.entrySet()) {
            List<SpacePerson> in = participants(e.getKey(), here, priv, cards);
            String kind = e.getKey().equals(GROUP) ? "group" : e.getKey().startsWith("s:") ? "far" : "private";
            String names = String.join(", ", in.stream().map(SpacePerson::name).toList());
            String title = kind.equals("group") ? "Everyone here" : kind.equals("far") ? "📡 " + names : "🔒 " + names;
            List<ChatLine> lines = new ArrayList<>();
            for (DtStoryChat r : e.getValue()) {
                if (recordRow(r)) continue;
                lines.add(new ChatLine(r.getId(), r.getSpeaker(), r.getCardId() == null && !GAME.equals(r.getSpeaker()), r.getContent(),
                        r.getMinute() == null ? null : Cultivation.clockText(r.getMinute()), r.getCardId(),
                        r.getId() == null ? null : pictures.get(r.getId()), r.getId() == null ? null : clips.get(r.getId())));
            }
            threads.add(new ChatThreadView(e.getKey(), title, kind, in.stream().map(SpacePerson::name).toList(),
                    in.stream().map(SpacePerson::cardId).toList(), lines));
        }
        List<ChatPerson> far = new ArrayList<>();
        if (transmissionTalisman(c) != null) {
            Set<Long> hereIds = new LinkedHashSet<>();
            for (SpacePerson p : here) if (p.cardId() != null) hereIds.add(p.cardId());
            for (StoryCast.Card k : cards) {
                if (k.id == null || hereIds.contains(k.id) || StoryCast.DEAD.equals(k.status) || Boolean.TRUE.equals(k.dismissed)) continue;
                if (!Boolean.TRUE.equals(k.nameKnown)) continue;
                far.add(new ChatPerson(k.id, StoryCast.display(k)));
            }
        }
        return new ChatView(threads, far, speech(ageYears));
    }

    /** The place old lines were said in before places were kept. */
    static final String EARLIER = "Earlier talks";

    /**
     * Every past stay's talks (the player, 2 Dec: each place keeps its talks forever, pictures and clips too): grouped by
     * the turn that saved them, newest first; place: only that place's (null for all). Game notes and counts stay out.
     */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatHistory history(List<DtStoryChat> kept, List<StoryCast.Card> cards,
            String hero, String place, Map<Long, Long> pictures, Map<Long, Long> clips) {
        Map<Integer, List<DtStoryChat>> byStay = new java.util.TreeMap<>(java.util.Comparator.reverseOrder());
        Set<String> places = new LinkedHashSet<>();
        for (DtStoryChat r : kept) {
            if (r.getKeptSeq() == null || recordRow(r)) continue;
            String at = r.getPlace() == null || r.getPlace().isBlank() ? EARLIER : r.getPlace();
            places.add(at);
            if (place != null && !place.equalsIgnoreCase(at)) continue;
            byStay.computeIfAbsent(r.getKeptSeq(), k -> new ArrayList<>()).add(r);
        }
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatStay> stays = new ArrayList<>();
        for (var e : byStay.entrySet()) {
            List<DtStoryChat> rows = e.getValue();
            Map<String, List<DtStoryChat>> byThread = new LinkedHashMap<>();
            for (DtStoryChat r : rows) byThread.computeIfAbsent(r.getThread(), k -> new ArrayList<>()).add(r);
            List<ChatThreadView> threads = new ArrayList<>();
            for (var t : byThread.entrySet()) {
                String key = t.getKey();
                String kind = key.equals(GROUP) ? "group" : key.startsWith("s:") ? "far" : "private";
                List<String> names = new ArrayList<>();
                List<Long> ids = new ArrayList<>();
                if (kind.equals("group")) {
                    for (DtStoryChat r : t.getValue()) {
                        if (r.getCardId() != null && !ids.contains(r.getCardId())) {
                            ids.add(r.getCardId());
                            names.add(r.getSpeaker());
                        }
                    }
                } else {
                    for (Long id : idsOf(key)) {
                        ids.add(id);
                        names.add(cards.stream().filter(k -> id.equals(k.id)).findFirst().map(StoryCast::display).orElse("someone"));
                    }
                }
                String title = kind.equals("group") ? "Everyone there" : (kind.equals("far") ? "📡 " : "🔒 ") + String.join(", ", names);
                List<ChatLine> lines = new ArrayList<>();
                for (DtStoryChat r : t.getValue()) {
                    lines.add(new ChatLine(r.getId(), r.getSpeaker(), r.getCardId() == null && !GAME.equals(r.getSpeaker()), r.getContent(),
                            r.getMinute() == null ? null : Cultivation.clockText(r.getMinute()), r.getCardId(),
                            pictures.get(r.getId()), clips.get(r.getId())));
                }
                threads.add(new ChatThreadView(key, title, kind, names, ids, lines));
            }
            DtStoryChat first = rows.get(0), last = rows.get(rows.size() - 1);
            String when = first.getDay() == null ? "" : StoryServiceImpl.dateOfDay(first.getDay())
                    + (last.getDay() != null && !last.getDay().equals(first.getDay()) ? " – " + StoryServiceImpl.dateOfDay(last.getDay()) : "");
            stays.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatStay(e.getKey(),
                    first.getPlace() == null || first.getPlace().isBlank() ? EARLIER : first.getPlace(), when, threads));
        }
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatHistory(List.copyOf(places), stays);
    }

    private static final java.util.regex.Pattern GIVES = java.util.regex.Pattern.compile(
            "(?i)\\b(give|gives|giving|gave|pay|pays|paying|paid|hand|hands|handed|offer|offers|take it|take this|here|toss|tosses|put|puts|sell|sells|buy|buys)\\b");

    /**
     * What changed hands in a chat exchange, as the story's effects, for the story's own money and item rules (the 1 Dec QA).
     * What leaves him counts only when his own message gives or pays it: someone's words can't take his money (a robbery is
     * the story's fight). Only money and things; nothing in a far talk (the caller).
     */
    static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> handed(
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed> handed, String text) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> out = new ArrayList<>();
        if (handed == null) return out;
        boolean gives = text != null && GIVES.matcher(text).find();
        for (var h : handed) {
            if (h == null || h.type() == null || h.direction() == null) continue;
            String type = h.type().trim().toLowerCase(java.util.Locale.ROOT);
            String dir = h.direction().trim().toLowerCase(java.util.Locale.ROOT);
            if (!type.equals("money") && !type.equals("item")) continue;
            if (!dir.equals("gain") && !dir.equals("lose")) continue;
            if (dir.equals("lose") && !gives) continue;
            if (type.equals("money") && h.coins() == null) continue;
            if (type.equals("item") && (h.what() == null || h.what().isBlank())) continue;
            // taken by threat, force or theft: at most what they carry (the player, 2 Dec)
            String source = dir.equals("gain") ? (Boolean.TRUE.equals(h.forced()) ? "loot" : "gift") : "trade";
            out.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect(type, source, h.from(),
                    h.what(), null, null, h.count() == null ? 1 : Math.max(1, h.count()), dir, null, h.coins(), null, null, null, "chat", null, null));
        }
        return out;
    }

    /**
     * His place with the guests who leave now gone from it (the 1 Dec QA: a visitor told to go stayed): only its guests, never
     * the people who live there. The same place when nobody left.
     */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space withoutLeaving(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space where,
            List<SpacePerson> in, List<String> leaving, List<String> lines) {
        if (where == null || leaving == null || leaving.isEmpty()) return where;
        List<Long> guests = new ArrayList<>(where.guestsOrEmpty());
        for (String name : leaving) {
            SpacePerson p = personNamed(in, name);
            if (p == null || p.cardId() == null || !guests.remove(p.cardId())) continue;
            lines.add(p.name() + " left");
        }
        if (guests.size() == where.guestsOrEmpty().size()) return where;
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space(where.name(), where.kind(), where.owner(), where.ownerCardId(),
                where.holding(), where.tier(), where.facilities(), where.rooms(), where.residentRoles(), where.residents(), List.copyOf(guests),
                where.inside(), where.visit(), where.enteredDay(), where.claimed(), where.aliases());
    }

    /** A chat's game rows (the 1 Dec QA): "⚙" lines the player sees of what the game counted, "⚙counted" its record. */
    static final String GAME = "⚙";
    static final String COUNTED = "⚙counted";

    /** Records of asks (B, the player, 2 Dec): someone asked something of him; he answered it; he ignored it. */
    static final String ASK = "⚙ask";
    static final String ANSWERED = "⚙answered";
    static final String IGNORED = "⚙ignored";

    static boolean gameRow(DtStoryChat r) {
        return r.getSpeaker() != null && r.getSpeaker().startsWith(GAME);
    }

    /** A record only the game reads (counts, asks): never shown, never part of the talk. */
    static boolean recordRow(DtStoryChat r) {
        return gameRow(r) && !GAME.equals(r.getSpeaker());
    }

    /**
     * What is still waiting on his answer in this stay, oldest first: each ask not yet answered or ignored, by the one who
     * asked (a later ask by the same person replaces the earlier).
     */
    static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk> openAsks(List<DtStoryChat> stay) {
        Map<String, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk> open = new LinkedHashMap<>();
        for (DtStoryChat r : stay) {
            if (r.getSpeaker() == null || r.getContent() == null) continue;
            String[] p = r.getContent().split("\\|", 2);
            String who = p[0].trim();
            String key = who.toLowerCase(Locale.ROOT);
            switch (r.getSpeaker()) {
                case ASK -> {
                    open.remove(key);
                    open.put(key, new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk(who, p.length > 1 ? p[1].trim() : ""));
                }
                case ANSWERED, IGNORED -> open.remove(key);
                default -> {
                }
            }
        }
        return new ArrayList<>(open.values());
    }

    /** The chat's updates of people, as the memory step's: only for people in the talk, by their card. */
    static List<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson> castUpdates(
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatPersonNow> people, List<SpacePerson> in) {
        List<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson> out = new ArrayList<>();
        if (people == null) return out;
        for (var u : people) {
            if (u == null || u.name() == null) continue;
            SpacePerson p = personNamed(in, u.name());
            if (p == null || p.cardId() == null) continue;
            List<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastKnow> learned = u.learned() == null ? null : u.learned().stream()
                    .filter(f -> f != null && !f.isBlank()).map(f -> new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastKnow(f.trim(), "saw or was told in his home")).toList();
            List<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastBond> bonds = u.bond() == null || u.bond().isBlank() ? null
                    : List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastBond(u.bondWith() == null || u.bondWith().isBlank() ? "him" : u.bondWith().trim(),
                    u.bond().trim(), u.bondWhy()));
            out.add(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson(String.valueOf(p.cardId()), null, null, null, null, null, null,
                    u.mood(), null, null, u.feeling(), null, null, Boolean.TRUE.equals(u.died()) ? true : null, learned, bonds, null, null, null,
                    u.want(), u.nature(), u.natureWhy()));
        }
        return out;
    }

    /** What a chat exchange counted: money in copper's worth (paid negative), things handed over, opponents fought. */
    record Counted(long copper, List<String> items, List<String> foes) {
        boolean isEmpty() {
            return copper == 0 && items.isEmpty() && foes.isEmpty();
        }
    }

    static long coinsValue(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins k) {
        if (k == null) return 0;
        long low = 100_000L;
        return n(k.copper()) + n(k.silver()) * 100 + n(k.gold()) * 10_000 + n(k.low()) * low + n(k.mid()) * low * 100
                + n(k.high()) * low * 10_000 + n(k.top()) * low * 1_000_000;
    }

    private static long n(Long v) {
        return v == null ? 0 : v;
    }

    /**
     * His /leave report with what the stay's chat already counted taken out (the 1 Dec QA: 15 copper paid in chat was paid
     * again when the memory step read the transcript): money equal to one hand-over or to all of them, things of the same
     * name, a fight with the same opponent. Anything new in the departure itself still counts.
     */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate notCountedTwice(long storyId, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate u, List<DtStoryChat> stay) {
        if (u == null || stay == null) return u;
        List<Counted> counted = new ArrayList<>();
        for (DtStoryChat r : stay) {
            if (!COUNTED.equals(r.getSpeaker())) continue;
            try {
                Counted k = com.cerouno.mythrift.games.ng.engine.GameDefs.read(r.getContent(), Counted.class);
                if (k != null) counted.add(k);
            } catch (RuntimeException ignored) {
                // an unreadable record counts nothing
            }
        }
        if (counted.isEmpty()) return u;
        long total = counted.stream().mapToLong(Counted::copper).sum();
        java.util.Set<String> items = new java.util.HashSet<>(), foes = new java.util.HashSet<>();
        for (Counted k : counted) {
            k.items().forEach(i -> items.add(i.toLowerCase(java.util.Locale.ROOT)));
            k.foes().forEach(f -> foes.add(f.toLowerCase(java.util.Locale.ROOT)));
        }
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins money = u.money();
        long said = coinsValue(money);
        boolean moneyTwice = said != 0 && (said == total || counted.stream().anyMatch(k -> k.copper() == said));
        if (moneyTwice) {
            org.slf4j.LoggerFactory.getLogger(CultivationChat.class).info("Story {}: /leave money {} not counted: the chat counted it", storyId, said);
            money = null;
        }
        boolean dropMoneyThings = moneyTwice;
        java.util.function.Predicate<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing> twice = t -> t != null && (dropMoneyThings && "money".equalsIgnoreCase(t.kind())
                || t.name() != null && items.contains(t.name().toLowerCase(java.util.Locale.ROOT)));
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing> gained = u.gained() == null ? null : u.gained().stream().filter(twice.negate()).toList();
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing> lost = u.lost() == null ? null : u.lost().stream().filter(twice.negate()).toList();
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fight fight = u.fight();
        if (fight != null && Boolean.TRUE.equals(fight.happened()) && fight.against() != null
                && fight.against().stream().anyMatch(a -> a != null && foes.contains(a.toLowerCase(java.util.Locale.ROOT)))) {
            org.slf4j.LoggerFactory.getLogger(CultivationChat.class).info("Story {}: /leave fight with {} not counted: the chat fought it", storyId, fight.against());
            fight = null;
        }
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate(u.clock(), u.cultivated(), u.practice(), u.study(), fight, u.learned(), gained, u.used(), lost, money,
                u.equipped(), u.people(), u.invited(), u.at(), u.effects());
    }

    /** A line as a scene to picture: where and when, the few lines before it in its talk, and the line itself. */
    static String scene(DtStoryChat line, List<DtStoryChat> stay, String place) {
        return scene(line, stay, place, null, 30);
    }

    /**
     * A line as a scene to picture, seen through the hero's eyes (the player, 30 Nov: Lin Yuzhu "looking down at his son"
     * came out as a man bowing to nobody, since the hero is never drawn): the speaker faces the viewer as they say it, the
     * line's gestures kept, the feeling on the face; a child hero sees them from a child's height.
     */
    static String scene(DtStoryChat line, List<DtStoryChat> stay, String place, String hero, double heroAge) {
        List<DtStoryChat> talk = stay.stream().filter(r -> !gameRow(r) && r.getThread().equals(line.getThread()) && r.getId() <= line.getId()).toList();
        String him = hero == null || hero.isBlank() ? "the player's character" : hero;
        StringBuilder b = new StringBuilder("In ").append(place == null ? "his home" : place)
                .append(line.getMinute() == null ? "" : ", " + Cultivation.clockText(line.getMinute()))
                .append(", people talk with ").append(him).append(".\n\nBefore it (context only, not to be pictured):\n");
        for (DtStoryChat r : talk.subList(Math.max(0, talk.size() - 5), Math.max(0, talk.size() - 1))) {
            b.append(r.getSpeaker()).append(": ").append(r.getContent()).append("\n");
        }
        boolean his = line.getCardId() == null;
        b.append("\nTHE ONE MOMENT TO PICTURE, this line: ").append(line.getSpeaker()).append(": ").append(line.getContent()).append("\n\n")
                .append("Framing: the camera stands where ").append(him).append(" stands, and ").append(him).append(" is not drawn; ")
                .append(his ? "the person he speaks to faces the camera, looking at the viewer, listening and reacting to what he said"
                        : line.getSpeaker() + " faces the camera, looking at the viewer as they say it, since they speak to " + him)
                .append(" (\"looking at viewer\", \"from front\"). Keep the gestures the line describes, and show its feeling on the face.");
        if (heroAge < 12) {
            b.append(" ").append(him).append(" is a small child, so the camera is low at a child's height: \"from below\", the adult looking down at the viewer.");
        }
        return b.toString();
    }

    /** What was said this stay, for his /leave: the narrator doesn't replay it, the memory step saves it to the cards. */
    static String transcript(List<DtStoryChat> stay, List<StoryCast.Card> cards, int maxLines) {
        if (stay.isEmpty()) return null;
        Map<String, List<DtStoryChat>> byThread = new LinkedHashMap<>();
        for (DtStoryChat r : stay) byThread.computeIfAbsent(r.getThread(), k -> new ArrayList<>()).add(r);
        StringBuilder b = new StringBuilder();
        for (var e : byThread.entrySet()) {
            String who;
            if (e.getKey().equals(GROUP)) who = "Said in front of everyone there";
            else {
                List<String> names = new ArrayList<>();
                for (Long id : idsOf(e.getKey())) {
                    cards.stream().filter(k -> id.equals(k.id)).findFirst().ifPresent(k -> names.add(StoryCast.display(k)));
                }
                who = (e.getKey().startsWith("s:") ? "By sound transmission with " : "Privately with ") + String.join(", ", names)
                        + " (only they heard it)";
            }
            b.append(who).append(":\n");
            List<DtStoryChat> lines = e.getValue();
            for (DtStoryChat r : lines.subList(Math.max(0, lines.size() - maxLines), lines.size())) {
                if (gameRow(r)) continue;
                b.append("  ").append(r.getSpeaker()).append(": ").append(r.getContent()).append("\n");
            }
        }
        // B: what he left unanswered, so the memory step keeps it on their cards
        List<String> ignored = new ArrayList<>();
        for (DtStoryChat r : stay) if (IGNORED.equals(r.getSpeaker()) && r.getContent() != null) ignored.add(r.getContent().replace("|", " asked: "));
        for (var a : openAsks(stay)) ignored.add(a.name() + " asked: " + a.what() + " (still unanswered as he left)");
        if (!ignored.isEmpty()) b.append("\nHe left these unanswered: ").append(String.join("; ", ignored)).append(".\n");
        return b.toString().trim();
    }
}
