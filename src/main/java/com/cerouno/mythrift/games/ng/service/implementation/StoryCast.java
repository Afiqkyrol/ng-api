package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastBond;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastKnow;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastNote;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastSpread;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastStranger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Story mode's NPC registry (docs/games/story/01-npc-registry.md): one card per person, owned by the code. Story 26 mixed
 * Lu Qingyin and Bai Wanqing into one unnamed woman, leaked "three layers in 25 days" from one to the other, and invented
 * levels, because a person was one free-text relationship line. Game mode's dt_character and "People in this scene" are
 * the model, without the game's numbers.
 *
 * This class holds the card, how each reader sees it, and how the memory step's and the director's answers change it.
 * Loading and saving stay in StoryServiceImpl.
 */
final class StoryCast {

    private static final Logger log = LoggerFactory.getLogger(StoryCast.class);

    static final String CAST = "cast";
    static final String DIRECTOR = "director";
    static final String INCIDENTAL = "incidental";
    static final String BACKGROUND = "background";
    static final String RECURRING = "recurring";
    static final String MAJOR = "major";
    static final String DEAD = "dead";
    /** Seen in this many scenes, a background card becomes recurring, as in game mode. */
    static final int RECURRING_AFTER_SCENES = 4;

    private StoryCast() {
    }

    // ----- The card -----

    /** Something a person knows about the player's character, and how they learned it. */
    public static final class Know {
        public String fact;
        public String how;

        public Know() {
        }

        Know(String fact, String how) {
            this.fact = fact;
            this.how = how;
        }
    }

    /** A change in who someone is, with the event behind it (the player, 2026-11-27): nothing about them changes for no reason. */
    public static final class Change {
        public Integer seq;
        public String what;
        public String why;

        public Change() {
        }

        Change(Integer seq, String what, String why) {
            this.seq = seq;
            this.what = what;
            this.why = why;
        }
    }

    /** A bond to another person: who, what it is, and why when it isn't natural ("sisters" has no why). */
    public static final class Bond {
        public String with;
        public String bond;
        public String why;

        public Bond() {
        }

        Bond(String with, String bond, String why) {
            this.with = with;
            this.bond = bond;
            this.why = why;
        }
    }

    /**
     * One person. name is the true name; label what the player's character calls them until they hear it. source: cast (the
     * world), director, or incidental (the memory step). secret and purpose never reach the narrator; an unheard name never
     * reaches anything the player reads.
     */
    public static final class Card {
        public Long id;
        public String name;
        public String label;
        public Boolean nameKnown;
        public String source;
        public String tier;
        public String role;
        public String level;
        public String levelAsOf;
        public Integer monthsPerLayer;
        public String pace;
        public String looks;
        public String personality;
        public String voice;
        /** Fixed once set (the player, 2026-11-23): the story can never change them. */
        public String sex;
        public String age;
        public String origin;
        /** What makes them feel alive; these grow and change with the story. */
        public List<String> habits = new ArrayList<>();
        public List<String> interests = new ArrayList<>();
        public List<String> likes = new ArrayList<>();
        public List<String> dislikes = new ArrayList<>();
        public String want;
        public String fear;
        public String secret;
        public String purpose;
        public String mood;
        public String callsPlayer;
        public String theory;
        public List<Know> knows = new ArrayList<>();
        public String feeling;
        public List<Bond> bonds = new ArrayList<>();
        /** What they fight with: arts, weapon skills or spells, with rank and mastery ("Mortal high whip art, Major"). */
        public List<String> arts = new ArrayList<>();
        public String seen;
        public String whereabouts;
        public String status;
        public String offscreen;
        public Integer scenes;
        public Integer lastSeq;
        /** The director has seen this card since it was made; a new incidental card is what calls the director. */
        public Boolean reviewed;
        /** The director has placed them in the plot, to come in when it fits; not met yet. */
        public Boolean planned;
        /** The relationship entry that shows this card to the player. */
        public String entryName;
        /** The player deleted their entry: the card stays true, but isn't shown again. */
        public Boolean dismissed;
        /** The story calls her exceptionally beautiful: she takes one of the player's beauty LoRAs (2026-11-26). */
        public Boolean beauty;
        /** The player's character's own family: drawn from their own tags, never a character LoRA (2026-11-26). */
        public Boolean family;
        /**
         * Cultivation Life wealth (the player, 2 Dec): their position tier (mortal: destitute … great; cultivator: lowly …
         * master), where in its range they sit (0–1), the share they carry, what they keep at home, the day it was last
         * grown, the role it was judged from (judged again when the role changes), and how often he took from them by force.
         */
        public String wealthTier;
        public Double wealthPct;
        public Double carryShare;
        public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money home;
        public Integer wealthDay;
        public String tierRole;
        public Integer extorted;
        /** What changed in who they are, each with its cause, newest last (2026-11-27). */
        public List<Change> changes = new ArrayList<>();
        /** When their off-screen beat was written, so an old one lapses. */
        public Integer awaySeq;

        boolean known() {
            return Boolean.TRUE.equals(nameKnown) && !blank(name);
        }

        boolean dead() {
            return DEAD.equals(status);
        }

        int sceneCount() {
            return scenes == null ? 0 : scenes;
        }

        boolean met() {
            return sceneCount() > 0;
        }
    }

    /**
     * One person the seeding call found in the world. monthsPerLayer is 0 when stuck or not stated. knownToHero: the
     * player's character already knows them by name when the story starts (Campus Days, 2026-11-26: his own parents were
     * marked as names not heard yet).
     */
    public record SeedPerson(String name, String role, String level, Integer monthsPerLayer, String pace, String looks,
                             String personality, String voice, String want, List<Bond> bonds, List<String> arts,
                             com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife life, Boolean knownToHero,
                             Boolean beauty, Boolean family, Boolean dead) {
        public SeedPerson(String name, String role, String level, Integer monthsPerLayer, String pace, String looks,
                          String personality, String voice, String want, List<Bond> bonds, List<String> arts,
                          com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife life, Boolean knownToHero,
                          Boolean beauty, Boolean family) {
            this(name, role, level, monthsPerLayer, pace, looks, personality, voice, want, bonds, arts, life, knownToHero, beauty, family, null);
        }

        public SeedPerson(String name, String role, String level, Integer monthsPerLayer, String pace, String looks,
                          String personality, String voice, String want, List<Bond> bonds, List<String> arts,
                          com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife life, Boolean knownToHero) {
            this(name, role, level, monthsPerLayer, pace, looks, personality, voice, want, bonds, arts, life, knownToHero, null, null);
        }

        public SeedPerson(String name, String role, String level, Integer monthsPerLayer, String pace, String looks,
                          String personality, String voice, String want, List<Bond> bonds, List<String> arts,
                          com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife life) {
            this(name, role, level, monthsPerLayer, pace, looks, personality, voice, want, bonds, arts, life, null, null, null);
        }

        public SeedPerson(String name, String role, String level, Integer monthsPerLayer, String pace, String looks,
                          String personality, String voice, String want, List<Bond> bonds, List<String> arts) {
            this(name, role, level, monthsPerLayer, pace, looks, personality, voice, want, bonds, arts, null, null, null, null);
        }
    }

    public record SeedReply(List<SeedPerson> people) {
    }

    private static final int MAX_LIFE_LIST = 6;

    /**
     * A life block onto a card (the player, 2026-11-23: "some card info can be updated through action in the novel, like
     * their interests, people they like or hate; some cannot be changed, like name and gender"). Sex, age and origin are set
     * once and never changed. Voice is set when missing, or by the seed and the director (nature), never by the memory step.
     * Habits, interests, likes and dislikes grow; a new like of something they disliked moves it across, and back.
     */
    static void applyLife(Card c, com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife l, boolean nature) {
        applyLife(c, l, nature, null);
    }

