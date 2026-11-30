package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CastCard;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetChoice;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetRelationship;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryDraft;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.StoryPresets;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.CastMember;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Preset;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Relationship;
import com.cerouno.mythrift.games.ng.entity.DtStoryPreset;
import com.cerouno.mythrift.games.ng.repository.DtStoryPresetRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every ready-made story: the built-in ones (StoryPresets) and the player's own from the story writer, which are keyed
 * "custom-{id}". A story is played the same way whichever kind it is.
 */
@Component
public class StoryPresetStore {

    public static final String CUSTOM_PREFIX = "custom-";

    private final DtStoryPresetRepository presets;
    /** Read every turn, so kept in memory; cleared when the player saves or deletes one. */
    private final Map<Long, Optional<Preset>> cache = new ConcurrentHashMap<>();

    public StoryPresetStore(DtStoryPresetRepository presets) {
        this.presets = presets;
    }

    /** A built-in or custom story by key; a deleted custom one is still found, so plays of it keep working. */
    public Optional<Preset> find(String key) {
        if (key == null) return Optional.empty();
        Optional<Preset> builtIn = StoryPresets.find(key);
        if (builtIn.isPresent()) return builtIn;
        Long id = customId(key);
        if (id == null) return Optional.empty();
        return cache.computeIfAbsent(id, i -> presets.findById(i).map(p -> toPreset(i, draftOf(p))));
    }

    /**
     * What a custom story's content says beyond the story itself, all data, not code: aiOnly, run by the AI and the database
     * with no code game rules (docs/games/story/05-ai-only.md); model, the model its games start on; generate, the brief for
     * a world generated new for every game; choices, what the player picks on the new game screen (Her Only Disciple's five
     * skills); choiceHeading, the heading the chosen text is kept under in the story's world (a gift, or The Immortal Beyond
     * Nine's summoners). Built-in stories have none of these.
     */
    /** loraNonHuman: the story's women may get a character LoRA that comes with animal ears or a tail (Jane Doe). */
    public record Extras(boolean aiOnly, String model, String generate, List<PresetChoice> choices, boolean thirdPerson,
                         String choiceHeading, List<PictureLora> pictureLoras, Hero hero, boolean loraNonHuman,
                         Map<String, Object> cultivation) {
        public static final String GIFT = "THE HERO'S GIFT";
        public static final Extras NONE = new Extras(false, null, null, List.of(), false, GIFT, List.of(), null, false, null);

        public Extras(boolean aiOnly, String model, String generate, List<PresetChoice> choices, boolean thirdPerson,
                      String choiceHeading, List<PictureLora> pictureLoras, Hero hero, boolean loraNonHuman) {
            this(aiOnly, model, generate, choices, thirdPerson, choiceHeading, pictureLoras, hero, loraNonHuman, null);
        }

        /** The player picks the root at New Play (phase 4): the start sheet's root is "pick". */
        @SuppressWarnings("unchecked")
        public boolean rootPicker() {
            if (cultivation == null || !(cultivation.get("start") instanceof Map<?, ?> st)) return false;
            return "pick".equalsIgnoreCase(String.valueOf(((Map<String, Object>) st).get("root")));
        }

        /** Its System (milestones and the Life Simulator) is on (phase 4). */
        public boolean system() {
            return cultivation != null && Boolean.TRUE.equals(cultivation.get("system"));
        }

        /** A Cultivation Life story (docs/games/cultivation/01-design.md): the code keeps the stats, from its start sheet. */
        public boolean cultivates() {
            return cultivation != null;
        }

        public Extras(boolean aiOnly, String model, String generate, List<PresetChoice> choices, boolean thirdPerson,
                      String choiceHeading, List<PictureLora> pictureLoras, Hero hero) {
            this(aiOnly, model, generate, choices, thirdPerson, choiceHeading, pictureLoras, hero, false);
        }

        public Extras(boolean aiOnly, String model, String generate, List<PresetChoice> choices, boolean thirdPerson, String choiceHeading) {
            this(aiOnly, model, generate, choices, thirdPerson, choiceHeading, List.of(), null);
        }

        public Extras(boolean aiOnly, String model, String generate, List<PresetChoice> choices, boolean thirdPerson,
                      String choiceHeading, List<PictureLora> pictureLoras) {
            this(aiOnly, model, generate, choices, thirdPerson, choiceHeading, pictureLoras, null);
        }

        public boolean generates() {
            return generate != null && !generate.isBlank();
        }
    }

    /**
     * A LoRA every picture of the story is drawn with (the player, 2026-11-25: Tang Dynasty Hanfu for the xianxia stories):
     * air is Civitai's id for it, weight its strength, trigger the words added where someone is dressed. sex, when set,
     * is who it is for ("female": the Tang Hanfu LoRA dressed Elder Yan in a woman's chest-high skirt, earrings and
     * hairpin, 2026-11-26); everyone else is drawn without it, with otherTrigger as their clothes words instead.
     */
    /**
     * A story whose hero is fixed (Campus Days, 2026-11-26: Afiq bin Hamzah): every game starts as him, with this name and
     * sex, and the player's avatar and its details are never used; the story's own text describes him.
     */
    public record Hero(String name, String sex) {
    }

