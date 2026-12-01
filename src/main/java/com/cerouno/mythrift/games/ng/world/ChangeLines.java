package com.cerouno.mythrift.games.ng.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The narrator's own change lines (v2, phase 2): after the story it lists what the world did, one short line each, in the
 * blocks' words. The reader never sees them: {@link #hiding} cuts them out of the stream and {@link #split} out of the
 * saved text. They are the first of the two reads of a turn; the memory step is the second (build plan, step 4).
 */
public final class ChangeLines {

    private ChangeLines() {
    }

    public static final String MARK = "===CHANGES===";

    /** Added to the narrator's instructions in a v2 story. */
    public static final String INSTRUCTION = """


            ALWAYS END WITH THIS, for the game only (the reader never sees it): after the story, a new line with \
            ===CHANGES===, then one line for each lasting change this reply itself made to the world, in these forms only, \
            names as the story gives them; the single word none when nothing lasting changed. Never leave it out.
            give: <giver> -> <receiver> | <count> <thing>          (a gift, a reward, a sale's goods; he found something: world -> him)
            pay: <payer> -> <receiver> | <amount>                 (coins or spirit stones, as "15 copper", "2 silver", "3 low-grade spirit stones")
            use: <who> | <count> <thing>                          (swallowed, burned, used up)
            steal: <thief> <- <victim> | <count> <thing or amount>
            lend: <lender> -> <user> | <thing> | <whose it is and until when: "the Azure Mist Sect's, while he is a member", "until returned", "until Day 40", "while she allows">; for a place add "tier N" (0 bare shelter … 3 a core disciple's fine cave … 4 a spirit vein's heart)
            return: <user> -> <owner> | <thing>
            join: <who> | <group> | <rank>                        (a sect, clan, family, guild; also a rank risen to)
            leave: <who> | <group> | left or expelled
            name: <how the story called them before, e.g. the purple-haired woman> = <the name they said>   (whenever a name is said or learned for the first time; add "(false)" for a name that isn't their own)
            trait: <who> | <hair, eyes, face, build, scar, root …> | <what it is now> | <what changed it, if it changed>
            dies: <who> | <how>
            tells: <teller> -> <listener> | <what they now know>        (news, a secret, his deeds, a lie: what matters later; never small talk, never a name)
            promise: <who owes> -> <to whom> | <what> | <when or on what condition>
            moves: <who> | <place>
            note: <who or what> | <a lasting fact no other line fits>   (never a passing moment: being treated, resting, talking)
            Only what this reply showed happen, never what was only planned, feared or imagined; a rumour or a claim keeps \
            its kind: add "(rumour)" or "(claim)" at the end of its line. A sect's cave or room assigned to him is lent, not \
            given. Titles ("Lady", "Young Master") are never names. One change per line.""";

    /** A reply and its change lines, apart. */
    public record Split(String visible, List<Change> changes, List<String> raw, boolean marked) {
    }

    private static final Pattern TIER = Pattern.compile("(?i)\\btier\\s*(\\d)");
    private static final Pattern MARKER = Pattern.compile("(?m)^\\s*=+\\s*CHANGES\\s*=+\\s*$");

    /** The reply without its change lines, and the lines read as changes (unreadable ones kept raw only). */
    public static Split split(String reply) {
        if (reply == null) return new Split("", List.of(), List.of(), false);
        Matcher m = MARKER.matcher(reply);
        if (!m.find()) return new Split(reply, List.of(), List.of(), false);
        String visible = reply.substring(0, m.start()).stripTrailing();
        List<String> raw = new ArrayList<>();
        List<Change> changes = new ArrayList<>();
        for (String line : reply.substring(m.end()).split("\\R")) {
            String l = line.trim().replaceFirst("^[-•*]\\s*", "");
            if (l.isEmpty() || l.equalsIgnoreCase("none")) continue;
            raw.add(l);
            Change c = parse(l);
            if (c != null) changes.add(c);
            // "Black Lotus Cave (dweller, tier 3)": the place's tier, as its trait
            java.util.regex.Matcher tier = TIER.matcher(l);
            if (c != null && c.thing() != null && tier.find() && ("lend".equals(c.op()) || "give".equals(c.op()))) {
                Change t = ChangeForm.tierOf(c.thing(), Integer.parseInt(tier.group(1)));
                if (t != null) changes.add(t);
            }
        }
        return new Split(visible, changes, raw, true);
    }