    /**
     * seq: the exchange, for the change log. From the memory step (not nature), a like or dislike that turns one they
     * already had around is a change, made only with the event behind it (the player, 2026-11-27); one newly revealed
     * needs none.
     */
    static void applyLife(Card c, com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife l, boolean nature, Integer seq) {
        if (c == null || l == null) return;
        if (!nature) l = withCausedTurns(c, l, seq);
        if (blank(c.sex) && !blank(l.sex())) c.sex = clean(l.sex());
        if (blank(c.age) && !blank(l.age())) c.age = clean(l.age());
        if (blank(c.origin) && !blank(l.origin())) c.origin = clean(l.origin());
        if (!blank(l.voice()) && (blank(c.voice) || nature)) c.voice = clean(l.voice());
        c.habits = grown(c.habits, l.habits(), null);
        c.interests = grown(c.interests, l.interests(), null);
        List<String> likes = c.likes == null ? new ArrayList<>() : new ArrayList<>(c.likes);
        List<String> dislikes = c.dislikes == null ? new ArrayList<>() : new ArrayList<>(c.dislikes);
        c.likes = grown(likes, l.likes(), dislikes);
        c.dislikes = grown(dislikes, l.dislikes(), c.likes);
    }

    private static final int MAX_CHANGES = 12;

    /** The life with any turned-around like or dislike kept only when it has a cause, and each kept one logged. */
    private static com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife withCausedTurns(Card c,
            com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife l, Integer seq) {
        String why = blank(l.why()) ? null : l.why().trim();
        List<String> likes = turned(c, l.likes(), c.dislikes, why, seq, "now likes", "disliked");
        List<String> dislikes = turned(c, l.dislikes(), c.likes, why, seq, "now dislikes", "liked");
        return new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife(l.sex(), l.age(), l.origin(), l.voice(), l.habits(),
                l.interests(), likes, dislikes, l.why());
    }

    private static List<String> turned(Card c, List<String> add, List<String> opposite, String why, Integer seq, String now, String was) {
        if (add == null) return null;
        List<String> out = new ArrayList<>();
        for (String a : add) {
            if (blank(a)) continue;
            String x = clean(a);
            boolean turns = opposite != null && opposite.stream().anyMatch(o -> o.equalsIgnoreCase(x) || StoryRecall.named(o, x) && StoryRecall.named(x, o));
            if (!turns) {
                out.add(a);
            } else if (why == null) {
                log.info("{}: \"{} {}\" not made: no event behind it", display(c), now, x);
            } else {
                out.add(a);
                logChange(c, seq, now + " " + x + " (" + was + " before)", why);
            }
        }
        return out;
    }

    static void logChange(Card c, Integer seq, String what, String why) {
        if (c.changes == null) c.changes = new ArrayList<>();
        c.changes.add(new Change(seq, cut(what, 200), cut(why, 200)));
        while (c.changes.size() > MAX_CHANGES) c.changes.remove(0);
    }

    private static String cut(String s, int max) {
        String t = s == null ? "" : s.trim();
        return t.length() <= max ? t : t.substring(0, max).trim();
    }

    /** A list with new entries added (the oldest go past six); each new entry leaves the opposite list. */
    private static List<String> grown(List<String> was, List<String> add, List<String> opposite) {
        List<String> out = was == null ? new ArrayList<>() : new ArrayList<>(was);
        if (add == null) return out;
        for (String a : add) {
            if (blank(a)) continue;
            String x = clean(a);
            if (opposite != null) opposite.removeIf(o -> o.equalsIgnoreCase(x) || StoryRecall.named(o, x) && StoryRecall.named(x, o));
            if (out.stream().noneMatch(o -> o.equalsIgnoreCase(x))) out.add(x);
        }
        while (out.size() > MAX_LIFE_LIST) out.remove(0);
        return out;
    }

    // ----- Seeding -----

    static Card fromSeed(SeedPerson p, String asOf) {
        Card c = new Card();
        c.name = clean(p.name());
        c.nameKnown = Boolean.TRUE.equals(p.knownToHero());
        c.beauty = Boolean.TRUE.equals(p.beauty()) ? Boolean.TRUE : null;
        c.family = Boolean.TRUE.equals(p.family()) ? Boolean.TRUE : null;
        c.source = CAST;
        c.tier = RECURRING;
        c.role = clean(p.role());
        String level = StoryServiceImpl.levelIn(p.level());
        c.level = level != null ? level : clean(p.level());
        c.levelAsOf = asOf;
        c.monthsPerLayer = p.monthsPerLayer() == null || p.monthsPerLayer() <= 0 ? null : p.monthsPerLayer();
        c.pace = clean(p.pace());
        c.looks = clean(p.looks());
        c.personality = clean(p.personality());
        c.voice = clean(p.voice());
        c.want = clean(p.want());
        if (p.bonds() != null) for (Bond b : p.bonds()) if (b != null && !blank(b.with) && !blank(b.bond)) c.bonds.add(b);
        if (p.arts() != null) for (String a : p.arts()) addArt(c, a);
        applyLife(c, p.life(), true);
        // Dead before the story began (the 1 Dec QA: "Late mother", age "deceased", yet made alive, and she came visiting)
        c.status = Boolean.TRUE.equals(p.dead()) || seemsDead(c.role, c.age) ? DEAD : "alive";
        c.scenes = 0;
        c.reviewed = true;
        return c;
    }

    private static final Pattern DEAD_AGE = Pattern.compile("(?i)^\\s*(deceased|dead|died\\b.*|passed away.*|long dead.*)\\s*$");
    private static final Pattern DEAD_ROLE = Pattern.compile("(?i)^\\s*(the\\s+)?(late|deceased)\\b(?!\\s*(-|golden|foundation|nascent|qi|spirit|void|body|"
            + "mahayana|tribulation|stage|middle|peak|early|realm|layer))");

    /**
     * Said to be dead in the card's own words: an age of "deceased" or "died …", or a role that starts "Late …" or
     * "Deceased …" (but "late Golden Core elder" is a stage, not a death). The safety net under the cast reader's dead.
     */
    static boolean seemsDead(String role, String age) {
        return age != null && DEAD_AGE.matcher(age).matches() || role != null && DEAD_ROLE.matcher(role).find();
    }

    /** "Woman with the silver hairpin (Unknown)" or "Han Ba (Gate Disciple)": the person part and the role part. */
    private static final Pattern ENTRY_NAME = Pattern.compile("^(.*?)\\s*\\(([^)]*)\\)\\s*$");
    private static final Pattern LEVEL_TAIL = Pattern.compile("(?i);\\s*[^;]*\\b(layer|foundation establishment|golden core|nascent soul|realm)\\b[^;]*$");

    /**
     * A relationship line from before cards, as a card: bound to a cast card of the same name, or an incidental one. The
     * level a line ends with stays only on an incidental card; a cast card keeps the world's (story 26's memory had Bai
     * Wanqing at the 3rd layer where the world says the 8th).
     */
    static void fromRelationship(List<Card> cards, String entryName, String line, int seq) {
        Matcher m = ENTRY_NAME.matcher(entryName == null ? "" : entryName.trim());
        String person = m.matches() ? m.group(1).trim() : entryName == null ? "" : entryName.trim();
        String role = m.matches() ? m.group(2).trim() : null;
        if (person.isEmpty()) return;
        String feeling = line == null ? null : LEVEL_TAIL.matcher(line.trim()).replaceAll("").trim();
        if (feeling != null && !feeling.isEmpty() && !feeling.endsWith(".")) feeling = feeling + ".";
        Card cast = find(cards, person);
        if (cast != null) {
            cast.nameKnown = cast.nameKnown != null && cast.nameKnown || properName(person);
            if (blank(cast.feeling)) cast.feeling = feeling;
            cast.entryName = entryName;
            cast.scenes = Math.max(1, cast.sceneCount());
            cast.lastSeq = seq;
            return;
        }
        Card c = new Card();
        boolean named = properName(person);
        c.name = named ? person : null;
        c.label = named ? null : person;
        c.nameKnown = named;
        c.source = INCIDENTAL;
        c.tier = BACKGROUND;
        boolean deceased = role != null && role.equalsIgnoreCase("deceased");
        c.role = role == null || role.equalsIgnoreCase("unknown") || deceased ? null : role;
        c.status = deceased ? DEAD : "alive";
        c.level = StoryServiceImpl.levelIn(line);
        c.feeling = feeling;
        c.entryName = entryName;
        c.scenes = 1;
        c.lastSeq = seq;
        c.reviewed = false;
        cards.add(c);
    }

