package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CastCard;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GenerateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetRelationship;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryDraft;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.WriterAnswer;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.WriterQuestion;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.WriterQuestionsRequest;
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
import java.util.concurrent.ThreadLocalRandom;

@Service
public class StoryWriterServiceImpl implements StoryWriterService {

    static final int MAX_IDEA = 4000;
    // A whole story is a few thousand words; one call has to finish well inside the proxy's time limit.
    private static final int WRITER_TOKENS = 14000;
    private static final int QUESTION_TOKENS = 1500;
    private static final int MAX_QUESTION = 300;
    private static final int MAX_ANSWER = 500;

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
    public List<WriterQuestion> questions(WriterQuestionsRequest request) {
        String idea = ideaOf(request == null ? null : request.idea());
        Questions asked;
        usageTracker.start();
        try {
            asked = gemini.json(gemini.defaultModel(), "story-writer-questions", StoryPrompts.STORY_WRITER_QUESTIONS,
                    "# The player's idea\n" + idea, QUESTIONS_SCHEMA, Questions.class, QUESTION_TOKENS);
        } finally {
            usageTracker.finish(null, null);
        }
        if (asked == null || asked.questions() == null) return List.of();
        return asked.questions().stream().filter(Objects::nonNull).filter(q -> !blank(q.question()))
                .map(q -> new WriterQuestion(cut(q.question(), MAX_QUESTION), q.options() == null ? List.of()
                        : q.options().stream().filter(o -> !blank(o)).map(o -> cut(o, 120)).limit(4).toList()))
                .limit(5).toList();
    }

    /** What the writer's questions call returns. */
    public record Questions(List<WriterQuestion> questions) {
    }

    private static String ideaOf(String raw) {
        String idea = raw == null ? "" : raw.trim();
        if (idea.isEmpty()) throw bad("Describe the story you have in mind.");
        if (idea.length() > MAX_IDEA) throw bad("The idea is too long (at most " + MAX_IDEA + " characters).");
        return idea;
    }

    // Left to itself the writer gives the same idea the same story every time. Each draft gets its own starting point,
    // so "write again" means a different story. Any genre.
    static final List<String> GOAL_KINDS = List.of(
            "someone who has disappeared, to be found",
            "someone in danger, to be protected",
            "someone held captive or bound, to be freed",
            "a debt that must be paid",
            "a crime the player's character is blamed for",
            "a theft to solve",
            "a promise made to someone, to be kept",
            "a stolen or lost object, to be recovered",
            "a dangerous object, to be hidden or delivered",
            "a message that must reach someone",
            "an enemy's plan, to be uncovered and stopped",
            "a far place that must be reached",
            "a secret that must be kept from the wrong people",
            "a stranger who needs help no one else will give",
            "an inheritance, a claim or a title that others want",
            "a curse, illness or wound that must be cured",
            "a rival's open challenge that can't be refused",
            "a betrayal to be avenged or understood");

    static final List<String> SPARKS = List.of(
            "a letter or message that arrives too late, or too early",
            "a familiar face in the wrong place",
            "an ordinary object that turns out to matter",
            "a death that no one is allowed to talk about",
            "a kindness from someone who should be an enemy",
            "a rule of this world that is quietly being broken",
            "a festival, ceremony or market day that is about to begin",
            "weather or a season that changes everything",
            "a child, an animal or a servant who knows too much",
            "a debt owed by the player's character's family",
            "a place everyone avoids, and the reason they give",
            "two people who lie about the same night");

    /** One goal kind and one spark, picked at random for this draft, unless the idea or answers say otherwise. */
    static String spark(java.util.random.RandomGenerator random) {
        return "\n\n# For this draft (unless the idea or the answers say otherwise)\nBuild the plot's main trouble around: "
                + GOAL_KINDS.get(random.nextInt(GOAL_KINDS.size())) + ". It shows only as a hint at first and presses no "
                + "sooner than a week in. The first goal is not this trouble: it is small and calm, with no deadline, no "
                + "\"before\" or \"by\" a time, and nothing bad if it waits.\nWork into the opening situation, quietly: "
                + SPARKS.get(random.nextInt(SPARKS.size())) + ".";
    }