    /**
     * Forwards the story as it streams and holds back the change lines: a line that may be the start of the marker waits
     * until it is whole; once the marker comes, nothing more is shown.
     */
    public static Consumer<String> hiding(Consumer<String> to) {
        return new Consumer<>() {
            private final StringBuilder all = new StringBuilder();
            private int shown = 0;
            private boolean done = false;

            @Override
            public void accept(String delta) {
                if (done || delta == null) return;
                all.append(delta);
                String text = all.toString();
                Matcher m = MARKER.matcher(text);
                int end;
                if (m.find()) {
                    end = m.start();
                    done = true;
                    while (end > shown && Character.isWhitespace(text.charAt(end - 1))) end--;
                } else {
                    int lineStart = text.lastIndexOf('\n') + 1;
                    end = text.substring(lineStart).trim().startsWith("=") ? lineStart : text.length();
                }
                if (end > shown) {
                    to.accept(text.substring(shown, end));
                    shown = end;
                }
            }
        };
    }

    // ----- Reading one line -----

    private static final Pattern KIND = Pattern.compile("(?i)\\s*\\((rumou?r|claim|lie|dream|imagined|promise)\\)\\s*$");

    /** One change line as a change, or null when it can't be read. */
    public static Change parse(String line) {
        String l = line.trim();
        String kind = null;
        Matcher k = KIND.matcher(l);
        if (k.find()) {
            String w = k.group(1).toLowerCase(Locale.ROOT);
            kind = w.startsWith("rumo") ? World.RUMOURED : w.equals("claim") || w.equals("lie") ? World.CLAIMED
                    : w.equals("promise") ? World.PROMISED : World.IMAGINED;
            l = l.substring(0, k.start()).trim();
        }
        int colon = l.indexOf(':');
        if (colon < 1) return null;
        String op = l.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        String[] parts = l.substring(colon + 1).split("\\|");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
        try {
            Change c = switch (op) {
                case "give", "gives" -> give(parts);
                case "pay", "pays" -> pay(parts);
                case "use", "uses", "used" -> use(parts);
                case "steal", "steals" -> steal(parts);
                case "lend", "lends" -> lend(parts);
                case "return", "returns" -> ret(parts);
                case "join", "joins", "rise", "rises" -> Change.of("join").who(parts[0]).group(at(parts, 1)).rank(at(parts, 2)).build();
                case "leave", "leaves" -> Change.of("leave").who(parts[0]).group(at(parts, 1)).how(left(at(parts, 2))).build();
                case "name" -> name(parts[0]);
                case "trait", "looks" -> Change.of("trait").who(parts[0]).trait(at(parts, 1), at(parts, 2)).cause(at(parts, 3)).build();
                case "dies", "die", "died" -> Change.of("die").who(parts[0]).cause(at(parts, 1)).build();
                case "tells", "tell", "told" -> tell(parts);
                case "promise", "promises" -> promise(parts);
                case "moves", "move", "at" -> Change.of("move").who(parts[0]).place(at(parts, 1)).build();
                case "note" -> Change.of("note").who(parts[0]).what(at(parts, 1)).build();
                default -> null;
            };
            if (c == null || kind == null) return c;
            return withKind(c, kind);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Change withKind(Change c, String kind) {
        return new Change(c.op(), kind, c.who(), c.from(), c.to(), c.thing(), c.thingKind(), c.count(), c.copper(), c.value(), c.group(),
                c.rank(), c.name(), c.claimed(), c.trait(), c.val(), c.cause(), c.whileMember(), c.untilDay(), c.untilReturned(),
                c.whileAllowed(), c.present(), c.about(), c.due(), c.when(), c.why(), c.how(), c.hours(), c.agreed(), c.place(), c.what(),
                c.grade(), c.sort());
    }

    private static String at(String[] parts, int i) {
        return i < parts.length && !parts[i].isBlank() ? parts[i] : null;
    }

    private static String left(String how) {
        if (how == null) return "left";
        return how.toLowerCase(Locale.ROOT).contains("expel") ? "expelled" : "left";
    }

    /** "A -> B" into A and B. */
    private static String[] arrow(String s) {
        String[] p = s.split("\\s*(?:->|→|=>)\\s*", 2);
        if (p.length < 2) throw new IllegalArgumentException("no arrow: " + s);
        return new String[]{p[0].trim(), p[1].trim()};
    }

    private static Change give(String[] parts) {
        String[] ab = arrow(parts[0]);
        Counted t = counted(at(parts, 1));
        if (t.copper() != null) return Change.of("give").from(ab[0]).to(ab[1]).copper(t.copper()).build();
        return Change.of("give").from(ab[0]).to(ab[1]).thing(t.thing()).count(t.count()).build();
    }

    private static Change pay(String[] parts) {
        String[] ab = arrow(parts[0]);
        Long copper = money(at(parts, 1));
        if (copper == null) return null;
        return Change.of("give").from(ab[0]).to(ab[1]).copper(copper).build();
    }

    private static Change use(String[] parts) {
        Counted t = counted(at(parts, 1));
        if (t.copper() != null) return Change.of("give").from(parts[0]).to(World.NOBODY).copper(t.copper()).build();
        return Change.of("give").from(parts[0]).to(World.NOBODY).thing(t.thing()).count(t.count()).build();
    }

    private static Change steal(String[] parts) {
        String[] p = parts[0].split("\\s*(?:<-|←)\\s*", 2);
        String thief, victim;
        if (p.length == 2) {
            thief = p[0].trim();
            victim = p[1].trim();
        } else {
            String[] ab = arrow(parts[0]);
            victim = ab[0];
            thief = ab[1];
        }
        Counted t = counted(at(parts, 1));
        if (t.copper() != null) return Change.of("steal").from(victim).to(thief).copper(t.copper()).build();
        return Change.of("steal").from(victim).to(thief).thing(t.thing()).count(t.count()).build();
    }

    private static final Pattern WHOSE = Pattern.compile("(?i)^(?:the\\s+)?(.+?)['’]s?\\b(?:\\s|,|$)");
    private static final Pattern UNTIL_DAY = Pattern.compile("(?i)until\\s+day\\s+(\\d+)");

    private static Change lend(String[] parts) {
        String[] ab = arrow(parts[0]);
        Change.Builder b = Change.of("lend").from(ab[0]).to(ab[1]).thing(placeName(at(parts, 1)));
        String terms = at(parts, 2);
        if (terms != null) {
            String t = terms.toLowerCase(Locale.ROOT);
            Matcher whose = WHOSE.matcher(terms.trim());
            String group = null;
            if (whose.find() && terms.contains("'")) group = whose.group(1).trim();
            if (group != null) b.group(group);
            Matcher d = UNTIL_DAY.matcher(terms);
            if (t.contains("member") && group != null) b.whileMember(group);
            else if (d.find()) b.untilDay(Integer.parseInt(d.group(1)));
            else if (t.contains("return") || t.contains("borrow") || t.contains("give it back")) b.untilReturned();
            else if (t.contains("allow") || t.contains("wish") || t.contains("permit")) b.whileAllowed();
        }
        return b.build();
    }

    private static Change ret(String[] parts) {
        String[] ab = arrow(parts[0]);
        return Change.of("return").from(ab[0]).to(ab[1]).thing(at(parts, 1)).build();
    }

    private static Change name(String part) {
        boolean claimed = part.toLowerCase(Locale.ROOT).contains("(false)");
        String p = part.replaceAll("(?i)\\(false\\)", "").trim();
        String[] ab = p.split("\\s*=\\s*", 2);
        if (ab.length < 2) return null;
        Change.Builder b = Change.of("name").who(ab[0].trim()).name(ab[1].trim());
        if (claimed) b.claimed(true);
        return b.build();
    }

    private static Change tell(String[] parts) {
        String[] ab = arrow(parts[0]);
        return Change.of("tell").who(ab[0]).to(ab[1]).about(at(parts, 1)).build();
    }

    private static Change promise(String[] parts) {
        String[] ab = arrow(parts[0]);
        Change.Builder b = Change.of("promise").from(ab[0]).to(ab[1]).when(at(parts, 2));
        Counted t = counted(at(parts, 1));
        if (t.copper() != null) b.copper(t.copper());
        else if (t.thing() != null && t.count() != null) b.thing(t.thing()).count(t.count());
        else b.what(at(parts, 1));
        return b.build();
    }

    private static final Pattern WRITERS_NOTE = Pattern.compile("(?i)\\s*\\(([^)]*\\b(tier|dweller|owner|tenant|guest|lent|rented|borrowed)\\b[^)]*)\\)\\s*$");

    /**
     * A lent place's name without what the writer added after it: a tier ("…, tier 3", story 76 kept the cave twice) or a
     * note in brackets on how it is held ("(dweller, tier 3)"); a name's own brackets stay ("Spirit-Gathering Cave (Third Peak)").
     */
    static String placeName(String s) {
        if (s == null) return null;
        String t = s.trim();
        String before;
        do {
            before = t;
            t = t.replaceAll("(?i)[\\s,;:\\-–—]*\\btier\\s*\\d\\s*$", "").trim();
            t = WRITERS_NOTE.matcher(t).replaceAll("").trim();
        } while (!t.equals(before));
        return t.isEmpty() ? s.trim() : t;
    }

    /** A thing with its count, or money. */
    public record Counted(String thing, Integer count, Long copper) {
    }

    private static final Pattern COUNT_FIRST = Pattern.compile("^(\\d+)\\s*(?:×|x|X|\\*)?\\s+(.+)$");
    private static final Pattern COUNT_LAST = Pattern.compile("^(.+?)\\s*(?:×|x|X|\\*)\\s*(\\d+)$");

    public static Counted counted(String s) {
        if (s == null || s.isBlank()) return new Counted(null, null, null);
        Long m = money(s);
        if (m != null) return new Counted(null, null, m);
        // a note in brackets after a name is the writer's, not the thing's ("Black Lotus Cave (dweller, tier 3)")
        // and so is a tier written after it ("Spirit-Gathering Cave (Third Peak), tier 3": story 76 kept the cave twice)
        String t = s.trim().replaceAll("(?i)[\\s,;:\\-–—]*\\btier\\s*\\d\\s*$", "").replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim();
        Matcher a = COUNT_FIRST.matcher(t);
        if (a.matches()) return new Counted(singular(a.group(2).trim()), Integer.parseInt(a.group(1)), null);
        Matcher b = COUNT_LAST.matcher(t);
        if (b.matches()) return new Counted(b.group(1).trim(), Integer.parseInt(b.group(2)), null);
        String bare = t.replaceFirst("(?i)^(a|an|one|the)\\s+", "");
        return new Counted(bare, t.matches("(?i)^(a|an|one)\\s+.*") ? 1 : null, null);
    }

    /** "Qi Gathering Pills" → "Qi Gathering Pill", so a stack keeps one name. */
    static String singular(String s) {
        if (s.matches("(?i).*(pills|talismans|stones|herbs|manuals|scrolls|cores|fruits|tokens|swords|daggers|robes|bones|hides)$")) {
            return s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static final Pattern COIN = Pattern.compile("(?i)(\\d[\\d,]*)\\s*(copper|silver|gold|low[- ]grade(?:\\s+spirit)?\\s+stones?|spirit\\s+stones?|low\\s+stones?|taels?\\s+of\\s+silver|silver\\s+taels?|taels?)");

    /** Coins as the story writes them, in copper; null when it isn't money. */
    public static Long money(String s) {
        if (s == null) return null;
        Matcher m = COIN.matcher(s);
        long total = 0;
        boolean any = false;
        while (m.find()) {
            long n = Long.parseLong(m.group(1).replace(",", ""));
            String coin = m.group(2).toLowerCase(Locale.ROOT);
            long per = coin.startsWith("copper") ? 1 : coin.startsWith("gold") ? Money.GOLD
                    : coin.contains("stone") ? Money.LOW_STONE : Money.SILVER;
            total += n * per;
            any = true;
        }
        if (!any) return null;
        String rest = COIN.matcher(s).replaceAll("").replaceAll("(?i)\\b(and|of|coins?|in|,)\\b", "").replaceAll("[,\\s]+", "");
        return rest.isEmpty() ? total : null;
    }
}