    /** Every word capitalised ("Han Ba", "Liu"): a name, not a description ("Gaunt disciple", "Woman with the silver hairpin"). */
    static boolean properName(String s) {
        if (blank(s)) return false;
        for (String w : s.trim().split("\\s+")) if (w.isEmpty() || !Character.isUpperCase(w.charAt(0))) return false;
        return true;
    }

    // ----- Finding people -----

    /** A card by its true name or its label, ignoring case and any role in brackets. */
    static Card find(List<Card> cards, String who) {
        if (blank(who)) return null;
        String key = who.replaceAll("\\s*\\(.*\\)\\s*$", "").trim().toLowerCase(Locale.ROOT);
        for (Card c : cards) {
            if (c.name != null && c.name.trim().toLowerCase(Locale.ROOT).equals(key)) return c;
        }
        for (Card c : cards) {
            if (c.label != null && c.label.trim().toLowerCase(Locale.ROOT).equals(key)) return c;
        }
        return null;
    }

    static Card byId(List<Card> cards, String ref) {
        Long id = idOf(ref);
        if (id == null) return null;
        for (Card c : cards) if (id.equals(c.id)) return c;
        return null;
    }

    private static final Pattern DIGITS = Pattern.compile("(\\d+)");

    static Long idOf(String ref) {
        if (ref == null) return null;
        Matcher m = DIGITS.matcher(ref);
        return m.find() ? Long.parseLong(m.group(1)) : null;
    }

    /** What the player's character calls them: the name once heard, else the label. */
    static String display(Card c) {
        if (c.known()) return c.name;
        if (!blank(c.label)) return c.label;
        return c.name == null ? "someone" : c.name;
    }

    /** A card's text with its unheard name replaced by its label, so it can't slip to the narrator or the player. */
    static String hideName(Card c, String text) {
        // Only someone met or placed under a label: a name merely heard of stays ("Patriarch Wei")
        if (text == null || c.known() || blank(c.name) || blank(c.label)) return text;
        // One pass, the whole name first, then its parts that are a person's own name. Story 30 (2026-11-23): "Hall Master
        // Yan Kuo" hid every "Hall" and "Master" in the memory, and the label put in was scanned again, so "the Pill Hall"
        // became "the Pill Enforcement Hall guard (heavy aura)" and fed back into every prompt.
        List<String> parts = new ArrayList<>();
        parts.add("(?i:" + Pattern.quote(c.name.trim()) + ")");
        List<String> own = new ArrayList<>();
        for (String part : c.name.trim().split("\\s+")) if (!TITLE_WORDS.contains(part.toLowerCase(Locale.ROOT))) own.add(part);
        // The name without its title ("Yan Kuo") before its single parts, so it becomes one label, not two
        if (own.size() > 1) parts.add(Pattern.quote(String.join(" ", own)));
        for (String part : own) if (part.length() >= 3) parts.add(Pattern.quote(part));
        return Pattern.compile("\\b(?:" + String.join("|", parts) + ")\\b").matcher(text).replaceAll(Matcher.quoteReplacement(c.label));
    }

    static boolean isTitleWord(String word) {
        return word != null && TITLE_WORDS.contains(word.toLowerCase(Locale.ROOT));
    }

    /** Words of a title or rank, never a person's own name: hiding them would hide them everywhere ("Hall Master Yan Kuo"). */
    private static final Set<String> TITLE_WORDS = Set.of("hall", "master", "elder", "sect", "patriarch", "matriarch", "steward",
            "senior", "junior", "brother", "sister", "lord", "lady", "young", "old", "madam", "sir", "captain", "lieutenant",
            "sergeant", "commander", "general", "disciple", "guard", "clan", "pavilion", "peak", "head", "chief", "grand",
            "great", "uncle", "aunt", "granny", "grandpa", "grandma", "teacher", "deacon", "deputy", "vice", "inner", "outer",
            "core", "the", "of", "and", "prince", "princess", "king", "queen", "emperor", "empress", "duke", "marquis",
            "official", "magistrate", "minister", "abbot", "nun", "monk", "priest", "doctor", "physician", "alchemist",
            "enforcement", "pill", "valley", "mountain", "manor", "house", "family", "shop", "keeper", "boss", "fairy");

    /** Every unheard name among the cards hidden in a text meant for the narrator or the player. */
    static String hideNames(List<Card> cards, String text) {
        String out = text;
        for (Card c : cards) out = hideName(c, out);
        return out;
    }

    /**
     * Who is in the scene: the people the memory step listed for the last exchange (lastSeq at or after it), and anyone
     * named or labelled in the player's message. A name search alone misses "she" and "the woman".
     */
    static List<Card> present(List<Card> cards, int lastReplySeq, String input) {
        String said = input == null ? "" : input.toLowerCase(Locale.ROOT);
        List<Card> out = new ArrayList<>();
        for (Card c : cards) {
            if (c.dead()) continue;
            boolean here = c.lastSeq != null && c.lastSeq >= lastReplySeq;
            boolean named = (c.known() && said.contains(c.name.toLowerCase(Locale.ROOT)))
                    || (!blank(c.label) && said.contains(c.label.toLowerCase(Locale.ROOT)));
            if (here || named) out.add(c);
        }
        return out;
    }

    // ----- How each reader sees them -----

    /** The narrator's full card for someone in the scene: everything but the secret, and the name only once heard. */
    private static String listText(List<String> list) {
        return list == null || list.isEmpty() ? null : String.join(", ", list);
    }

    static String hereCard(Card c, List<Card> all, String avatar) {
        return hereCard(c, all, avatar, true);
    }

    /** hide: unheard names replaced by code; an AI-only story keeps them by the rule written beside the name instead. */
    static String hereCard(Card c, List<Card> all, String avatar, boolean hide) {
        StringBuilder out = new StringBuilder("- ").append(display(c));
        if (!c.known() && !blank(c.name)) out.append(" (").append(avatar).append(" hasn't heard their name; never write it)");
        part(out, "role", c.role);
        part(out, "level", c.level);
        part(out, "fights with", fightsWith(c));
        part(out, "sex", c.sex);
        part(out, "age", c.age);
        part(out, "from", c.origin);
        part(out, "looks", c.looks);
        part(out, "manner", c.personality);
        part(out, "voice", c.voice);
        part(out, "habits", listText(c.habits));
        part(out, "interests", listText(c.interests));
        part(out, "likes", listText(c.likes));
        part(out, "dislikes", listText(c.dislikes));
        part(out, "wants", c.want);
        part(out, "fears", c.fear);
        part(out, "here because", c.purpose);
        part(out, "right now", c.mood);
        part(out, "calls " + avatar, c.callsPlayer);
        part(out, "thinks " + avatar + " is", c.theory);
        part(out, "feels", c.feeling);
        part(out, "since " + avatar + " last saw them", c.offscreen);
        part(out, "lately changed", changesText(c));
        out.append("; knows about ").append(avatar).append(": ").append(c.knows.isEmpty() ? "nothing beyond what anyone could see" : knowsText(c));
        String bonds = bondsText(c, all);
        if (!bonds.isEmpty()) out.append("; bonds: ").append(bonds);
        return hide ? hideNames(all, out.toString()) : out.toString();
    }