    public record PictureLora(String air, double weight, String trigger, String sex, String otherTrigger) {
        public PictureLora(String air, double weight, String trigger) {
            this(air, weight, trigger, null, null);
        }

        /** Whether this LoRA draws a person of that sex (null: nobody in particular, as in a picture of a place). */
        public boolean fits(String personSex) {
            return sex == null || sex.equalsIgnoreCase(personSex == null ? "" : personSex.trim());
        }
    }

    private final Map<Long, Extras> extras = new ConcurrentHashMap<>();

    public Extras extras(String key) {
        Long id = customId(key);
        if (id == null) return Extras.NONE;
        return extras.computeIfAbsent(id, i -> presets.findById(i).map(p -> extrasOf(p.getContent())).orElse(Extras.NONE));
    }

    static Extras extrasOf(String content) {
        try {
            tools.jackson.databind.JsonNode n = GameDefs.read(content, tools.jackson.databind.JsonNode.class);
            String model = n.path("model").asText("").trim();
            String generate = n.path("generate").asText("").trim();
            List<PresetChoice> choices = new ArrayList<>();
            for (tools.jackson.databind.JsonNode c : n.path("choices")) {
                String title = c.path("title").asText("").trim();
                if (title.isEmpty()) continue;
                choices.add(new PresetChoice(title, c.path("description").asText("").trim(), c.path("text").asText("").trim(),
                        c.path("cultivation").isObject() ? GameDefs.read(c.path("cultivation").toString(), Map.class) : null));
            }
            String heading = n.path("choiceHeading").asText("").trim();
            List<PictureLora> loras = new ArrayList<>();
            for (tools.jackson.databind.JsonNode l : n.path("pictureLoras")) {
                String air = l.path("air").asText("").trim();
                double weight = l.path("weight").asDouble(0);
                String sex = l.path("sex").asText("").trim();
                String other = l.path("otherTrigger").asText("").trim();
                if (air.startsWith("urn:air:") && weight > 0 && weight <= 2) loras.add(new PictureLora(air, weight,
                        l.path("trigger").asText("").trim(), sex.isEmpty() ? null : sex, other.isEmpty() ? null : other));
            }
            String heroName = n.path("hero").path("name").asText("").trim();
            String heroSex = n.path("hero").path("sex").asText("").trim().toLowerCase(java.util.Locale.ROOT);
            Hero hero = heroName.isEmpty() ? null
                    : new Hero(heroName, heroSex.equals("male") || heroSex.equals("female") ? heroSex : "");
            return new Extras(n.path("aiOnly").asBoolean(false), model.isEmpty() ? null : model, generate.isEmpty() ? null : generate,
                    List.copyOf(choices), "third".equalsIgnoreCase(n.path("narration").asText("").trim()),
                    heading.isEmpty() ? Extras.GIFT : heading, List.copyOf(loras), hero, n.path("loraNonHuman").asBoolean(false),
                    n.path("cultivation").isObject() ? GameDefs.read(n.path("cultivation").toString(), Map.class) : null);
        } catch (RuntimeException e) {
            return Extras.NONE;
        }
    }

    public boolean aiOnly(String key) {
        return extras(key).aiOnly();
    }

    public String model(String key) {
        return extras(key).model();
    }

    /** What the story list shows: the built-in stories, then the player's own, oldest first. */
    public record Listed(Preset preset, boolean custom) {
    }

    public List<Listed> listed() {
        List<Listed> out = new ArrayList<>();
        for (Preset p : StoryPresets.all()) out.add(new Listed(p, false));
        for (DtStoryPreset p : presets.findByDeletedFalseOrderByIdAsc()) out.add(new Listed(toPreset(p.getId(), draftOf(p)), true));
        return out;
    }

    public void evict(Long id) {
        cache.remove(id);
        extras.remove(id);
    }

    public static String keyOf(Long id) {
        return CUSTOM_PREFIX + id;
    }

    /** The id in "custom-{id}", or null for any other key. */
    public static Long customId(String key) {
        String k = key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
        if (!k.startsWith(CUSTOM_PREFIX)) return null;
        try {
            return Long.parseLong(k.substring(CUSTOM_PREFIX.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static StoryDraft draftOf(DtStoryPreset p) {
        StoryDraft d = GameDefs.read(p.getContent(), StoryDraft.class);
        return new StoryDraft(p.getId(), p.getIdea(), d.answers(), d.title(), d.description(), d.scenario(), d.characters(), d.creatorPrompt(),
                d.prologue(), d.goal(), d.relationships(), d.motives(), d.secrets(), d.guildBoard(), d.rankLabel());
    }

    static Preset toPreset(Long id, StoryDraft d) {
        List<CastMember> cast = d.characters() == null ? List.of()
                : d.characters().stream().map((CastCard c) -> new CastMember(c.name(), c.role(), c.blurb())).toList();
        List<Relationship> relationships = d.relationships() == null ? List.of()
                : d.relationships().stream().map((PresetRelationship r) -> new Relationship(r.name(), r.line())).toList();
        return new Preset(keyOf(id), d.title(), d.description(), d.scenario(), cast, d.creatorPrompt(), d.prologue(), d.goal(),
                relationships, List.of(), d.motives(), d.secrets(), Boolean.TRUE.equals(d.guildBoard()), d.rankLabel());
    }
}