    /** The stories already on the list (but the one being written again), so the new one doesn't copy their set-up. */
    private String existingStories(Long rewriting) {
        String rewritingKey = rewriting == null ? null : StoryPresetStore.keyOf(rewriting);
        StringBuilder out = new StringBuilder();
        for (StoryPresetStore.Listed l : presetStore.listed()) {
            if (l.preset().key().equals(rewritingKey)) continue;
            out.append("\n- ").append(l.preset().title()).append(": ").append(l.preset().description())
                    .append(" Goal: ").append(l.preset().goal());
        }
        return out.isEmpty() ? "" : "\n\n# Stories that already exist (make this one clearly different; some were written "
                + "before calm starts, so never copy their urgent goals)" + out;
    }

    /** The idea, with the player's answers to the writer's questions after it. */
    static String brief(String idea, List<WriterAnswer> answers) {
        StringBuilder out = new StringBuilder("# The player's idea\n").append(idea);
        if (answers != null && !answers.isEmpty()) {
            out.append("\n\n# The player's answers to your questions (follow them)");
            for (WriterAnswer a : answers) out.append("\n- ").append(a.question()).append(" ").append(a.answer());
        }
        return out.toString();
    }

    @Override
    public StoryDraft generate(GenerateStoryRequest request) {
        if (request == null) throw bad("The request was empty.");
        String idea = ideaOf(request.idea());
        List<WriterAnswer> answers = cleanAnswers(request.answers());
        if (request.presetId() != null) owned(request.presetId());

        // Two steps, so the cast, the motives and the opening are written against a finished world and its secrets.
        WrittenWorld world;
        WrittenCast cast;
        usageTracker.start();
        try {
            String asked = brief(idea, answers);
            world = gemini.json(gemini.defaultModel(), "story-writer", StoryPrompts.STORY_WRITER_WORLD,
                    asked + existingStories(request.presetId()) + spark(ThreadLocalRandom.current()), WORLD_SCHEMA,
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
        return clean(new StoryDraft(request.presetId(), idea, answers, world.title(), world.description(), world.scenario(),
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
        // The id and idea live in their own columns; the answers stay with the story, so "write again" can reuse them
        String content = GameDefs.write(new StoryDraft(null, null, d.answers(), d.title(), d.description(), d.scenario(), d.characters(),
                d.creatorPrompt(), d.prologue(), d.goal(), d.relationships(), d.motives(), d.secrets(), d.guildBoard(), d.rankLabel()));
        p.setContent(keepExtras(p.getContent(), content));
        DtStoryPreset saved = presets.save(p);
        presetStore.evict(saved.getId());
        return StoryPresetStore.draftOf(saved);
    }

    /** What the writer's form doesn't edit: AI-only, the starting model, the world brief and the choices (StoryPresetStore.Extras). */
    static final List<String> EXTRA_KEYS = List.of("aiOnly", "model", "generate", "choices", "narration");

    /** The saved content with the old content's extra keys kept, so editing a story in the writer never drops them. */
    @SuppressWarnings("unchecked")
    static String keepExtras(String old, String content) {
        if (old == null || old.isBlank()) return content;
        try {
            Map<String, Object> was = GameDefs.read(old, Map.class);
            Map<String, Object> now = new java.util.LinkedHashMap<>(GameDefs.read(content, Map.class));
            for (String k : EXTRA_KEYS) if (was.containsKey(k)) now.put(k, was.get(k));
            return GameDefs.write(now);
        } catch (RuntimeException e) {
            return content;
        }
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
        return new StoryDraft(d.presetId(), cut(d.idea(), MAX_IDEA), cleanAnswers(d.answers()), cut(d.title(), 80), cut(d.description(), 400),
                cut(d.scenario(), 60), cast, cut(d.creatorPrompt(), 20000), cut(d.prologue(), 12000), cut(d.goal(), 1000),
                relationships, cut(d.motives(), 8000), cut(d.secrets(), 12000), Boolean.TRUE.equals(d.guildBoard()),
                rank.isEmpty() ? "Rank" : rank);
    }

    /** Answered questions only, held to sensible lengths. */
    static List<WriterAnswer> cleanAnswers(List<WriterAnswer> answers) {
        return answers == null ? List.of() : answers.stream().filter(Objects::nonNull)
                .filter(a -> !blank(a.question()) && !blank(a.answer()))
                .map(a -> new WriterAnswer(cut(a.question(), MAX_QUESTION), cut(a.answer(), MAX_ANSWER))).limit(8).toList();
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

    private static final Map<String, Object> QUESTIONS_SCHEMA = obj(ordered(
            "questions", Map.of("type", "array", "items", obj(ordered(
                    "question", STRING,
                    "options", Map.of("type", "array", "items", STRING)), List.of("question", "options")))),
            List.of("questions"));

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