    /**
     * What someone fights with when nobody has said: a default by their level, the same every time, so the narrator
     * doesn't invent a new art each fight. Marked "(by role)" so a fight that shows their real arts replaces it.
     */
    static String defaultArts(Card c) {
        Integer p = StorySpin.position(c.level);
        if (p == null) return null;
        if (p == 0) return "no arts; fights as a mortal (by role)";
        if (p <= 3) return "Mortal low or mid arts at Initial or Minor (by role)";
        if (p <= 6) return "Mortal high or Yellow low arts at Minor or Major (by role)";
        if (p <= 9) return "Yellow arts at Major, the best of them a Profound low art (by role)";
        if (p <= 12) return "Profound arts, the best of them an Earth low art (by role)";
        if (p <= 15) return "Earth arts, the best of them a Heaven low art (by role)";
        return "Heaven arts (by role)";
    }

    static String fightsWith(Card c) {
        if (c.arts != null && !c.arts.isEmpty()) return String.join("; ", c.arts);
        return defaultArts(c);
    }

    private static int realmOf(int position) {
        return position <= 9 ? 0 : (position - 10) / 3 + 1;
    }

    /** What a gap means, by the world's rule: one layer with skill, two with tricks or preparation, a whole realm never. */
    static String gapRule(int mine, int theirs, String avatar) {
        if (realmOf(theirs) > realmOf(mine) && theirs > mine) {
            return "a whole realm above " + avatar + ": no contest can be won; only escape, endurance, a hiding place or help";
        }
        if (realmOf(mine) > realmOf(theirs) && mine > theirs) return "a whole realm below " + avatar + ": no match for " + avatar + " at all";
        int gap = theirs - mine;
        String unit = theirs <= 9 ? "layer" : "stage";
        if (gap >= 2) return gap + " " + unit + "s above " + avatar + ": only a trick or preparation the story has set up can win; "
                + avatar + "'s strength, speed and grip simply lose (a hold breaks, a blow is shrugged off)";
        if (gap == 1) return "1 " + unit + " above " + avatar + ": skill can win it (a better art or higher mastery can beat them), "
                + "but each of their hits lands harder and they last longer";
        if (gap == 0) return "the same " + unit + " as " + avatar + ": arts, mastery and wits decide";
        if (gap == -1) return "1 " + unit + " below " + avatar + ": " + avatar + " has the edge, and their skill can still turn it";
        return (-gap) + " " + unit + "s below " + avatar + ": " + avatar + " wins any plain contest";
    }

    /**
     * Beside every message while anyone in the scene has a level: each side's level and what they fight with, and what
     * the gap means by the world's rule, whatever words the player uses. Story 30 (2026-11-23): "I seize Han Ba's wrist"
     * matched no fight word, and a 2nd layer held a 4th layer's arm "like cold iron". The player asked that arts count:
     * a 2nd layer with a top art can beat a 3rd layer with none, as one layer is crossed with skill.
     */
    static String powerHere(String avatar, String playerRank, List<String> playerArts, List<Card> here, List<Card> all) {
        return powerHere(avatar, playerRank, playerArts, here, all, null);
    }

    static String powerHere(String avatar, String playerRank, List<String> playerArts, List<Card> here, List<Card> all,
                            Concealment conceal) {
        Integer mine = StorySpin.position(playerRank);
        if (mine == null) return null;
        List<String> lines = new ArrayList<>();
        for (Card c : here) {
            Integer theirs = StorySpin.position(c.level);
            if (theirs == null) continue;
            String with = fightsWith(c);
            String senses = "";
            Integer seen = mine;
            if (conceal != null && conceal.worn()) {
                boolean fooled = theirs <= concealLimit(conceal.rank());
                senses = fooled
                        ? "; senses " + avatar + " only as " + shownLevel(conceal, playerRank) + " (the ring)"
                        : "; sees through " + avatar + "'s ring to his true level";
                if (fooled) seen = StorySpin.position(shownLevel(conceal, playerRank));
            }
            // What they make of him, so they act with sense (the player, 2026-11-23: people who knew he was higher still
            // attacked him, "they should have brain")
            if (seen != null && seen > theirs) senses += "; can tell " + avatar + " is stronger than them";
            else if (seen != null && theirs < mine) senses += "; takes " + avatar + " for no stronger than themselves";
            lines.add("- " + display(c) + ": " + c.level + ", " + gapRule(mine, theirs, avatar)
                    + (with == null ? "" : "; fights with " + with) + senses);
        }
        if (lines.isEmpty()) return null;
        List<String> own = new ArrayList<>();
        String body = null;
        if (playerArts != null) {
            for (String a : playerArts) {
                if (a == null) continue;
                String l = a.toLowerCase(Locale.ROOT);
                if (l.contains("cultivation method") || l.contains("breathing")) continue;
                if (l.contains("copper skin") || l.contains("iron bone") || l.contains("jade marrow")) {
                    body = l.contains("jade marrow") ? "Jade Marrow" : l.contains("iron bone") ? "Iron Bone" : "Copper Skin";
                    continue;
                }
                own.add(a);
            }
        }
        String head = "Power in this scene. Every contest here (a fight, a grapple, a chase, a test of strength or will) "
                + "follows the world's rules: one layer can be crossed with skill, two only with a trick or preparation the "
                + "story has set up, a whole realm never; a higher rank hits harder, and mastery closes part of a gap (an art "
                + "at Perfection is about equal to one a rank higher at Initial). People act with sense: anyone who can tell "
                + avatar + " is stronger, or has seen what he can do, does not attack, challenge or provoke him unless the story "
                + "gives them a real reason (cornered with no way out, ordered by someone they fear more, a trap, numbers, an ally "
                + "or a treasure the story has set up, or a rage the story has shown building); instead they back down, bargain, "
                + "flatter, stall, flee or send for someone stronger, each as their nature leads. Someone who misjudges him (fooled "
                + "by concealment, or never saw him) may still try, and learns.\n- " + avatar + ": " + playerRank.trim()
                + "; fights with " + (own.isEmpty() ? "no combat art, only their body and what they carry" : String.join("; ", own))
                + (body == null ? "" : "; body tempered to " + body + ": blows land on " + avatar + " as if " + avatar
                + " were one layer higher, so a hit from someone above hurts less, though " + avatar + "'s own blows and grip are unchanged");
        return hideNames(all, head + "\n" + String.join("\n", lines));
    }

    // ----- Concealment -----

    /**
     * A concealment treasure or art the player owns: its rank, whether it is worn ("(worn" on the item line), and the
     * layer it shows when the player chose one ("showing the 1st layer"). The player chose (2026-11-23): only worn, the
     * shown layer is theirs to set (one below the true one by default), and the rank limits who it stops.
     */
    record Concealment(String item, String rank, boolean worn, String shown) {
    }

    private static final Pattern CONCEAL_RANK = Pattern.compile("(?i)\\b(Mortal|Yellow|Profound|Earth|Heaven)\\b");
    private static final Pattern SHOWING = Pattern.compile("(?i)showing (?:the )?([^,)]+)");

    static Concealment concealment(List<String> items) {
        if (items == null) return null;
        Concealment best = null;
        for (String i : items) {
            if (i == null || !i.toLowerCase(Locale.ROOT).contains("conceal")) continue;
            Matcher r = CONCEAL_RANK.matcher(i);
            String rank = r.find() ? r.group(1).substring(0, 1).toUpperCase(Locale.ROOT) + r.group(1).substring(1).toLowerCase(Locale.ROOT) : "Yellow";
            boolean worn = i.toLowerCase(Locale.ROOT).contains("(worn");
            Matcher s = SHOWING.matcher(i);
            String shown = s.find() ? StoryServiceImpl.levelIn(s.group(1).trim()) : null;
            Concealment c = new Concealment(i, rank, worn, shown);
            if (best == null || (worn && !best.worn())) best = c;
        }
        return best;
    }

    /** The highest position a concealment of this rank hides from: Yellow up to the 9th layer, Profound up to late Foundation Establishment, Earth up to late Golden Core, Heaven from anyone. */
    static int concealLimit(String rank) {
        return switch (rank == null ? "" : rank.toLowerCase(Locale.ROOT)) {
            case "mortal" -> 3;
            case "yellow" -> 9;
            case "profound" -> 12;
            case "earth" -> 15;
            case "heaven" -> Integer.MAX_VALUE;
            default -> 9;
        };
    }

