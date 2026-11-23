package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CastCard;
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
     * Whether a custom story runs AI-only (its content has "aiOnly": true): the AI and the database keep the world's rules,
     * with no code game rules (docs/games/story/05-ai-only.md). Built-in stories never do.
     */
    public boolean aiOnly(String key) {
        Long id = customId(key);
        if (id == null) return false;
        return presets.findById(id).map(p -> {
            try {
                return GameDefs.read(p.getContent(), tools.jackson.databind.JsonNode.class).path("aiOnly").asBoolean(false);
            } catch (RuntimeException e) {
                return false;
            }
        }).orElse(false);
    }

    /** The model a custom story's games start on (its content's "model"), or null for the default. Data, not code. */
    public String model(String key) {
        Long id = customId(key);
        if (id == null) return null;
        return presets.findById(id).map(p -> {
            try {
                String m = GameDefs.read(p.getContent(), tools.jackson.databind.JsonNode.class).path("model").asText("");
                return m.isBlank() ? null : m.trim();
            } catch (RuntimeException e) {
                return null;
            }
        }).orElse(null);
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
