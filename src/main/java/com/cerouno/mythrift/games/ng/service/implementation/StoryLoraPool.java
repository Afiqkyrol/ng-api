package com.cerouno.mythrift.games.ng.service.implementation;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Character LoRAs that give a story's women a consistent face (the player, 2026-11-26). Each woman in a new game gets one
 * at random and keeps it; no two people in a story share one, nor two look-alikes. The story's exceptionally beautiful
 * woman gets one of the beauties the player picked. Read from resources/story/character-loras.json, which holds only
 * characters who are adults in their own series.
 */
@Component
public class StoryLoraPool {

    private static final Logger log = LoggerFactory.getLogger(StoryLoraPool.class);

    static final String FILE = "story/character-loras.json";

    /** One LoRA: looks are the permanent body tags the person takes, so the tags never fight the LoRA. */
    public record Entry(String name, String air, double weight, String trigger, String sex, String ageBand, String looks,
                        List<String> lookAlike, boolean beauty, boolean nonHuman) {
    }

    private final List<Entry> entries;
    private final Random random = new Random();

    public StoryLoraPool() {
        this(read());
    }

    StoryLoraPool(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public List<Entry> entries() {
        return entries;
    }

    public Entry named(String name) {
        if (name == null) return null;
        return entries.stream().filter(e -> e.name().equalsIgnoreCase(name.trim())).findFirst().orElse(null);
    }

    /** A LoRA for a new woman in a story, or null when none fits. used: the names already taken in this story. */
    public Entry pick(boolean beauty, boolean nonHumanOk, Collection<String> used) {
        return pick(entries, beauty, null, nonHumanOk, used, random);
    }

    /** The same, from her age band (thirties takes a "mature" LoRA, twenties a "young woman" one). */
    public Entry pick(boolean beauty, boolean thirties, boolean nonHumanOk, Collection<String> used) {
        return pick(entries, beauty, thirties, nonHumanOk, used, random);
    }

    static Entry pick(List<Entry> pool, boolean beauty, boolean nonHumanOk, Collection<String> used, Random random) {
        return pick(pool, beauty, null, nonHumanOk, used, random);
    }

    /** Whether a LoRA is one of the thirties faces (the player, 2026-11-27): the pool's "mature" band. */
    static boolean thirties(Entry e) {
        return e.ageBand() != null && e.ageBand().toLowerCase(Locale.ROOT).contains("mature");
    }

    /**
     * Women only. The beauty takes one of the beauties if any is free, else any; everyone else takes one that isn't a
     * beauty if any is free, so the beauties stay for the women the story calls beautiful, else any. Never one already
     * used, nor a look-alike of one used, nor one with animal parts unless the story allows them. Her age band comes
     * first (the player, 2026-11-27): a woman in her thirties takes a thirties face, one in her twenties a twenties face,
     * and only when her band has none free does she take one from the other. thirties null: any band.
     */
    static Entry pick(List<Entry> pool, boolean beauty, Boolean thirties, boolean nonHumanOk, Collection<String> used, Random random) {
        return pick(pool, beauty, thirties, nonHumanOk, used, random, null);
    }

    /** The same, keeping to the looks the story already gave her (her hair and eyes); null when no free face has her hair. */
    public Entry pick(boolean beauty, boolean thirties, boolean nonHumanOk, Collection<String> used, String said) {
        return pick(entries, beauty, thirties, nonHumanOk, used, random, said);
    }

    private static final List<List<String>> COLOURS = List.of(
            List.of("black", "raven", "ebony", "jet"),
            List.of("brown", "chestnut", "brunette", "hazel"),
            List.of("blonde", "blond", "golden", "gold", "yellow", "flaxen"),
            List.of("white", "silver", "snow"),
            List.of("grey", "gray", "ash"),
            List.of("red", "crimson", "scarlet", "auburn", "ginger", "copper"),
            List.of("pink", "rose"),
            List.of("purple", "violet", "lavender", "lilac", "amethyst"),
            List.of("blue", "azure", "sapphire", "navy"),
            List.of("green", "jade", "emerald"),
            List.of("aqua", "teal", "cyan", "turquoise"),
            List.of("orange", "amber"));

    /** The colours said for a part ("hair", "eyes"): each by its first name in COLOURS ("violet eyes" is purple). */
    static Set<String> colours(String text, String part) {
        Set<String> out = new HashSet<>();
        if (text == null || text.isBlank()) return out;
        String t = text.toLowerCase(Locale.ROOT);
        for (List<String> group : COLOURS) {
            for (String word : group) {
                if (Pattern.compile("\\b" + word + "(?:[- ](?:streaked|tipped|tinted|colou?red))?[- ]" + part + "\\b").matcher(t).find()) {
                    out.add(group.get(0));
                    break;
                }
            }
        }
        return out;
    }

    /**
     * Phase 6 (the player, 2 Dec): her face is the LoRA's, and its looks are her fixed looks from then on; the looks the
     * story already gave her come first, so a woman written with purple hair takes a purple-haired face, never a blonde
     * one. Her hair, when said, must match; her eyes, when said, are preferred. No free face with her hair: none, and she
     * keeps the looks the story gave her.
     */
    static Entry pick(List<Entry> pool, boolean beauty, Boolean thirties, boolean nonHumanOk, Collection<String> used, Random random, String said) {
        Set<String> hair = colours(said, "hair"), eyes = colours(said, "eyes");
        if (!hair.isEmpty()) pool = pool.stream().filter(e -> colours(e.looks(), "hair").stream().anyMatch(hair::contains)).toList();
        if (!eyes.isEmpty()) {
            List<Entry> both = pool.stream().filter(e -> colours(e.looks(), "eyes").stream().anyMatch(eyes::contains)).toList();
            if (!both.isEmpty() && pickFrom(both, beauty, thirties, nonHumanOk, used) != null) pool = both;
        }
        return choose(pool, beauty, thirties, nonHumanOk, used, random);
    }

    private static List<Entry> pickFrom(List<Entry> pool, boolean beauty, Boolean thirties, boolean nonHumanOk, Collection<String> used) {
        List<Entry> l = candidates(pool, beauty, thirties, nonHumanOk, used);
        return l.isEmpty() ? null : l;
    }

    private static Entry choose(List<Entry> pool, boolean beauty, Boolean thirties, boolean nonHumanOk, Collection<String> used, Random random) {
        List<Entry> from = candidates(pool, beauty, thirties, nonHumanOk, used);
        return from.isEmpty() ? null : from.get(random.nextInt(from.size()));
    }

    private static List<Entry> candidates(List<Entry> pool, boolean beauty, Boolean thirties, boolean nonHumanOk, Collection<String> used) {
        Set<String> taken = new HashSet<>();
        for (String u : used == null ? List.<String>of() : used) if (u != null) taken.add(u.trim().toLowerCase(Locale.ROOT));
        List<Entry> free = new ArrayList<>();
        for (Entry e : pool) {
            if (!"female".equalsIgnoreCase(e.sex())) continue;
            if (e.nonHuman() && !nonHumanOk) continue;
            if (taken.contains(e.name().toLowerCase(Locale.ROOT))) continue;
            boolean alike = e.lookAlike().stream().anyMatch(a -> taken.contains(a.toLowerCase(Locale.ROOT)))
                    || pool.stream().anyMatch(o -> taken.contains(o.name().toLowerCase(Locale.ROOT))
                    && o.lookAlike().stream().anyMatch(a -> a.equalsIgnoreCase(e.name())));
            if (!alike) free.add(e);
        }
        List<Entry> band = thirties == null ? free : free.stream().filter(e -> thirties(e) == thirties).toList();
        List<Entry> within = band.isEmpty() ? free : band;
        List<Entry> preferred = within.stream().filter(e -> e.beauty() == beauty).toList();
        return preferred.isEmpty() ? within : preferred;
    }

    private static final Pattern YEARS = Pattern.compile("(\\d{2,3})");
    private static final Pattern OLD_WORDS = Pattern.compile(
            "(?i)\\b(old woman|elderly|elder woman|grandmother|granny|aged|in her (fifties|sixties|seventies|eighties)|"
                    + "(fifty|sixty|seventy|eighty)[- ]something|crone|wrinkled)\\b");

    /**
     * Whether a person may take a LoRA face: an adult woman who doesn't read as old (the pool has only young and
     * mature women; an old woman keeps her own tags). A child never takes one.
     */
    static boolean takesFace(String sex, boolean adult, String age, String looks) {
        if (!adult || !"female".equalsIgnoreCase(sex == null ? "" : sex.trim())) return false;
        String text = (age == null ? "" : age) + " " + (looks == null ? "" : looks);
        if (OLD_WORDS.matcher(text).find()) return false;
        Matcher m = YEARS.matcher(age == null ? "" : age);
        // An immortal who "looks thirty" at three hundred keeps a face; only a stated look or plain age over fifty doesn't
        if (m.find() && !text.toLowerCase(Locale.ROOT).contains("looks")) {
            int years = Integer.parseInt(m.group(1));
            if (years >= 50 && years < 120) return false;
        }
        return true;
    }

    private static final Pattern THIRTIES_WORDS = Pattern.compile(
            "(?i)\\b(thirt(y|ies)|fort(y|ies)|mid-?thirties|middle[- ]aged|mature|mother of|in her (thirties|forties))\\b");
    private static final Pattern LOOKS_YEARS = Pattern.compile("(?i)looks?(?: like)?(?: about| around| roughly)?(?: in her)? (\\d{2})");

    /**
     * Whether a woman reads as thirties or older from her card's age (the player, 2026-11-27): a stated look wins
     * ("looks 32" at three hundred), else her plain age, else words like "thirties" or "middle-aged". Anything else,
     * or nothing, is twenties.
     */
    static boolean inThirties(String age) {
        String a = age == null ? "" : age;
        Matcher look = LOOKS_YEARS.matcher(a);
        if (look.find()) return Integer.parseInt(look.group(1)) >= 30;
        Matcher m = YEARS.matcher(a);
        if (m.find()) {
            int years = Integer.parseInt(m.group(1));
            if (years < 120) return years >= 30;
        }
        return THIRTIES_WORDS.matcher(a).find();
    }

    private static List<Entry> read() {
        try (InputStream in = StoryLoraPool.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                log.warn("Character LoRA pool {} not found: women keep tag-only faces", FILE);
                return List.of();
            }
            return parse(JsonMapper.builder().build().readTree(in));
        } catch (Exception e) {
            log.warn("Character LoRA pool {} unreadable: {}", FILE, e.getMessage());
            return List.of();
        }
    }

    static List<Entry> parse(JsonNode root) {
        List<Entry> out = new ArrayList<>();
        for (JsonNode n : root.path("loras")) {
            String name = n.path("name").asText("").trim();
            String air = n.path("air").asText("").trim();
            if (name.isEmpty() || !air.startsWith("urn:air:")) continue;
            List<String> alike = new ArrayList<>();
            for (JsonNode a : n.path("lookAlike")) if (!a.asText("").isBlank()) alike.add(a.asText().trim());
            out.add(new Entry(name, air, n.path("weight").asDouble(1.0), n.path("trigger").asText("").trim(),
                    n.path("sex").asText("").trim().toLowerCase(Locale.ROOT), n.path("ageBand").asText("").trim(),
                    n.path("looks").asText("").trim(), List.copyOf(alike), n.path("beauty").asBoolean(false),
                    n.path("nonHuman").asBoolean(false)));
        }
        return out;
    }
}