    private static String limitText(String rank) {
        return switch (rank == null ? "" : rank.toLowerCase(Locale.ROOT)) {
            case "mortal" -> "the 3rd layer of Qi Condensation";
            case "profound" -> "late Foundation Establishment";
            case "earth" -> "late Golden Core";
            case "heaven" -> "anyone at all";
            default -> "the 9th layer of Qi Condensation";
        };
    }

    /** The layer a worn concealment shows: the one the player set, else one below the true level (mortal at the 1st). */
    static String shownLevel(Concealment c, String trueRank) {
        if (c.shown() != null) return c.shown();
        Integer p = StorySpin.position(trueRank);
        if (p == null || p <= 1) return "mortal";
        if (p <= 9) return StoryServiceImpl.levelIn((p - 1) + (p - 1 == 1 ? "st" : p - 1 == 2 ? "nd" : p - 1 == 3 ? "rd" : "th") + " layer");
        return trueRank;
    }

    /** Beside every message while he owns a concealment: what it shows, who it stops, and that his true level decides contests. */
    static String concealNote(String avatar, String trueRank, Concealment c) {
        if (c == null || trueRank == null) return null;
        if (!c.worn()) {
            return avatar + " owns a " + c.rank() + " concealment (" + c.item() + ") but isn't wearing it: it hides nothing until the story "
                    + "shows him putting it on, and anyone two or more layers above senses his true layer as usual.";
        }
        String shown = shownLevel(c, trueRank);
        return avatar + " wears a " + c.rank() + " concealment: to anyone who senses cultivation, up to " + limitText(c.rank())
                + ", he seems to be at " + (shown.startsWith("mortal") ? "no layer at all, a mortal" : "the " + shown)
                + "; anyone above that sees through it to the " + trueRank.trim() + ". His true level, the " + trueRank.trim()
                + ", still decides every contest: the ring hides his layer, not his strength. Others learn his true strength only by "
                + "watching him fight (a blow harder than his shown layer could deal makes them wonder what he hides), by being told, or "
                + "through someone the ring doesn't stop. Growth others see by sensing stays hidden while it is worn.";
    }

    /** One short line for someone met who isn't here. */
    static String awayLine(Card c, List<Card> all) {
        StringBuilder out = new StringBuilder("- ").append(display(c));
        if (c.dead()) out.append(" (dead)");
        part(out, "role", c.role);
        part(out, "level", c.level);
        part(out, "feels", c.feeling);
        part(out, "where", c.whereabouts);
        return hideNames(all, out.toString());
    }

    /** For the memory step: every card with its id and true name, so it binds people instead of making them twice. */
    static String keeperLine(Card c) {
        StringBuilder out = new StringBuilder("- [").append(c.id).append("] ");
        out.append(blank(c.name) ? "(name not known)" : c.name);
        if (!blank(c.label)) out.append(", known as \"").append(c.label).append("\"");
        out.append(c.known() ? ", name heard" : ", name not heard yet");
        if (c.dead()) out.append(", dead");
        part(out, "role", c.role);
        part(out, "level", c.level);
        part(out, "looks", c.looks);
        part(out, "feels", c.feeling);
        if (!c.knows.isEmpty()) out.append("; knows: ").append(knowsText(c));
        return out.toString();
    }

    /** For the director: the whole card, secret and purpose included. */
    static String directorLine(Card c, List<Card> all) {
        StringBuilder out = new StringBuilder("- [").append(c.id).append("] ").append(blank(c.name) ? "(no name yet)" : c.name);
        if (!blank(c.label)) out.append(", known as \"").append(c.label).append("\"");
        out.append(" (").append(c.source).append(", ").append(c.tier == null ? BACKGROUND : c.tier)
                .append(c.met() ? ", met" : ", not met").append(c.known() ? ", name heard" : "").append(c.dead() ? ", dead" : "")
                .append(Boolean.FALSE.equals(c.reviewed) ? ", NEW: decide who they are" : "").append(")");
        part(out, "role", c.role);
        part(out, "level", c.level);
        part(out, "pace", c.pace);
        part(out, "looks", c.looks);
        part(out, "manner", c.personality);
        part(out, "wants", c.want);
        part(out, "fears", c.fear);
        part(out, "secret", c.secret);
        part(out, "purpose", c.purpose);
        part(out, "feels", c.feeling);
        part(out, "where", c.whereabouts);
        if (!c.knows.isEmpty()) out.append("; knows: ").append(knowsText(c));
        String bonds = bondsText(c, all);
        if (!bonds.isEmpty()) out.append("; bonds: ").append(bonds);
        return out.toString();
    }

    /** The NEW cards the director must place, one strangers entry each, or null when there are none. */
    static String toDecide(List<Card> cards) {
        List<String> out = new ArrayList<>();
        for (Card c : cards) {
            if (!Boolean.FALSE.equals(c.reviewed)) continue;
            out.add("[" + c.id + "] " + (blank(c.label) ? c.name : "\"" + c.label + "\"") + (blank(c.looks) ? "" : " (" + c.looks + ")"));
        }
        if (out.isEmpty()) return null;
        return "Cards to decide (one strangers entry each: is a card id, or \"new\", with why):\n- " + String.join("\n- ", out);
    }

    /** The player-side view, for the character's own mind: only what they have seen and been told. */
    static String characterLine(Card c, List<Card> all) {
        StringBuilder out = new StringBuilder("- ").append(display(c));
        if (c.dead()) out.append(" (dead)");
        part(out, "seen", c.seen);
        part(out, "feels", c.feeling);
        part(out, "calls them", c.callsPlayer);
        return hideNames(all, out.toString());
    }

    /** The relationship entry's name and line: what the player reads in the panel and can edit. */
    static String mirrorName(Card c) {
        return display(c);
    }

    static String mirrorLine(Card c, List<Card> all) {
        StringBuilder out = new StringBuilder(blank(c.feeling) ? "" : c.feeling.trim());
        if (c.dead() && !out.toString().toLowerCase(Locale.ROOT).contains("dead")) out.append(out.isEmpty() ? "" : " ").append("Dead.");
        if (!c.knows.isEmpty()) out.append(out.isEmpty() ? "" : " ").append("Knows: ").append(knowsText(c)).append(".");
        return hideNames(all, out.toString().trim());
    }

    /** A line the player edited, back into the card: the feeling, then "Knows: fact (how); fact (how)." */
    static void fromMirror(Card c, String line) {
        if (line == null) return;
        String text = line.trim();
        int at = text.toLowerCase(Locale.ROOT).indexOf("knows:");
        String feeling = (at < 0 ? text : text.substring(0, at)).trim();
        c.feeling = feeling.isEmpty() ? null : feeling;
        c.knows = new ArrayList<>();
        if (at < 0) return;
        String list = text.substring(at + "knows:".length()).trim();
        if (list.endsWith(".")) list = list.substring(0, list.length() - 1);
        for (String item : list.split(";")) {
            String s = item.trim();
            if (s.isEmpty()) continue;
            Matcher how = Pattern.compile("^(.*?)\\s*\\(([^()]*)\\)\\s*$").matcher(s);
            c.knows.add(how.matches() ? new Know(how.group(1).trim(), how.group(2).trim()) : new Know(s, null));
        }
    }

    private static String knowsText(Card c) {
        List<String> out = new ArrayList<>();
        for (Know k : c.knows) out.add(k.fact + (blank(k.how) ? "" : " (" + k.how + ")"));
        return String.join("; ", out);
    }

    private static String bondsText(Card c, List<Card> all) {
        List<String> out = new ArrayList<>();
        for (Bond b : c.bonds) {
            if (b == null || blank(b.with) || blank(b.bond)) continue;
            Card other = find(all, b.with);
            String who = other == null ? b.with : display(other);
            out.add(who + ": " + b.bond + (blank(b.why) ? "" : " (" + b.why + ")"));
        }
        return String.join(", ", out);
    }

