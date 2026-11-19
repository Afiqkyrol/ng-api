package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CastCard;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GenerateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetRelationship;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryDraft;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.entity.DtStoryPreset;
import com.cerouno.mythrift.games.ng.repository.DtStoryPresetRepository;
import com.cerouno.mythrift.games.ng.service.StoryWriterService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class StoryWriterServiceImpl implements StoryWriterService {

    static final int MAX_IDEA = 4000;
    // A whole story is a few thousand words; one call has to finish well inside the proxy's time limit.
    private static final int WRITER_TOKENS = 14000;

    private final DtStoryPresetRepository presets;
    private final StoryPresetStore presetStore;
    private final GeminiClient gemini;
    private final AiUsageTracker usageTracker;

    public StoryWriterServiceImpl(DtStoryPresetRepository presets, StoryPresetStore presetStore, GeminiClient gemini,
                                  AiUsageTracker usageTracker) {
        this.presets = presets;
        this.presetStore = presetStore;
        this.gemini = gemini;
        this.usageTracker = usageTracker;
    }

    @Override
    public StoryDraft generate(GenerateStoryRequest request) {
        if (request == null) throw bad("The request was empty.");
        String idea = request.idea() == null ? "" : request.idea().trim();
        if (idea.isEmpty()) throw bad("Describe the story you have in mind.");
        if (idea.length() > MAX_IDEA) throw bad("The idea is too long (at most " + MAX_IDEA + " characters).");
        if (request.presetId() != null) owned(request.presetId());

        // Two steps, so the cast, the motives and the opening are written against a finished world and its secrets.
        WrittenWorld world;
        WrittenCast cast;
        usageTracker.start();
        try {
            String asked = "# The player's idea\n" + idea;
            world = gemini.json(gemini.defaultModel(), "story-writer", StoryPrompts.STORY_WRITER_WORLD, asked, WORLD_SCHEMA,
                    WrittenWorld.class, WRITER_TOKENS);
            if (world == null || blank(world.title()) || blank(world.creatorPrompt()) || blank(world.secrets())) throw incomplete();
            cast = gemini.json(gemini.defaultModel(), "story-writer", StoryPrompts.STORY_WRITER_CAST, asked
                            + "\n\n# The world (the narrator reads this)\n" + tidy(world.creatorPrompt())
                            + "\n\n# The secrets (only the plot director reads these)\n" + tidy(world.secrets()),
                    CAST_SCHEMA, WrittenCast.class, WRITER_TOKENS);
            if (cast == null || blank(cast.prologue())) throw incomplete();
        } finally {
            usageTracker.finish(null, null);
        }
        return clean(new StoryDraft(request.presetId(), idea, world.title(), world.description(), world.scenario(),
                cast.characters(), tidy(world.creatorPrompt()), tidy(cast.prologue()), world.goal(), cast.relationships(),
                tidy(cast.motives()), tidy(world.secrets()), world.guildBoard(), world.rankLabel()));
    }

    /** Step one of the story writer: the world and its hidden plot. */
    public record WrittenWorld(String title, String description, String scenario, String goal, Boolean guildBoard,
                               String rankLabel, String creatorPrompt, String secrets) {
    }

    /** Step two: the cast, the starting relationships, the motives and the opening. */
    public record WrittenCast(List<CastCard> characters, List<PresetRelationship> relationships, String motives,
                              String prologue) {
    }

    private static final String BAR = "━━━━━━━━━━━━━━━━━━━━";

    /** The writer sometimes runs sections together on one line: each bar gets lines of its own, and gaps stay one blank line. */
    static String tidy(String text) {
        if (text == null) return null;
        return text.replace("\r\n", "\n")
                .replaceAll("[ \\t]*\\n?[ \\t]*━{5,}[ \\t]*\\n?[ \\t]*", "\n\n" + BAR + "\n\n")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private static BusinessException incomplete() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "The story came out incomplete. Try again.");
    }

    @Override
    public StoryDraft save(StoryDraft draft) {
        if (draft == null) throw bad("The request was empty.");
        StoryDraft d = clean(draft);
        if (blank(d.title())) throw bad("The story needs a title.");
        if (blank(d.creatorPrompt())) throw bad("The story needs its world.");
        if (blank(d.prologue())) throw bad("The story needs an opening.");
        DtStoryPreset p = d.presetId() == null ? new DtStoryPreset() : owned(d.presetId());
        p.setTitle(d.title());
        p.setIdea(d.idea());
        // The id and idea live in their own columns
        p.setContent(GameDefs.write(new StoryDraft(null, null, d.title(), d.description(), d.scenario(), d.characters(),
                d.creatorPrompt(), d.prologue(), d.goal(), d.relationships(), d.motives(), d.secrets(), d.guildBoard(), d.rankLabel())));
        DtStoryPreset saved = presets.save(p);
        presetStore.evict(saved.getId());
        return StoryPresetStore.draftOf(saved);
    }

    @Override
    public StoryDraft get(Long presetId) {
        return StoryPresetStore.draftOf(owned(presetId));
    }

    @Override
    public void delete(Long presetId) {
        DtStoryPreset p = owned(presetId);
        p.setDeleted(true);
        presets.save(p);
        presetStore.evict(p.getId());
    }

    private DtStoryPreset owned(Long presetId) {
        return presets.findById(presetId == null ? -1L : presetId).filter(p -> !p.isDeleted())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That story doesn't exist."));
    }

    /** Trims everything and holds it to sensible lengths, whether the AI or the player wrote it. */
    static StoryDraft clean(StoryDraft d) {
        List<CastCard> cast = d.characters() == null ? List.of() : d.characters().stream().filter(Objects::nonNull)
                .filter(c -> !blank(c.name()))
                .map(c -> new CastCard(cut(c.name(), 80), cut(c.role(), 80), cut(c.blurb(), 300))).limit(8).toList();
        List<PresetRelationship> relationships = d.relationships() == null ? List.of() : d.relationships().stream()
                .filter(Objects::nonNull).filter(r -> !blank(r.name()) && !blank(r.line()))
                .map(r -> new PresetRelationship(cut(r.name(), 150), cut(r.line(), 1000))).limit(10).toList();
        String rank = cut(d.rankLabel(), 20);
        return new StoryDraft(d.presetId(), cut(d.idea(), MAX_IDEA), cut(d.title(), 80), cut(d.description(), 400),
                cut(d.scenario(), 60), cast, cut(d.creatorPrompt(), 20000), cut(d.prologue(), 12000), cut(d.goal(), 1000),
                relationships, cut(d.motives(), 8000), cut(d.secrets(), 12000), Boolean.TRUE.equals(d.guildBoard()),
                rank.isEmpty() ? "Rank" : rank);
    }

    private static String cut(String s, int max) {
        String t = s == null ? "" : s.trim();
        return t.length() <= max ? t : t.substring(0, max).trim();
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static BusinessException bad(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    // ----- What the writer returns -----

    private static final Map<String, Object> STRING = Map.of("type", "string");

    private static final Map<String, Object> WORLD_SCHEMA = obj(ordered(
            "title", STRING,
            "description", STRING,
            "scenario", STRING,
            "goal", STRING,
            "guildBoard", Map.of("type", "boolean"),
            "rankLabel", STRING,
            "creatorPrompt", STRING,
            "secrets", STRING),
            List.of("title", "description", "scenario", "goal", "guildBoard", "rankLabel", "creatorPrompt", "secrets"));

    private static final Map<String, Object> CAST_SCHEMA = obj(ordered(
            "characters", Map.of("type", "array", "items", obj(ordered("name", STRING, "role", STRING, "blurb", STRING),
                    List.of("name", "role", "blurb"))),
            "relationships", Map.of("type", "array", "items", obj(ordered("name", STRING, "line", STRING), List.of("name", "line"))),
            "motives", STRING,
            "prologue", STRING),
            List.of("characters", "relationships", "motives", "prologue"));

    private static Map<String, Object> obj(Map<String, Object> properties, List<String> required) {
        return Map.of("type", "object", "properties", properties, "required", required);
    }

    private static Map<String, Object> ordered(Object... keyValues) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) out.put((String) keyValues[i], keyValues[i + 1]);
        return out;
    }
}