    private static void part(StringBuilder out, String label, String value) {
        if (!blank(value)) out.append("; ").append(label).append(": ").append(value.trim());
    }

    // ----- The memory step's answer -----

    /**
     * Applies the memory step's people. Each must be bound to a card; someone with none gets an incidental card, which the
     * director reviews. A level the narrator gave a cast or director card is ignored: the card wins.
     */
    static void applyPeople(Long storyId, List<Card> cards, List<StoryCastPerson> people, int seq) {
        applyPeople(storyId, cards, people, seq, false);
    }

    /** Words that address someone without naming them ("Lady", "Young Master", "my Senior Brother"). */
    private static final Set<String> ADDRESS_WORDS = Set.of("lady", "miss", "missy", "madam", "madame", "ma'am", "maam", "sir",
            "master", "mistress", "mister", "young", "senior", "junior", "elder", "brother", "sister", "uncle", "auntie", "aunt",
            "granny", "grandma", "grandpa", "grandmother", "grandfather", "benefactor", "fairy", "boss", "lad", "lass", "girl",
            "boy", "little", "big", "old", "man", "woman", "kid", "hero", "immortal", "patriarch", "matriarch", "sect", "leader",
            "disciple", "lord", "princess", "prince", "my", "the", "dear", "honored", "honoured", "esteemed", "respected", "noble");

    /** A "name" that is only a way of addressing someone: every word a title word. "Brother Chen" is a name. */
    static boolean titleOnly(String name) {
        if (blank(name)) return false;
        String[] words = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ").trim().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) return false;
        for (String w : words) if (!ADDRESS_WORDS.contains(w)) return false;
        return true;
    }

    /**
     * noDirector: an AI-only story, where nobody else moves anyone's level, so the level the story shows is taken for
     * every card (the player, 2026-11-26: Lu Qingyin reached the 5th layer in story 58 and her card stayed at the 4th).
     */
    static void applyPeople(Long storyId, List<Card> cards, List<StoryCastPerson> people, int seq, boolean noDirector) {
        if (people == null) return;
        for (StoryCastPerson u : people) {
            if (u == null) continue;
            Card c = byId(cards, u.card());
            if (c == null) c = find(cards, u.name());
            if (c == null) c = find(cards, u.label());
            if (c == null) {
                if (blank(u.label()) && blank(u.name())) continue;
                c = new Card();
                boolean heard = Boolean.TRUE.equals(u.nameHeard()) && !blank(u.name()) && !titleOnly(u.name());
                c.name = heard ? clean(u.name()) : null;
                c.label = blank(u.label()) ? clean(u.name()) : clean(u.label());
                c.nameKnown = heard;
                c.source = INCIDENTAL;
                c.tier = BACKGROUND;
                c.role = clean(u.role());
                c.looks = clean(u.looks());
                String level = StoryServiceImpl.levelIn(u.level());
                c.level = level != null ? level : clean(u.level());
                c.status = "alive";
                c.scenes = 0;
                c.reviewed = false;
                cards.add(c);
                log.info("Story {}: new person \"{}\" for the director to place", storyId, display(c));
            }
            // A name heard: never a bare title ("Lady"), and a real one replaces a title the card took before (the 1 Dec QA:
            // her card stayed "Lady" after she said "I am called Mu Rong"); a card's real name stays
            if (Boolean.TRUE.equals(u.nameHeard()) && !blank(u.name()) && !titleOnly(u.name())) {
                if (blank(c.name)) c.name = clean(u.name());
                else if (titleOnly(c.name) && !clean(u.name()).equalsIgnoreCase(c.name)) {
                    log.info("Story {}: \"{}\" was a title, not a name: the card is now {}", storyId, c.name, clean(u.name()));
                    c.name = clean(u.name());
                }
                c.nameKnown = true;
            }
            if (blank(c.looks) && !blank(u.looks())) c.looks = clean(u.looks());
            // An AI-only story's memory step gives a newcomer's nature and what they want, as the director did elsewhere;
            // the nature is set once, the want follows the story
            if (blank(c.personality) && !blank(u.personality())) c.personality = clean(u.personality());
            // Who they are changes only for something big the story showed, and the change keeps its cause (2026-11-27)
            if (!blank(c.personality) && !blank(u.nature()) && !clean(u.nature()).equalsIgnoreCase(c.personality)) {
                if (blank(u.natureWhy())) {
                    log.info("Story {}: {}'s manner not changed to \"{}\": no event behind it", storyId, display(c), clean(u.nature()));
                } else {
                    logChange(c, seq, "manner was: " + c.personality, u.natureWhy());
                    log.info("Story {}: {}'s manner is now \"{}\" ({})", storyId, display(c), clean(u.nature()), u.natureWhy().trim());
                    c.personality = clean(u.nature());
                }
            }
            if (!blank(u.want())) c.want = clean(u.want());
            applyLife(c, u.life(), false, seq);
            // An AI-only story's off-screen beat has reached the scene once they are in it
            if (noDirector && c.awaySeq != null) {
                c.offscreen = null;
                c.awaySeq = null;
            }
            if (!blank(u.level())) {
                String level = StoryServiceImpl.levelIn(u.level());
                String said = level != null ? level : u.level().trim();
                if (blank(c.level)) {
                    c.level = said;
                } else if (noDirector && !said.equalsIgnoreCase(c.level)) {
                    log.info("Story {}: {} is now \"{}\" (was \"{}\")", storyId, display(c), said, c.level);
                    c.level = said;
                    c.levelAsOf = null;
                } else if (!said.equalsIgnoreCase(c.level) && !INCIDENTAL.equals(c.source)) {
                    log.info("Story {}: the story gave {} the level \"{}\"; the card keeps \"{}\"", storyId, display(c), said, c.level);
                }
            }
            if (!blank(u.mood())) c.mood = u.mood().trim();
            if (!blank(u.callsPlayer())) c.callsPlayer = u.callsPlayer().trim();
            if (!blank(u.theory())) c.theory = u.theory().trim();
            if (!blank(u.feeling())) c.feeling = u.feeling().trim();
            if (!blank(u.seen())) c.seen = u.seen().trim();
            if (!blank(u.whereabouts())) c.whereabouts = u.whereabouts().trim();
            if (Boolean.TRUE.equals(u.died())) c.status = DEAD;
            if (u.learned() != null) for (StoryCastKnow k : u.learned()) if (k != null) learnNew(storyId == null ? 0 : storyId, c, new Know(k.fact(), k.how()));
            if (u.bonds() != null) for (StoryCastBond b : u.bonds()) if (b != null) bond(c, new Bond(b.with(), b.bond(), b.why()));
            if (u.arts() != null) for (String a : u.arts()) addArt(c, a);
            if (c.lastSeq == null || c.lastSeq != seq) c.scenes = c.sceneCount() + 1;
            c.lastSeq = seq;
            c.planned = false;
            c.dismissed = false;
            if (BACKGROUND.equals(c.tier) && c.sceneCount() >= RECURRING_AFTER_SCENES) c.tier = RECURRING;
        }
    }

    /** The last two changes in who they are, with why, so the narrator plays them as they now are. */
    static String changesText(Card c) {
        if (c.changes == null || c.changes.isEmpty()) return null;
        List<String> out = new ArrayList<>();
        for (Change ch : c.changes.subList(Math.max(0, c.changes.size() - 2), c.changes.size())) {
            if (ch != null && !blank(ch.what)) out.add(ch.what + (blank(ch.why) ? "" : ", because " + ch.why));
        }
        return out.isEmpty() ? null : String.join("; ", out);
    }

    // ----- Off-screen life in an AI-only story (the player, 2026-11-27) -----

    /** At least this many messages (four exchanges) since they were last in the scene. */
    static final int AWAY_AFTER_SEQ = 8;
    /** An off-screen beat nobody brought in lapses after this many messages. */
    static final int AWAY_LASTS_SEQ = 20;
    private static final int AWAY_LISTED = 4;

    /** The people close to the player's character who have been away a while and have nothing pending. */
    static List<Card> awayCandidates(List<Card> cards, int seq) {
        return cards.stream()
                .filter(c -> !DEAD.equals(c.status) && !Boolean.TRUE.equals(c.dismissed) && !blank(c.feeling) && c.id != null)
                .filter(c -> c.lastSeq != null && seq - c.lastSeq >= AWAY_AFTER_SEQ)
                .filter(c -> blank(c.offscreen) || c.awaySeq == null || seq - c.awaySeq > AWAY_LASTS_SEQ)
                .sorted((a, b) -> Integer.compare(b.sceneCount(), a.sceneCount()))
                .limit(AWAY_LISTED).toList();
    }

    /** The memory step's list of who may do something off-screen, or null when nobody may. */
    static String awayList(List<Card> cards, int seq) {
        List<Card> away = awayCandidates(cards, seq);
        if (away.isEmpty()) return null;
        StringBuilder out = new StringBuilder();
        for (Card c : away) {
            out.append("\n- ").append(c.id).append(": ").append(display(c))
                    .append(blank(c.personality) ? "" : "; manner " + c.personality)
                    .append(blank(c.want) ? "" : "; wants " + c.want)
                    .append(c.likes == null || c.likes.isEmpty() ? "" : "; likes " + String.join(", ", c.likes))
                    .append("; feels ").append(c.feeling)
                    .append(blank(c.whereabouts) ? "" : "; last at " + c.whereabouts)
                    .append("; last with him ").append((seq - c.lastSeq) / 2).append(" exchanges ago");
        }
        return out.toString();
    }

    /** Takes the memory step's off-screen beats, only for someone it was offered, one each. */
    static void applyAway(Long storyId, List<Card> cards, List<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AwayBeat> away, int seq) {
        if (away == null || away.isEmpty()) return;
        List<Card> may = awayCandidates(cards, seq);
        for (var a : away) {
            if (a == null || blank(a.did())) continue;
            Card c = byId(may, a.card());
            if (c == null) continue;
            c.offscreen = cut(a.did(), 300);
            c.awaySeq = seq;
            log.info("Story {}: off-screen, {}: {}", storyId, display(c), c.offscreen);
        }
    }

    /** The narrator's note of what close people did away from the scene, or null when nothing is pending. */
    static String awayNote(List<Card> cards, int seq) {
        List<String> beats = new ArrayList<>();
        for (Card c : cards) {
            if (DEAD.equals(c.status) || blank(c.offscreen) || c.awaySeq == null || seq - c.awaySeq > AWAY_LASTS_SEQ) continue;
            beats.add(display(c) + ": " + c.offscreen);
        }
        if (beats.isEmpty()) return null;
        return "Away from the scene, " + String.join("; ", beats) + ". Bring one in only where it fits on its own (a message "
                + "arriving, a call, them turning up, something they mention), never into an intimate, tense or private moment, "
                + "and never more than one a reply; otherwise leave it for later.";
    }

    /** A "how" that is a guess, not seeing, hearing or being told (the 1 Dec QA: "She saw the aftermath and guessed the count"). */
    private static final java.util.regex.Pattern GUESSED = java.util.regex.Pattern.compile(
            "\\b(guess(ed|es|ing)?|assum(ed|es|ing)|inferr?(ed|s|ing)?|presum(ed|es|ing)|deduc(ed|es|ing)|suspect(ed|s|ing)?|figured|must have|probably|likely)\\b",
            java.util.regex.Pattern.CASE_INSENSITIVE);

    /** Something new the story says a person learned: never one they only guessed. */
    static boolean witnessed(Know k) {
        return k != null && (k.how == null || !GUESSED.matcher(k.how).find());
    }

    /** A new fact from the story for a person: kept only when seen, heard or told, never a guess. */
    static void learnNew(long storyId, Card c, Know k) {
        if (k == null || blank(k.fact)) return;
        if (!witnessed(k)) {
            log.info("Story {}: {} not told \"{}\": only guessed ({})", storyId, display(c), k.fact, k.how);
            return;
        }
        learn(c, k);
    }

    static void learn(Card c, Know k) {
        if (k == null || blank(k.fact)) return;
        for (Know have : c.knows) if (have.fact != null && have.fact.equalsIgnoreCase(k.fact.trim())) return;
        c.knows.add(new Know(k.fact.trim(), clean(k.how)));
    }

    /** An art they fight with, once: a second mention of the same art (by its words before the first bracket) updates it. */
    static void addArt(Card c, String art) {
        if (blank(art)) return;
        if (c.arts == null) c.arts = new ArrayList<>();
        String key = art.split("[(,]")[0].trim().toLowerCase(Locale.ROOT);
        c.arts.removeIf(a -> a != null && a.split("[(,]")[0].trim().toLowerCase(Locale.ROOT).equals(key));
        c.arts.add(art.trim());
    }

    static void bond(Card c, Bond b) {
        if (b == null || blank(b.with) || blank(b.bond)) return;
        c.bonds.removeIf(x -> x.with != null && x.with.equalsIgnoreCase(b.with.trim()));
        c.bonds.add(new Bond(b.with.trim(), b.bond.trim(), clean(b.why)));
    }

    // ----- The director's answer -----

    /**
     * Applies the director's strangers, spread knowledge and notes. A stranger bound to a card takes over the incidental
     * card the memory step made for them (their scenes, feeling and what they know), so one person stays one card.
     * Returns the cards to delete.
     */
    static List<Card> applyDirector(Long storyId, List<Card> cards, List<StoryCastStranger> strangers, List<StoryCastSpread> spread, List<StoryCastNote> notes) {
        List<Card> gone = new ArrayList<>();
        if (strangers != null) {
            for (StoryCastStranger s : strangers) {
                if (s == null || blank(s.label())) continue;
                Card met = find(cards, s.label());
                Card target = "new".equalsIgnoreCase(s.is() == null ? "" : s.is().trim()) ? null : byId(cards, s.is());
                if (target == null && !blank(s.name())) target = find(cards, s.name());
                // "New" with no name, for someone who plainly is an unmet cast member: a local play had the gate
                // disciple with the whip made a nameless new person beside Han Ba's own card
                if (target == null && blank(s.name())) {
                    target = lookalike(cards, met, s.label());
                    if (target != null) log.info("Story {}: \"{}\" was called new with no name; bound to {}, who matches", storyId, s.label(), target.name);
                }
                if (target != null && met != null && target != met) {
                    merge(met, target);
                    cards.remove(met);
                    gone.add(met);
                    log.info("Story {}: \"{}\" is {}: {}", storyId, s.label(), target.name, s.why());
                } else if (target == null) {
                    target = met;
                    if (target == null) {
                        target = new Card();
                        target.label = s.label().trim();
                        target.nameKnown = false;
                        target.status = "alive";
                        target.scenes = 0;
                        target.planned = true;
                        cards.add(target);
                    }
                    target.source = DIRECTOR;
                    if (blank(target.name) && !blank(s.name())) target.name = s.name().trim();
                    if (!blank(s.role())) target.role = s.role().trim();
                    if (!blank(s.level())) {
                        String level = StoryServiceImpl.levelIn(s.level());
                        target.level = level != null ? level : s.level().trim();
                    }
                    if (!blank(s.looks())) target.looks = s.looks().trim();
                    if (!blank(s.personality())) target.personality = s.personality().trim();
                    if (!blank(s.want())) target.want = s.want().trim();
                    if (s.arts() != null) for (String a : s.arts()) addArt(target, a);
                    applyLife(target, s.life(), true);
                    if (target.tier == null || BACKGROUND.equals(target.tier)) target.tier = RECURRING;
                    log.info("Story {}: \"{}\" is someone new, {}: {}", storyId, s.label(), target.name, s.why());
                } else if (!target.met()) {
                    // Placed ahead of meeting: they come in under this label
                    if (!target.known()) target.label = s.label().trim();
                    target.planned = true;
                    log.info("Story {}: {} will come in as \"{}\": {}", storyId, target.name, s.label(), s.why());
                }
                if (!blank(s.purpose())) target.purpose = s.purpose().trim();
                target.reviewed = true;
            }
        }
        if (spread != null) {
            for (StoryCastSpread k : spread) {
                if (k == null || blank(k.fact())) continue;
                Card to = byId(cards, k.to());
                if (to == null) to = find(cards, k.to());
                if (to == null) continue;
                if (!witnessed(new Know(k.fact(), k.how()))) {
                    log.info("Story {}: {} not told \"{}\": only guessed ({})", storyId, display(to), k.fact(), k.how());
                    continue;
                }
                learn(to, new Know(k.fact(), k.how()));
                log.info("Story {}: {} now knows \"{}\" ({})", storyId, display(to), k.fact(), k.how());
            }
        }
        if (notes != null) {
            for (StoryCastNote n : notes) {
                if (n == null) continue;
                Card c = byId(cards, n.card());
                if (c == null) c = find(cards, n.card());
                if (c == null) continue;
                if (!blank(n.purpose())) c.purpose = n.purpose().trim();
                if (!blank(n.offscreen())) c.offscreen = n.offscreen().trim();
                if (!blank(n.want())) c.want = n.want().trim();
                if (!blank(n.fear())) c.fear = n.fear().trim();
                if (!blank(n.secret())) c.secret = n.secret().trim();
                if (!blank(n.tier()) && tierRank(n.tier()) > tierRank(c.tier)) c.tier = n.tier().trim().toLowerCase(Locale.ROOT);
                if (!blank(n.level())) {
                    String level = StoryServiceImpl.levelIn(n.level());
                    String now = level != null ? level : n.level().trim();
                    if (!now.equalsIgnoreCase(c.level == null ? "" : c.level)) {
                        log.info("Story {}: the director moved {} from \"{}\" to \"{}\": {}", storyId, display(c), c.level, now, n.why());
                        c.level = now;
                    }
                }
                if (n.bonds() != null) for (StoryCastBond b : n.bonds()) if (b != null) bond(c, new Bond(b.with(), b.bond(), b.why()));
                if (n.arts() != null) for (String a : n.arts()) addArt(c, a);
                applyLife(c, n.life(), true);
            }
        }
        for (Card c : cards) c.reviewed = true;
        return gone;
    }

    private static final java.util.Set<String> COMMON_WORDS = java.util.Set.of("with", "from", "that", "this", "their", "they",
            "them", "have", "into", "about", "young", "woman", "girl", "outer", "inner", "disciple", "disciples", "sect", "face",
            "eyes", "hair", "black", "robe", "tall", "short", "years", "who", "whose", "very", "most", "every", "the", "and");

    private static java.util.Set<String> words(String... texts) {
        java.util.Set<String> out = new java.util.HashSet<>();
        for (String t : texts) {
            if (t == null) continue;
            for (String w : t.toLowerCase(Locale.ROOT).split("[^a-z]+")) if (w.length() >= 4 && !COMMON_WORDS.contains(w)) out.add(w);
        }
        return out;
    }

    /** The one unmet cast card that shares at least two telling words with how a stranger was seen, or null. */
    static Card lookalike(List<Card> cards, Card met, String label) {
        java.util.Set<String> seen = words(label, met == null ? null : met.label, met == null ? null : met.looks,
                met == null ? null : met.role, met == null ? null : met.seen);
        Card best = null;
        int bestScore = 1, second = 0;
        for (Card c : cards) {
            if (c == met || !CAST.equals(c.source) || c.met() || blank(c.name)) continue;
            java.util.Set<String> theirs = words(c.looks, c.role);
            int score = 0;
            for (String w : seen) if (theirs.contains(w)) score++;
            if (score > bestScore) {
                second = bestScore;
                bestScore = score;
                best = c;
            } else if (score > second) {
                second = score;
            }
        }
        return best != null && bestScore > second ? best : null;
    }

    /** The memory step's card for someone, folded into the card they turned out to be. */
    static void merge(Card from, Card into) {
        if (!into.known()) {
            into.label = blank(from.label) ? into.label : from.label;
            if (from.known() && !blank(from.name) && from.name.equalsIgnoreCase(into.name)) into.nameKnown = true;
        }
        if (!blank(from.feeling)) into.feeling = from.feeling;
        if (!blank(from.mood)) into.mood = from.mood;
        if (!blank(from.callsPlayer)) into.callsPlayer = from.callsPlayer;
        if (!blank(from.theory)) into.theory = from.theory;
        if (!blank(from.seen)) into.seen = from.seen;
        if (!blank(from.whereabouts)) into.whereabouts = from.whereabouts;
        for (Know k : from.knows) learn(into, k);
        for (Bond b : from.bonds) bond(into, b);
        for (String a : from.arts) addArt(into, a);
        into.scenes = into.sceneCount() + from.sceneCount();
        if (from.lastSeq != null && (into.lastSeq == null || from.lastSeq > into.lastSeq)) into.lastSeq = from.lastSeq;
        if (from.dead()) into.status = DEAD;
        if (!blank(from.entryName)) into.entryName = from.entryName;
        into.planned = false;
    }

    private static int tierRank(String tier) {
        String t = tier == null ? "" : tier.trim().toLowerCase(Locale.ROOT);
        return MAJOR.equals(t) ? 2 : RECURRING.equals(t) ? 1 : 0;
    }

    // ----- The calendar -----

    /**
     * Moves cultivators on at the pace their card gives, up to the 9th layer of Qi Condensation: the step to Foundation
     * Establishment is a bottleneck only the director takes them past. A mortal with a pace reaches the 1st layer the same
     * way. Returns whether any card changed.
     */
    static boolean grow(Long storyId, List<Card> cards, String today) {
        Integer now = StoryServiceImpl.dayNumber(today);
        if (now == null) return false;
        boolean changed = false;
        for (Card c : cards) {
            if (c.dead() || c.monthsPerLayer == null || c.monthsPerLayer <= 0) continue;
            Integer since = StoryServiceImpl.dayNumber(c.levelAsOf);
            if (since == null) {
                c.levelAsOf = today;
                changed = true;
                continue;
            }
            Integer layer = layerOf(c.level);
            if (layer == null) continue;
            int step = c.monthsPerLayer * 30;
            String was = c.level;
            while (now - since >= step && layer < 9) {
                layer++;
                since += step;
            }
            if (!was.equals(levelText(layer)) && layer > 0) {
                c.level = levelText(layer);
                c.levelAsOf = dateOf(since);
                log.info("Story {}: {} grew from \"{}\" to \"{}\" by {}", storyId, display(c), was, c.level, today);
                changed = true;
            }
        }
        return changed;
    }

    /** A Qi Condensation layer, 0 for a mortal, or null for anything else (a later realm, another genre's rank). */
    static Integer layerOf(String level) {
        if (blank(level)) return null;
        if (level.toLowerCase(Locale.ROOT).contains("mortal")) return 0;
        Matcher m = Pattern.compile("(?i)\\b(\\d+)(?:st|nd|rd|th)\\s+layer of Qi Condensation").matcher(level);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    private static String levelText(int layer) {
        if (layer <= 0) return "mortal";
        String suffix = layer == 1 ? "st" : layer == 2 ? "nd" : layer == 3 ? "rd" : "th";
        return layer + suffix + " layer of Qi Condensation";
    }

    /** A day count back as a date ("Day 3, Month 8, Year 1"): thirty-day months, twelve-month years. */
    static String dateOf(int n) {
        int year = (n - 1) / 360 + 1;
        int month = ((n - 1) % 360) / 30 + 1;
        int day = (n - 1) % 30 + 1;
        return "Day " + day + ", Month " + month + ", Year " + year;
    }

    // ----- Helpers -----

    static Map<String, String> levels(List<Card> cards) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Card c : cards) if (!blank(c.level)) out.put(display(c), c.level);
        return out;
    }

    private static String clean(String s) {
        return blank(s) ? null : s.trim();
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
