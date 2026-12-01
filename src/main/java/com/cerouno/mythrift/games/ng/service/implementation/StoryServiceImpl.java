package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcBeat;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArcPlan;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DirectorReply;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Deal;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEnd;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealEvent;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealFate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.DealUpdate;
import com.cerouno.mythrift.games.ng.entity.DtStoryCharacter;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Board;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.BranchRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Contract;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Ledger;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterArc;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Opening;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Act;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PowerChange;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryExtras;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryStatus;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AvatarSaveRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CastCard;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CreateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetChoice;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.InnerMindLine;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.InnerMindRequest;
import com.cerouno.mythrift.games.ng.entity.DtStoryThought;
import com.cerouno.mythrift.games.ng.entity.DtStoryChat;
import com.cerouno.mythrift.games.ng.repository.DtStoryChatRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryThoughtRepository;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ModelOption;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.NewPlayRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryAvatar;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPresetDetail;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.UseAvatarRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MemoryItem;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MemoryUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MergedMemories;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MergedMemory;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.RecordEditRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.RelationshipItem;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.RelationshipUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.SendStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.SettingsRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryMessage;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPresetSummary;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryRecords;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StorySettings;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StorySummary;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryTurn;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryView;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Suggestions;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ThreadItem;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ThreadUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.TitledMemory;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.GeminiClient.Turn;
import com.cerouno.mythrift.games.ng.engine.StoryPresets;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Preset;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.entity.DtStory;
import com.cerouno.mythrift.games.ng.entity.DtStoryAvatar;
import com.cerouno.mythrift.games.ng.entity.DtStoryEntry;
import com.cerouno.mythrift.games.ng.entity.DtStoryMemory;
import com.cerouno.mythrift.games.ng.entity.DtStoryMessage;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.repository.DtStoryAvatarRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryCharacterRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryEntryRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryImageRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryVideoRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryMemoryRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryArchiveRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryCodexRepository;
import com.cerouno.mythrift.games.ng.entity.DtStoryCodex;
import com.cerouno.mythrift.games.ng.entity.DtStoryArchive;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ArchiveRecord;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PanelEditRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PanelRecord;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PanelWorld;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PanelSheet;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPanel;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.WorldEntry;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AskAiFixes;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AskAiReply;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonFix;
import com.cerouno.mythrift.games.ng.repository.DtStoryMessageRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryRepository;
import com.cerouno.mythrift.games.ng.service.StoryPictureService;
import com.cerouno.mythrift.games.ng.service.StoryService;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Story mode, built the way ooc.ai runs a story. Each turn the narrator (Gemini) reads short platform rules, the creator's
 * prompt, the player's profile and note, four plain memory lists and the recent conversation, and writes one capped reply.
 * After the reply has gone back, a memory keeper updates the lists for the next turn, so the player never waits for it.
 */
@Service
public class StoryServiceImpl implements StoryService {

    private static final Logger log = LoggerFactory.getLogger(StoryServiceImpl.class);

    private static final int MAX_NAME = 60;
    private static final int MAX_PROFILE = 2000;
    private static final int MAX_POWER = 1000;
    private static final int MAX_PREMISE = 20_000;
    private static final int MAX_INPUT = 4000;
    private static final int MAX_NOTE = 1000;
    private static final int MAX_RECORD_TEXT = 4000;
    /** The narrator reads the last 20 messages word for word; older ones live on in the memories. */
    private static final int HISTORY_MESSAGES = 20;
    private static final int HISTORY_CHARS = 24_000;
    /** Past 40 long-term memories, the oldest 20 are rolled up into a few day-level summaries, as ooc.ai does. */
    private static final int LONG_TERM_ROLL_UP_AT = 40;
    private static final int LONG_TERM_ROLL_UP_BATCH = 20;
    // Story 30 (2026-11-23) lost its Golden Core breakthrough: at 1500 the keeper's JSON was cut off mid-string five times in
    // an hour, once the save held 21 items, arts, places, people, deals and leads. Only the tokens written are paid for.
    private static final int KEEPER_TOKENS = 4000;
    /** A turn is two messages, so 6 means at most one new Temporary batch every 3 turns. */
    private static final int BATCH_MIN_GAP_SEQ = 6;
    // How many earlier messages (player and narrator) the keeper reads besides the newest exchange.
    private static final int KEEPER_EARLIER_MESSAGES = 10;
    private static final int SUGGEST_TOKENS = 300;
    private static final String BAR = "━━━━━━━━━━━━━━━━━━━━";

    private static final String PLAYER = "player";
    private static final String NARRATOR = "narrator";
    private static final String STORY = "story";
    private static final String OOC = "ooc";
    private static final String LONG = "long";
    private static final String TEMP = "temp";
    /** A Temporary entry superseded by a newer batch: hidden everywhere, kept only so a rewrite can restore it. */
    private static final String REPLACED = "replaced";
    private static final String RELATIONSHIP = "relationship";
    /** An open thread: a mystery, danger, promise or setup the story hasn't paid off yet. */
    private static final String THREAD = "thread";
    private static final int MAX_THREADS_SHOWN = 15;
    private static final String GOAL = "goal";
    private static final List<String> STYLES = List.of("default", "romance", "hardboiled", "comic", "literary");

    /**
     * The memory before a turn, so a rewritten reply starts from the same place. Memories written during the turn are removed by
     * seq; temporaryIds puts back a Temporary batch that the turn moved into Long-term.
     */
    record RelationshipSnap(String name, String line) {
    }

    /** extras: dt_story.extras as it was (status card, board, contract, arc). Older snapshots have no extras or threads. */
    /** cards: each person's card as it was (row name and card), null in snapshots from before cards. */
    record MemorySnapshot(List<Long> temporaryIds, List<RelationshipSnap> relationships, String goal, String extras,
                          List<RelationshipSnap> threads, List<RelationshipSnap> cards) {
        MemorySnapshot(List<Long> temporaryIds, List<RelationshipSnap> relationships, String goal, String extras,
                       List<RelationshipSnap> threads) {
            this(temporaryIds, relationships, goal, extras, threads, null);
        }
    }

    /** What a message turns into: a story turn (with an optional instruction to the narrator) or an out-of-character question. */
    private record Plan(String kind, String directive, String question) {
    }

    private final DtStoryRepository stories;
    private final DtStoryMessageRepository messages;
    private final DtStoryCharacterRepository characters;
    private final com.cerouno.mythrift.games.ng.repository.DtStoryLookRepository looks;
    private final com.cerouno.mythrift.games.ng.repository.DtStoryPortraitRepository portraits;
    private final DtStoryMemoryRepository memories;
    private final DtStoryArchiveRepository archive;
    private final DtStoryCodexRepository codex;
    private final DtStoryEntryRepository entries;
    private final DtStoryAvatarRepository avatars;
    private final DtStoryThoughtRepository thoughts;
    private final DtStoryChatRepository chats;
    private final DtStoryImageRepository images;
    private final DtStoryVideoRepository videos;
    private final GeminiClient gemini;
    /** Records how new people look, for their pictures. */
    private final StoryPictureService lookKeeper;
    private final AiUsageTracker usageTracker;
    private final TransactionTemplate tx;
    @PersistenceContext
    private EntityManager em;
    private final Set<Long> busy = ConcurrentHashMap.newKeySet();
    /** Cultivation Life v2: the narrator's change lines of a reply, by "storyId:seq", until its memory step reads them. */
    private final Map<String, com.cerouno.mythrift.games.ng.world.ChangeLines.Split> narratorLines = new ConcurrentHashMap<>();
    /** Cultivation Life v2: what someone in the scene spoke of without knowing it, by story, for the narrator's next turn. */
    private final Map<Long, List<String>> v2Leaks = new ConcurrentHashMap<>();
    /** Room for the change lines after a v2 reply. */
    private static final int V2_LINE_TOKENS = 600;
    /** The memory keeper's work for each story, finished before that story's memory is read again. */
    private final Map<Long, CompletableFuture<Void>> keeping = new ConcurrentHashMap<>();
    /** The suggestions the memory keeper is writing for each story's newest reply, when it writes them (keeperSuggestions). */
    private final Map<Long, CompletableFuture<List<String>>> pendingSuggestions = new ConcurrentHashMap<>();
    /** True: the memory keeper also writes the suggestions, so a turn takes 2 requests instead of 3. */
    private final boolean keeperSuggestions;
    private final StoryPresetStore presetStore;
    private final ExecutorService keeper = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "story-memory");
        t.setDaemon(true);
        return t;
    });

    public StoryServiceImpl(DtStoryRepository stories, DtStoryMessageRepository messages, DtStoryCharacterRepository characters,
                            DtStoryMemoryRepository memories, DtStoryEntryRepository entries, DtStoryAvatarRepository avatars,
                            DtStoryThoughtRepository thoughts, DtStoryImageRepository images, DtStoryVideoRepository videos, StoryPresetStore presetStore, GeminiClient gemini,
                            AiUsageTracker usageTracker, PlatformTransactionManager transactionManager, StoryPictureService lookKeeper,
                            DtStoryArchiveRepository archive, DtStoryCodexRepository codex,
                            com.cerouno.mythrift.games.ng.repository.DtStoryLookRepository looks,
                            com.cerouno.mythrift.games.ng.repository.DtStoryPortraitRepository portraits,
                            DtStoryChatRepository chats,
                            @org.springframework.beans.factory.annotation.Value("${app.story.keeper-suggestions:true}") boolean keeperSuggestions) {
        this.keeperSuggestions = keeperSuggestions;
        this.lookKeeper = lookKeeper;
        log.info("Story suggestions: {}", keeperSuggestions ? "written with the memory (2 requests a turn)" : "a request of their own (3 requests a turn)");
        this.stories = stories;
        this.messages = messages;
        this.characters = characters;
        this.looks = looks;
        this.portraits = portraits;
        this.memories = memories;
        this.archive = archive;
        this.codex = codex;
        this.entries = entries;
        this.avatars = avatars;
        this.thoughts = thoughts;
        this.chats = chats;
        this.images = images;
        this.videos = videos;
        this.presetStore = presetStore;
        this.gemini = gemini;
        this.usageTracker = usageTracker;
        this.tx = new TransactionTemplate(transactionManager);
    }

    // ----- Public API -----

    @Override
    public List<StoryPresetSummary> presets() {
        return presetStore.listed().stream()
                .map(l -> new StoryPresetSummary(l.preset().key(), l.preset().title(), l.preset().description(), l.custom(),
                        presetStore.aiOnly(l.preset().key()), presetStore.extras(l.preset().key()).cultivates(),
                        presetStore.extras(l.preset().key()).rootPicker())).toList();
    }

    @Override
    public StoryPresetDetail preset(String key) {
        Preset p = presetStore.find(key).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That story doesn't exist."));
        Long latest = stories.findFirstByPresetOrderByIdDesc(p.key()).map(DtStory::getId).orElse(null);
        StoryPresetStore.Extras extras = presetStore.extras(p.key());
        // What each choice adds to the world stays hidden: the card shows its title and description
        List<PresetChoice> choices = extras.choices().stream().map(c -> new PresetChoice(c.title(), c.description(), null)).toList();
        return new StoryPresetDetail(p.key(), p.title(), p.description(),
                p.characters().stream().map(c -> new CastCard(c.name(), c.role(), c.blurb())).toList(), p.scenario(),
                extras.generates() ? null : p.prologue(), latest, choices, extras.generates(),
                extras.hero() == null ? null : extras.hero().name());
    }

    @Override
    public StoryView newPlay(NewPlayRequest request) {
        if (request == null || blank(request.preset())) throw bad("Which story is this for?");
        // A story with its own fixed hero starts as him: the avatar and its details are never used (the player, 2026-11-26)
        StoryPresetStore.Hero hero = presetStore.find(request.preset()).map(p -> presetStore.extras(p.key()).hero()).orElse(null);
        if (hero != null) {
            return create(new CreateStoryRequest(request.preset(), hero.name(), blank(hero.sex()) ? null : hero.sex(), null, null,
                    null, null, null, null, request.choice(), request.root(), request.v2()));
        }
        DtStoryAvatar avatar = avatars.findFirstByCurrentTrue()
                .orElseThrow(() -> bad("Create an avatar first, so the story knows who you are."));
        return create(new CreateStoryRequest(request.preset(), avatar.getName(), null, avatar.getDetails(), null, null,
                null, null, null, request.choice(), request.root(), request.v2()));
    }

    @Override
    public List<StoryAvatar> avatars() {
        return avatars.findAllByOrderByIdAsc().stream()
                .map(a -> new StoryAvatar(a.getId(), a.getName(), a.getDetails(), a.isCurrent())).toList();
    }

    @Override
    public List<StoryAvatar> saveAvatar(AvatarSaveRequest request) {
        if (request == null) throw bad("The request was empty.");
        String name = required(request.name(), "Enter the name you will be called by.", 40, "The name");
        String details = optional(request.details(), 500, "The details");
        tx.executeWithoutResult(status -> {
            DtStoryAvatar a = request.avatarId() == null ? new DtStoryAvatar()
                    : avatars.findById(request.avatarId()).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That avatar doesn't exist."));
            a.setName(name);
            a.setDetails(details);
            if (a.getId() == null && avatars.findFirstByCurrentTrue().isEmpty()) a.setCurrent(true);
            avatars.save(a);
        });
        return avatars();
    }

    @Override
    public List<StoryAvatar> deleteAvatar(Long avatarId) {
        DtStoryAvatar a = avatars.findById(avatarId == null ? -1L : avatarId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That avatar doesn't exist."));
        tx.executeWithoutResult(status -> {
            avatars.delete(a);
            avatars.flush();
            // Someone has to be current; the oldest remaining one takes over.
            if (a.isCurrent()) avatars.findAllByOrderByIdAsc().stream().findFirst().ifPresent(next -> {
                next.setCurrent(true);
                avatars.save(next);
            });
        });
        return avatars();
    }

    @Override
    public List<StoryAvatar> selectAvatar(Long avatarId) {
        DtStoryAvatar chosen = avatars.findById(avatarId == null ? -1L : avatarId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That avatar doesn't exist."));
        tx.executeWithoutResult(status -> {
            for (DtStoryAvatar a : avatars.findAllByOrderByIdAsc()) {
                a.setCurrent(a.getId().equals(chosen.getId()));
                avatars.save(a);
            }
        });
        return avatars();
    }

    @Override
    public StoryView useAvatar(UseAvatarRequest request) {
        if (request == null) throw bad("The request was empty.");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        selectAvatar(request.avatarId());
        DtStoryAvatar avatar = avatars.findById(request.avatarId()).orElseThrow();
        story.setAvatarName(avatar.getName());
        story.setAvatarProfile(avatar.getDetails());
        stories.save(story);
        return view(story.getId());
    }

    @Override
    public List<StorySummary> list() {
        return stories.findAllByOrderByIdDesc().stream()
                .map(s -> new StorySummary(s.getId(), s.getTitle(), s.getAvatarName(), messages.countByStoryId(s.getId()),
                        DateTimeHelper.toCurrentTimeZone(s.getMaintainAt() != null ? s.getMaintainAt() : s.getCreatedAt())))
                .sorted(Comparator.comparing(StorySummary::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public StoryView create(CreateStoryRequest request) {
        if (request == null) throw bad("The request was empty.");
        Preset preset = blank(request.preset()) ? null
                : presetStore.find(request.preset()).orElseThrow(() -> bad("That story doesn't exist."));
        String name = required(request.name(), "Your character needs a name.", MAX_NAME, "The name");
        String sex = request.sex() == null ? "" : request.sex().trim().toLowerCase(Locale.ROOT);
        if (!sex.isEmpty() && !sex.equals("male") && !sex.equals("female")) throw bad("Choose male or female.");

        DtStory story = new DtStory();
        story.setTitle(preset != null ? preset.title() : name + "'s story");
        story.setPreset(preset != null ? preset.key() : null);
        story.setAvatarName(name);
        story.setAvatarSex(sex);
        story.setAvatarProfile(optional(request.profile(), MAX_PROFILE, "The profile"));
        story.setAvatarPower(optional(request.power(), MAX_POWER, "The skill"));
        story.setPremise(preset != null ? preset.creatorPrompt()
                : required(request.premise(), "The story needs a premise.", MAX_PREMISE, "The premise"));
        StoryPresetStore.Extras extras = preset == null ? StoryPresetStore.Extras.NONE : presetStore.extras(preset.key());
        PresetChoice chosen = chosenOf(extras, request.choice());
        if (chosen != null) story.setAvatarPower(cut(chosen.title(), MAX_POWER));
        story.setAiOnly(extras.aiOnly());
        // Games started from now on give their women a fixed character LoRA face (the player, 2026-11-26)
        story.setLoraFaces(true);
        // The preset may name the model its games start on (Echoes II: Gemini 3 Flash, the player chose 2026-11-24)
        String presetModel = preset == null ? null : presetStore.model(preset.key());
        if (presetModel != null && GeminiClient.MODELS.containsKey(presetModel)) story.setAiModel(presetModel);
        story.setWritingStyle(choice(request.writingStyle(), STYLES, "default", "writing style"));
        story.setReplyLength(StoryPrompts.normalLength(request.replyLength()));
        story.setWorldNotes(optional(request.worldNotes(), MAX_NOTE, "The user note"));
        DtStory saved = stories.save(story);
        // Cultivation Life (docs/games/cultivation/01-design.md): the code keeps the hero's stats from the story's start sheet
        if (extras.cultivates()) {
            StoryExtras x0 = extrasOf(saved);
            Map<String, Object> over = new LinkedHashMap<>(chosen == null || chosen.cultivation() == null ? Map.of() : chosen.cultivation());
            String picked = pickedRoot(extras, request.root());
            if (picked != null) over.put("root", picked);
            CultState start = Cultivation.start(extras.cultivation(), over.isEmpty() ? null : over, name);
            // He starts at his door, not inside: the opening is read in the story first, then "Enter" takes him in (the
            // 1 Dec QA: the space screen came up while the opening was only in the story view)
            if (start.space() != null && start.space().insideNow()) start = CultivationSpace.atDoor(CultivationSpace.left(start), null);
            Ledger led = x0.ledgerOrEmpty().withCultivation(start);
            // The System wakes at his birth and its first Simulation waits to run (§16)
            if (extras.system()) led = led.withSystem(CultivationSystem.born(null, null));
            // Cultivation Life v2: the story's changes go through the building blocks (the build plan of 1 Dec)
            if (Boolean.TRUE.equals(request.v2())) {
                led = led.withWorld(CultivationWorld.seed(start, name));
                log.info("Story {}: Cultivation Life v2 (building blocks)", saved.getId());
            }
            log.info("Story {}: root {}{}", saved.getId(), start.hero().root(), start.hero().physique() == null ? "" : ", " + start.hero().physique());
            saved.setExtras(GameDefs.write(new StoryExtras(x0.status(), x0.contract(), x0.contractsDone(), x0.board(), x0.boardSeq(),
                    x0.hiddenArc(), x0.arc(), x0.arcSeq(), led)));
            stories.save(saved);
        }

        if (preset != null && extras.generates()) return startGenerated(saved, preset, extras, chosen);
        if (preset != null) {
            // A ready-made story opens with its creator's fixed text: no AI call and, as on ooc.ai, no suggestions.
            tx.executeWithoutResult(status -> {
                DtStoryMessage opening = newMessage(saved, 1, NARRATOR, STORY, preset.prologue());
                messages.save(opening);
                saveGoal(saved, preset.goal());
                for (var r : preset.relationships()) saveRelationship(saved, r.name(), r.line());
            });
            return view(saved.getId());
        }

        lock(saved.getId());
        usageTracker.start();
        try {
            String scene = gemini.text(saved.getAiModel(), "story", system(saved, null), List.of(new Turn("user", "(Begin the story. Write the opening scene.)")),
                    StoryPrompts.replyTokens(saved.getReplyLength()));
            List<String> suggested = suggest(saved, scene);
            DtStoryMessage[] opening = new DtStoryMessage[1];
            tx.executeWithoutResult(status -> opening[0] = messages.save(narratorMessage(saved, 1, STORY, scene, suggested)));
            keepMemoryLater(saved.getId(), "(The story begins.)", scene, 1, false);
        } catch (RuntimeException e) {
            // A story with no opening is useless, so it goes rather than sitting empty in the list.
            tx.executeWithoutResult(status -> deleteAll(saved.getId()));
            throw e;
        } finally {
            usageTracker.finish(null, null);
            busy.remove(saved.getId());
        }
        return view(saved.getId());
    }

    @Override
    public StoryView view(Long storyId) {
        DtStory story = load(storyId);
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
        String scenario = presetOf(story).map(Preset::scenario).orElse(null);
        return new StoryView(story.getId(), story.getTitle(), story.getAvatarName(), story.getAvatarProfile(), scenario,
                withPictures(all.stream().map(StoryServiceImpl::toMessage).toList(), storyId), latestSuggestions(all), settingsOf(story),
                statusView(story), imagesOf(story), story.isAiOnly());
    }

    /** The status card, once the memory keeper has finished with the latest turn. */
    @Override
    public StoryStatus status(Long storyId) {
        load(storyId);
        awaitMemory(storyId);
        return statusView(load(storyId));
    }

    // ----- The v2 panel for AI-only games (docs/games/story/06-v2-panel.md) -----

    @Override
    public StoryPanel panel(Long storyId) {
        load(storyId);
        awaitMemory(storyId);
        return panelOf(load(storyId));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        return o == null ? new LinkedHashMap<>() : new LinkedHashMap<>(GameDefs.read(GameDefs.write(o), Map.class));
    }

    private StoryPanel panelOf(DtStory story) {
        Long id = story.getId();
        StoryExtras x = extrasOf(story);
        Ledger l = x.ledgerOrEmpty();
        StatusFields s = x.status();
        PanelSheet sheet = new PanelSheet(l.today(), s == null ? null : s.rank(), s == null ? null : s.power(), s == null ? null : s.money(),
                s == null || s.items() == null ? List.of() : s.items(), s == null || s.arts() == null ? List.of() : s.arts(),
                s == null || s.injuries() == null ? List.of() : s.injuries(), s == null || s.places() == null ? List.of() : s.places(),
                l.role(), goalOf(id));
        List<Map<String, Object>> people = new ArrayList<>();
        List<StoryCast.Card> cards = cardsOf(id);
        List<com.cerouno.mythrift.games.ng.entity.DtStoryLook> lookRows = looks.findByStoryIdOrderByIdAsc(id);
        Map<Long, Long> portraitOf = new java.util.HashMap<>();
        for (Object[] row : portraits.idsByLook(id)) portraitOf.put((Long) row[0], (Long) row[1]);
        for (StoryCast.Card c : cards) {
            Map<String, Object> m = asMap(c);
            m.put("id", c.id);
            // The picture tags and portrait (the player, 2026-11-25), edited as their own section
            var look = StoryPictureServiceImpl.lookFor(lookRows, cards, c);
            if (look != null) m.put("look", lookView(look, portraitOf.get(look.getId())));
            people.add(m);
        }
        List<PanelWorld> world = codex.findByStoryIdOrderByPositionAscIdAsc(id).stream()
                .map(c -> new PanelWorld(c.getId(), c.getEntry(), c.getKind(), StoryRecall.split(c.getTags()), c.getBody(),
                        Boolean.TRUE.equals(c.getCore()), c.getSource())).toList();
        List<PanelRecord> records = archive.findByStoryIdOrderBySeqAscIdAsc(id).stream()
                .map(a -> new PanelRecord(a.getId(), a.getSeq(), a.getStoryDate(), a.getSummary(), StoryRecall.split(a.getPeople()),
                        StoryRecall.split(a.getPlaces()), StoryRecall.split(a.getThings()), StoryRecall.split(a.getWords()), a.getKind(),
                        a.getImportance() == null ? 1 : a.getImportance(), a.getRetractedSeq() != null)).toList();
        List<Map<String, Object>> deals = new ArrayList<>();
        List<Deal> all = l.dealsNow();
        for (int i = 0; i < all.size(); i++) {
            Map<String, Object> m = asMap(all.get(i));
            m.put("index", i);
            deals.add(m);
        }
        // AI-only: no director, so no plot, leads or unexplained list for it to answer; the leads are the open threads
        boolean ai = story.isAiOnly();
        List<String> leads = ai ? threadLeads(id) : l.leads() == null ? List.of() : l.leads();
        return new StoryPanel(id, sheet, people, world, records(id), records, deals,
                leads, l.known() == null ? List.of() : l.known(),
                ai || l.loose() == null ? List.of() : l.loose(), ai ? null : x.arc(), story.getWorldSecrets(),
                ai ? l.chaptersOrEmpty() : null,
                l.cultivation() == null ? null : withSystemView(l, withChat(id, l, cards,
                        Cultivation.view(id, l.cultivation(), dayNumber(l.today()), l.today(), cards, l.chaptersOrEmpty()))));
    }

    private static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultView withSystemView(Ledger l, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultView v) {
        if (v == null) return null;
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultView out = l.system() == null ? v : v.withSystem(CultivationSystem.view(l.system()));
        if (l.cultivation() == null) return out;
        CultState c = l.cultivation();
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st = l.standingOrEmpty();
        // At one of his places: Enter it, not a guest's visit
        if (out.canEnter() == null && c.here() == null) {
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property p = CultivationProperty.atOne(c, st, dayNumber(l.today()));
            if (p != null) out = out.withCanEnter(p.space().name()).withCanVisit(null);
        }
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space here = CultivationProperty.inOne(c, st) != null ? c.visiting() : c.space();
        return out.withStanding(CultivationStanding.view(CultivationProperty.storeHere(c, st), c.hero(), here, c));
    }

    // ----- Cultivation Life phase 5: raids, auctions -----

    /** The people living in his home and at home now, by their sheets' BP (the player, 1 Dec: the away don't defend it). */
    private List<Double> residentsBp(Long storyId, CultState c, Integer today) {
        List<Double> out = new ArrayList<>();
        if (c.space() == null) return out;
        List<StoryCast.Card> cards = storyId == null ? List.of() : cardsOf(storyId);
        for (Long id : c.space().residentsOrEmpty()) {
            StoryCast.Card card = cards.stream().filter(k -> id.equals(k.id)).findFirst().orElse(null);
            if (card != null && CultivationSpace.away(storyId, card, today, c.minuteNow(), Cultivation.ageYears(c.hero(), today, c)) != null) continue;
            var p = Cultivation.sheetOf(c.peopleOrEmpty(), id);
            if (p != null && !Boolean.TRUE.equals(p.dead())) out.add(CultivationRules.bp(p, Cultivation.ageYears(p, null, null)));
        }
        return out;
    }

    private double defenceFor(Long storyId, CultState c, Integer today) {
        return CultivationStanding.defence(c.space(), residentsBp(storyId, c, today), c.hero());
    }

    /** The day's raid chance at his home: its land's fame, what is there to take, its defence, a sect's grounds. */
    private double raidChanceFor(Long storyId, CultState c, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st, boolean inside, Integer today) {
        if (c == null || c.space() == null) return 0;
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing s = st == null ? com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing.EMPTY : st;
        String sect = c.fxOrEmpty().sect();
        String where = ((c.space().owner() == null ? "" : c.space().owner()) + " " + c.space().name()).toLowerCase(Locale.ROOT);
        boolean grounds = sect != null && (where.contains(sect.toLowerCase(Locale.ROOT)) || where.contains("sect"));
        // The stones set out at home draw thieves like anything else of worth there (the player, 1 Dec)
        double worth = CultivationStanding.stored(c.hero(), s, inside) + CultivationStanding.stonesWorth(c, c.space().name());
        return CultivationStanding.raidChance(worth, c.hero(), c.space(), s.fameAt(s.home()), grounds,
                defenceFor(storyId, c, today));
    }

    /** Raiders at the gate while he is inside: he fights beside his people, or flees. */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceRaid(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.RaidRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        awaitMemory(story.getId());
        String[] why = {null};
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem raid = c == null ? null : c.inboxOrEmpty().stream().filter(i -> i.openNow() && "raid".equals(i.kind())).findFirst().orElse(null);
            if (raid == null) {
                why[0] = "There are no raiders at the gate.";
                return;
            }
            Integer today = dayNumber(l.today());
            CultState known = Cultivation.withPeople(Cultivation.dated(c, today), cardsOf(s.getId()), today);
            double heroBp = CultivationRules.bp(known.hero(), Cultivation.ageYears(known.hero(), today, known))
                    * Math.max(0.1, 1 + CultivationEffects.mod(known, "bp", today));
            boolean fight = Boolean.TRUE.equals(request.fight());
            CultivationStanding.Raid r = CultivationStanding.raided(known, l.standingOrEmpty(), heroBp, defenceFor(s.getId(), known, today), fight ? "fight" : "flee",
                    new java.util.Random());
            CultState next = r.state();
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> inbox = new ArrayList<>();
            for (var i : next.inboxOrEmpty()) inbox.add(i.equals(raid) ? new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(i.day(), "raid", "⚔ " + r.lines().get(0), null, false) : i);
            List<String> logs = new ArrayList<>(next.logOrEmpty());
            logs.add((l.today() == null ? "" : l.today() + " ") + r.lines().get(0));
            next = new CultState(next.hero(), next.people(), next.minute(), next.startAgeDays(), next.grownDay(),
                    logs.size() > 40 ? logs.subList(logs.size() - 40, logs.size()) : logs, next.news(), next.fight(), next.space(), next.visiting(),
                    next.at(), next.settings(), inbox, next.fx(), next.boost());
            lines.addAll(r.lines());
            log.info("Story {}: raid ({}): {}", s.getId(), fight ? "fought" : "fled", r.lines());
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), next, today), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), l.withCultivation(final_(next)).withStanding(r.standing()))));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** Puts a stack away at home, or takes one; only inside his own space (the player, 30 Nov: a Vault for a traveller). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceStore(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.StoreRequest request) {
        if (request == null || request.storyId() == null || request.name() == null) throw bad("Store or take what?");
        if (!"store".equalsIgnoreCase(request.action()) && !"take".equalsIgnoreCase(request.action())) throw bad("Store it, or take it?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            boolean inPlace = c != null && CultivationProperty.inOne(c, l.standingOrEmpty()) != null;
            if (c == null || c.space() == null || !inPlace && (!c.space().insideNow() || c.visiting() != null && c.visiting().insideNow())) {
                why[0] = "Only in his own home or one of his places.";
                return;
            }
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing here = CultivationProperty.storeHere(c, l.standingOrEmpty());
            CultivationStanding.Moved m = "take".equalsIgnoreCase(request.action())
                    ? CultivationStanding.take(c.hero(), here, request.name(), request.count())
                    : CultivationStanding.store(c.hero(), here, inPlace ? c.visiting() : c.space(), request.name(), request.count());
            if (m.refused() != null) {
                why[0] = m.refused();
                return;
            }
            // In one of his places, not his home: say where (the 1 Dec QA: "Put away at home" in a cave that wasn't home)
            lines.add(inPlace && c.visiting() != null ? m.line().replace(" at home: ", " at " + c.visiting().name() + ": ").replace(" from home: ", " from " + c.visiting().name() + ": ") : m.line());
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withCultivation(final_(c.withHero(m.hero()))).withStanding(CultivationProperty.storeBack(c, l.standingOrEmpty(), m.standing())))));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** Spirit stones set out for days of boosted meditation, in his home or the place of his he is in (the player, 1 Dec). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceBoost(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.BoostRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            boolean inPlace = c != null && CultivationProperty.inOne(c, l.standingOrEmpty()) != null;
            if (c == null || c.space() == null || !inPlace && (!c.space().insideNow() || c.visiting() != null && c.visiting().insideNow())) {
                why[0] = "Only in his own home or one of his places.";
                return;
            }
            CultivationSpace.Boosted b = CultivationSpace.boosted(c, inPlace ? c.visiting() : c.space(), request.days(), request.grade());
            if (b.refused() != null) {
                why[0] = b.refused();
                return;
            }
            lines.add(b.line());
            log.info("Story {}: {}", s.getId(), b.line());
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), b.state(), dayNumber(l.today())), x.contract(),
                    x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), l.withCultivation(final_(b.state())))));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** His places: make one his home, sell one he owns, or leave one (the player, 30 Nov). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult property(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.PropertyRequest request) {
        if (request == null || request.storyId() == null || request.name() == null) throw bad("Which place?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null) {
                why[0] = "This story has no places.";
                return;
            }
            String action = request.action() == null ? "" : request.action().toLowerCase(Locale.ROOT);
            // v2: selling or leaving a place goes by the rules first (only an owner sells; a lent place goes back to its owner)
            com.cerouno.mythrift.games.ng.world.World worldAfter = l.world();
            if (l.world() != null && (action.equals("sell") || action.equals("leave"))) {
                var parted = CultivationWorld.part(l.world(), request.name(), action.equals("sell"),
                        dayNumber(l.today()) == null ? 0 : dayNumber(l.today()), c.minuteNow());
                if (parted.refused() != null) {
                    why[0] = parted.refused();
                    return;
                }
                worldAfter = parted.world();
            }
            CultivationProperty.Changed ch = switch (action) {
                case "home" -> CultivationProperty.madeHome(c, l.standingOrEmpty(), request.name());
                case "sell" -> CultivationProperty.sold(c, l.standingOrEmpty(), request.name(), true);
                case "leave" -> CultivationProperty.sold(c, l.standingOrEmpty(), request.name(), false);
                default -> new CultivationProperty.Changed(c, l.standingOrEmpty(), null, "Make it his home, sell it, or leave it.");
            };
            if (ch.refused() != null) {
                why[0] = ch.refused();
                return;
            }
            lines.add(ch.line());
            CultState next = ch.state();
            List<String> news = new ArrayList<>(next.newsOrEmpty());
            news.add(ch.line() + ".");
            next = new CultState(next.hero(), next.people(), next.minute(), next.startAgeDays(), next.grownDay(), next.log(), news, next.fight(),
                    next.space(), next.visiting(), next.at(), next.settings(), next.inbox(), next.fx(), next.boost());
            log.info("Story {}: places: {}", s.getId(), ch.line());
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), next, dayNumber(l.today())), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), (worldAfter == null ? l : l.withWorld(worldAfter)).withCultivation(final_(next)).withStanding(ch.standing()))));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** A bid at the auction he is at (the code rolls the rivals' answers). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult auctionBid(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.AuctionRequest request) {
        if (request == null || request.storyId() == null || request.lot() == null || request.amount() == null) throw bad("Bid on which lot, how much?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            if (l.cultivation() == null) {
                why[0] = "This story has no auctions.";
                return;
            }
            CultivationStanding.Bid b = CultivationStanding.bid(l.standingOrEmpty(), l.cultivation().hero(), request.lot(), request.amount());
            if (b.refused() != null) {
                why[0] = b.refused();
                return;
            }
            lines.add(b.line());
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withStanding(b.standing()))));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** He leaves the auction: the hammer falls on every lot; what he won is paid for and his. */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult auctionClose(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            if (l.cultivation() == null) return;
            CultivationStanding.Closed cl = CultivationStanding.closed(l.cultivation(), l.standingOrEmpty());
            lines.addAll(cl.lines());
            CultState next = cl.state();
            CultivationStanding.Moved delivered = CultivationStanding.overflow(next.hero(), cl.standing(), next.space(), true);
            next = next.withHero(delivered.hero());
            if (delivered.line() != null) lines.add("Delivered to his home: " + delivered.line().replaceFirst("^[^:]*: ", ""));
            cl = new CultivationStanding.Closed(next, delivered.standing(), cl.lines());
            if (!cl.lines().isEmpty()) {
                List<String> news = new ArrayList<>(next.newsOrEmpty());
                for (String line : cl.lines()) news.add(line + ".");
                next = new CultState(next.hero(), next.people(), next.minute(), next.startAgeDays(), next.grownDay(), next.log(), news, next.fight(),
                        next.space(), next.visiting(), next.at(), next.settings(), next.inbox(), next.fx(), next.boost());
            }
            Integer today = dayNumber(l.today());
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), next, today), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), l.withCultivation(final_(next)).withStanding(cl.standing()))));
            stories.save(s);
        }));
        log.info("Story {}: left the auction: {}", story.getId(), lines);
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, null);
    }

    /** The root the player picked at New Play, for a story that offers the pick (phase 4), or null. */
    private static String pickedRoot(StoryPresetStore.Extras extras, String root) {
        if (!extras.rootPicker()) return null;
        String r = root == null ? "" : root.trim().toLowerCase(Locale.ROOT);
        if (r.isEmpty() || r.equals("random")) return "random";
        if (r.equals("trash") || r.equals("average")) return r;
        if (r.matches("genius:(metal|wood|water|fire|earth)")) return r;
        if (r.matches("variant:(thunder|ice|wind|space|time|darkness|light)")) return r;
        throw bad("Choose a root from the list.");
    }

    /** Cultivation Life: the threads of this stay, while he is inside his space (phase 3). */
    private com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultView withChat(Long id, Ledger l, List<StoryCast.Card> cards, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultView v) {
        CultState c = l.cultivation();
        if (v == null || c == null || c.here() == null || v.space() == null) return v;
        Integer today = dayNumber(l.today());
        double age = Cultivation.ageYears(c.hero(), today, c);
        Map<Long, Long> pictures = new java.util.HashMap<>(), clips = new java.util.HashMap<>();
        for (Object[] r : images.latestByChat(id)) pictures.put((Long) r[0], (Long) r[1]);
        for (Object[] r : videos.latestByChat(id)) clips.put((Long) r[0], (Long) r[1]);
        return v.withChat(CultivationChat.view(chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(id), v.space().people(), cards,
                stories.findById(id).map(DtStory::getAvatarName).orElse("He"), c, age, pictures, clips));
    }

    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceAct(
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        // B (the player, 2 Dec): turning to something else while someone here waits on his answer is ignoring them: asked
        // first, then they react and it counts
        var waiting = waitingHere(story.getId());
        List<String> ignoredLines = new ArrayList<>();
        if (!waiting.isEmpty()) {
            if (!Boolean.TRUE.equals(request.confirm())) {
                return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), List.of(),
                        "⚠ " + waitingWarning(waiting) + " Go ahead anyway and leave it unanswered?");
            }
            ignoredLines.addAll(ignored(story.getId(), waiting, "settles in to " + (request.action() == null ? "something else" : request.action())));
        }
        String[] warning = {null};
        String[] interrupt = {null};
        List<String> lines = new ArrayList<>(ignoredLines);
        @SuppressWarnings("unchecked")
        List<String>[] toNameLater = new List[]{List.of()};
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null) throw bad("This story has no personal space.");
            List<StoryCast.Card> cards = cardsOf(s.getId());
            Integer today = dayNumber(l.today());
            CultState known = Cultivation.withPeople(Cultivation.dated(c, today), cards, today);
            if (known.space() != null) known = known.withSpace(CultivationSpace.withCards(known.space(), cards));
            CultivationSpace.Done done;
            if ("breakthrough".equalsIgnoreCase(request.action())) {
                // The player, 30 Nov: a breakthrough in his own space, behind closed doors (the code's roll, as /breakthrough)
                if (known.here() == null) throw bad("He isn't in his space.");
                Cultivation.Gate gate = Cultivation.breakthrough(s.getId(), known, s.getAvatarName(), today, ThreadLocalRandom.current());
                List<String> said = gate.text().lines().map(String::trim).filter(t -> !t.isEmpty()).map(t -> t.replace("[System] ", "")).toList();
                done = gate.tried() ? new CultivationSpace.Done(CultivationSpace.noted(gate.state(), said, today), today == null ? 0 : today,
                        known.minuteNow(), said, null, null)
                        : new CultivationSpace.Done(null, today == null ? 0 : today, known.minuteNow(), List.of(), String.join(" ", said), null);
            } else {
                done = CultivationSpace.act(s.getId(), known, request.action(), request.hours(),
                        Boolean.TRUE.equals(request.until()), request.art(), Boolean.TRUE.equals(request.confirm()), today, l.chaptersOrEmpty(), cards,
                        CultivationProperty.inOne(known, l.standingOrEmpty()) != null ? 0 : raidChanceFor(s.getId(), known, l.standingOrEmpty(), true, today));
            }
            warning[0] = done.warning();
            interrupt[0] = done.interrupt();
            if (done.state() == null) return;
            CultState grown = Cultivation.growPeople(s.getId(), done.state(), cards, done.day());
            List<String> follows = new ArrayList<>();
            grown = CultivationEffects.expired(grown, done.day(), follows);
            grown = CultivationEffects.stipend(grown, done.day(), follows);
            grown = CultivationEffects.inherited(grown, cards, follows);
            grown = CultivationEffects.ended(grown, done.day(), follows);
            grown = grown.withHero(CultivationStanding.marked(c.hero(), grown.hero(), follows));
            grown = CultivationStanding.promoted(grown, follows);
            // One undo a space action (the 30 Nov QA: only a story rewind could undo them, all at once), at most five
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx f0 = grown.fxOrEmpty();
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx bare = c.fxOrEmpty();
            String before = (l.today() == null ? "" : l.today()) + "\t" + undoLabel(done.lines()) + "\n" + GameDefs.write(c.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(bare.closeness(), bare.welcome(),
                    bare.facts(), bare.conditions(), bare.itemMods(), bare.itemCures(), bare.sect(), bare.rank(), bare.stipendDay(), bare.ended(),
                    List.of(), 0)));
            List<String> undo = new ArrayList<>(f0.undoOrEmpty());
            undo.add(before);
            // A breakthrough's roll is final (the 30 Nov QA: undo let a failed one be tried again until it passed)
            if ("breakthrough".equalsIgnoreCase(request.action())) undo.clear();
            if (undo.size() > 5) undo = new ArrayList<>(undo.subList(undo.size() - 5, undo.size()));
            grown = grown.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(f0.closeness(), f0.welcome(), f0.facts(), f0.conditions(), f0.itemMods(), f0.itemCures(), f0.sect(),
                    f0.rank(), f0.stipendDay(), f0.ended(), List.copyOf(undo), f0.actionsNow() + 1));
            lines.addAll(done.lines());
            lines.addAll(follows);
            log.info("Story {}: space: {}", s.getId(), done.lines());
            if (Cultivation.syncCards(grown, cards)) saveCards(s, cards, List.of());
            // Too much to carry (crafts, a breakthrough's gifts): the rest goes into the store at home
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing here0 = CultivationProperty.storeHere(grown, l.standingOrEmpty());
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space where0 = CultivationProperty.inOne(grown, l.standingOrEmpty()) != null ? grown.visiting() : grown.space();
            CultivationStanding.Moved ov = CultivationStanding.overflow(grown.hero(), here0, where0, true);
            grown = grown.withHero(ov.hero());
            if (ov.line() != null) lines.add(ov.line());
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing kept = CultivationProperty.synced(grown, CultivationProperty.storeBack(grown, l.standingOrEmpty(), ov.standing()));
            Ledger after = l.withCultivation(grown).withToday(dateOfDay(done.day())).withStanding(kept);
            if (l.system() != null) after = after.withSystem(CultivationSystem.after(s.getId(), l.system(), c.hero(), grown.hero(), done.day(), blessingsOn(grown)));
            if (l.system() != null) toNameLater[0] = newMilestones(l.system(), after.system());
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), grown, done.day()), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), after)));
            stories.save(s);
        }));
        if (!toNameLater[0].isEmpty()) {
            List<String> ids = toNameLater[0];
            CompletableFuture.runAsync(() -> nameMilestones(story.getId(), ids));
        }
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, warning[0], interrupt[0]);
    }

    /**
     * Cultivation Life chat (phase 3, §10): his message in a thread of his space, and the answers of the people in it, in one
     * AI call. A new private talk starts with the people he picks; someone far away takes a sound-transmission talisman.
     */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceChat(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        String text = request.text() == null ? "" : request.text().trim();
        if (text.isEmpty()) throw bad("Say something first.");
        if (text.length() > CultivationChat.MAX_TEXT) throw bad("That message is too long. Keep it under " + CultivationChat.MAX_TEXT + " characters.");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        StoryExtras x0 = extrasOf(story);
        Ledger l0 = x0.ledgerOrEmpty();
        CultState c0 = l0.cultivation();
        if (c0 == null || c0.here() == null) throw bad("He isn't in his space.");
        if (c0.fxOrEmpty().ended() != null) throw bad(c0.fxOrEmpty().ended() + " Rewind to go back.");
        List<StoryCast.Card> cards = cardsOf(story.getId());
        Integer today = dayNumber(l0.today());
        CultState known = Cultivation.withPeople(Cultivation.dated(c0, today), cards, today);
        if (known.space() != null) known = known.withSpace(CultivationSpace.withCards(known.space(), cards));
        var spaceView = CultivationSpace.view(story.getId(), known, cards, today, l0.chaptersOrEmpty(), null);
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> here = spaceView == null ? List.of() : spaceView.people();
        List<DtStoryChat> stay = chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(story.getId());
        // Which thread: a new private talk, or the one named
        String key;
        boolean burnTalisman = false;
        List<Long> with = request.with() == null ? List.of() : request.with().stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (!with.isEmpty()) {
            java.util.Set<Long> hereIds = new java.util.HashSet<>();
            for (var p : here) if (p.cardId() != null) hereIds.add(p.cardId());
            List<Long> far = with.stream().filter(id -> !hereIds.contains(id)).toList();
            if (far.isEmpty()) key = CultivationChat.privateKey(with, false);
            else {
                if (with.size() > 1) throw bad("A sound transmission reaches one person at a time.");
                if (cards.stream().noneMatch(k -> far.get(0).equals(k.id) && !StoryCast.DEAD.equals(k.status))) throw bad("Nobody by that name to reach.");
                key = CultivationChat.privateKey(far, true);
                burnTalisman = stay.stream().noneMatch(r -> r.getThread().equals(CultivationChat.privateKey(far, true)));
                if (burnTalisman && CultivationChat.transmissionTalisman(known) == null) {
                    throw bad("Reaching someone far away takes a sound-transmission talisman.");
                }
            }
        } else {
            key = request.thread() == null || request.thread().isBlank() ? CultivationChat.GROUP : request.thread().trim();
        }
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> in = new ArrayList<>(CultivationChat.participants(key, here, CultivationChat.GROUP.equals(key) ? CultivationChat.inPrivate(stay)
                : java.util.Set.of(), cards));
        // Asking people to come along (the player's wish, 30 Nov): they answer here, yes or no, before anyone leaves
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> asking = new ArrayList<>();
        if (request.ask() != null) for (Long id : request.ask()) {
            var p = here.stream().filter(x -> id != null && id.equals(x.cardId())).findFirst().orElse(null);
            if (p == null) continue;
            asking.add(p);
            // Someone in a private talk is still asked in front of everyone
            if (!in.contains(p)) in.add(p);
        }
        if (request.ask() != null && !request.ask().isEmpty() && asking.isEmpty()) throw bad("They aren't here to ask.");
        if (in.isEmpty()) throw bad(CultivationChat.GROUP.equals(key) ? "Nobody is here to talk to." : "Nobody is in that talk now.");
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> called = asking.isEmpty() ? CultivationChat.mentioned(text, in) : asking;
        double age = Cultivation.ageYears(known.hero(), today, known);
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(story.getId());
        DtStoryMessage lastReply = null;
        for (int i = all.size() - 1; i >= 0 && lastReply == null; i--) if (NARRATOR.equals(all.get(i).getRole())) lastReply = all.get(i);
        String lately = lastReply == null ? null : tailOf(lastReply.getContent(), 1200);
        String place = known.here().name();
        String time = (l0.today() == null ? "" : l0.today() + ", ") + Cultivation.clockText(known.minuteNow());
        String moveTo = request.moveTo() == null || request.moveTo().isBlank() || asking.isEmpty() ? null : request.moveTo().trim();
        String user = CultivationChat.input(known, story.getAvatarName(), place, time, age, in, cards, key, stay, text, called, lately, null, asking, moveTo);
        // Chat is the story in chat form (the player, 1 Dec): a fight his message starts is rolled and settled as in the story
        boolean farTalk = key.startsWith("s:");
        int rollSeq = -(1_000_000 + stay.size());
        if (!farTalk) {
            Cultivation.chatRolls(story.getId(), known, rollSeq);
            List<StoryCast.Card> present = cards.stream().filter(k -> k.id != null && in.stream().anyMatch(p -> k.id.equals(p.cardId()))).toList();
            String fightLine = Cultivation.fightLine(story.getId(), known, present, today, text, rollSeq);
            if (fightLine != null) user += "\n\n# " + fightLine;
        }
        // what the people in the talk have, so nobody hands over more than they do (the player, 2 Dec)
        String meansHere = CultivationWealth.meansLine(known, cards.stream().filter(k -> k.id != null && in.stream().anyMatch(p -> k.id.equals(p.cardId()))).toList());
        if (meansHere != null) user += "\n\n# " + meansHere;
        // v2 phase 8, chat on the blocks: what he holds and how, his groups, and what each person here knows (R1, R5), and
        // what his message tries settled by the rules first (phase 7), as the story's narrator has them
        if (l0.world() != null) {
            var w = CultivationWorld.syncCards(l0.world(), cards);
            List<StoryCast.Card> talking = cards.stream().filter(k -> k.id != null && in.stream().anyMatch(p -> k.id.equals(p.cardId()))).toList();
            String note = CultivationWorld.note(w, talking);
            if (note != null) user += "\n\n# " + note;
            String settled = settledFirst(story, text, known, w, today);
            if (settled != null) user += "\n\n# " + settled;
        }
        String system = StoryPrompts.SPACE_CHAT + "\n\n# The world\n" + cut(premiseOf(story), 2500);
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply reply;
        usageTracker.start();
        try {
            reply = gemini.json(story.getAiModel(), "story-chat", system, user, CHAT_SCHEMA, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply.class, CHAT_TOKENS);
        } finally {
            usageTracker.finish(null, null);
        }
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer> answers = CultivationChat.kept(reply == null ? null : reply.replies(), in, called);
        if (answers.isEmpty()) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Nobody answered. Say it again.");
        // v2: a hand-over counts only when the talk shows it taken (story 75: Zhao Hu refused the copper, and it was paid)
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed> handedOk = reply == null || reply.handed() == null ? List.of()
                : extrasOf(story).ledgerOrEmpty().world() == null ? reply.handed()
                : takenHandOvers(story, text, answers, reply.handed());
        int seq = all.isEmpty() ? 0 : all.get(all.size() - 1).getSeq();
        List<String> lines = new ArrayList<>();
        String threadKey = key;
        boolean burn = burnTalisman;
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null) return;
            int minute = c.minuteNow();
            int day = today == null ? 0 : today;
            chats.save(chatLine(s, threadKey, s.getAvatarName(), null, text, day, minute, seq));
            for (var a : answers) {
                var p = CultivationChat.personNamed(in, a.name());
                chats.save(chatLine(s, threadKey, a.name(), p == null ? null : p.cardId(), a.text(), day, minute, seq));
            }
            // The clock: 2 minutes and one for each who answered, up to 5 (§6)
            int total = minute + CultivationChat.minutes(answers.size());
            int newDay = day + total / Cultivation.DAY_MINUTES;
            int newMinute = total % Cultivation.DAY_MINUTES;
            CultState next = new CultState(c.hero(), c.people(), newMinute, c.startAgeDays(), c.grownDay(), c.log(), c.news(), c.fight(),
                    c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
            if (burn) {
                var t = CultivationChat.transmissionTalisman(next);
                if (t != null) {
                    List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item> items = new ArrayList<>();
                    for (var i : next.hero().itemsOrEmpty()) {
                        if (i != t) items.add(i);
                        else if (i.countNow() > 1) items.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item(i.name(), i.kind(), i.step(), i.quality(), i.countNow() - 1));
                    }
                    next = next.withHero(Cultivation.withItems(next.hero(), items));
                    lines.add("Burned a " + t.name() + " to reach " + String.join(", ", in.stream().map(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson::name).toList()));
                }
            }
            // Asked to move in or stay, and they said yes: the rules of his place decide (§9)
            boolean atHome = next.space() != null && (next.visiting() == null || !next.visiting().insideNow());
            if (reply != null && reply.invited() != null && atHome) {
                for (var inv : reply.invited()) {
                    if (inv == null || !Boolean.TRUE.equals(inv.accepted())) continue;
                    var p = CultivationChat.personNamed(in, inv.name());
                    StoryCast.Card card = p == null ? null : cards.stream().filter(k -> p.cardId() != null && p.cardId().equals(k.id)).findFirst().orElse(null);
                    if (card == null) continue;
                    Object[] r = CultivationSpace.invited(next.space(), card, inv.as(), Boolean.TRUE.equals(inv.ownerAgreed()));
                    next = next.withSpace((com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space) r[0]);
                    if (r[1] != null) lines.add(String.valueOf(r[1]));
                }
            }
            // Money and things handed over in the talk, by the story's own rules; never in a far talk (the 1 Dec QA)
            boolean far = threadKey.startsWith("s:");
            long moneyBefore = CultivationRules.copperValue(next.hero().moneyOrZero());
            List<String> handedItems = new ArrayList<>();
            List<String> foughtWith = new ArrayList<>();
            if (!far && reply != null && !handedOk.isEmpty()) {
                List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> fx = CultivationChat.handed(handedOk, text);
                for (var e : fx) if ("item".equals(e.type()) && e.what() != null) handedItems.add(e.what());
                if (!fx.isEmpty()) {
                    CultivationEffects.Result r = CultivationEffects.apply(story.getId(), next, fx, cards, newDay, text);
                    next = r.state();
                    lines.addAll(r.lines());
                    lines.addAll(r.reconcile());
                }
            }
            // Guests who go now: only visitors of his own home or place, never its residents, nor his host's people
            if (!far && reply != null && reply.leaving() != null && !reply.leaving().isEmpty()) {
                boolean inPlace = CultivationProperty.inOne(next, l.standingOrEmpty()) != null;
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space where = atHome ? next.space() : inPlace ? next.visiting() : null;
                if (where != null) {
                    var gone = CultivationChat.withoutLeaving(where, in, reply.leaving(), lines);
                    if (gone != where) next = atHome ? next.withSpace(gone) : next.withVisiting(gone);
                }
            }
            // A fight in the talk: settled by the story's own fight code, with the rolls the talk was given (the player, 1 Dec)
            if (!far && reply != null && reply.fight() != null && Boolean.TRUE.equals(reply.fight().happened())) {
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate fu = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate(null, null, null, null, reply.fight(), null, null, null, null, null, null, null);
                String said = answers.stream().map(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer::text).collect(java.util.stream.Collectors.joining(" "));
                Cultivation.Applied fought = Cultivation.apply(story.getId(), next, fu, newDay, newDay, cards, Cultivation.rolled(story.getId(), rollSeq), text, said);
                next = fought.state();
                lines.addAll(fought.lines());
                if (reply.fight().against() != null) foughtWith.addAll(reply.fight().against());
                if (Cultivation.syncCards(next, cards)) saveCards(s, cards, List.of());
            }
            // Feelings the talk changed, as the story's relation effects
            if (!far && reply != null && reply.feelings() != null && !reply.feelings().isEmpty()) {
                List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> rel = new ArrayList<>();
                for (var f : reply.feelings()) {
                    if (f == null || f.name() == null || f.closeness() == null || CultivationChat.personNamed(in, f.name()) == null) continue;
                    rel.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("relation", "event", f.name(), null, null, null, null, "gain", f.closeness().doubleValue(), null, null,
                            null, null, "chat", null, null));
                }
                if (!rel.isEmpty()) {
                    CultivationEffects.Result r = CultivationEffects.apply(story.getId(), next, rel, cards, newDay, text);
                    next = r.state();
                    lines.addAll(r.lines());
                }
            }
            // B: the cards follow the talk as it goes, and what is asked of him waits on his answer (the player, 2 Dec)
            talkUpdates(s, cards, in, reply, threadKey, day, minute, seq, lines);
            List<String> logs = new ArrayList<>(next.logOrEmpty());
            for (String ln : lines) logs.add(dateOfDay(newDay) + " " + Cultivation.clockText(newMinute) + " " + ln);
            if (!lines.isEmpty()) next = new CultState(next.hero(), next.people(), next.minute(), next.startAgeDays(), next.grownDay(),
                    logs.size() > 40 ? logs.subList(logs.size() - 40, logs.size()) : logs, next.news(), next.fight(), next.space(), next.visiting(),
                    next.at(), next.settings(), next.inbox(), next.fx(), next.boost());
            // They said yes to moving: to that place of his, as its rooms and his right to it allow
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st6 = l.standingOrEmpty();
            if (moveTo != null && reply != null && reply.going() != null) {
                List<Long> yes = new ArrayList<>();
                for (var p : asking) {
                    boolean said = reply.going().stream().anyMatch(g -> g != null && Boolean.TRUE.equals(g.yes()) && CultivationChat.personNamed(List.of(p), g.name()) != null);
                    if (said && p.cardId() != null) yes.add(p.cardId());
                }
                if (!yes.isEmpty()) {
                    CultivationProperty.Changed mv = CultivationProperty.moved(next, st6, yes, moveTo, cards);
                    if (mv.refused() != null) lines.add(mv.refused());
                    else {
                        next = mv.state();
                        st6 = mv.standing();
                        lines.add(mv.line());
                    }
                }
            }
            // A deed people will talk about, as the story's fame
            if (!far && reply != null && reply.fame() != null && !reply.fame().isBlank()) {
                List<String> famed = new ArrayList<>();
                st6 = CultivationStanding.famed(st6, List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("fame", "event", null, reply.fame(), reply.fame(), null, null, "gain",
                        null, null, null, null, null, "chat", null, null)), famed, newDay);
                lines.addAll(famed);
            }
            // What the game counted, kept with the talk: lines he sees, and a record so his /leave can't count it again (1 Dec QA)
            for (String ln : lines) chats.save(chatLine(s, threadKey, CultivationChat.GAME, null, ln, day, minute, seq));
            CultivationChat.Counted counted = new CultivationChat.Counted(CultivationRules.copperValue(next.hero().moneyOrZero()) - moneyBefore,
                    List.copyOf(handedItems), List.copyOf(foughtWith));
            if (!counted.isEmpty()) chats.save(chatLine(s, threadKey, CultivationChat.COUNTED, null, GameDefs.write(counted), day, minute, seq));
            Ledger after = l.withCultivation(final_(next)).withToday(dateOfDay(newDay)).withStanding(CultivationProperty.synced(next, st6));
            // v2: what the talk handed over is the chat's own event in the world, so /leave's report of it is the same one (R3)
            if (l.world() != null && !far && reply != null) {
                List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> handedFx = handedOk.isEmpty()
                        ? List.of() : CultivationChat.handed(handedOk, text);
                after = after.withWorld(CultivationWorld.recordChat(CultivationWorld.syncCards(l.world(), cards), handedFx, foughtWith, newDay, newMinute));
            }
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), next, newDay), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), after)));
            stories.save(s);
        }));
        // Each one asked: yes or no as they said it; no clear answer is a no (nobody is taken along without saying so)
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Going> going = new ArrayList<>();
        for (var p : asking) {
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Going g = reply == null || reply.going() == null ? null : reply.going().stream()
                    .filter(x -> x != null && CultivationChat.personNamed(List.of(p), x.name()) != null).findFirst().orElse(null);
            going.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Going(p.name(), g != null && Boolean.TRUE.equals(g.yes()), g == null ? null : g.condition()));
        }
        log.info("Story {}: chat in {}: {} answered{}{}", story.getId(), key, answers.size(), lines.isEmpty() ? "" : " " + lines,
                going.isEmpty() ? "" : " going " + going);
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, null, null, going.isEmpty() ? null : going);
    }

    /**
     * B (the player, 2 Dec): what a talk changed in the people in it reaches their cards as it is said (how they feel about
     * him, mood, what they learned, bonds, wants, manner, death), by the memory step's own card code; what someone asks of
     * him is kept as waiting on his answer, and an answer settles it. lines: what he sees of it.
     */
    private void talkUpdates(DtStory s, List<StoryCast.Card> cards, List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> in,
                             com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply reply, String thread, int day, int minute, int seq,
                             List<String> lines) {
        if (reply == null) return;
        var people = CultivationChat.castUpdates(reply.people(), in);
        if (!people.isEmpty()) {
            StoryCast.applyPeople(s.getId(), cards, people, seq, true);
            saveCards(s, cards, List.of());
            log.info("Story {}: chat updated {} card(s): {}", s.getId(), people.size(),
                    reply.people().stream().filter(java.util.Objects::nonNull).map(p -> p.name() + (p.feeling() == null ? "" : " (" + p.feeling() + ")")).toList());
        }
        var open = CultivationChat.openAsks(chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(s.getId()));
        if (reply.answered() != null) {
            for (String name : reply.answered()) {
                if (name == null) continue;
                var a = open.stream().filter(o -> o.name().equalsIgnoreCase(name.trim())).findFirst().orElse(null);
                if (a == null) continue;
                chats.save(chatLine(s, thread, CultivationChat.ANSWERED, null, a.name() + "|" + a.what(), day, minute, seq));
            }
        }
        if (reply.asks() != null) {
            for (var a : reply.asks()) {
                if (a == null || a.name() == null || a.what() == null || a.what().isBlank()) continue;
                var p = CultivationChat.personNamed(in, a.name());
                if (p == null) continue;
                chats.save(chatLine(s, thread, CultivationChat.ASK, p.cardId(), p.name() + "|" + a.what().trim(), day, minute, seq));
                lines.add("⏳ " + p.name() + " is waiting for his answer: " + a.what().trim());
            }
        }
    }

    private DtStoryChat chatLine(DtStory s, String thread, String speaker, Long cardId, String text, int day, int minute, int seq) {
        DtStoryChat r = new DtStoryChat();
        r.setStory(s);
        // the place it is said in, so each place keeps its talks for good (the player, 2 Dec)
        CultState here = extrasOf(s).ledgerOrEmpty().cultivation();
        if (here != null && here.here() != null && here.here().name() != null) r.setPlace(cut(here.here().name(), 200));
        r.setThread(thread);
        r.setSpeaker(cut(speaker, 150));
        r.setCardId(cardId);
        r.setContent(text);
        r.setDay(day);
        r.setMinute(minute);
        r.setSeq(seq);
        return r;
    }

    private static String tailOf(String text, int max) {
        if (text == null) return null;
        return text.length() <= max ? text : "…" + text.substring(text.length() - max);
    }

    private static final int CHAT_TOKENS = 2500;
    private static final Map<String, Object> CHAT_SCHEMA = obj(ordered(
            "replies", Map.of("type", "array", "items", obj(ordered("name", Map.of("type", "string"), "text", Map.of("type", "string")),
                    List.of("name", "text"))),
            "invited", Map.of("type", "array", "items", obj(ordered("name", Map.of("type", "string"), "as", Map.of("type", "string"),
                    "accepted", Map.of("type", "boolean"), "ownerAgreed", Map.of("type", "boolean")), List.of("name", "as", "accepted"))),
            "going", Map.of("type", "array", "items", obj(ordered("name", Map.of("type", "string"), "yes", Map.of("type", "boolean"),
                    "condition", Map.of("type", "string")), List.of("name", "yes"))),
            "handed", Map.of("type", "array", "items", obj(ordered("type", Map.of("type", "string"), "direction", Map.of("type", "string"),
                    "from", Map.of("type", "string"), "what", Map.of("type", "string"), "count", Map.of("type", "integer"),
                    "coins", obj(ordered("copper", Map.of("type", "integer"), "silver", Map.of("type", "integer"), "gold", Map.of("type", "integer"),
                            "low", Map.of("type", "integer"), "mid", Map.of("type", "integer"), "high", Map.of("type", "integer"),
                            "top", Map.of("type", "integer")), List.of()), "forced", Map.of("type", "boolean")), List.of("type", "direction"))),
            "leaving", Map.of("type", "array", "items", Map.of("type", "string")),
            "fight", obj(ordered("happened", Map.of("type", "boolean"), "against", Map.of("type", "array", "items", Map.of("type", "string")),
                    "realmOfUnnamed", Map.of("type", "string"), "result", Map.of("type", "string"), "fate", Map.of("type", "string"),
                    "artsUsed", Map.of("type", "array", "items", Map.of("type", "string"))), List.of("happened")),
            "feelings", Map.of("type", "array", "items", obj(ordered("name", Map.of("type", "string"), "closeness", Map.of("type", "integer")),
                    List.of("name", "closeness"))),
            "fame", Map.of("type", "string"),
            "people", Map.of("type", "array", "items", obj(ordered("name", Map.of("type", "string"), "feeling", Map.of("type", "string"), "mood", Map.of("type", "string"),
                    "learned", Map.of("type", "array", "items", Map.of("type", "string")), "bondWith", Map.of("type", "string"), "bond", Map.of("type", "string"), "bondWhy", Map.of("type", "string"), "want", Map.of("type", "string"),
                    "nature", Map.of("type", "string"), "natureWhy", Map.of("type", "string"), "died", Map.of("type", "boolean")), List.of("name"))),
            "asks", Map.of("type", "array", "items", obj(ordered("name", Map.of("type", "string"), "what", Map.of("type", "string")), List.of("name", "what"))),
            "answered", Map.of("type", "array", "items", Map.of("type", "string"))),
            List.of("replies", "invited", "going"));

    // ----- Cultivation Life: the System (phase 4) -----

    /** Picks one of a milestone's or a simulation's three rewards; the code applies it. */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult systemPick(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemRequest request) {
        if (request == null || request.storyId() == null || request.id() == null || request.option() == null) throw bad("Pick a reward.");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        List<String> lines = new ArrayList<>();
        String[] why = {null};
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState sys = l.system();
            CultState c = l.cultivation();
            if (sys == null || c == null) {
                why[0] = "This story has no System.";
                return;
            }
            Integer today = dayNumber(l.today());
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Milestone m = sys.pendingOrEmpty().stream().filter(p -> request.id().equals(p.id())).findFirst().orElse(null);
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation sim = sys.simsOrEmpty().stream().filter(p -> request.id().equals(p.id())).findFirst().orElse(null);
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Boon> options = m != null ? m.options() : sim != null && sim.chosen() == null ? sim.options() : null;
            if (options == null || options.isEmpty()) {
                why[0] = "That reward isn't waiting any more.";
                return;
            }
            int i = request.option();
            if (i < 0 || i >= options.size()) {
                why[0] = "Pick one of the three.";
                return;
            }
            // A reward that would give him nothing stays waiting
            String no = CultivationSystem.refusal(c, options.get(i));
            if (no != null) {
                why[0] = no;
                return;
            }
            CultivationSystem.Taken t = CultivationSystem.take(c, options.get(i), today);
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Milestone> pending = new ArrayList<>(sys.pendingOrEmpty());
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation> sims = new ArrayList<>(sys.simsOrEmpty());
            if (m != null) pending.remove(m);
            else sims.set(sims.indexOf(sim), new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation(sim.id(), sim.why(), sim.realm(), sim.day(), sim.lines(), sim.options(),
                    options.get(i).title()));
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState next = CultivationSystem.logged(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState(sys.highest(), pending, sims, sys.log(), sys.regions()), t.line(), today);
            lines.add(t.line());
            log.info("Story {}: System: {}", s.getId(), t.line());
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), t.state(), today), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), l.withCultivation(final_(t.state())).withSystem(next))));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** Runs a waiting Life Simulation: one AI call for its lines; the code draws its three rewards, one step above a milestone's. */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult systemSimulate(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemRequest request) {
        if (request == null || request.storyId() == null || request.id() == null) throw bad("Which simulation?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        Ledger l0 = extrasOf(story).ledgerOrEmpty();
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState sys0 = l0.system();
        CultState c0 = l0.cultivation();
        if (sys0 == null || c0 == null) throw bad("This story has no System.");
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation sim0 = sys0.simsOrEmpty().stream().filter(p -> request.id().equals(p.id())).findFirst().orElse(null);
        if (sim0 == null) throw bad("That simulation isn't there.");
        if (!sim0.linesOrEmpty().isEmpty()) return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(story), List.of(), null);
        Integer today = dayNumber(l0.today());
        List<StoryCast.Card> cards = cardsOf(story.getId());
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet h = c0.hero();
        double age = Cultivation.ageYears(h, today, c0);
        StringBuilder user = new StringBuilder("# The world\n").append(cut(premiseOf(story), 3500))
                .append("\n\n# Him now\n").append(story.getAvatarName()).append(", age ").append(Cultivation.ageText(age)).append(": ")
                .append(CultivationRules.realmName(h.realmNow(), h.stageNow())).append("; root: ").append(Cultivation.rootHidden(c0) ? "untested (unknown: never name it)" : Cultivation.rootName(h.root()))
                .append(h.physique() == null ? "" : "; body: " + CultivationRules.physiqueText(h.physique()))
                .append(h.method() == null ? "; no cultivation method yet" : "; method: " + h.method())
                .append("; lifespan of his realm: ").append(CultivationRules.lifespan(h.realmNow())).append(" years.");
        String family = CultivationSpace.familyLine(c0, cards);
        if (family != null) user.append("\n").append(family);
        if (story.getAvatarPower() != null) user.append("\nHis background: ").append(story.getAvatarPower()).append(".");
        user.append("\n\n# People on cards (real in this world)\n");
        int n = 0;
        for (StoryCast.Card k : cards) {
            if (StoryCast.DEAD.equals(k.status) || n++ >= 20) continue;
            user.append("- ").append(StoryCast.display(k)).append(k.role == null ? "" : ": " + k.role).append(k.level == null ? "" : " (" + k.level + ")").append("\n");
        }
        user.append("\n# This simulation\n").append(sim0.why()).append(". Simulate from age ").append((int) Math.floor(age)).append(".");
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Boon> drawn = CultivationSystem.rewards(story.getId(), h, Math.max(1, h.realmNow()), Math.max(1, h.stageNow()),
                1000 + (sim0.realm() == null ? 0 : sim0.realm()), 3, blessingsOn(c0));
        List<String> toName = CultivationSystem.toName(drawn);
        if (!toName.isEmpty()) {
            user.append("\n\n# System rewards to name (in names)\n");
            for (int i = 0; i < toName.size(); i++) user.append(i + 1).append(". ").append(toName.get(i)).append("\n");
        }
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SimLines out;
        usageTracker.start();
        try {
            out = gemini.json(story.getAiModel(), "story-simulator", StoryPrompts.LIFE_SIMULATOR, user.toString(), SIM_SCHEMA, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SimLines.class, 2000);
        } finally {
            usageTracker.finish(null, null);
        }
        List<String> lines = out == null || out.lines() == null ? List.of()
                : out.lines().stream().filter(x -> x != null && !x.isBlank()).map(String::trim).limit(16).toList();
        if (lines.size() < 3) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "The simulation flickered out. Run it again.");
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Boon> options = CultivationSystem.renamed(drawn, parsedNames(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SimLines(out == null ? null : out.names())));
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState sys = l.system();
            if (sys == null) return;
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation> sims = new ArrayList<>(sys.simsOrEmpty());
            for (int i = 0; i < sims.size(); i++) {
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation sm = sims.get(i);
                if (sm.id().equals(sim0.id()) && sm.linesOrEmpty().isEmpty()) {
                    sims.set(i, new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation(sm.id(), sm.why(), sm.realm(), today, lines, options, null));
                }
            }
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withSystem(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState(sys.highest(), sys.pending(), sims, sys.log(), sys.regions())))));
            stories.save(s);
        }));
        log.info("Story {}: Life Simulation {} ran ({} lines)", story.getId(), sim0.id(), lines.size());
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), List.of(), null);
    }

    /** Milestones in after that weren't in before. */
    private static List<String> newMilestones(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState before, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState after) {
        if (after == null) return List.of();
        java.util.Set<String> had = new java.util.HashSet<>();
        if (before != null) for (var m : before.pendingOrEmpty()) had.add(m.id());
        return after.pendingOrEmpty().stream().map(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Milestone::id).filter(id -> !had.contains(id)).toList();
    }

    /**
     * Names the art or method of these milestones in the world's style (one AI call for all of them); the code keeps
     * their type, element and grade. A failure leaves the typed names; a reward already taken keeps the name it had.
     */
    private void nameMilestones(Long storyId, List<String> ids) {
        try {
            DtStory story = load(storyId);
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState sys = extrasOf(story).ledgerOrEmpty().system();
            if (sys == null) return;
            List<String> wanted = new ArrayList<>();
            List<String> owners = new ArrayList<>();
            for (var m : sys.pendingOrEmpty()) {
                if (!ids.contains(m.id())) continue;
                for (String w : CultivationSystem.toName(m.options())) {
                    wanted.add(w);
                    owners.add(m.id());
                }
            }
            if (wanted.isEmpty()) return;
            StringBuilder user = new StringBuilder("# The world\n").append(cut(premiseOf(story), 2500)).append("\n\n# Name these\n");
            for (int i = 0; i < wanted.size(); i++) user.append(i + 1).append(". ").append(wanted.get(i)).append("\n");
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SimLines got;
            usageTracker.start();
            try {
                got = gemini.json(story.getAiModel(), "story-namer", StoryPrompts.SYSTEM_NAMER, user.toString(), NAMES_SCHEMA, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SimLines.class, 800);
            } finally {
                usageTracker.finish(null, null);
            }
            List<String[]> names = parsedNames(got);
            if (names.isEmpty()) return;
            tx.executeWithoutResult(st -> stories.findById(storyId).ifPresent(s -> {
                StoryExtras x = extrasOf(s);
                Ledger l = x.ledgerOrEmpty();
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState now = l.system();
                if (now == null) return;
                int k = 0;
                for (String id : ids) {
                    List<String[]> mine = new ArrayList<>();
                    for (int i = 0; i < owners.size() && k + mine.size() < names.size(); i++) if (owners.get(i).equals(id)) mine.add(names.get(i));
                    now = CultivationSystem.renamed(now, id, mine);
                }
                s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                        x.arc(), x.arcSeq(), l.withSystem(now))));
                stories.save(s);
            }));
            log.info("Story {}: named {} System reward(s): {}", storyId, names.size(), names.stream().map(n -> n[0]).toList());
        } catch (RuntimeException e) {
            log.warn("Story {}: naming the System's rewards failed, the typed names stay: {}", storyId, e.getMessage());
        }
    }

    /** "Name — what it does" lines into {name, line}. */
    private static List<String[]> parsedNames(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SimLines got) {
        List<String[]> out = new ArrayList<>();
        if (got == null || got.lines() == null) return out;
        for (String l : got.lines()) {
            if (l == null) continue;
            String t = l.trim().replaceFirst("^\\d+[.)]\\s*", "");
            int cut = t.indexOf(" — ");
            if (cut < 0) cut = t.indexOf(" - ");
            if (cut < 0) cut = t.indexOf(": ");
            out.add(cut < 0 ? new String[]{t, null} : new String[]{t.substring(0, cut).trim(), t.substring(cut + 3).trim()});
        }
        return out;
    }

    private static final Map<String, Object> NAMES_SCHEMA = obj(ordered(
            "lines", Map.of("type", "array", "items", Map.of("type", "string"))), List.of("lines"));

    /** The names of the conditions on him, so the System doesn't offer a blessing he already has. */
    private static java.util.Set<String> blessingsOn(CultState c) {
        java.util.Set<String> out = new java.util.HashSet<>();
        if (c != null) for (var k : c.fxOrEmpty().conditionsOrEmpty()) out.add(k.name());
        // An untested root: the System's rewards neither name it nor lean on its element
        if (Cultivation.rootHidden(c)) out.add(CultivationSystem.ROOT_HIDDEN);
        return out;
    }

    private static final Map<String, Object> SIM_SCHEMA = obj(ordered(
            "lines", Map.of("type", "array", "items", Map.of("type", "string")),
            "names", Map.of("type", "array", "items", Map.of("type", "string"))), List.of("lines", "names"));

    /** Cultivation Life: every past stay's talks, kept for good, with their pictures and clips (the player, 2 Dec). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatHistory chatHistory(Long storyId, String place) {
        if (storyId == null) throw bad("Which story is this for?");
        DtStory story = load(storyId);
        Map<Long, Long> pictures = new java.util.HashMap<>(), clips = new java.util.HashMap<>();
        for (Object[] r : images.latestByChat(storyId)) pictures.put((Long) r[0], (Long) r[1]);
        for (Object[] r : videos.latestByChat(storyId)) clips.put((Long) r[0], (Long) r[1]);
        return CultivationChat.history(chats.findByStoryIdAndKeptSeqIsNotNullOrderByIdAsc(storyId), cardsOf(storyId), story.getAvatarName(),
                blank(place) ? null : place.trim(), pictures, clips);
    }

    /** A chat line as a scene to picture or animate (the player, 30 Nov): the line, the talk before it, where he is. */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatScene chatScene(Long storyId, Long chatId) {
        if (storyId == null || chatId == null) throw bad("Which line is this for?");
        DtStory story = load(storyId);
        DtStoryChat line = chats.findById(chatId).filter(r -> r.getStory().getId().equals(story.getId())).orElseThrow(() -> bad("That line is gone."));
        if (CultivationChat.gameRow(line)) throw bad("That is the game's note, not something said.");
        CultState c = extrasOf(story).ledgerOrEmpty().cultivation();
        String place = c == null || c.here() == null ? null : c.here().name();
        List<DtStoryChat> stay = chats.findByStoryIdOrderByIdAsc(storyId);
        // The hero isn't drawn: a line of his pictures whoever he speaks to
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatScene(storyId, chatId, line.getSeq(), CultivationChat.scene(line, stay, place, story.getAvatarName(),
                c == null ? 30 : Cultivation.ageYears(c.hero(), dayNumber(extrasOf(story).ledgerOrEmpty().today()), c)),
                line.getCardId() == null ? null : line.getSpeaker());
    }

    /**
     * His state with nothing left to undo: after what the undo snapshot doesn't hold (the store at home, his places, an auction)
     * or a roll that is final (a raid). The 30 Nov QA: undo after putting a thing away gave it back while the store kept it.
     */
    /** What an action did, in a few words, for the Undo button: its first line, as the log shows it. */
    /**
     * Cultivation Life: his age beside his role, so the keeper rewrites a role he has outgrown (the 1 Dec QA: "Infant heir" at
     * six, since years pass in his space with no story turn to notice them).
     */
    /**
     * Cultivation Life: his home and places by their exact names, for the memory step's "at" (the player, 1 Dec: "Lin
     * Family Hut" for "the Lin farmhouse" left him with no door).
     */
    private static String homeNames(Ledger l) {
        CultState c = l.cultivation();
        if (c == null || c.space() == null) return "";
        StringBuilder b = new StringBuilder("\n\n# His home and places\nHis home is \"").append(c.space().name()).append("\"");
        for (var p : l.standingOrEmpty().propertiesOrEmpty()) b.append("; his place \"").append(p.space().name()).append("\"");
        return b.append(". Whenever he is at one of them, at.place is that exact name, not another word for it.").toString();
    }

    private static String roleAge(Ledger l) {
        CultState c = l.cultivation();
        if (c == null || c.hero() == null) return "";
        double age = Cultivation.ageYears(c.hero(), dayNumber(l.today()), c);
        String role = l.role() == null ? "" : l.role().toLowerCase(Locale.ROOT);
        // A soft hint wasn't enough (the 1 Dec QA: still "Infant heir" at sixteen): an outgrown role is named as such
        boolean outgrown = age >= 3 && role.matches(".*\\b(infant|baby|newborn|babe)\\b.*")
                || age >= 6 && role.matches(".*\\btoddler\\b.*")
                || age >= 16 && role.matches(".*\\b(child|boy|young son)\\b.*");
        return outgrown ? "\n⚠ This role is out of date: he is " + Cultivation.ageText(age) + " now. Write role this time, for who he is today."
                : " (written earlier; he is " + Cultivation.ageText(age) + " now)";
    }

    private static String undoLabel(List<String> lines) {
        String first = lines == null || lines.isEmpty() ? "an action" : lines.get(0).replace("\t", " ").replace("\n", " ").trim();
        int colon = first.indexOf(':');
        if (colon > 0 && colon < 40) first = first.substring(0, colon);
        // "Practised X 40 h over 2 days → Initial 66.7%": the action and its hours are enough
        first = first.replaceFirst(" over \\d[\\d,]* days?.*$", "").replaceFirst(" → .*$", "");
        return first.length() > 40 ? first.substring(0, 39) + "…" : first;
    }

    private static CultState final_(CultState c) {
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx f = c.fxOrEmpty();
        if (f.undoOrEmpty().isEmpty()) return c;
        return c.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(f.closeness(), f.welcome(), f.facts(), f.conditions(), f.itemMods(), f.itemCures(), f.sect(),
                f.rank(), f.stipendDay(), f.ended(), List.of(), f.actionsNow()));
    }

    /** Cultivation Life: undoes his last action in his space, back to the state before it (one of the last five). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceUndo(
            com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            List<String> undo = c == null ? List.of() : c.fxOrEmpty().undoOrEmpty();
            if (undo.isEmpty()) {
                why[0] = "Nothing to undo since the last story turn.";
                return;
            }
            String last = undo.get(undo.size() - 1);
            int cut = last.indexOf('\n');
            String day = cut <= 0 ? null : last.substring(0, cut).split("\t", 2)[0];
            CultState prev = GameDefs.read(last.substring(cut + 1), CultState.class);
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx pf = prev.fxOrEmpty();
            List<String> rest = new ArrayList<>(undo.subList(0, undo.size() - 1));
            prev = prev.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(pf.closeness(), pf.welcome(), pf.facts(), pf.conditions(), pf.itemMods(), pf.itemCures(), pf.sect(), pf.rank(),
                    pf.stipendDay(), pf.ended(), List.copyOf(rest), Math.max(0, c.fxOrEmpty().actionsNow() - 1)));
            log.info("Story {}: undid a space action (back to {})", s.getId(), day);
            Ledger back = l.withCultivation(prev);
            if (l.system() != null) back = back.withSystem(CultivationSystem.undone(l.system(), prev.hero()));
            if (day != null && !day.isBlank()) back = back.withToday(day);
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), prev, dayNumber(day)), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), back)));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())),
                why[0] == null ? List.of("Undone") : List.of(), why[0]);
    }

    /** Cultivation Life: answers the door to a visitor who came while he was busy (step 5). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult door(
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.DoorRequest request) {
        if (request == null || request.storyId() == null || request.cardId() == null) throw bad("Who is at the door?");
        DtStory story = load(request.storyId());
        awaitMemory(story.getId());
        String[] why = {null};
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            CultState next = c == null ? null : CultivationSpace.answered(c, request.cardId(), Boolean.TRUE.equals(request.letIn()), cardsOf(s.getId()));
            if (next == null) {
                why[0] = "Nobody is at the door.";
                return;
            }
            log.info("Story {}: the door: card {} {}", s.getId(), request.cardId(), Boolean.TRUE.equals(request.letIn()) ? "let in" : "sent away");
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withCultivation(final_(next)))));
            stories.save(s);
        }));
        if (why[0] == null) {
            if (Boolean.TRUE.equals(request.letIn())) {
                // B: a guest let in says at once why they came (the player, 2 Dec)
                occasionTalk(story.getId(), List.of(request.cardId()),
                        "He has just opened his door and let them in. They step inside and, after a greeting as they would give it, say why they came: "
                                + "from who they are, what they want, how they feel about him, anything owed or open between them, and what is going on in their own "
                                + "life (missing him, a request, news, a warning, collecting what is owed, a duty their role gives them, or simply a visit).",
                        "The one he let in speaks first: a greeting and their business, 1 to 3 sentences. If they ask or demand something of him, list it in asks.");
            } else {
                // turned away at the door: they know it, as anyone would
                List<StoryCast.Card> cards = cardsOf(story.getId());
                StoryCast.applyPeople(story.getId(), cards, List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson(
                        String.valueOf(request.cardId()), null, null, null, null, null, null, null, null, null, null, null, null, null,
                        List.of(new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastKnow("he turned them away at his door without letting them in", "was there")),
                        null, null, null)), lastSeq(story.getId()), true);
                tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> saveCards(s, cards, List.of())));
            }
        }
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), List.of(), why[0]);
    }

    private static final int JUDGE_TOKENS = 800;
    private static final int JUDGE_AT_ONCE = 15;

    /**
     * Cultivation Life (the player, 2 Dec): the place in the world of everyone not yet judged or whose role changed, from
     * their role and the world, for their wealth; "unsure" where the role doesn't tell. One small call, only when someone
     * needs it; a failure leaves them at the middle of their range.
     */
    private Map<Long, String> judgeTiers(DtStory story) {
        try {
            Ledger l = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty();
            if (l.cultivation() == null) return Map.of();
            List<StoryCast.Card> cards = cardsOf(story.getId());
            Integer today = dayNumber(l.today());
            CultState known = Cultivation.withPeople(l.cultivation(), cards, today);
            List<StoryCast.Card> due = cards.stream()
                    .filter(k -> k.id != null && !StoryCast.DEAD.equals(k.status) && Cultivation.sheetOf(known.peopleOrEmpty(), k.id) != null)
                    .filter(k -> k.wealthTier == null || k.tierRole != null && k.role != null && !k.role.equals(k.tierRole))
                    .limit(JUDGE_AT_ONCE).toList();
            if (due.isEmpty()) return Map.of();
            CultivationWealth.Judged j = gemini.json(story.getAiModel(), "story-wealth", CultivationWealth.JUDGE_SYSTEM,
                    CultivationWealth.judgeInput(cut(premiseOf(story), 2500), due, known.peopleOrEmpty()), CultivationWealth.judgeSchema(),
                    CultivationWealth.Judged.class, JUDGE_TOKENS);
            Map<Long, String> out = new LinkedHashMap<>();
            if (j != null && j.people() != null) for (var p : j.people()) if (p != null && p.id() != null && p.tier() != null) out.put(p.id(), p.tier());
            for (var k : due) out.putIfAbsent(k.id, "unsure");
            log.info("Story {}: places in the world: {}", story.getId(), out);
            return out;
        } catch (RuntimeException e) {
            log.warn("Story {}: places in the world not judged, the middle for now: {}", story.getId(), e.getMessage());
            return Map.of();
        }
    }

    /** B: what the people still here asked of him and he hasn't answered, with their cards. */
    private List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk> waitingHere(Long storyId) {
        try {
            DtStory story = load(storyId);
            Ledger l = extrasOf(story).ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null || c.here() == null) return List.of();
            List<StoryCast.Card> cards = cardsOf(storyId);
            Integer today = dayNumber(l.today());
            CultState known = Cultivation.withPeople(Cultivation.dated(c, today), cards, today);
            if (known.space() != null) known = known.withSpace(CultivationSpace.withCards(known.space(), cards));
            var v = CultivationSpace.view(storyId, known, cards, today, l.chaptersOrEmpty(), null);
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> here = v == null ? List.of() : v.people();
            return CultivationChat.openAsks(chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(storyId)).stream()
                    .filter(a -> CultivationChat.personNamed(here, a.name()) != null).toList();
        } catch (RuntimeException e) {
            log.warn("Story {}: couldn't read what waits on his answer: {}", storyId, e.getMessage());
            return List.of();
        }
    }

    static String waitingWarning(List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk> waiting) {
        return String.join(" ", waiting.stream().map(a -> a.name() + " is waiting for his answer: " + a.what() + ".").toList());
    }

    /**
     * B: he turned to something else with their asks unanswered: they react in the talk as they would (and may leave), it
     * is kept as ignored, they think one step less of him, and the narrator hears of it. returns what he sees.
     */
    private List<String> ignored(Long storyId, List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk> waiting, String instead) {
        List<StoryCast.Card> cards = cardsOf(storyId);
        List<Long> ids = new ArrayList<>();
        Map<String, Integer> before = new java.util.HashMap<>();
        CultState was = extrasOf(load(storyId)).ledgerOrEmpty().cultivation();
        for (var a : waiting) {
            StoryCast.Card k = StoryCast.find(cards, a.name());
            if (k != null && k.id != null) ids.add(k.id);
            if (k != null && was != null) before.put(a.name(), CultivationEffects.closeness(was, k));
        }
        List<String> lines = new ArrayList<>(occasionTalk(storyId, ids,
                "Without answering what they asked of him (" + String.join("; ", waiting.stream().map(a -> a.name() + ": " + a.what()).toList())
                        + "), he turns away and " + instead + ".",
                "Each one left unanswered reacts as they would, in one line (hurt, angry, patient, a parting word, a warning they will be back, a "
                        + "note left behind); they may leave, in leaving. In people, how they feel about him now. Nobody attacks him for it."));
        int seq = lastSeq(storyId);
        tx.executeWithoutResult(st -> stories.findById(storyId).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null) return;
            Integer today = dayNumber(l.today());
            int day = today == null ? 0 : today;
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> cooler = new ArrayList<>();
            List<String> news = new ArrayList<>(c.newsOrEmpty());
            for (var a : waiting) {
                chats.save(chatLine(s, CultivationChat.GROUP, CultivationChat.IGNORED, null, a.name() + "|" + a.what(), day, c.minuteNow(), seq));
                StoryCast.Card k = StoryCast.find(cards, a.name());
                // one step cooler, unless their reaction already took them lower
                if (k != null && before.containsKey(a.name()) && CultivationEffects.closeness(c, k) >= before.get(a.name())) {
                    int now = before.get(a.name());
                    cooler.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("relation", "event", a.name(), null, null, null, null, "gain",
                            (double) Math.max(-3, now - 1), null, null, null, null, "chat", null, null));
                }
                news.add(a.name() + " asked him: " + a.what() + "; he left it unanswered and turned away. They remember it.");
                lines.add("Left unanswered: " + a.name() + " (" + a.what() + ")");
            }
            CultState next = new CultState(c.hero(), c.people(), c.minute(), c.startAgeDays(), c.grownDay(), c.log(), news, c.fight(), c.space(),
                    c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
            if (!cooler.isEmpty()) next = CultivationEffects.apply(storyId, next, cooler, cards, day, null).state();
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withCultivation(final_(next)))));
            stories.save(s);
        }));
        log.info("Story {}: left unanswered: {}", storyId, waiting);
        return lines;
    }

    private int lastSeq(Long storyId) {
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
        return all.isEmpty() ? 0 : all.get(all.size() - 1).getSeq();
    }

    /**
     * B (the player, 2 Dec): something happens in his space with no message from him, and the people in it answer as the
     * chat would (a guest just let in, someone whose ask he turns away from): their words go into the talk, and their cards,
     * asks, feelings and leaving follow by the chat's own rules. Never in the way: a failure leaves things as they were.
     * returns what he sees of it.
     */
    private List<String> occasionTalk(Long storyId, List<Long> cardIds, String what, String who) {
        List<String> lines = new ArrayList<>();
        try {
            DtStory story = load(storyId);
            Ledger l = extrasOf(story).ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null || c.here() == null) return lines;
            List<StoryCast.Card> cards = cardsOf(storyId);
            Integer today = dayNumber(l.today());
            CultState known = Cultivation.withPeople(Cultivation.dated(c, today), cards, today);
            if (known.space() != null) known = known.withSpace(CultivationSpace.withCards(known.space(), cards));
            var v = CultivationSpace.view(storyId, known, cards, today, l.chaptersOrEmpty(), null);
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> in = v == null ? List.of() : v.people().stream()
                    .filter(p -> p.cardId() != null && cardIds.contains(p.cardId())).toList();
            if (in.isEmpty()) return lines;
            double age = Cultivation.ageYears(known.hero(), today, known);
            List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
            DtStoryMessage lastReply = null;
            for (int i = all.size() - 1; i >= 0 && lastReply == null; i--) if (NARRATOR.equals(all.get(i).getRole())) lastReply = all.get(i);
            List<DtStoryChat> stay = chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(storyId);
            int m = known.minuteNow();
            String user = CultivationChat.occasion(known, story.getAvatarName(), known.here().name(),
                    (l.today() == null ? "" : l.today() + ", ") + Cultivation.clockText(m), age, in, cards, CultivationChat.GROUP, stay,
                    lastReply == null ? null : tailOf(lastReply.getContent(), 1200), what, who);
            String means = CultivationWealth.meansLine(known, cards.stream().filter(k -> k.id != null && cardIds.contains(k.id)).toList());
            if (means != null) user += "\n\n# " + means;
            if (l.world() != null) {
                String note = CultivationWorld.note(CultivationWorld.syncCards(l.world(), cards),
                        cards.stream().filter(k -> k.id != null && cardIds.contains(k.id)).toList());
                if (note != null) user += "\n\n# " + note;
            }
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply reply;
            usageTracker.start();
            try {
                reply = gemini.json(story.getAiModel(), "story-chat", StoryPrompts.SPACE_CHAT + "\n\n# The world\n" + cut(premiseOf(story), 2500),
                        user, CHAT_SCHEMA, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply.class, CHAT_TOKENS);
            } finally {
                usageTracker.finish(null, null);
            }
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer> said = CultivationChat.kept(reply == null ? null : reply.replies(), in, List.of());
            int seq = all.isEmpty() ? 0 : all.get(all.size() - 1).getSeq();
            int day = today == null ? 0 : today;
            tx.executeWithoutResult(st -> stories.findById(storyId).ifPresent(s -> {
                for (var a : said) {
                    var p = CultivationChat.personNamed(in, a.name());
                    chats.save(chatLine(s, CultivationChat.GROUP, a.name(), p == null ? null : p.cardId(), a.text(), day, m, seq));
                }
                talkUpdates(s, cards, in, reply, CultivationChat.GROUP, day, m, seq, lines);
                // how close they are now, and whether they go, by the chat's own rules
                StoryExtras x = extrasOf(s);
                Ledger lx = x.ledgerOrEmpty();
                CultState next = lx.cultivation();
                if (next != null && reply != null && reply.feelings() != null && !reply.feelings().isEmpty()) {
                    List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> rel = new ArrayList<>();
                    for (var f : reply.feelings()) {
                        if (f == null || f.name() == null || f.closeness() == null || CultivationChat.personNamed(in, f.name()) == null) continue;
                        rel.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("relation", "event", f.name(), null, null, null, null, "gain",
                                f.closeness().doubleValue(), null, null, null, null, "chat", null, null));
                    }
                    if (!rel.isEmpty()) {
                        CultivationEffects.Result r = CultivationEffects.apply(storyId, next, rel, cards, day, null);
                        next = r.state();
                        lines.addAll(r.lines());
                    }
                }
                if (next != null && reply != null && reply.leaving() != null && !reply.leaving().isEmpty()) {
                    boolean atHome = next.space() != null && (next.visiting() == null || !next.visiting().insideNow());
                    var where = atHome ? next.space() : next.visiting();
                    if (where != null) {
                        var gone = CultivationChat.withoutLeaving(where, in, reply.leaving(), lines);
                        if (gone != where) next = atHome ? next.withSpace(gone) : next.withVisiting(gone);
                    }
                }
                for (String ln : lines) chats.save(chatLine(s, CultivationChat.GROUP, CultivationChat.GAME, null, ln, day, m, seq));
                if (next != null && next != lx.cultivation()) {
                    s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                            x.arc(), x.arcSeq(), lx.withCultivation(final_(next)))));
                    stories.save(s);
                }
            }));
            log.info("Story {}: {} spoke unprompted{}", storyId, said.stream().map(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer::name).toList(),
                    lines.isEmpty() ? "" : " " + lines);
        } catch (RuntimeException e) {
            log.warn("Story {}: the unprompted talk failed, things stay as they were: {}", storyId, e.getMessage());
        }
        return lines;
    }

    /** Cultivation Life: which events pause what he does in his space. */
    @Override
    public StoryPanel spaceSettings(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceSettingsRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        awaitMemory(story.getId());
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null) return;
            Map<String, Boolean> set = new LinkedHashMap<>(c.settings() == null ? Map.of() : c.settings());
            if (request.settings() != null) request.settings().forEach((k, v) -> {
                if (("visitors".equals(k) || "deaths".equals(k)) && v != null) set.put(k, v);
            });
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withCultivation(c.withSettings(Map.copyOf(set))))));
            stories.save(s);
        }));
        return panelOf(load(story.getId()));
    }

    /**
     * Cultivation Life: buy or sell at the market while he is out in the world (phase 2 step 3). The code prices and counts
     * it; the narrator hears of it once in its next note.
     */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult shop(
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ShopRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        List<String> lines = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null) throw bad("This story has no market.");
            if (c.here() != null) throw bad("He is inside: the market is out in the world.");
            Integer today = dayNumber(l.today());
            int month = today == null ? 0 : (today - 1) / 30;
            // What he already bought this month, from the log, so the stock runs out
            List<String> bought = new ArrayList<>();
            java.util.regex.Pattern p = java.util.regex.Pattern.compile("Bought (?:(\\d+) × )?(.+) at the market");
            for (String line : c.logOrEmpty()) {
                if (!line.contains("[m" + month + "]")) continue;
                java.util.regex.Matcher m = p.matcher(line);
                if (m.find()) for (int i = 0; i < (m.group(1) == null ? 1 : Integer.parseInt(m.group(1))); i++) bought.add(m.group(2));
            }
            // Phase 5: his sect's Exchange takes contribution; a land where he is known takes a little off
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st5 = l.standingOrEmpty();
            if ("exchange".equalsIgnoreCase(request.action())) {
                CultivationCraft.Exchanged ex = CultivationCraft.exchange(s.getId(), c.hero(), today, request.name(), request.count(),
                        st5.contributionNow(), c.fxOrEmpty().sect());
                why[0] = ex.why();
                if (ex.hero() == null) return;
                if (ex.hero().itemsOrEmpty().size() > CultivationStanding.capacity(ex.hero())) {
                    why[0] = "His pouch is full (" + c.hero().itemsOrEmpty().size() + "/" + CultivationStanding.capacity(c.hero())
                            + "): store things at home, or carry a storage ring.";
                    return;
                }
                lines.add(ex.line());
                List<String> logs5 = new ArrayList<>(c.logOrEmpty());
                logs5.add((l.today() == null ? "" : l.today() + " ") + ex.line());
                CultState next5 = new CultState(ex.hero(), c.people(), c.minute(), c.startAgeDays(), c.grownDay(),
                        logs5.size() > 40 ? logs5.subList(logs5.size() - 40, logs5.size()) : logs5, c.news(), c.fight(), c.space(), c.visiting(),
                        c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing after5 = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(st5.fame(), st5.home(), st5.here(), st5.contributionNow() - ex.spent(), st5.auction(), st5.fameDay(), st5.events(), st5.store(), st5.properties());
                s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), next5, today), x.contract(), x.contractsDone(),
                        x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), l.withCultivation(final_(next5)).withStanding(after5))));
                stories.save(s);
                return;
            }
            double discount = CultivationStanding.discount(st5.fameAt(st5.here() != null ? st5.here() : st5.home()));
            CultivationCraft.Deal d = CultivationCraft.trade(s.getId(), c.hero(), today, request.action(), request.name(), request.count(), bought, discount);
            why[0] = d.why();
            if (d.hero() == null) return;
            if (d.hero().itemsOrEmpty().size() > Math.max(c.hero().itemsOrEmpty().size(), CultivationStanding.capacity(d.hero()))) {
                why[0] = "His pouch is full (" + c.hero().itemsOrEmpty().size() + "/" + CultivationStanding.capacity(c.hero())
                        + "): store things at home, or carry a storage ring.";
                return;
            }
            lines.add(d.line());
            log.info("Story {}: market: {}", s.getId(), d.line());
            List<String> logs = new ArrayList<>(c.logOrEmpty());
            long delta = CultivationRules.copperValue(d.hero().moneyOrZero()) - CultivationRules.copperValue(c.hero().moneyOrZero());
            // The money marker lets the memory step's copy of this purchase be refused (Cultivation.lastMoneyDelta)
            logs.add((l.today() == null ? "" : l.today() + " ") + "[m" + month + "] " + d.line() + " (" + (delta > 0 ? "+" : "") + delta + " copper in value)");
            List<String> news = new ArrayList<>(c.newsOrEmpty());
            news.add(story.getAvatarName() + " " + d.line().substring(0, 1).toLowerCase(Locale.ROOT) + d.line().substring(1) + ".");
            CultState next = new CultState(d.hero(), c.people(), c.minute(), c.startAgeDays(), c.grownDay(),
                    logs.size() > 40 ? logs.subList(logs.size() - 40, logs.size()) : logs, news, c.fight(), c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
            next = CultivationEffects.pruned(next);
            Ledger traded = l.withCultivation(final_(next));
            // v2: the market's trade is its own event in the world, so the story's later report of it is the same one (R3)
            if (l.world() != null) traded = traded.withWorld(CultivationWorld.recordTrade(l.world(), c.hero(), d.hero(), "the market",
                    today == null ? 0 : today, c.minuteNow()));
            s.setExtras(GameDefs.write(new StoryExtras(Cultivation.statusOf(x.status(), next, today), x.contract(), x.contractsDone(),
                    x.board(), x.boardSeq(), x.hiddenArc(), x.arc(), x.arcSeq(), traded)));
            stories.save(s);
        }));
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), lines, why[0]);
    }

    /** Cultivation Life: goes in as a guest where the story has him at someone's home (step 4). */
    @Override
    public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult visit(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest request) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        DtStory story = load(request.storyId());
        if (busy.contains(story.getId())) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish first.");
        awaitMemory(story.getId());
        String[] why = {null};
        boolean[] entered = {false};
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras x = extrasOf(s);
            Ledger l = x.ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null || c.here() != null) {
                why[0] = "He is already inside somewhere.";
                return;
            }
            Integer today = dayNumber(l.today());
            if (CultivationSpace.atHome(c, today)) {
                List<StoryCast.Card> cards = cardsOf(s.getId());
                List<Long> with = withWhom(lastHomeInput(s.getId()), cards);
                CultState home = CultivationSpace.entered(c, today, with);
                log.info("Story {}: went in at home ({}){}", s.getId(), home.space().name(), with.isEmpty() ? "" : " with " + with);
                s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                        x.arc(), x.arcSeq(), l.withCultivation(final_(home)))));
                stories.save(s);
                entered[0] = true;
                return;
            }
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property mine = CultivationProperty.atOne(c, l.standingOrEmpty(), today);
            if (mine != null) {
                CultState inMine = CultivationProperty.entered(c, mine, today);
                log.info("Story {}: went into his place {}", s.getId(), mine.space().name());
                s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                        x.arc(), x.arcSeq(), l.withCultivation(final_(inMine)))));
                stories.save(s);
                return;
            }
            CultState in = CultivationSpace.visit(Cultivation.withPeople(c, cardsOf(s.getId()), dayNumber(l.today())), cardsOf(s.getId()), dayNumber(l.today()));
            if (in == null) {
                why[0] = "He isn't at anyone's home.";
                return;
            }
            log.info("Story {}: went in as a guest at {}", s.getId(), in.visiting().name());
            s.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), l.withCultivation(final_(in)))));
            stories.save(s);
        }));
        // Home: whoever would greet him or remark on him does (a welcome, his wound, the hour), when there is a reason
        if (entered[0]) welcome(story.getId());
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult(panelOf(load(story.getId())), List.of(), why[0]);
    }

    /** The latest /home since his last /leave ("/home with Xiao Hu" brings Xiao Hu in as a guest), or null. */
    private String lastHomeInput(Long storyId) {
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (!PLAYER.equals(m.getRole())) continue;
            String cmd = commandOf(m.getContent());
            if ("home".equals(cmd)) return m.getContent();
            if ("leave".equals(cmd)) return null;
        }
        return null;
    }

    /** Story turns since his last /leave: a long outing is a reason to be greeted. */
    private int turnsAway(Long storyId) {
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
        int n = 0;
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (!PLAYER.equals(m.getRole())) continue;
            if ("leave".equals(commandOf(m.getContent()))) return n;
            n++;
        }
        return n;
    }

    /**
     * Cultivation Life (the player's wish, 30 Nov): coming home, the people there may greet him, ask about a wound or scold
     * the hour, from what they know, or say nothing. The code calls on them only when there is a reason (a wound, guests, a
     * long outing, a late hour) and someone awake to notice; one AI call, never in the way of going in.
     */
    private void welcome(Long storyId) {
        try {
            DtStory story = load(storyId);
            Ledger l = extrasOf(story).ledgerOrEmpty();
            CultState c = l.cultivation();
            if (c == null || c.here() == null || c.space() == null) return;
            List<StoryCast.Card> cards = cardsOf(storyId);
            Integer today = dayNumber(l.today());
            CultState known = Cultivation.withPeople(Cultivation.dated(c, today), cards, today);
            known = known.withSpace(CultivationSpace.withCards(known.space(), cards));
            var v = CultivationSpace.view(storyId, known, cards, today, l.chaptersOrEmpty(), null);
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson> awake = v == null ? List.of() : v.people().stream()
                    .filter(p -> p.cardId() != null && (p.doing() == null || !p.doing().contains("asleep"))).toList();
            List<String> reasons = new ArrayList<>();
            if (known.hero().woundNow() > 0) reasons.add("he is hurt: " + CultivationRules.woundLevel(known.hero().woundNow()).toLowerCase(Locale.ROOT));
            if (!known.space().guestsOrEmpty().isEmpty()) reasons.add("he brought guests");
            int away = turnsAway(storyId);
            if (away >= 4) reasons.add("he was out a long while");
            int m = known.minuteNow();
            if (m >= 22 * 60 || m < 5 * 60) reasons.add("it is late: " + Cultivation.clockText(m));
            if (reasons.isEmpty() || awake.isEmpty()) {
                log.info("Story {}: home, no welcome ({})", storyId, reasons.isEmpty() ? "no reason" : "nobody awake");
                return;
            }
            double age = Cultivation.ageYears(known.hero(), today, known);
            List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
            DtStoryMessage lastReply = null;
            for (int i = all.size() - 1; i >= 0 && lastReply == null; i--) if (NARRATOR.equals(all.get(i).getRole())) lastReply = all.get(i);
            String user = CultivationChat.input(known, story.getAvatarName(), known.here().name(),
                    (l.today() == null ? "" : l.today() + ", ") + Cultivation.clockText(m), age, awake, cards, CultivationChat.GROUP,
                    List.of(), null, List.of(), lastReply == null ? null : tailOf(lastReply.getContent(), 1500), reasons, List.of());
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply reply;
            usageTracker.start();
            try {
                reply = gemini.json(story.getAiModel(), "story-chat", StoryPrompts.SPACE_CHAT + "\n\n# The world\n" + cut(premiseOf(story), 2500),
                        user, CHAT_SCHEMA, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatReply.class, CHAT_TOKENS);
            } finally {
                usageTracker.finish(null, null);
            }
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer> said = CultivationChat.kept(reply == null ? null : reply.replies(), awake, List.of());
            int seq = all.isEmpty() ? 0 : all.get(all.size() - 1).getSeq();
            tx.executeWithoutResult(st -> stories.findById(storyId).ifPresent(s -> {
                for (var a : said) {
                    var p = CultivationChat.personNamed(awake, a.name());
                    chats.save(chatLine(s, CultivationChat.GROUP, a.name(), p == null ? null : p.cardId(), a.text(), today == null ? 0 : today, m, seq));
                }
            }));
            log.info("Story {}: home, {} greeted ({})", storyId, said.size(), reasons);
        } catch (RuntimeException e) {
            log.warn("Story {}: the welcome home failed, he goes in quietly: {}", storyId, e.getMessage());
        }
    }

    @Override
    public StoryPanel editPanel(PanelEditRequest request) {
        if (request == null || request.storyId() == null || blank(request.section())) throw bad("Which part of the panel?");
        DtStory story = load(request.storyId());
        awaitMemory(story.getId());
        String section = request.section().trim().toLowerCase(Locale.ROOT);
        String action = blank(request.action()) ? "save" : request.action().trim().toLowerCase(Locale.ROOT);
        Map<String, Object> data = request.data() == null ? Map.of() : request.data();
        tx.executeWithoutResult(st -> stories.findById(story.getId())
                .ifPresent(s -> {
                    applyPanelEdit(s, section, request.id(), request.index(), action, data);
                    notePanelEdit(s, section, action, data);
                }));
        log.info("Story {}: the player edited the panel: {} {} {}", story.getId(), action, section,
                request.id() != null ? "#" + request.id() : request.index() != null ? "[" + request.index() + "]" : "(new)");
        return panelOf(load(story.getId()));
    }

    /** Strings from a panel field: a list, or one text with one entry per line. */
    @SuppressWarnings("unchecked")
    private static List<String> panelList(Object o) {
        if (o == null) return null;
        List<String> out = new ArrayList<>();
        if (o instanceof List<?> list) {
            for (Object e : list) if (e != null && !blank(String.valueOf(e))) out.add(String.valueOf(e).trim());
        } else {
            for (String line : String.valueOf(o).split("\\r?\\n")) if (!blank(line)) out.add(line.trim());
        }
        return out;
    }

    private static String panelText(Map<String, Object> data, String key) {
        Object v = data.get(key);
        return v == null ? null : String.valueOf(v).trim();
    }

    /**
     * The player's edit, by section. Player edits are permanent: new rows carry seq 0, so rewinding a turn never takes them
     * back. Fixed facts (name, sex, age, origin) are locked against the AI only; the player may change them.
     */
    /** A person's picture tags as the panel shows them. */
    private static Map<String, Object> lookView(com.cerouno.mythrift.games.ng.entity.DtStoryLook look, Long portraitId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", look.getId());
        m.put("body", look.getBody());
        m.put("intimate", look.getIntimate());
        m.put("outfit", look.getOutfit());
        m.put("firstOutfit", look.getFirstOutfit());
        m.put("never", look.getNeverTags());
        m.put("negative", StoryPictureServiceImpl.personNegative(look));
        m.put("portraitId", portraitId);
        return m;
    }

    /** The player's edit of someone's picture tags: any of the five (never: their own negative tags), comma-separated. */
    private void editLook(Long storyId, Long id, Map<String, Object> data) {
        var look = id == null ? null : looks.findById(id).filter(l -> l.getStoryId().equals(storyId)).orElse(null);
        if (look == null) throw bad("That person has no picture tags yet.");
        if (data.containsKey("body")) {
            String body = StoryPictureServiceImpl.tags(panelText(data, "body"));
            if (body.isBlank()) throw bad("The body tags can't be empty.");
            look.setBody(cut(body, 2000));
        }
        if (data.containsKey("intimate")) look.setIntimate(blank(panelText(data, "intimate")) ? null : cut(StoryPictureServiceImpl.tags(panelText(data, "intimate")), 1000));
        if (data.containsKey("outfit")) look.setOutfit(blank(panelText(data, "outfit")) ? null : cut(StoryPictureServiceImpl.tags(panelText(data, "outfit")), 1000));
        if (data.containsKey("firstOutfit")) look.setFirstOutfit(blank(panelText(data, "firstOutfit")) ? null : cut(StoryPictureServiceImpl.tags(panelText(data, "firstOutfit")), 1000));
        if (data.containsKey("never")) look.setNeverTags(blank(panelText(data, "never")) ? null : cut(StoryPictureServiceImpl.tags(panelText(data, "never")), 1000));
        looks.save(look);
    }

    private void applyPanelEdit(DtStory s, String section, Long id, Integer index, String action, Map<String, Object> data) {
        StoryExtras x = extrasOf(s);
        StatusFields status = x.status();
        Ledger ledger = x.ledgerOrEmpty();
        ArcPlan arc = x.arc();
        boolean delete = "delete".equals(action);
        switch (section) {
            case "sheet" -> {
                Map<String, Object> m = asMap(status == null ? new StatusFields("none", List.of(), List.of(), null, null, List.of(), List.of()) : status);
                for (String k : List.of("rank", "power", "money")) if (data.containsKey(k)) m.put(k, panelText(data, k));
                for (String k : List.of("items", "arts", "injuries", "places")) if (data.containsKey(k)) m.put(k, panelList(data.get(k)));
                status = GameDefs.read(GameDefs.write(m), StatusFields.class);
                if (data.containsKey("date")) ledger = ledger.withToday(blank(panelText(data, "date")) ? null : panelText(data, "date"));
                if (data.containsKey("role")) ledger = ledger.withRole(blank(panelText(data, "role")) ? null : cut(panelText(data, "role"), 300));
                if (data.containsKey("goal") && !blank(panelText(data, "goal"))) saveGoal(s, cut(panelText(data, "goal"), 500));
            }
            case "look" -> editLook(s.getId(), id, data);
            case "person" -> {
                List<StoryCast.Card> cards = cardsOf(s.getId());
                StoryCast.Card base = id == null ? null : cards.stream().filter(c -> id.equals(c.id)).findFirst().orElse(null);
                if (id != null && base == null) throw bad("That person isn't in this story any more.");
                if (delete) {
                    cards.remove(base);
                    saveCards(s, cards, List.of(base));
                    return;
                }
                if (base == null) {
                    base = new StoryCast.Card();
                    base.source = "player";
                    base.status = "alive";
                    base.scenes = 0;
                    base.reviewed = true;
                    base.nameKnown = true;
                }
                Map<String, Object> m = asMap(base);
                data.forEach((k, v) -> {
                    if (!"id".equals(k)) m.put(k, v instanceof String str && List.of("habits", "interests", "likes", "dislikes", "arts").contains(k)
                            ? panelList(str) : v);
                });
                StoryCast.Card edited = GameDefs.read(GameDefs.write(m), StoryCast.Card.class);
                edited.id = base.id;
                if (edited.knows == null) edited.knows = new ArrayList<>();
                if (edited.bonds == null) edited.bonds = new ArrayList<>();
                int at = cards.indexOf(base);
                if (at >= 0) cards.set(at, edited); else cards.add(edited);
                saveCards(s, cards, List.of());
                return;
            }
            case "world" -> {
                DtStoryCodex row = id == null ? null : codex.findById(id).filter(c -> c.getStory().getId().equals(s.getId())).orElse(null);
                if (id != null && row == null) throw bad("That world entry isn't in this story any more.");
                if (delete) {
                    codex.delete(row);
                    return;
                }
                if (row == null) {
                    row = new DtStoryCodex();
                    row.setStory(s);
                    row.setSeq(0);
                    row.setPosition(ADDED_POSITION);
                    row.setSource("player");
                    row.setKind("lore");
                    row.setCore(false);
                }
                if (data.containsKey("entry")) row.setEntry(cut(panelText(data, "entry"), 150));
                if (data.containsKey("kind")) row.setKind(cut(panelText(data, "kind"), 40));
                if (data.containsKey("tags")) row.setTags(StoryRecall.join(panelList(data.get("tags")), 500));
                if (data.containsKey("body")) row.setBody(panelText(data, "body"));
                if (data.containsKey("core")) row.setCore(Boolean.parseBoolean(String.valueOf(data.get("core"))));
                if (blank(row.getEntry()) || blank(row.getBody())) throw bad("A world entry needs a name and some text.");
                codex.save(row);
                return;
            }
            case "record" -> {
                DtStoryArchive row = id == null ? null : archive.findById(id).filter(a -> a.getStory().getId().equals(s.getId())).orElse(null);
                if (id != null && row == null) throw bad("That memory record isn't in this story any more.");
                if (delete) {
                    archive.delete(row);
                    return;
                }
                if ("wrong".equals(action) || "right".equals(action)) {
                    row.setRetractedSeq("wrong".equals(action) ? 0 : null);
                    archive.save(row);
                    return;
                }
                if (row == null) {
                    row = new DtStoryArchive();
                    row.setStory(s);
                    row.setSeq(0);
                    row.setStoryDate(ledger.today());
                    row.setDayNumber(dayNumber(ledger.today()));
                    row.setImportance(3);
                }
                if (data.containsKey("summary")) row.setSummary(cut(panelText(data, "summary"), 600));
                if (data.containsKey("date")) {
                    row.setStoryDate(panelText(data, "date"));
                    row.setDayNumber(dayNumber(panelText(data, "date")));
                }
                if (data.containsKey("people")) row.setPeople(StoryRecall.join(panelList(data.get("people")), 500));
                if (data.containsKey("places")) row.setPlaces(StoryRecall.join(panelList(data.get("places")), 300));
                if (data.containsKey("things")) row.setThings(StoryRecall.join(panelList(data.get("things")), 300));
                if (data.containsKey("words")) row.setWords(StoryRecall.join(panelList(data.get("words")), 300));
                if (data.containsKey("kind")) row.setKind(cut(panelText(data, "kind"), 60));
                if (data.containsKey("importance")) row.setImportance(Math.max(1, Math.min(5, (int) Double.parseDouble(String.valueOf(data.get("importance"))))));
                if (blank(row.getSummary())) throw bad("A memory record needs a summary.");
                archive.save(row);
                return;
            }
            case "deal" -> {
                List<Deal> deals = new ArrayList<>(ledger.dealsNow());
                if (index != null && (index < 0 || index >= deals.size())) throw bad("That deal isn't in this story any more.");
                if (delete) {
                    deals.remove((int) index);
                } else {
                    Map<String, Object> m = asMap(index == null ? new Deal(null, "", null, ledger.today(), Deal.OPEN, null, null, null, null, null) : deals.get(index));
                    data.forEach((k, v) -> {
                        if (!"index".equals(k)) m.put(k, v);
                    });
                    Deal edited = GameDefs.read(GameDefs.write(m), Deal.class);
                    if (blank(edited.terms())) throw bad("A deal needs its terms.");
                    if (index == null) deals.add(edited); else deals.set(index, edited);
                }
                ledger = ledger.withPacts(deals);
            }
            case "leads" -> ledger = ledger.withLeads(panelList(data.get("leads")));
            case "known" -> ledger = ledger.withKnown(panelList(data.get("known")));
            case "unexplained" -> ledger = ledger.withLoose(panelList(data.get("unexplained")));
            case "plot" -> {
                Map<String, Object> m = asMap(arc);
                data.forEach(m::put);
                arc = GameDefs.read(GameDefs.write(m), ArcPlan.class);
            }
            // What only the director knows of a world generated for this game
            case "secrets" -> s.setWorldSecrets(delete || blank(panelText(data, "text")) ? null : panelText(data, "text"));
            default -> throw bad("Unknown part of the panel: " + section + ".");
        }
        s.setExtras(GameDefs.write(new StoryExtras(status, x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                arc, x.arcSeq(), ledger)));
        stories.save(s);
    }

    private java.util.Optional<Preset> presetOf(DtStory story) {
        return presetStore.find(story.getPreset());
    }

    /** A ready-made story reads its creator prompt as it is now, so improvements and edits reach stories already being played. */
    private String premiseOf(DtStory story) {
        Optional<Preset> preset = presetOf(story);
        if (preset.isEmpty()) return story.getPremise();
        // A world generated when the game started: the creator's seed as it is now, then this game's own world
        if (presetStore.extras(preset.get().key()).generates() && !blank(story.getPremise())) {
            return preset.get().creatorPrompt() + "\n\n" + story.getPremise();
        }
        return preset.get().creatorPrompt();
    }

    /**
     * The secrets behind the story: the creator's, then those of a world generated for this game. The director sees them; in
     * an AI-only story, which has none, the narrator does, under hiddenTruths' rule.
     */
    private String secretsOf(DtStory story) {
        String creator = presetOf(story).map(Preset::secrets).orElse(null);
        String own = story.getWorldSecrets();
        if (blank(own)) return creator;
        return blank(creator) ? own : creator + "\n\n" + own;
    }

    /** The guild board, /take and contracts. A custom story keeps them; a ready-made one has them only if it says so. */
    private boolean hasGuildBoard(DtStory story) {
        return presetOf(story).map(Preset::guildBoard).orElse(true);
    }

    private static BusinessException noGuildBoard() {
        return bad("This story has no guild board. Just write what you do, and the story goes on from there.");
    }

    @Override
    public StorySettings settings(SettingsRequest request) {
        if (request == null) throw bad("The request was empty.");
        DtStory story = load(request.storyId());
        story.setWritingStyle(choice(request.writingStyle(), STYLES, "default", "writing style"));
        story.setReplyLength(StoryPrompts.normalLength(request.replyLength()));
        story.setWorldNotes(optional(request.worldNotes(), MAX_NOTE, "The user note"));
        if (request.model() != null) {
            if (!GeminiClient.MODELS.containsKey(request.model())) throw bad("That model isn't available.");
            story.setAiModel(request.model());
        }
        if (request.hiddenArc() != null) {
            StoryExtras x = extrasOf(story);
            story.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(),
                    request.hiddenArc(), x.arc(), x.arcSeq(), x.ledger())));
        }
        return settingsOf(stories.save(story));
    }

    /**
     * "Branch from here": a new story with this one's settings and every message up to and including that narrator reply.
     * The memory is copied as it was at that point, from the snapshot the next turn saved; a branch from the latest reply
     * copies the memory as it is now.
     */
    @Override
    public StoryView branch(BranchRequest request) {
        if (request == null || request.messageId() == null) throw bad("Which reply should the branch start from?");
        DtStory source = load(request.storyId());
        awaitMemory(source.getId());
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(source.getId());
        DtStoryMessage at = all.stream().filter(m -> m.getId().equals(request.messageId())).findFirst()
                .orElseThrow(() -> bad("That reply isn't in this story."));
        if (!NARRATOR.equals(at.getRole())) throw bad("A branch starts from one of the narrator's replies.");
        int cutoff = at.getSeq();
        MemorySnapshot snap = all.stream().filter(m -> m.getSeq() == cutoff + 1 && PLAYER.equals(m.getRole()) && m.getStateBefore() != null)
                .findFirst().map(m -> GameDefs.read(m.getStateBefore(), MemorySnapshot.class)).orElse(null);
        Long[] newId = new Long[1];
        tx.executeWithoutResult(status -> {
            DtStory copy = new DtStory();
            copy.setTitle(cut(source.getTitle() + " (branch)", 200));
            copy.setPreset(source.getPreset());
            copy.setAvatarName(source.getAvatarName());
            copy.setAvatarSex(source.getAvatarSex());
            copy.setAvatarProfile(source.getAvatarProfile());
            copy.setAvatarPower(source.getAvatarPower());
            copy.setPremise(source.getPremise());
            copy.setAiOnly(source.isAiOnly());
            copy.setLoraFaces(source.isLoraFaces());
            copy.setWritingStyle(source.getWritingStyle());
            copy.setReplyLength(source.getReplyLength());
            copy.setWorldNotes(source.getWorldNotes());
            copy.setAiModel(source.getAiModel());
            StoryExtras now = extrasOf(source);
            StoryExtras then = snap == null || snap.extras() == null ? now : GameDefs.read(snap.extras(), StoryExtras.class);
            if (then == null) then = StoryExtras.empty();
            copy.setExtras(GameDefs.write(new StoryExtras(then.status(), then.contract(), then.contractsDone(), then.board(),
                    then.boardSeq(), now.hiddenArc(), then.arc(), then.arcSeq(), then.ledger())));
            DtStory saved = stories.save(copy);
            newId[0] = saved.getId();

            // Memories up to that point, with the Temporary batch as it was then.
            Map<Long, Long> idMap = new java.util.HashMap<>();
            for (DtStoryMemory m : memories.findByStoryIdOrderBySeqAscIdAsc(source.getId())) {
                if (m.getSeq() > cutoff) continue;
                String kind = snap == null ? m.getKind()
                        : snap.temporaryIds() != null && snap.temporaryIds().contains(m.getId()) ? TEMP
                        : TEMP.equals(m.getKind()) ? LONG : m.getKind();
                DtStoryMemory c = new DtStoryMemory();
                c.setStory(saved);
                c.setSeq(m.getSeq());
                c.setKind(kind);
                c.setTitle(m.getTitle());
                c.setEntry(m.getEntry());
                idMap.put(m.getId(), memories.save(c).getId());
            }
            // The archive up to that point
            for (DtStoryArchive a : archive.findByStoryIdOrderBySeqAscIdAsc(source.getId())) {
                if (a.getSeq() > cutoff) continue;
                DtStoryArchive c = new DtStoryArchive();
                c.setStory(saved);
                c.setSeq(a.getSeq());
                c.setStoryDate(a.getStoryDate());
                c.setDayNumber(a.getDayNumber());
                c.setSummary(a.getSummary());
                c.setPeople(a.getPeople());
                c.setPlaces(a.getPlaces());
                c.setThings(a.getThings());
                c.setWords(a.getWords());
                c.setKind(a.getKind());
                c.setImportance(a.getImportance());
                c.setRetractedSeq(a.getRetractedSeq() != null && a.getRetractedSeq() <= cutoff ? a.getRetractedSeq() : null);
                archive.save(c);
            }
            // The world codex up to that point
            for (DtStoryCodex w : codex.findByStoryIdOrderByPositionAscIdAsc(source.getId())) {
                if (w.getSeq() > cutoff) continue;
                DtStoryCodex c = new DtStoryCodex();
                c.setStory(saved);
                c.setSeq(w.getSeq());
                c.setEntry(w.getEntry());
                c.setKind(w.getKind());
                c.setTags(w.getTags());
                c.setBody(w.getBody());
                c.setCore(w.getCore());
                c.setPosition(w.getPosition());
                c.setSource(w.getSource());
                codex.save(c);
            }
            // Relationships and goal as they were then.
            if (snap != null) {
                if (snap.relationships() != null) for (RelationshipSnap r : snap.relationships()) saveRelationship(saved, r.name(), r.line());
                if (snap.goal() != null) saveGoal(saved, snap.goal());
            } else {
                for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(source.getId(), RELATIONSHIP)) saveRelationship(saved, e.getName(), e.getBody());
                String goal = goalOf(source.getId());
                if (goal != null) saveGoal(saved, goal);
            }
            // Open threads as they were then, or as they are now when the snapshot is older than threads.
            if (snap != null && snap.threads() != null) {
                for (RelationshipSnap t : snap.threads()) saveThread(saved, t.name(), t.line());
            } else {
                for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(source.getId(), THREAD)) saveThread(saved, e.getName(), e.getBody());
            }
            // The people as they were then, or as they are now when the snapshot is older than cards.
            if (snap != null && snap.cards() != null) {
                putCards(saved, snap.cards());
            } else {
                putCards(saved, characters.findByStoryIdOrderByIdAsc(source.getId()).stream()
                        .map(e -> new RelationshipSnap(e.getName(), e.getCard())).toList());
            }
            // Everyone keeps their face in the branch: their picture tags, tied to the branch's own cards
            List<StoryCast.Card> branchCards = cardsOf(saved.getId());
            for (var l : looks.findByStoryIdOrderByIdAsc(source.getId())) {
                var c = new com.cerouno.mythrift.games.ng.entity.DtStoryLook();
                c.setStoryId(saved.getId());
                StoryCast.Card card = StoryPictureServiceImpl.cardNamed(branchCards, l.getName());
                c.setCharacterId(card == null ? null : card.id);
                c.setName(l.getName());
                c.setSex(l.getSex());
                c.setAdult(l.isAdult());
                c.setBody(l.getBody());
                c.setIntimate(l.getIntimate());
                c.setOutfit(l.getOutfit());
                c.setFirstOutfit(l.getFirstOutfit());
                c.setNeverTags(l.getNeverTags());
                c.setLoraName(l.getLoraName());
                looks.save(c);
            }
            // The messages, with each snapshot pointing at the copied memories, so rewind works in the branch too.
            for (DtStoryMessage m : all) {
                if (m.getSeq() > cutoff) continue;
                DtStoryMessage c = newMessage(saved, m.getSeq(), m.getRole(), m.getKind(), m.getContent());
                c.setSuggestions(m.getSuggestions());
                c.setCutOff(m.isCutOff());
                if (m.getStateBefore() != null) {
                    MemorySnapshot s = GameDefs.read(m.getStateBefore(), MemorySnapshot.class);
                    List<Long> ids = s.temporaryIds() == null ? List.of() : s.temporaryIds().stream().map(idMap::get).filter(java.util.Objects::nonNull).toList();
                    c.setStateBefore(GameDefs.write(new MemorySnapshot(ids, s.relationships(), s.goal(), s.extras(), s.threads(), s.cards())));
                }
                messages.save(c);
            }
        });
        log.info("Story {}: branched at seq {} into story {}", source.getId(), cutoff, newId[0]);
        return view(newId[0]);
    }

    @Override
    public StoryRecords records(Long storyId) {
        load(storyId);
        awaitMemory(storyId);
        return recordsView(storyId);
    }

    /** An edit from the Memories panel. It is true for the narrator from the next reply. */
    @Override
    public StoryRecords editRecord(RecordEditRequest request) {
        if (request == null || request.type() == null) throw bad("The request was empty.");
        DtStory story = load(request.storyId());
        Long storyId = story.getId();
        if (busy.contains(storyId)) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish before changing the memories.");
        awaitMemory(storyId);
        boolean delete = "delete".equalsIgnoreCase(request.action());
        String text = request.text() == null ? "" : request.text().trim();
        if (text.length() > MAX_RECORD_TEXT) throw bad("That's too long. Keep it under " + MAX_RECORD_TEXT + " characters.");
        tx.executeWithoutResult(status -> {
            switch (request.type().toLowerCase(Locale.ROOT)) {
                case "memory" -> {
                    if (delete) {
                        memories.delete(owned(memories.findById(idOf(request)).orElse(null), storyId));
                        return;
                    }
                    if (text.isEmpty()) throw bad("Write the memory first.");
                    DtStoryMemory m;
                    if (request.id() == null) {
                        m = new DtStoryMemory();
                        m.setStory(story);
                        m.setKind(LONG);
                        m.setSeq(nextSeq(messages.findByStoryIdOrderBySeqAsc(storyId)) - 1);
                    } else {
                        m = owned(memories.findById(request.id()).orElse(null), storyId);
                    }
                    m.setTitle(blank(request.title()) ? null : cut(request.title().trim(), 150));
                    m.setEntry(text);
                    memories.save(m);
                }
                case "relationship" -> {
                    // With cards, the entry is the card's player-side view: an edit changes the card's feeling and what
                    // they know; a delete hides the card from the panel, the card itself stays true.
                    List<StoryCast.Card> cards = cardsOf(storyId);
                    if (delete) {
                        DtStoryEntry e = entries.findById(idOf(request)).orElse(null);
                        if (e == null || !e.getStory().getId().equals(storyId) || !RELATIONSHIP.equals(e.getKind())) throw notFound();
                        cards.stream().filter(c -> e.getName().equalsIgnoreCase(c.entryName)).forEach(c -> c.dismissed = true);
                        entries.delete(e);
                        if (!cards.isEmpty()) saveCards(story, cards, List.of());
                        return;
                    }
                    String name = required(request.name(), "The relationship needs a name.", 150, "The name");
                    if (text.isEmpty()) throw bad("Write the relationship first.");
                    if (request.id() != null) {
                        DtStoryEntry e = entries.findById(request.id()).orElse(null);
                        if (e == null || !e.getStory().getId().equals(storyId) || !RELATIONSHIP.equals(e.getKind())) throw notFound();
                        String was = e.getName();
                        e.setName(name);
                        e.setBody(text);
                        entries.save(e);
                        for (StoryCast.Card c : cards) {
                            if (!was.equalsIgnoreCase(c.entryName)) continue;
                            StoryCast.fromMirror(c, text);
                            c.entryName = name;
                        }
                    } else {
                        saveRelationship(story, name, text);
                        if (!cards.isEmpty()) StoryCast.fromRelationship(cards, name, text, nextSeq(messages.findByStoryIdOrderBySeqAsc(storyId)) - 1);
                    }
                    if (!cards.isEmpty()) saveCards(story, cards, List.of());
                }
                case "thread" -> {
                    if (delete) {
                        DtStoryEntry e = entries.findById(idOf(request)).orElse(null);
                        if (e == null || !e.getStory().getId().equals(storyId) || !THREAD.equals(e.getKind())) throw notFound();
                        entries.delete(e);
                        return;
                    }
                    String name = required(request.name(), "The thread needs a name.", 150, "The name");
                    if (text.isEmpty()) throw bad("Write where the thread stands first.");
                    if (request.id() != null) {
                        DtStoryEntry e = entries.findById(request.id()).orElse(null);
                        if (e == null || !e.getStory().getId().equals(storyId) || !THREAD.equals(e.getKind())) throw notFound();
                        e.setName(name);
                        e.setBody(text);
                        entries.save(e);
                    } else {
                        saveThread(story, name, text);
                    }
                }
                case "goal" -> {
                    if (text.isEmpty()) throw bad("Write the goal first.");
                    saveGoal(story, text);
                }
                default -> throw bad("Unknown memory type.");
            }
        });
        return recordsView(storyId);
    }

    @Override
    public StoryTurn send(SendStoryRequest request) {
        return withSuggestions(send(request, piece -> { }), request.storyId());
    }

    @Override
    public StoryTurn send(SendStoryRequest request, Consumer<String> onDelta) {
        if (request == null || request.storyId() == null) throw bad("Which story is this for?");
        String input = request.input() == null ? "" : request.input().trim();
        if (input.isEmpty()) throw bad("Write something first.");
        if (input.length() > MAX_INPUT) throw bad("That message is too long. Keep it under " + MAX_INPUT + " characters.");

        DtStory story = load(request.storyId());
        lock(story.getId());
        usageTracker.start();
        try {
            awaitMemory(story.getId());
            return reply(story, input, null, onDelta);
        } finally {
            usageTracker.finish(null, null);
            busy.remove(story.getId());
        }
    }

    @Override
    public StoryTurn retry(Long storyId) {
        return withSuggestions(retry(storyId, piece -> { }), storyId);
    }

    @Override
    public StoryTurn retry(Long storyId, Consumer<String> onDelta) {
        DtStory story = load(storyId);
        lock(story.getId());
        usageTracker.start();
        try {
            awaitMemory(storyId);
            List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
            if (all.isEmpty()) throw bad("There is nothing to rewrite yet.");
            DtStoryMessage last = all.get(all.size() - 1);
            if (!NARRATOR.equals(last.getRole())) throw bad("The last message is yours, so there is no reply to rewrite.");
            DtStoryMessage player = all.size() > 1 && PLAYER.equals(all.get(all.size() - 2).getRole()) ? all.get(all.size() - 2) : null;
            if (player == null) throw bad("The opening can't be rewritten. Start a new story instead.");

            tx.executeWithoutResult(status -> {
                memories.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq());
                archive.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq());
                archive.unretractFrom(storyId, player.getSeq());
                codex.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq());
                if (player.getStateBefore() != null) restore(story, GameDefs.read(player.getStateBefore(), MemorySnapshot.class));
                messages.delete(last);
            });
            StoryTurn turn = reply(story, player.getContent(), player, onDelta);
            // The player's message didn't change, so only the new reply goes back.
            return new StoryTurn(turn.messages().stream().filter(m -> NARRATOR.equals(m.role())).toList(), turn.suggestions());
        } finally {
            usageTracker.finish(null, null);
            busy.remove(storyId);
        }
    }

    /**
     * Takes back the last turn: the player's last message and the reply to it are deleted, and the memory goes back to how it
     * was before that message, as a rewrite does. No AI call.
     */
    @Override
    public StoryView rewind(Long storyId) {
        DtStory story = load(storyId);
        lock(story.getId());
        try {
            awaitMemory(storyId);
            pendingSuggestions.remove(storyId);
            List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
            DtStoryMessage last = all.isEmpty() ? null : all.get(all.size() - 1);
            if (last == null || !NARRATOR.equals(last.getRole())) throw bad("There is no turn to rewind.");
            DtStoryMessage player = all.size() > 1 && PLAYER.equals(all.get(all.size() - 2).getRole()) ? all.get(all.size() - 2) : null;
            if (player == null) throw bad("This is the start of the story, so there is nothing to rewind.");

            tx.executeWithoutResult(status -> {
                memories.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq());
                archive.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq());
                archive.unretractFrom(storyId, player.getSeq());
                codex.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq());
                // Cultivation Life chat: what was said after the turn goes; what its /leave saved is unsaved again
                // their pictures and clips go with them, so nothing is left behind (the player chose, 2 Dec)
                for (Long chatId : chats.idsFrom(storyId, player.getSeq() + 1)) {
                    images.deleteByChatId(chatId);
                    videos.deleteByChatId(chatId);
                }
                chats.deleteByStoryIdAndSeqGreaterThanEqual(storyId, player.getSeq() + 1);
                chats.unkeepFrom(storyId, player.getSeq());
                if (player.getStateBefore() != null) restore(story, GameDefs.read(player.getStateBefore(), MemorySnapshot.class));
                messages.delete(last);
                messages.delete(player);
            });
        } finally {
            busy.remove(storyId);
        }
        return view(storyId);
    }

    /** ooc.ai's "Continue generating": extends the last reply where the length cap cut it off. */
    @Override
    public StoryTurn continueReply(Long storyId, Consumer<String> onDelta) {
        DtStory story = load(storyId);
        lock(story.getId());
        usageTracker.start();
        try {
            awaitMemory(storyId);
            List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
            DtStoryMessage last = all.isEmpty() ? null : all.get(all.size() - 1);
            if (last == null || !NARRATOR.equals(last.getRole())) throw bad("There is no reply to continue.");
            if (!last.isCutOff()) throw bad("That reply is already finished.");

            boolean question = OOC.equals(last.getKind());
            List<Turn> conversation = question ? history(story, all, true) : history(story, all);
            conversation.add(new Turn("user", "(Continue exactly where your last reply stopped, mid-sentence if needed. Don't repeat anything "
                    + "already written and don't start a new scene.)"));
            GeminiClient.Streamed more = gemini.stream(story.getAiModel(), question ? "story-askai" : "story", system(story, question ? StoryPrompts.ASK_AI : null),
                    merge(conversation), StoryPrompts.replyTokens(story.getReplyLength()), onDelta);
            String joined = join(last.getContent(), more.text());
            // A question keeps the earlier suggestions; a story reply gets new ones from suggestFor, after the reply is shown.
            List<String> suggested = question ? readSuggestions(last) : List.of();
            DtStoryMessage[] saved = new DtStoryMessage[1];
            tx.executeWithoutResult(status -> {
                last.setContent(joined);
                last.setCutOff(more.cutOff());
                last.setSuggestions(GameDefs.write(suggested));
                saved[0] = messages.save(last);
            });
            if (!question) keepMemoryLater(storyId, "(continue)", more.text(), last.getSeq(), keeperSuggestions);
            return new StoryTurn(List.of(toMessage(saved[0])), suggested);
        } finally {
            usageTracker.finish(null, null);
            busy.remove(storyId);
        }
    }

    /** Suggestions for the newest story reply, written and saved after it is shown. Empty if it already has them or isn't a story reply. */
    @Override
    public List<String> suggestFor(Long storyId) {
        // When the memory keeper writes them, wait for it rather than asking separately.
        CompletableFuture<List<String>> pending = pendingSuggestions.remove(storyId);
        if (pending != null) {
            try {
                List<String> written = pending.get(90, TimeUnit.SECONDS);
                if (!written.isEmpty()) return written;
                log.warn("Story {}: the memory keeper wrote no suggestions, asking separately", storyId);
            } catch (Exception e) {
                log.warn("Story {}: gave up waiting for the memory keeper's suggestions: {}", storyId, e.getMessage());
            }
        }
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(storyId);
        DtStoryMessage last = all.isEmpty() ? null : all.get(all.size() - 1);
        if (last == null || !NARRATOR.equals(last.getRole()) || !STORY.equals(last.getKind())) return List.of();
        List<String> existing = readSuggestions(last);
        if (!existing.isEmpty()) return existing;
        // After a cut-away there is nothing new to suggest for the player's own scene.
        DtStoryMessage asked = all.size() > 1 ? all.get(all.size() - 2) : null;
        if (asked != null && PLAYER.equals(asked.getRole()) && isCutaway(asked.getContent())) return List.of();
        // Nor while the player watches someone else's story (/changepov)
        if (povBefore(all, Integer.MAX_VALUE, null, last.getStory().getAvatarName()) != null) return List.of();
        usageTracker.start();
        try {
            List<String> suggested = suggest(last.getStory(), last.getContent());
            if (suggested.isEmpty()) return suggested;
            tx.executeWithoutResult(status -> messages.findById(last.getId()).ifPresent(m -> {
                m.setSuggestions(GameDefs.write(suggested));
                messages.save(m);
            }));
            return suggested;
        } finally {
            usageTracker.finish(null, null);
        }
    }

    private StoryTurn withSuggestions(StoryTurn turn, Long storyId) {
        if (!turn.suggestions().isEmpty()) return turn;
        return new StoryTurn(turn.messages(), suggestFor(storyId));
    }

    @Override
    public void delete(Long storyId) {
        load(storyId);
        if (busy.contains(storyId)) throw new BusinessException(HttpStatus.CONFLICT, "Wait for the narrator to finish before deleting this story.");
        awaitMemory(storyId);
        tx.executeWithoutResult(status -> deleteAll(storyId));
    }

    // ----- The avatar's inner mind -----

    private static final int MAX_QUESTION = 1000;
    private static final int INNER_TOKENS = 600;
    /** The last few questions and answers, so a follow-up ("and her brother?") makes sense. */
    private static final int INNER_HISTORY = 8;
    /** The latest scenes the character lived through, word for word; older ones live on in the memory. */
    private static final int INNER_SCENES = 12;
    private static final String AVATAR = "avatar";

    @Override
    public List<InnerMindLine> innerMind(Long storyId) {
        load(storyId);
        return thoughts.findByStoryIdOrderByIdAsc(storyId).stream()
                .map(t -> new InnerMindLine(t.getId(), t.getRole(), t.getContent(), DateTimeHelper.toCurrentTimeZone(t.getCreatedAt())))
                .toList();
    }

    @Override
    public List<InnerMindLine> askInnerMind(InnerMindRequest request) {
        if (request == null) throw bad("The request was empty.");
        String question = request.question() == null ? "" : request.question().trim();
        if (question.isEmpty()) throw bad("Ask your character something first.");
        if (question.length() > MAX_QUESTION) throw bad("That question is too long. Keep it under " + MAX_QUESTION + " characters.");
        DtStory story = load(request.storyId());
        // What the character remembers includes the latest turn.
        awaitMemory(story.getId());
        List<DtStoryThought> before = thoughts.findByStoryIdOrderByIdAsc(story.getId());
        List<Turn> chat = new ArrayList<>();
        for (DtStoryThought t : before.subList(Math.max(0, before.size() - INNER_HISTORY), before.size())) {
            chat.add(new Turn(PLAYER.equals(t.getRole()) ? "user" : "model", t.getContent()));
        }
        chat.add(new Turn("user", question));
        String answer;
        usageTracker.start();
        try {
            answer = gemini.text(story.getAiModel(), "story-inner", innerMindSystem(story, question), merge(chat), INNER_TOKENS);
        } finally {
            usageTracker.finish(null, null);
        }
        if (blank(answer)) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Your character's thoughts drifted off. Ask again.");
        }
        tx.executeWithoutResult(status -> {
            thoughts.save(newThought(story, PLAYER, question));
            thoughts.save(newThought(story, AVATAR, answer.trim()));
        });
        return innerMind(story.getId());
    }

    private static DtStoryThought newThought(DtStory story, String role, String content) {
        DtStoryThought t = new DtStoryThought();
        t.setStory(story);
        t.setRole(role);
        t.setContent(content);
        return t;
    }

    /**
     * What the player's character knows: the world as its creator describes it, their own details, the memory without what
     * they didn't witness, and the latest scenes without any MEANWHILE section. Never the motives, the secrets or the plot.
     */
    private String innerMindSystem(DtStory story, String question) {
        StringBuilder out = new StringBuilder(StoryPrompts.INNER_MIND);
        out.append("\n\n# The world, as the story's creator describes it\n").append(premiseOf(story));
        out.append("\n\n# You, the player's character\nName: ").append(story.getAvatarName());
        if (!blank(story.getAvatarSex())) out.append("\nSex: ").append(story.getAvatarSex());
        if (!blank(story.getAvatarProfile())) out.append("\nDetails: ").append(story.getAvatarProfile());
        if (!blank(story.getAvatarPower())) out.append("\nSkill: ").append(story.getAvatarPower());
        out.append("\n\n").append(memoryBlock(story.getId(), true));
        out.append("\n\n# What you lived through most recently (\"you\" in the story is you)\n").append(knownScenes(story));
        // The archive, matched against the question (the player asked, 2026-11-23): what the character remembers from far back
        StoryExtras x = extrasOf(story);
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(story.getId());
        String recalled = recallSection(story, all, question, x.ledgerOrEmpty(), later(lastPanelDate(all), x.ledgerOrEmpty().today()),
                INNER_SCENES, "What you remember that matters now (from earlier; true, use it where it fits)");
        if (recalled != null) out.append("\n\n# ").append(recalled);
        return out.toString();
    }

    /** The latest story messages the character lived through: no cut-aways, no MEANWHILE sections, no out-of-character answers. */
    private String knownScenes(DtStory story) {
        List<String> lived = new ArrayList<>();
        boolean skipReply = false;
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(story.getId());
        String[] pov = povTrack(all, story.getAvatarName());
        for (int i = 0; i < all.size(); i++) {
            DtStoryMessage m = all.get(i);
            if (OOC.equals(m.getKind())) continue;
            if (PLAYER.equals(m.getRole())) {
                // /meanwhile, /daydream and /reputation show what the character can't see or know, and so does a scene
                // told from someone else's point of view (/changepov)
                skipReply = isCutaway(m.getContent()) || pov[i] != null;
                if (!skipReply && !m.getContent().startsWith("/")) lived.add(story.getAvatarName() + ": " + m.getContent());
                continue;
            }
            if (skipReply) {
                skipReply = false;
                continue;
            }
            String text = withoutMeanwhile(m.getContent());
            if (!text.isBlank()) lived.add(text);
        }
        return lived.isEmpty() ? "(Nothing yet.)"
                : String.join("\n\n", lived.subList(Math.max(0, lived.size() - INNER_SCENES), lived.size()));
    }

    /** A reply up to its MEANWHILE section, which the character never saw. */
    static String withoutMeanwhile(String text) {
        int at = text.indexOf("MEANWHILE");
        if (at < 0) return text;
        int bar = text.lastIndexOf(BAR, at);
        return text.substring(0, bar >= 0 ? bar : at).trim();
    }

    // ----- Turns -----

    /** Added to the player's first message: the opening's last moment is what the first reply picks up. */
    static final String FIRST_REPLY = "This is the first reply after the opening. Pick up exactly where the opening ended, and "
            + "deal with how it ended first, before anyone or anything else arrives: if it ended on something extraordinary "
            + "happening to the player's character (a System, a voice, a power, a vision), stay with it for this whole reply as the "
            + "rules on special powers say: their shock, and it showing itself piece by piece (its voice, a status panel, its "
            + "mission, a rule or reward).";

    /**
     * Added to each ordinary player message, right beside it. Flash-Lite skips the rules deep in the narrator's prompt, but heeds
     * a note next to the message. The first version (no visitors, a breakthrough finishes) went too far: story 17 rose from
     * mortal to the ninth layer in one night, the System bent its own numbers, nobody reacted, and every reply ended "no one
     * calls your name... free to choose". So this keeps the plot from barging in, and keeps costs, time and the world's eyes.
     */
    static final String OWN_TIME = "Pacing: do only what this message does; never do their System's missions, training or "
            + "anything else for them unasked. If it uses, trains with or explores their power, or rests, explores or shops, the "
            + "plot's next trouble doesn't barge in during this reply. But everything keeps its price: tasks take the story time "
            + "they say and tire the body, and their power keeps its own numbers, costs and limits exactly as last shown, never "
            + "cheaper or faster. Growth is slow: at most one small step at a time, a breakthrough needs hours, a calm place and "
            + "rest afterwards, may fail or hurt, and something found never pours in several levels at once. People nearby still "
            + "notice and react to anything loud, strange or striking. Don't write that nobody comes, that it is quiet or that "
            + "they are free to choose: end on something concrete in the scene.";

    /** The first reply of a story run by the AI alone: no status panel or mission unless the world has a System. */
    static final String FIRST_REPLY_AI_ONLY = "This is the first reply after the opening. Pick up exactly where the opening ended, and "
            + "deal with how it ended first, before anyone or anything else arrives: if it ended on something extraordinary "
            + "happening to the player's character, stay with it for this reply, shown only through what happens and as the world "
            + "describes it: no panel, mission or reward the world doesn't have.";

    /** OWN_TIME for a story run by the AI alone: the world's own rules, not a System's missions and numbers. */
    static final String OWN_TIME_AI_ONLY = "Pacing: do only what this message does; never train, work or act for them unasked. If it "
            + "uses, trains with or explores their power, or rests, explores or shops, the plot's next trouble doesn't barge in "
            + "during this reply. Everything keeps its price: tasks take the story time they need and tire the body, and their "
            + "power keeps exactly the rules and limits the world gives it. Growth is slow: at most one small step at a time, a "
            + "breakthrough needs hours, a calm place and rest afterwards, may fail or hurt, and something found never pours in "
            + "several levels at once. People nearby still notice and react to anything loud, strange or striking. Don't write "
            + "that nobody comes, that it is quiet or that they are free to choose: end on something concrete in the scene.";

    /**
     * The power's true numbers, beside the player's message. Story 20 showed 7 Qi Points where 15 + 8 - 10 made 13: the
     * narrator dropped a reward it never announced, though the right count sat in the memory far above.
     */
    static String powerNote(String power) {
        if (power == null || power.isBlank()) return null;
        return "Their power's true numbers before this reply: " + power.trim() + ". If the last panel showed other numbers, "
                + "it was wrong: continue from these. Every reward and cost in this reply gets "
                + "its own line with the sum written out (+8 Qi Points, The Guard's Patrol B: 15 + 8 = 23; -10 Qi Points, "
                + "breakthrough: 23 - 10 = 13). A mission the player completes is always "
                + "announced with its reward.";
    }

    /**
     * What rides beside the player's message so the narrator keeps the numbers the code keeps: the power's true counts,
     * the arts, the System shop as last listed (when the player asks for it), and the world's calendar around today.
     */
    /**
     * Beside the message in an AI-only story: only what the database holds for this moment, the people here and what is
     * remembered. No code rules; the AI keeps the world's rules itself (StoryPrompts.NARRATOR_AI_ONLY).
     */
    /** A panel edit waiting to be told to the next story turn (a story entry of this kind, cleared once a turn used it). */
    private static final String PANEL_NOTE = "panel-note";

    /**
     * The corrections the player made out of the story since the last story reply: /askai's "Fixed:" lines and the panel's
     * edits. The narrator never sees /askai turns, so without this it trusted its own earlier reply over the corrected
     * Status, and the memory step then wrote the mistake back (story 48, 2026-11-24: "Saved Spins 0 → 1" fixed, then /spin
     * said none were left and the sheet went back to 0).
     */
    private String correctionsNote(DtStory story, List<DtStoryMessage> all) {
        List<String> fixes = new ArrayList<>(correctionsAfterLastReply(all));
        for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), PANEL_NOTE)) fixes.add(e.getBody());
        if (fixes.isEmpty()) return null;
        return "The player corrected the record out of the story: " + String.join("; ", fixes) + ". The Status, the cards and "
                + "the memories are now right: follow them over anything said earlier in the story.";
    }

    /** The "Fixed:" lines of /askai answers since the last story reply. */
    static List<String> correctionsAfterLastReply(List<DtStoryMessage> all) {
        int last = -1;
        for (int i = 0; i < all.size(); i++) {
            DtStoryMessage m = all.get(i);
            if (NARRATOR.equals(m.getRole()) && STORY.equals(m.getKind())) last = i;
        }
        List<String> out = new ArrayList<>();
        for (int i = last + 1; i < all.size(); i++) {
            DtStoryMessage m = all.get(i);
            if (!NARRATOR.equals(m.getRole()) || !OOC.equals(m.getKind()) || m.getContent() == null) continue;
            int at = m.getContent().indexOf("\nFixed:\n");
            if (at < 0) continue;
            for (String line : m.getContent().substring(at + 8).split("\n")) {
                if (!line.startsWith("- ")) break;
                out.add(cut(line.substring(2).trim(), 400));
            }
        }
        return out;
    }

    /**
     * For the memory step: the corrections made before the newest exchange, so it keeps them instead of writing back what an
     * earlier reply said.
     */
    private String keeperCorrections(DtStory story, int seq) {
        List<DtStoryMessage> before = messages.findByStoryIdOrderBySeqAsc(story.getId()).stream().filter(m -> m.getSeq() < seq - 1).toList();
        List<String> fixes = new ArrayList<>(correctionsAfterLastReply(before));
        for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), PANEL_NOTE)) fixes.add(e.getBody());
        if (fixes.isEmpty()) return "";
        return "\n\n# Corrections the player made out of the story before the newest exchange (keep them)\n- " + String.join("\n- ", fixes);
    }

    static final Set<String> DIRECTOR_ONLY_SECTIONS = Set.of("plot", "secrets");
    static final Set<String> DIRECTOR_ONLY_FIELDS = Set.of("name", "entryName", "secret", "purpose", "want", "fear", "offscreen",
            "planned", "fate", "cause", "why", "sign", "breaks");

    /** A short line saying what the player changed in the panel, for the next story turn. */
    private void notePanelEdit(DtStory s, String section, String action, Map<String, Object> data) {
        // The note reaches the narrator, which must never see what only the director knows: the plot, the world's secrets,
        // people's hidden aims and unmet names, deals' fates
        if (DIRECTOR_ONLY_SECTIONS.contains(section)) return;
        StringBuilder what = new StringBuilder(section);
        if (!"save".equals(action)) what.append(" (").append(action).append(")");
        List<String> parts = new ArrayList<>();
        data.forEach((k, v) -> {
            if (v == null || "id".equals(k) || "index".equals(k) || DIRECTOR_ONLY_FIELDS.contains(k)) return;
            String text = v instanceof List<?> list ? String.join(", ", list.stream().map(String::valueOf).toList()) : String.valueOf(v);
            if (!text.isBlank()) parts.add(k + " → " + cut(text, 120));
        });
        if (!parts.isEmpty()) what.append(": ").append(String.join(", ", parts));
        DtStoryEntry e = new DtStoryEntry();
        e.setStory(s);
        e.setKind(PANEL_NOTE);
        e.setName("Panel edit");
        e.setStatus("open");
        e.setBody(cut(what.toString(), 600));
        e.setKnown(e.getBody());
        entries.save(e);
    }

    private String aiOnlyNotes(DtStory story, List<DtStoryMessage> all, String input) {
        StoryExtras x = extrasOf(stories.findById(story.getId()).orElse(story));
        List<String> notes = new ArrayList<>();
        String fightLine = null;
        String corrected = correctionsNote(story, all);
        if (corrected != null) notes.add(corrected);
        String here = peopleHereNote(story, all, input);
        if (here != null) notes.add(here);
        // Close people live on while away (2026-11-27): what one did, for the narrator to bring in where it fits
        if (!characters.findByStoryIdOrderByIdAsc(story.getId()).isEmpty()) {
            int seq = all.isEmpty() ? 0 : all.get(all.size() - 1).getSeq();
            String away = StoryCast.awayNote(cardsOf(story.getId()), seq);
            if (away != null) notes.add(away);
        }
        String recalled = recallNote(story, all, input, x.ledgerOrEmpty(), x.ledgerOrEmpty().today());
        if (recalled != null) notes.add(recalled);
        // Chapters he chose (2026-11-29): an opening to hear of, news of one that passed, the act in play when he's at it
        int lastReply = all.stream().filter(m -> NARRATOR.equals(m.getRole())).mapToInt(DtStoryMessage::getSeq).max().orElse(0);
        String chapter = input != null && input.startsWith("/") ? null
                : StoryChapters.note(x.ledgerOrEmpty().chaptersOrEmpty(), input, lastReply, dayNumber(x.ledgerOrEmpty().today()), story.getAvatarName());
        if (chapter != null) {
            log.info("Story {}: chapter note: {}", story.getId(), cut(chapter, 300));
            notes.add(chapter);
        }
        // Cultivation Life: the real numbers and the fight already rolled (docs/games/cultivation/01-design.md)
        CultState cult = x.ledgerOrEmpty().cultivation();
        if (cult != null) {
            List<StoryCast.Card> cards = cardsOf(story.getId());
            Integer today = dayNumber(x.ledgerOrEmpty().today());
            CultState known = Cultivation.withPeople(Cultivation.dated(cult, today), cards, today);
            String c = Cultivation.note(story.getId(), known, StoryCast.present(cards, lastReply, input), today, story.getAvatarName(),
                    input, nextSeq(all) + 1);
            log.info("Story {}: cultivation note: {}", story.getId(), cut(c, 400));
            notes.add(c);
            // what the people here have, so nobody gives or pays more than they do (the player, 2 Dec)
            String means = CultivationWealth.meansLine(known, StoryCast.present(cards, lastReply, input));
            if (means != null) notes.add(means);
            // The fight, on its own, last before the length: where the narrator keeps to it (1 Dec QA)
            fightLine = Cultivation.fightLine(story.getId(), known, StoryCast.present(cards, lastReply, input), today, input, nextSeq(all) + 1);
            if (fightLine != null) log.info("Story {}: {}", story.getId(), fightLine);
            // Who his parents are, as the space matched them, so the story and the screen agree (30 Nov playtest)
            String family = CultivationSpace.familyLine(known, cards);
            String awayNow = CultivationSpace.awayLine(story.getId(), known, cards, today);
            if (awayNow != null) notes.add(awayNow);
            if (family != null) notes.add(family);
            String system = CultivationSystem.noteLine(x.ledgerOrEmpty().system());
            if (system != null) notes.add(system);
            if (x.ledgerOrEmpty().system() != null) notes.add(Cultivation.systemStatus(known, today, story.getAvatarName()));
            String standing = CultivationStanding.noteLine(x.ledgerOrEmpty().standingOrEmpty(), known.hero());
            if (standing != null) notes.add(standing);
            // v2: what he holds and how, his groups, and what each person here knows, from the blocks (R5)
            if (x.ledgerOrEmpty().world() != null) {
                String w = CultivationWorld.note(CultivationWorld.syncCards(x.ledgerOrEmpty().world(), cards),
                        StoryCast.present(cards, lastReply, input));
                if (w != null) {
                    log.info("Story {}: v2 note: {}", story.getId(), cut(w, 400));
                    notes.add(w);
                }
                // v2 phase 7: what he tries (paying, giving, selling, going into a place) settled by the rules before the reply
                String settled = settledFirst(story, input, known, CultivationWorld.syncCards(x.ledgerOrEmpty().world(), cards), today);
                if (settled != null) notes.add(settled);
            }
        }
        if (fightLine != null) notes.add(fightLine);
        notes.add(lengthNote(story.getAvatarName(), story.getReplyLength(),
                povBefore(all, Integer.MAX_VALUE, input, story.getAvatarName()) != null));
        return notes.isEmpty() ? null : String.join(" ", notes);
    }

    private static final int INTENT_TOKENS = 600;

    /**
     * Cultivation Life v2, phase 7: a small read of what his message tries (only when it names paying, giving, selling,
     * buying, lending or going into a place), settled by the rules for the narrator; null when there is nothing to settle
     * or the read fails (the reply goes on as before).
     */
    private String settledFirst(DtStory story, String input, CultState c, com.cerouno.mythrift.games.ng.world.World w, Integer today) {
        if (!CultivationIntent.worthReading(input)) return null;
        try {
            CultivationIntent.Intents in = gemini.json(story.getAiModel(), "story-intent", CultivationIntent.SYSTEM,
                    CultivationIntent.userText(story.getAvatarName(), input, c, w), CultivationIntent.schema(), CultivationIntent.Intents.class, INTENT_TOKENS);
            List<String> lines = CultivationIntent.settle(in, c, w, today == null ? 0 : today);
            log.info("Story {}: v2 intent: {} -> {}", story.getId(), in == null ? null : in.intents(), lines);
            return CultivationIntent.note(lines);
        } catch (RuntimeException e) {
            log.warn("Story {}: v2 intent read failed, the reply goes on without it: {}", story.getId(), e.getMessage());
            return null;
        }
    }

    /**
     * The reply's length beside the message itself, where the model keeps to it: Her Only Disciple's replies ran past the cap
     * nearly every turn with the rule only in the system prompt (2026-11-24).
     */
    static String lengthNote(String name, String replyLength) {
        return lengthNote(name, replyLength, false);
    }

    /** watching: the story follows someone else (/changepov), whom the narrator plays in full, so it ends at a pause instead. */
    static String lengthNote(String name, String replyLength, boolean watching) {
        double f = StoryPrompts.LENGTHS.getOrDefault(StoryPrompts.normalLength(replyLength), 1.0);
        return "Length: about " + Math.round(250 * f) + " to " + Math.round(450 * f) + " words, one scene beat. Routine steps the "
                + "message lists get a line or two each; spend the words on the moment that matters, and "
                + (watching ? "stop at a natural pause in the followed person's scene."
                : "stop at the first point where " + name + " would speak, act or decide.");
    }

    /** A cut reply up to its last whole paragraph, when that keeps at least half of it; otherwise as it is. */
    static String toLastParagraph(String text) {
        if (text == null) return null;
        String t = text.trim();
        int at = t.lastIndexOf("\n\n");
        return at >= t.length() / 2 ? t.substring(0, at).trim() : t;
    }

    private String turnNotes(DtStory story, List<DtStoryMessage> all, String input) {
        if (story.isAiOnly()) return aiOnlyNotes(story, all, input);
        StoryExtras x = stories.findById(story.getId()).map(this::extrasOf).orElse(StoryExtras.empty());
        List<String> notes = new ArrayList<>();
        String corrected = correctionsNote(story, all);
        if (corrected != null) notes.add(corrected);
        StatusFields s = x.status();
        if (s != null) {
            String rank = rankNote(s.rank());
            if (rank != null) notes.add(rank);
            String role = roleNote(x.ledgerOrEmpty().role());
            if (role != null) notes.add(role);
            String power = powerNote(s.power());
            if (power != null) notes.add(power);
            String breakthrough = breakthroughNote(s.power(), input, s.rank(), s.arts(), x.ledgerOrEmpty().roseOn(),
                    later(lastPanelDate(all), x.ledgerOrEmpty().today()), premiseOf(story));
            if (breakthrough != null) notes.add(breakthrough);
            String arts = artsNote(s.arts());
            if (arts != null) notes.add(arts);
            String study = studyNote(s.arts(), later(lastPanelDate(all), x.ledgerOrEmpty().today()));
            if (study != null) notes.add(study);
        }
        String today = later(lastPanelDate(all), x.ledgerOrEmpty().today());
        // The story's date, as the code knows it, for every panel and reply (story 30's panel said Day 12 while the code
        // was on Day 6)
        if (today != null) notes.add("The story's date now: " + today + ". A panel shows this date; a reply that lets days pass "
                + "opens each new day with its date line.");
        String shop = shopNote(x.ledgerOrEmpty(), today, input);
        if (shop != null) notes.add(shop);
        String capped = input != null && SHOP_WORDS.matcher(input).find() ? methodCappedNote(s) : null;
        if (capped != null) notes.add(capped);
        // A daily-spin world: no missions, the panel's spin line, and shop prices that keep up with the spins' Qi Points
        boolean spinWorld = StorySpin.spinWorld(premiseOf(story));
        if (spinWorld) {
            Ledger spinLedger = x.ledgerOrEmpty();
            int ready = spinLedger.spins() == null && spinLedger.spinDay() == null ? 1 : spinLedger.spinsSaved();
            notes.add(StorySpin.status(ready, spinLedger.sinceRare() == null ? 0 : spinLedger.sinceRare()));
            // A breakthrough's bonus spin is counted after the reply, so the reply making it is told the count after it
            if (input != null && BREAKTHROUGH_ASKED.matcher(input).find()) {
                // Story 33 (2026-11-23): told "1 saved after it", the narrator still wrote "total: 2"; the exact line is given
                notes.add("If this reply makes the breakthrough, it also gives a bonus spin, and its System notice says exactly "
                        + "\"Daily spin: +1 saved (total: " + (ready + 1) + ")\"");
            }
            // A world with its own shop rules keeps them (the player chose, 2026-11-22)
            if (input != null && SHOP_WORDS.matcher(input).find() && s != null && !blank(s.power())
                    && !StorySpin.ownShopPrices(premiseOf(story))) {
                Matcher needs = BREAKTHROUGH_NEEDS.matcher(s.power());
                Integer at = StorySpin.position(s.rank());
                if (needs.find()) notes.add(StorySpin.shopPrices(number(needs.group(1)), at == null ? 1 : Math.max(1, at)));
            }
        }
        // A command that only shows something (/system, /map, /shop) moves no story: story 25's /system panel was handed
        // the mission nudge and made up "The Morning Ration" with no scene behind it
        if (isCutaway(input)) return notes.isEmpty() ? null : String.join(" ", notes);
        // The narrator added the full System panel to nearly every reply of story 30, though the world shows it only when
        // called, and each copied the last one's numbers
        notes.add("No System panel in this reply: the player hasn't called it. Only short System notices of what changed.");
        String pace = paceNote(x.ledgerOrEmpty(), today);
        if (pace != null) notes.add(pace);
        String deals = dealsNote(x.ledgerOrEmpty(), input, today);
        if (deals != null) notes.add(deals);
        notes.add(CAUSE_NOTE);
        String world = premiseOf(story);
        String passed = passedNote(world, panelDateBefore(all, today), today);
        if (passed != null) notes.add(passed);
        String calendar = calendarNote(world, today);
        if (calendar != null) notes.add(calendar);
        String missions = spinWorld ? null : missionNote(all, s == null ? null : s.power());
        if (missions != null) notes.add(missions);
        String taken = spinWorld ? null : missionTakenNote(all, input);
        if (taken != null) notes.add(taken);
        String growth = growthNote(x.ledgerOrEmpty(), firstPanelDate(all), today, firstPanelLevel(all));
        if (growth != null) notes.add(growth);
        String here = peopleHereNote(story, all, input);
        if (here != null) notes.add(here);
        String recalled = recallNote(story, all, input, x.ledgerOrEmpty(), today);
        if (recalled != null) notes.add(recalled);
        String power = powerHereNote(story, all, input, s);
        if (power != null) notes.add(power);
        String concealed = s == null ? null : StoryCast.concealNote(story.getAvatarName(), s.rank(), StoryCast.concealment(s.items()));
        if (concealed != null) notes.add(concealed);
        String replyBefore = all.stream().filter(m -> NARRATOR.equals(m.getRole())).reduce((a, b) -> b).map(DtStoryMessage::getContent).orElse("");
        if (isFight(input, replyBefore)) {
            List<StoryCast.Card> cards = cardsOf(story.getId());
            Map<String, String> known = new LinkedHashMap<>();
            // With cards, their levels are the true ones; the world's cast is read only for a story without them
            if (cards.isEmpty()) {
                for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), RELATIONSHIP)) known.put(e.getName(), e.getBody());
            } else {
                known.putAll(StoryCast.levels(cards));
            }
            String lastReply = all.stream().filter(m -> NARRATOR.equals(m.getRole())).reduce((a, b) -> b).map(DtStoryMessage::getContent).orElse("");
            notes.add(StoryCast.hideNames(cards, fightNote(s == null ? null : s.rank(), known,
                    cards.isEmpty() ? castLevels(world) : Map.of(), input + "\n" + lastReply)));
        }
        // Last, right beside the player's message: an item it uses that the character lost
        String lost = lostNote(x.ledgerOrEmpty(), s == null ? null : s.items(), input, story.getAvatarName());
        if (lost != null) {
            log.info("Story {}: the message uses something lost: {}", story.getId(), lost);
            notes.add(lost);
        }
        return notes.isEmpty() ? null : String.join(" ", notes);
    }

    /** A mission offered: "[Choice] Name | A: path", not the empty template "[Choice] none | A: none". */
    private static final Pattern MISSION_OFFERED = Pattern.compile(
            "(?i)\\[Choice\\]\\s*(?!none\\b)[^|\\n]{3,}\\|\\s*A:\\s*(?!none\\b)\\S");

    /** The memory's power line says no mission is open ("missions: none"). */
    private static final Pattern NO_MISSION = Pattern.compile("(?i)\\bmissions?\\s*:\\s*none\\b");

    static int repliesWithoutMission(List<DtStoryMessage> all) {
        return repliesWithoutMission(all, null);
    }

    /**
     * How many of the newest replies passed without a mission on offer, back to the last one that offered one. A reply
     * counts when its panel shows no mission, or, now that the panel shows only when called, when the memory's power line
     * says none is open; other replies don't count.
     */
    static int repliesWithoutMission(List<DtStoryMessage> all, String power) {
        boolean noneOpen = power != null && NO_MISSION.matcher(power).find();
        int n = 0;
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (!NARRATOR.equals(m.getRole()) || m.getContent() == null) continue;
            if (MISSION_OFFERED.matcher(m.getContent()).find()) break;
            if (noneOpen || m.getContent().contains("Active Mission")) n++;
        }
        return n;
    }

    /**
     * A nudge when the System has gone quiet: story 23 went fifteen replies through crowded scenes without a mission,
     * copying the panel's template as "[Choice] none | A: none", though its world says a new one comes within the day.
     */
    static String missionNote(List<DtStoryMessage> all) {
        return missionNote(all, null);
    }

    static String missionNote(List<DtStoryMessage> all, String power) {
        int quiet = repliesWithoutMission(all, power);
        if (quiet < 2) return null;
        // Story 25: a mission about a kitchen steward's demand nobody in the scene made, for a shift already over, with
        // "10 to 15" as its reward
        return "No System mission has been offered for " + quiet + " replies. Unless this reply is seclusion or sleep, "
                + "the System offers one now, from something this reply shows happening: show that situation first (who, "
                + "what they want, what is at stake), then the offer in its own short System block, a Choice with two or "
                + "three paths that are still possible now, each with one fixed reward taken from the Reward scale (\"12 Qi "
                + "Points\", never a range), and none that needs money or things they don't have. When there truly is none, "
                + "a panel's line reads only \"Active Mission: none\".";
    }

    /** The open mission in a reply: "Active Mission: [Choice] Name", its paths on the lines (or "|" parts) after it. */
    private static final Pattern ACTIVE_MISSION = Pattern.compile("(?i)Active Mission:\\s*\\[Choice\\]\\s*([^|\\n]+)");
    private static final Pattern MISSION_PATH = Pattern.compile("^\\s*([A-D])\\s*[:.)]\\s*(.+?)\\s*$");
    private static final Pattern PATH_REWARD = Pattern.compile("(?i)\\(\\s*Reward:\\s*([^)]+)\\)");
    private static final Pattern PATH_LETTER = Pattern.compile("(?i)^\\W*(?:i\\s+)?(?:choose|pick|take|go with)?\\s*(?:option|path|choice)?\\s*([A-D])\\b(?:\\s*[:.)]|\\W*$)");

    /**
     * Which path of the last offered mission the player's message takes, as a note naming its reward. Story 26: "Leave the
     * disciple and immediately begin practicing..." took The Silent Witness's B (80 Qi Points), but the memory's mission line
     * still named an older mission without amounts, and the reply gave only the day's training.
     */
    static String missionTakenNote(List<DtStoryMessage> all, String input) {
        if (input == null || input.isBlank() || input.startsWith("/")) return null;
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (!NARRATOR.equals(m.getRole()) || m.getContent() == null) continue;
            Matcher mission = ACTIVE_MISSION.matcher(m.getContent());
            String title = null;
            int at = -1;
            while (mission.find()) {
                title = mission.group(1).trim();
                at = mission.end();
            }
            // Only the last reply's offer is open: an older one was answered or let go
            if (title == null || title.equalsIgnoreCase("none")) return null;
            Map<String, String> paths = new LinkedHashMap<>();
            for (String line : m.getContent().substring(at).split("\n|\\|")) {
                Matcher p = MISSION_PATH.matcher(line);
                if (p.matches()) paths.putIfAbsent(p.group(1).toUpperCase(Locale.ROOT), p.group(2));
                else if (!paths.isEmpty() && !line.isBlank()) break;
            }
            String chosen = chosenPath(paths, input);
            if (chosen == null) return null;
            Matcher reward = PATH_REWARD.matcher(paths.get(chosen));
            if (!reward.find()) return null;
            return "This message takes path " + chosen + " of the System mission \"" + title + "\" (Reward: "
                    + reward.group(1).trim() + "). When this reply carries it out, it says so in its own System block: "
                    + "\"Mission Completed: " + title + " (" + chosen + ")\", the reward, and its sum written out.";
        }
        return null;
    }

    /** The path a message takes: named by its letter, or most of a path's words in the message. */
    static String chosenPath(Map<String, String> paths, String input) {
        if (paths.isEmpty()) return null;
        Matcher letter = PATH_LETTER.matcher(input.replace("*", " ").trim());
        if (letter.find() && paths.containsKey(letter.group(1).toUpperCase(Locale.ROOT))) return letter.group(1).toUpperCase(Locale.ROOT);
        Set<String> said = new HashSet<>(List.of(plainWords(input).split(" ")));
        String best = null;
        double bestScore = 0, second = 0;
        for (Map.Entry<String, String> e : paths.entrySet()) {
            String text = PATH_REWARD.matcher(e.getValue()).replaceAll("");
            List<String> words = new ArrayList<>(new HashSet<>(List.of(plainWords(text).split(" "))));
            words.removeIf(w -> w.length() < 3);
            if (words.isEmpty()) continue;
            double score = words.stream().filter(said::contains).count() / (double) words.size();
            if (score > bestScore) {
                second = bestScore;
                bestScore = score;
                best = e.getKey();
            } else if (score > second) {
                second = score;
            }
        }
        return bestScore >= 0.6 && bestScore - second >= 0.2 ? best : null;
    }

    /** Words that ask for the shop, not only "shop" ("what can I buy", "sell this"). */
    private static final Pattern SHOP_WORDS = Pattern.compile("(?i)\\b(shops?|store|buy|purchase|sell|wares|prices?)\\b");

    /** Two shop listings with the same items and prices, whatever the spacing. */
    static boolean sameListing(String a, String b) {
        if (a == null || b == null) return false;
        return a.replaceAll("\\s+", " ").trim().equalsIgnoreCase(b.replaceAll("\\s+", " ").trim());
    }

    /** The date on the newest panel before the one dated today, to see how far the last reply moved time. */
    static String panelDateBefore(List<DtStoryMessage> all, String today) {
        boolean seenToday = false;
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (!NARRATOR.equals(m.getRole())) continue;
            String date = panelDate(m.getContent());
            if (date == null) continue;
            if (!seenToday) {
                seenToday = true;
                continue;
            }
            return date;
        }
        return null;
    }

    /**
     * What the world's calendar held on the days the last reply skipped (a seclusion, a time skip), so the hero comes out
     * to what happened: the ration he didn't collect, the market he missed.
     */
    static String passedNote(String world, String before, String today) {
        Integer from = dayNumber(before);
        Integer to = dayNumber(today);
        List<CalendarEvent> events = calendarOf(world);
        if (from == null || to == null || to - from < 2 || events.isEmpty()) return null;
        List<String> lines = new ArrayList<>();
        for (int d = from + 1; d < to && lines.size() < 8; d++) {
            int y = (d - 1) / 360 + 1, m = (d - 1) % 360 / 30 + 1, day = (d - 1) % 30 + 1;
            for (CalendarEvent e : events) {
                if (e.days() != null && e.on(y, m, day)) lines.add("Day " + day + ", Month " + m + ": " + e.text());
                if (e.days() == null && day == 1 && e.on(y, m, day)) lines.add("from Day 1, Month " + m + ": " + e.text());
            }
        }
        if (lines.isEmpty()) return null;
        return "While the story moved from " + before + " to " + today + ", these days passed: " + String.join("; ", lines)
                + ". They happened without the hero; show what came of them where it matters (a ration not collected, news "
                + "of what he missed).";
    }

    /** Their methods and arts as last recorded, so a method's multiplier and an art's mastery aren't re-guessed. */
    static String artsNote(List<String> arts) {
        if (arts == null || arts.isEmpty()) return null;
        // Story 24: the keeper copied "×0.5" (the panel's no-method rate) into the method's entry, and "use these
        // multipliers" then made the narrator show it; the world's rules decide multipliers, this list only what is known.
        return "Their arts and methods as recorded (names, ranks and mastery; take multipliers and rates from the world's "
                + "rules, not from this list): " + String.join("; ", arts) + ". A day's practice of a combat art adds one "
                + "practice day to it.";
    }

    /** The date on the newest System panel in the story so far. */
    /**
     * The player-led pace (the player chose, 2026-11-23: "I was pursued and cornered everywhere, I cannot even role play"):
     * protected time holds, deals in force hold, and otherwise trouble comes about once a week, never in the middle of the
     * player's own plan.
     */
    static String paceNote(Ledger ledger, String today) {
        StringBuilder out = new StringBuilder("Pace: this story is player-led. Let the player pursue their own plan in this reply; "
                + "nothing new hunts, summons, orders, ambushes or corners them unless the plot's current beat has come on its "
                + "date, and trouble comes at most about once a week of story time.");
        Integer now = dayNumber(today), until = ledger == null ? null : dayNumber(ledger.safeUntil());
        if (now != null && until != null && now < until) {
            out.append(" Protected until ").append(ledger.safeUntil())
                    .append(blank(ledger.safeWhy()) ? "" : " (" + ledger.safeWhy() + ")")
                    .append(": no threat, attack, summons, order, betrayal or interruption reaches them before then; the plot moves "
                            + "off-screen and its news waits. Only something the player starts can break it.");
        }
        if (ledger != null && ledger.leads() != null && !ledger.leads().isEmpty()) {
            out.append(" Open leads the player may pursue or ignore: ").append(String.join("; ", ledger.leads()))
                    .append(". Never push one, remind them of it, or make one urgent; when they pursue one, play it, and when they "
                            + "drop it, it simply waits.");
        }
        return out.toString();
    }

    private static final int MAX_OPEN_DEALS = 8;
    private static final int MAX_ENDED_DEALS = 4;
    private static final int MAX_LOOSE = 5;
    /** Story days between one deal decided to break and the next (the player, 2026-11-23: no frequent betrayals). */
    static final int DAYS_BETWEEN_BREAKS = 30;
    static final String NEW_DEAL = "a new deal: ";
    static final String NEW_LOOSE = "something unexplained: ";
    static final String DEAL_SHAKEN = "a lasting deal shaken: ";
    /** What may make someone break a deal: their own want or secret, a stronger hand, the player himself, a bribe or threat. */
    private static final Set<String> BREAK_CAUSES = Set.of("want", "hand", "player", "offer");

    private static String dealLine(Deal d) {
        return (blank(d.by()) ? "" : d.by().trim() + ": ") + d.terms().trim() + (blank(d.due()) ? "" : " (due " + d.due().trim() + ")")
                + (d.lastingDeal() ? " (lasting)" : "");
    }

    private static List<Deal> openDeals(Ledger ledger) {
        return ledger == null ? List.of() : ledger.dealsNow().stream().filter(Deal::open).toList();
    }

    static Ledger withDealUpdates(Ledger ledger, List<DealUpdate> added, List<DealEnd> ended, String today) {
        return withDealUpdates(ledger, added, ended, null, today);
    }

    /**
     * The memory step's deals: what the story showed about the listed ones (by their number among the open ones, as it was
     * shown them): strains and mends, then which were kept or broken; then the new ones. Every open deal stays until the
     * story ends it, and past eight the oldest one-off deal goes first, never a lasting one; the last few ended ones stay so
     * a broken one can still be asked about.
     */
    static Ledger withDealUpdates(Ledger ledger, List<DealUpdate> added, List<DealEnd> ended, List<DealEvent> events, String today) {
        if ((added == null || added.isEmpty()) && (ended == null || ended.isEmpty()) && (events == null || events.isEmpty())) return ledger;
        List<Deal> all = new ArrayList<>(ledger.dealsNow());
        List<Deal> open = new ArrayList<>(openDeals(ledger));
        if (events != null) {
            for (DealEvent e : events) {
                if (e == null || e.number() == null || e.number() < 1 || e.number() > open.size() || blank(e.what())) continue;
                String kind = blank(e.kind()) ? "" : e.kind().trim().toLowerCase(Locale.ROOT);
                if (!kind.equals("strain") && !kind.equals("mend")) continue;
                Deal d = open.get(e.number() - 1);
                Deal next = d.withEvent(kind.equals("strain"), cut(e.what().trim(), 200) + (today == null ? "" : " (" + today + ")"));
                all.set(all.indexOf(d), next);
                open.set(e.number() - 1, next);
            }
        }
        if (ended != null) {
            for (DealEnd e : ended) {
                if (e == null || e.number() == null || e.number() < 1 || e.number() > open.size()) continue;
                String outcome = "broken".equalsIgnoreCase(blank(e.outcome()) ? "" : e.outcome().trim()) ? Deal.BROKEN
                        : "kept".equalsIgnoreCase(blank(e.outcome()) ? "" : e.outcome().trim()) ? Deal.KEPT : null;
                if (outcome == null) continue;
                Deal d = open.get(e.number() - 1);
                int at = all.indexOf(d);
                if (at < 0) continue;
                // A lasting deal he broke his own side of is strained, not ended: what they do about it is theirs to
                // decide (a local play, 2026-11-23: Flash-Lite ended an attendant's service when he struck her)
                if (Deal.BROKEN.equals(outcome) && d.lastingDeal() && "player".equalsIgnoreCase(blank(e.failed()) ? "" : e.failed().trim())) {
                    Deal strained = d.withEvent(true, (blank(e.how()) ? "he broke his side" : cut(e.how().trim(), 200))
                            + (today == null ? "" : " (" + today + ")"));
                    all.set(at, strained);
                    open.set(e.number() - 1, strained);
                    continue;
                }
                all.set(at, d.ended(outcome, blank(e.how()) ? null : cut(e.how().trim(), 250), today));
            }
        }
        if (added != null) {
            for (DealUpdate u : added) {
                if (u == null || blank(u.terms())) continue;
                String terms = cut(u.terms().trim(), 300);
                if (all.stream().anyMatch(d -> d.open() && terms.equalsIgnoreCase(d.terms()))) continue;
                all.add(new Deal(blank(u.by()) ? null : cut(u.by().trim(), 80), terms, blank(u.due()) ? null : cut(u.due().trim(), 60),
                        today, Deal.OPEN, null, null, null, null, null, Boolean.TRUE.equals(u.lasting()) ? true : null,
                        null, null, null, null, null, null));
            }
        }
        List<Deal> keptOpen = new ArrayList<>(all.stream().filter(Deal::open).toList());
        while (keptOpen.size() > MAX_OPEN_DEALS) {
            Deal oldest = keptOpen.stream().filter(d -> !d.lastingDeal()).findFirst().orElse(keptOpen.get(0));
            keptOpen.remove(oldest);
        }
        List<Deal> done = all.stream().filter(d -> !d.open()).toList();
        List<Deal> out = new ArrayList<>(done.subList(Math.max(0, done.size() - MAX_ENDED_DEALS), done.size()));
        out.addAll(keptOpen);
        return ledger.withPacts(out);
    }

    /** The open deals, numbered, for the memory step to say which were kept, broken, strained or mended; no fates. */
    static String dealsForKeeper(Ledger ledger) {
        List<Deal> open = openDeals(ledger);
        if (open.isEmpty()) return null;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < open.size(); i++) out.append(i + 1).append(". ").append(dealLine(open.get(i))).append("\n");
        return out.toString().trim();
    }

    /** Why no deal may be decided to break now, or null when one may: one break at a time, a month apart. */
    static String breakBlocked(Ledger ledger, Deal except, String today) {
        List<Deal> deals = ledger == null ? List.of() : ledger.dealsNow();
        for (Deal d : deals) {
            if (!d.equals(except) && d.open() && d.willBreak()) return "another deal is already set to break (" + dealLine(d) + ")";
        }
        Integer now = dayNumber(today);
        if (now == null) return null;
        for (Deal d : deals) {
            Integer on = dayNumber(d.decidedOn());
            if (!d.equals(except) && d.willBreak() && on != null && now - on < DAYS_BETWEEN_BREAKS) {
                return "the last break was decided on " + d.decidedOn() + ", under " + DAYS_BETWEEN_BREAKS + " days ago";
            }
        }
        return null;
    }

    /** The deals for the director, numbered as the open ones, each with its fate, what the story showed since, and the rules. */
    static String dealsForDirector(Ledger ledger, String today) {
        List<Deal> open = openDeals(ledger);
        List<Deal> done = ledger == null ? List.of() : ledger.dealsNow().stream().filter(d -> !d.open()).toList();
        if (open.isEmpty() && done.isEmpty()) return null;
        StringBuilder out = new StringBuilder("# Deals with the player\n");
        for (int i = 0; i < open.size(); i++) {
            Deal d = open.get(i);
            out.append(i + 1).append(". ").append(dealLine(d)).append(blank(d.made()) ? "" : ", made " + d.made()).append(" — ")
                    .append(blank(d.fate()) ? "fate UNDECIDED: decide it now in dealFates"
                            : d.willBreak() ? "fate: break (cause " + d.cause() + "); why: " + d.why() + "; sign first: " + d.sign()
                            + "; breaks: " + d.breaks()
                            : "fate: keep");
            if (d.lastingDeal() && !blank(d.fate())) {
                out.append("; since then the story showed ").append(d.strainsSince()).append(" strain(s) and ").append(d.mendsSince())
                        .append(" mend(s)").append(d.events() == null || d.events().isEmpty() ? "" : ": " + String.join("; ", d.events()));
            }
            out.append("\n");
        }
        for (Deal d : done) out.append("- ").append(d.status()).append(": ").append(dealLine(d))
                .append(blank(d.how()) ? "" : " (" + d.how() + ")").append("\n");
        // With no date (an AI-only story), no code limit is written: the director keeps the rules in its prompt
        if (today != null) {
            String blocked = breakBlocked(ledger, null, today);
            out.append(blocked == null ? "A break may be decided now, if its cause is real."
                    : "No deal may be decided to break now: " + blocked + ". Decide keep.");
        }
        return out.toString().trim();
    }

    static Ledger withDealFates(Long storyId, Ledger ledger, List<DealFate> fates) {
        return withDealFates(storyId, ledger, fates, null, by -> false, false);
    }

    /**
     * The director's fates. Keep is the default: a break needs a cause the story holds (the player, 2026-11-23: "I don't want
     * it to be broken based on random but on situations"): "want" only when the one who promised already had a want or
     * secret on their card (wantOnCard, read before the director's own changes), "hand" only when the plot has someone
     * stronger behind it (hand), "player" or "offer" only after a strain the story showed. Only one break at a time, a month
     * apart; a break refused on a first decision becomes keep. A one-off deal's fate never changes; a lasting deal's may, but
     * to break only after a strain and back to keep only after a mend, both shown since the last decision.
     */
    /** asGiven (an AI-only story): the director's fates as it gave them, with none of the code checks below. */
    static Ledger withDealFates(Long storyId, Ledger ledger, List<DealFate> fates, String today,
                                java.util.function.Predicate<String> wantOnCard, boolean hand, boolean asGiven) {
        if (!asGiven) return withDealFates(storyId, ledger, fates, today, wantOnCard, hand);
        if (fates == null || fates.isEmpty()) return ledger;
        List<Deal> all = new ArrayList<>(ledger.dealsNow());
        List<Deal> open = openDeals(ledger);
        for (DealFate f : fates) {
            if (f == null || f.number() == null || f.number() < 1 || f.number() > open.size() || blank(f.fate())) continue;
            Deal d = open.get(f.number() - 1);
            String fate = f.fate().trim().toLowerCase(Locale.ROOT);
            if (!fate.equals("keep") && !fate.equals("break")) continue;
            Deal decided = d.withFate(fate, blank(f.cause()) ? null : f.cause().trim(), blank(f.why()) ? null : cut(f.why().trim(), 300),
                    blank(f.sign()) ? null : cut(f.sign().trim(), 250), blank(f.breaks()) ? null : cut(f.breaks().trim(), 250), today);
            int at = all.indexOf(d);
            if (at >= 0) all.set(at, decided);
        }
        return ledger.withPacts(all);
    }

    static Ledger withDealFates(Long storyId, Ledger ledger, List<DealFate> fates, String today,
                                java.util.function.Predicate<String> wantOnCard, boolean hand) {
        if (fates == null || fates.isEmpty()) return ledger;
        Ledger now = ledger;
        for (DealFate f : fates) {
            List<Deal> open = openDeals(now);
            if (f == null || f.number() == null || f.number() < 1 || f.number() > open.size() || blank(f.fate())) continue;
            Deal d = open.get(f.number() - 1);
            String fate = f.fate().trim().toLowerCase(Locale.ROOT);
            if (!fate.equals("keep") && !fate.equals("break")) continue;
            boolean first = blank(d.fate());
            if (!first) {
                if (!d.lastingDeal() || fate.equals(d.fate())) continue;
                if (fate.equals("break") && d.strainsSince() < 1 || fate.equals("keep") && d.mendsSince() < 1) {
                    if (storyId != null) log.info("Story {}: deal \"{}\" stays {}: nothing shown since it was decided", storyId, d.terms(), d.fate());
                    continue;
                }
            }
            String refused = null;
            String cause = blank(f.cause()) ? "" : f.cause().trim().toLowerCase(Locale.ROOT);
            if (fate.equals("break")) {
                if (blank(f.why()) || blank(f.breaks())) refused = "no reason or no moment given";
                else if (!BREAK_CAUSES.contains(cause)) refused = "no cause named";
                else if (cause.equals("want") && !wantOnCard.test(d.by())) refused = "no want or secret on their card";
                else if (cause.equals("hand") && !hand) refused = "no stronger hand in the plot";
                else if ((cause.equals("player") || cause.equals("offer")) && d.strainsSince() < 1) refused = "nothing shown that strained it";
                else if (breaksTooSoon(f.breaks(), today)) refused = "its moment is not a week ahead (" + f.breaks().trim() + ")";
                else refused = breakBlocked(now, d, today);
            }
            if (refused != null) {
                if (storyId != null) log.info("Story {}: break of deal \"{}\" refused ({}){}", storyId, d.terms(), refused, first ? ": kept" : "");
                if (!first) continue;
                fate = "keep";
            }
            Deal decided = fate.equals("keep") ? d.withFate("keep", null, null, null, null, today)
                    : d.withFate("break", cause, cut(f.why().trim(), 300), blank(f.sign()) ? null : cut(f.sign().trim(), 250),
                    cut(f.breaks().trim(), 250), today);
            List<Deal> all = new ArrayList<>(now.dealsNow());
            all.set(all.indexOf(d), decided);
            now = now.withPacts(all);
            if (storyId != null) log.info("Story {}: deal \"{}\" will be {}{}", storyId, d.terms(), fate.equals("keep") ? "kept" : "broken",
                    fate.equals("break") ? " (" + cause + ": " + decided.why() + ")" : "");
        }
        return now;
    }

    /**
     * For the narrator: deals that hold are kept when due; one the director will break gets its sign and then a break the
     * player can see, with the reason unsaid; a broken one's truth is given only when its breaker is asked (the player,
     * 2026-11-23: Bai Wanqing's broken promise had no sign, and her reason was made up when he asked).
     */
    static String dealsNote(Ledger ledger, String input) {
        return dealsNote(ledger, input, null);
    }

    /** Story days a deal decided to break shows only its sign first (a local play, 2026-11-23: an attendant turned the same day). */
    static final int DAYS_BEFORE_BREAK = 7;

    private static final Pattern A_DATE = Pattern.compile("Day \\d+, Month \\d+(?:, Year \\d+)?");

    /**
     * A break's moment that names a date less than a week from today, or one already past (a local play, 2026-11-23: the
     * director wrote "the deal broke on Day 3, when he struck him" as the moment, so it never came).
     */
    static boolean breaksTooSoon(String breaks, String today) {
        Integer now = dayNumber(today);
        if (breaks == null || now == null) return false;
        Matcher m = A_DATE.matcher(breaks);
        while (m.find()) {
            Integer at = dayNumber(m.group());
            if (at != null && at < now + DAYS_BEFORE_BREAK) return true;
        }
        return false;
    }

    /** "Day 9, Month 2, Year 1" for a day number counted as dayNumber counts. */
    static String dateOfDay(int n) {
        return "Day " + ((n - 1) % 30 + 1) + ", Month " + ((n - 1) % 360 / 30 + 1) + ", Year " + ((n - 1) / 360 + 1);
    }

    static String dealsNote(Ledger ledger, String input, String today) {
        List<Deal> open = openDeals(ledger);
        List<Deal> broken = ledger == null ? List.of() : ledger.dealsNow().stream().filter(d -> Deal.BROKEN.equals(d.status())).toList();
        List<String> parts = new ArrayList<>();
        List<String> hold = open.stream().filter(d -> !d.willBreak()).map(StoryServiceImpl::dealLine).toList();
        if (!hold.isEmpty()) {
            parts.add("Deals in force, which hold: " + String.join("; ", hold) + ". When one comes due, show it kept plainly (what was "
                    + "promised arrives or is done).");
        }
        for (Deal d : open) {
            if (!d.willBreak()) continue;
            Integer now = dayNumber(today), decided = dayNumber(d.decidedOn());
            if (now != null && decided != null && now < decided + DAYS_BEFORE_BREAK) {
                parts.add("A deal that is quietly turning: " + dealLine(d) + ". For now "
                        + (blank(d.sign()) ? "nothing shows yet" : "only show this sign, once, when it fits the scene: " + d.sign())
                        + ". Nothing breaks yet: until " + dateOfDay(decided + DAYS_BEFORE_BREAK) + " " + d.by() + " still does what was "
                        + "promised, and no one says or thinks the deal is broken.");
                continue;
            }
            parts.add("A deal that will not be kept: " + dealLine(d) + ". The player must see it coming and see it break: "
                    + (blank(d.sign()) ? "" : "show this sign once, when it fits the scene: " + d.sign() + ". ")
                    + "It breaks " + d.breaks() + ": then show plainly on screen who failed to do what, so the player knows the deal "
                    + "was broken. Don't explain why.");
        }
        for (Deal d : broken) {
            if (blank(d.why()) || !mentions(input, d.by())) continue;
            parts.add("Broken deal: " + dealLine(d) + (blank(d.how()) ? "" : " (" + d.how() + ")") + ". The truth behind it, if "
                    + d.by() + " is asked: " + d.why() + ". " + d.by() + " answers from this truth in their own way (honest, "
                    + "evasive or lying as their nature leads), never with a new reason that contradicts it.");
        }
        return parts.isEmpty() ? null : String.join(" ", parts);
    }

    /** Small words in a label that are never part of a name ("Woman in a patched apron"). */
    private static final Set<String> NAME_FILLER = Set.of("in", "of", "on", "at", "to", "an", "the", "and", "with", "by", "a");

    /** Whether the player's message names someone, by any part of the name that isn't a title. */
    static boolean mentions(String input, String who) {
        if (blank(input) || blank(who)) return false;
        String said = input.toLowerCase(Locale.ROOT);
        for (String w : who.replaceAll("\\(.*?\\)", " ").toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (w.length() >= 2 && !NAME_FILLER.contains(w) && !StoryCast.isTitleWord(w) && Pattern.compile("\\b" + Pattern.quote(w) + "\\b").matcher(said).find()) return true;
        }
        return false;
    }

    /** The memory step's unexplained happenings: those it saw answered leave (by number), new ones join, the oldest go past five. */
    static Ledger withLooseEnds(Ledger ledger, List<String> added, List<Integer> explained) {
        if ((added == null || added.isEmpty()) && (explained == null || explained.isEmpty())) return ledger;
        List<String> was = ledger.loose() == null ? List.of() : ledger.loose();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < was.size(); i++) if (explained == null || !explained.contains(i + 1)) out.add(was.get(i));
        if (added != null) {
            for (String a : added) {
                if (blank(a)) continue;
                String line = cut(a.trim(), 250);
                if (out.stream().noneMatch(o -> o.equalsIgnoreCase(line))) out.add(line);
            }
        }
        while (out.size() > MAX_LOOSE) out.remove(0);
        return ledger.withLoose(out);
    }

    /** The unexplained happenings, numbered, for the memory step and the director. */
    static String looseList(Ledger ledger) {
        if (ledger == null || ledger.loose() == null || ledger.loose().isEmpty()) return null;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < ledger.loose().size(); i++) out.append(i + 1).append(". ").append(ledger.loose().get(i)).append("\n");
        return out.toString().trim();
    }

    /**
     * Cause before effect (story 30, 2026-11-23: guards at his door spoke of "a patrol found with broken blades" he never
     * saw or caused, and nobody ever said what it was).
     */
    static final String CAUSE_NOTE = "Cause before effect: nothing strikes the player from off screen without a cause the reader can "
            + "follow. A death, accusation, order, summons or attack the reader didn't see happen is either the plot event you were "
            + "given, or comes in the same scene with who did it, or who claims what and why they blame him, in words a reader "
            + "hearing it for the first time understands.";

    private static final int MAX_LEADS = 3;

    /** The director's leads, at most three, kept when it gave none. */
    static Ledger leadsFrom(Ledger ledger, List<String> leads) {
        if (leads == null) return ledger;
        List<String> kept = leads.stream().filter(l -> !blank(l)).map(l -> cut(l.trim(), 300)).limit(MAX_LEADS).toList();
        return kept.isEmpty() ? ledger : ledger.withLeads(kept);
    }

    private static final int PARK_AFTER_SEQ = 16;
    private static final int MAX_KNOWN = 10;

    /**
     * One plot until it ends (the player, 2026-11-23: "even after playing for a while I still cannot shape what's going on";
     * story 30 had 12 plots in 88 turns, renamed under "advance" and dropped before any answer). A new plot only when the
     * last beat has happened, or when the player left the plot behind long enough to park it as a lead; otherwise the title,
     * truth, twist and what each beat reveals stay, the beat moves on at most one step and never back, and the director may
     * only adjust the coming beats' details.
     */
    static ArcPlan lockedPlot(Long storyId, ArcPlan old, ArcPlan plan, String why, String parkedLead, int seq) {
        if (old == null || old.beats() == null || old.beats().isEmpty()) return started(plan, "new", seq);
        String action = plan.action() == null ? "keep" : plan.action();
        boolean fresh = "new".equals(action) || "replace".equals(action) || "park".equals(action);
        int at = old.currentBeat() == null ? 1 : old.currentBeat();
        if (fresh) {
            boolean ended = old.ended() || at >= old.beats().size() && why != null && why.startsWith("the current beat happened");
            boolean parks = "park".equals(action) && !blank(parkedLead) && (old.startedSeq() == null || seq - old.startedSeq() >= PARK_AFTER_SEQ);
            if (ended || parks) return started(plan, ended ? "replace" : "park", seq);
            log.info("Story {}: the director's {} of \"{}\" refused: the plot hasn't ended", storyId, action, old.title());
        } else if (!blank(plan.title()) && !plan.title().equals(old.title())) {
            log.info("Story {}: the director renamed \"{}\" to \"{}\" under {}: kept", storyId, old.title(), plan.title(), action);
        }
        int want = fresh || plan.currentBeat() == null ? at : plan.currentBeat();
        int now = Math.max(at, Math.min(want, at + 1));
        List<ArcBeat> beats = old.beats();
        if (!fresh && plan.beats() != null && plan.beats().size() == beats.size()) {
            List<ArcBeat> merged = new ArrayList<>();
            for (int i = 0; i < beats.size(); i++) {
                ArcBeat was = beats.get(i), next = plan.beats().get(i);
                merged.add(i < at - 1 || next == null ? was : new ArcBeat(next.when(), next.clueFirst(), next.whatHappens(), next.ifPlayer(),
                        blank(was.reveals()) ? next.reveals() : was.reveals()));
            }
            beats = merged;
        }
        return new ArcPlan(fresh ? "keep" : action, old.title(), old.secretTruth(), old.antagonist(),
                plan.notYetMet() == null ? old.notYetMet() : plan.notYetMet(), beats, now, old.twist(),
                fresh ? old.offscreen() : plan.offscreen(), fresh ? old.cutaway() : plan.cutaway(),
                fresh ? old.mayReveal() : plan.mayReveal(), old.startedSeq());
    }

    private static ArcPlan started(ArcPlan p, String action, int seq) {
        return new ArcPlan(action, p.title(), p.secretTruth(), p.antagonist(), p.notYetMet(), p.beats(),
                p.currentBeat() == null ? 1 : p.currentBeat(), p.twist(), p.offscreen(), p.cutaway(), p.mayReveal(), seq);
    }

    /** A parked plot's lead goes first and is kept beside the director's own (up to one more than usual). */
    static Ledger withParkedLead(Ledger ledger, String lead) {
        if (blank(lead)) return ledger;
        List<String> leads = new ArrayList<>();
        leads.add(lead);
        if (ledger.leads() != null) ledger.leads().stream().filter(l -> !l.equalsIgnoreCase(lead)).limit(MAX_LEADS).forEach(leads::add);
        return ledger.withLeads(leads);
    }

    /** A guess or something the character never saw, not a fact he knows ("a deliberate harvest (unseen)"). */
    private static final Pattern NOT_KNOWN = Pattern.compile("(?i)\\b(unseen|off-?screen|meanwhile|probably|presumably|likely|perhaps|maybe|might)\\b");

    /** New facts the story showed the player of what is going on, added to the list (the oldest go past ten). */
    static Ledger withKnownFacts(Ledger ledger, List<String> facts) {
        if (facts == null || facts.isEmpty()) return ledger;
        List<String> known = new ArrayList<>(ledger.known() == null ? List.of() : ledger.known());
        for (String f : facts) {
            if (blank(f) || NOT_KNOWN.matcher(f).find()) continue;
            String line = cut(f.trim(), 250);
            if (known.stream().noneMatch(k -> k.equalsIgnoreCase(line))) known.add(line);
        }
        while (known.size() > MAX_KNOWN) known.remove(0);
        return ledger.withKnown(known);
    }

    /** An AI-only story's leads: its open threads, newest last, without those the player's character never saw. */
    private List<String> threadLeads(Long storyId) {
        List<String> out = new ArrayList<>();
        for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(storyId, THREAD)) {
            if (e.getBody() == null || e.getBody().toLowerCase(Locale.ROOT).contains("(unseen)")) continue;
            out.add(e.getName() + ": " + e.getBody());
        }
        return out.subList(Math.max(0, out.size() - MAX_THREADS_SHOWN), out.size());
    }

    /** /leads: the open goals and what the player knows so far, written by the code, no narrator and no time passing. */
    static String leadsPanel(List<String> leads) {
        return leadsPanel(leads, null);
    }

    static String leadsPanel(List<String> leads, List<String> known) {
        StringBuilder out = new StringBuilder(StorySpin.BAR);
        if (known != null && !known.isEmpty()) {
            out.append("\nWHAT YOU KNOW");
            for (String k : known) out.append("\n- ").append(k);
            out.append("\n");
        }
        out.append("\nLEADS");
        if (leads == null || leads.isEmpty()) {
            out.append("\nNone yet. New ones come as the story moves.");
        } else {
            int i = 1;
            for (String l : leads) out.append("\n").append(i++).append(". ").append(l);
            out.append("\n\nPursue any of them, or none, whenever you like. Nothing chases you to finish one.");
        }
        return out.append("\n").append(StorySpin.BAR).toString();
    }

    /** The later of two story dates; either may be null. */
    static String later(String a, String b) {
        Integer x = dayNumber(a), y = dayNumber(b);
        if (x == null) return y == null ? null : b;
        if (y == null) return a;
        return y > x ? b : a;
    }

    static String lastPanelDate(List<DtStoryMessage> all) {
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (!NARRATOR.equals(m.getRole())) continue;
            String date = panelDate(m.getContent());
            if (date != null) return date;
        }
        return null;
    }

    /** A layer number in a rank or an art ("3rd layer of Qi Condensation", "up to the 3rd layer"). */
    private static final Pattern LAYER = Pattern.compile("(?i)\\b(\\d+)(?:st|nd|rd|th)\\s+layer");
    private static final Pattern UP_TO_LAYER = Pattern.compile("(?i)up to the\\s+(\\d+)(?:st|nd|rd|th)\\s+layer");

    /**
     * When their methods go no higher than the layer they are at, the shop must offer a way on. Story 26 stood at the 3rd
     * layer, where the Azure Mist Breathing Art stops, and the shop's only manual was a Mortal mid one up to the 2nd.
     */
    static String methodCappedNote(StatusFields s) {
        if (s == null || blank(s.rank()) || s.arts() == null) return null;
        Matcher at = LAYER.matcher(s.rank());
        if (!at.find()) return null;
        int layer = Integer.parseInt(at.group(1));
        Integer cap = null;
        for (String art : s.arts()) {
            Matcher up = art == null ? null : UP_TO_LAYER.matcher(art);
            if (up != null && up.find()) cap = Math.max(cap == null ? 0 : cap, Integer.parseInt(up.group(1)));
        }
        if (cap == null || layer < cap) return null;
        return "Their cultivation method goes no further than the " + ordinal(cap) + " layer, and they are at the "
                + ordinal(layer) + ": the shop suits their stage, so its list holds at least one cultivation method that goes "
                + "beyond the " + ordinal(cap) + " layer (or something else that lets them go on cultivating past it), priced "
                + "as the world prices such things. Never one that stops at or below where they are.";
    }

    static String ordinalOf(int n) {
        return ordinal(n);
    }

    private static String ordinal(int n) {
        String suffix = n % 100 >= 11 && n % 100 <= 13 ? "th" : switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        };
        return n + suffix;
    }

    /**
     * For a week after a breakthrough, how fast they got there, so the world reacts to it. The player asked (2026-11-22):
     * story 26 went from mortal to the 3rd layer in 22 days, where the world says a layer takes most about a year, and an
     * Enforcer only sneered "third-layer mongrel"; people should be wary, shocked, indifferent, interested or want to
     * recruit them, as their own interests lead.
     */
    static String growthNote(Ledger ledger, String firstDay, String today) {
        return growthNote(ledger, firstDay, today, null);
    }

    /**
     * firstLevel: the level the first panel showed, so the leap is spelled out in numbers. The player (2026-11-23): story 30
     * went from Mortal to late Foundation Establishment in 9 days, broke through in front of an elder, "but the npc seem
     * think thats too normal"; told only to weigh it against the world, the narrator never worked out that it was unheard of.
     */
    static String growthNote(Ledger ledger, String firstDay, String today, String firstLevel) {
        if (ledger == null || blank(ledger.roseTo()) || blank(ledger.roseOn())) return null;
        Integer rose = dayNumber(ledger.roseOn()), now = dayNumber(today), first = dayNumber(firstDay);
        if (rose == null || now == null || now - rose > 7) return null;
        int days = first == null ? 0 : rose - first + 1;
        String since = first == null ? "" : ", " + days + " days after the story's first day";
        Integer from = StorySpin.position(firstLevel), to = StorySpin.position(ledger.roseTo());
        int gained = from == null || to == null ? 0 : to - from;
        StringBuilder out = new StringBuilder("They broke through to the ").append(ledger.roseTo()).append(" on ").append(ledger.roseOn())
                .append(since).append(".");
        if (gained > 0 && days > 0) {
            out.append(" From ").append(firstLevel.trim()).append(" to ").append(ledger.roseTo()).append(": ").append(gained)
                    .append(gained == 1 ? " level" : " levels").append(" in ").append(days).append(days == 1 ? " day" : " days").append(".");
        }
        // More than a level a month is beyond what the worlds' tables let anyone do (most take a year or more a layer)
        boolean unheard = gained >= 2 && days > 0 && gained * 30 > days;
        if (unheard) {
            out.append(" In this world that is unheard of, faster than any genius or legend: most cultivators take years for "
                    + "one layer and decades for a realm. Anyone who knows where they stood before, or senses their level now, is "
                    + "shaken: disbelief, fear, awe, envy, or the suspicion of a demonic art, a stolen treasure or an old monster "
                    + "wearing a young face. Rumours spread from those who saw. Never treat it as ordinary or let it pass unremarked.");
        } else {
            out.append(" Weigh that against how fast the world says people grow.");
        }
        return out.append(" Those who can know it (sensing their level as the world's rules allow, seeing them fight or break "
                + "through, hearing a rumour, or knowing where they stood before) react as their own interests lead, each "
                + "differently: someone with a use for talent (an elder, a recruiter, a faction) is interested and watches, tests or "
                + "approaches them; a senior suspects a secret; only someone with a real stake (a rival left behind) turns hostile; "
                + "someone with no stake is still startled. When such a person is in the scene, show their reaction in words and "
                + "face; nobody who couldn't know learns of it, and shock alone hunts or corners no one.").toString();
    }

    /** A panel's level line: "Cultivation Level: Mortal". */
    private static final Pattern PANEL_LEVEL = Pattern.compile("(?im)^[\\s*_]*(?:Cultivation Level|Cultivation|Level|Realm)[\\s*_]*:[\\s*_]*(.+?)[\\s*_]*$");

    /** The level the story's first panel showed, or null. */
    static String firstPanelLevel(List<DtStoryMessage> all) {
        for (DtStoryMessage m : all) {
            if (!NARRATOR.equals(m.getRole()) || m.getContent() == null) continue;
            Matcher level = PANEL_LEVEL.matcher(m.getContent());
            if (level.find() && StorySpin.position(level.group(1)) != null) return level.group(1).trim();
        }
        return null;
    }

    /** Their role in the world, beside every message, so people treat them by it and its pay and duties hold. */
    static String roleNote(String role) {
        if (blank(role)) return null;
        return "Their role in the world now: " + role.trim() + ". People treat them by it (as a disciple, a guard, a rogue, "
                + "an official); show its duties, authority, limits and pay as it sets them: a payday that comes is paid in a line "
                + "(\"Salary: +20 silver\") and added to their money, and a role with no pay pays nothing. It changes only when the "
                + "story changes it (joined, promoted, transferred, dismissed, left, exiled, hired).";
    }

    /** Words by which a message attacks or fights. */
    private static final Pattern FIGHT_WORDS = Pattern.compile("(?i)\\b(attack\\w*|strike|strikes|striking|stab\\w*|slash\\w*|"
            + "punch\\w*|kick\\w*|fight\\w*|duel\\w*|ambush\\w*|kill\\w*|lunge\\w*|swing\\w*|cut (him|her|them|down)|"
            + "draw (my|the|his|her) (sword|blade|knife|dagger|spear)|disarm\\w*|"
            // Grappling and defending fight too: story 30 (2026-11-23) "I seize Han Ba's wrist ... force his arm downward"
            // got no fight note, and a 2nd layer held a 4th layer's arm "like cold iron"
            + "seiz\\w*|grab\\w*|grapple\\w*|wrestl\\w*|shov\\w*|tackl\\w*|restrain\\w*|choke\\w*|hit|hits|smash\\w*|"
            + "block\\w*|parr\\w*|dodg\\w*|counter\\w*|headbutt\\w*|elbow\\w*|throw (him|her|them)|twist (his|her|their) (arm|wrist)|"
            + "force (his|her|their) (arm|hand|wrist)|pin (him|her|them))\\b");

    /** The reply before ended on an attack coming, so whatever the player does next is part of the fight. */
    private static final Pattern ATTACK_COMING = Pattern.compile("(?i)\\b(swing|strike|blow|fist|lunges?|punch|attack|kick|"
            + "draws? (his|her) (sword|blade|whip|saber)|headbutt)\\w*");

    static boolean isFight(String input) {
        return isFight(input, null);
    }

    static boolean isFight(String input, String lastReply) {
        if (input == null || input.startsWith("/")) return false;
        if (FIGHT_WORDS.matcher(input).find()) return true;
        if (lastReply == null) return false;
        String end = lastReply.length() > 700 ? lastReply.substring(lastReply.length() - 700) : lastReply;
        return ATTACK_COMING.matcher(end).find();
    }

    private static final List<String> ORDINAL_WORDS = List.of("first", "second", "third", "fourth", "fifth", "sixth",
            "seventh", "eighth", "ninth", "tenth");
    /** The realms in order. Qi Condensation has nine layers; each realm after it has an early, middle and late stage. */
    private static final List<String> REALMS = List.of("Qi Condensation", "Foundation Establishment", "Golden Core",
            "Nascent Soul", "Soul Formation", "Void Refinement", "Body Integration", "Mahayana", "Tribulation");
    private static final String REALM_NAMES = String.join("|", REALMS);
    private static final Pattern ANY_LAYER = Pattern.compile("(?i)\\b(?:(\\d+)(?:st|nd|rd|th)|(" + String.join("|", ORDINAL_WORDS)
            + "))\\s+layer(?:\\s+of\\s+(?:the\\s+)?(?-i:([A-Z][A-Za-z]+(?: [A-Z][A-Za-z]+){0,2})))?");
    private static final Pattern REALM_STAGE = Pattern.compile("(?i)\\b(?:(early|middle|mid|late|peak)(?:\\s+stage)?(?:\\s+of)?(?:\\s+the)?\\s+)?("
            + REALM_NAMES + ")\\b(?:\\s*\\(?\\s*(early|middle|mid|late|peak)\\s+stage\\)?)?");

    /**
     * A level as text says it, written in full with its realm: "fourth layer" as "4th layer of Qi Condensation", "the
     * peak of Golden Core" as "peak Golden Core", "Foundation Establishment (early stage)" as "early Foundation
     * Establishment"; null when there is none. A layer is of Qi Condensation, the only realm with layers.
     */
    static String levelIn(String text) {
        if (text == null) return null;
        Matcher l = ANY_LAYER.matcher(text);
        Matcher r = REALM_STAGE.matcher(text);
        boolean layer = l.find(), realm = r.find();
        // "the Qi Condensation's 4th layer": a bare realm named just before its layer is the same level
        while (realm && layer && r.start() < l.start() && r.group(2).equalsIgnoreCase("Qi Condensation") && r.group(1) == null) {
            realm = r.find();
        }
        if (!layer && !realm) return null;
        if (layer && (!realm || l.start() <= r.start())) {
            int n = l.group(1) != null ? Integer.parseInt(l.group(1)) : ORDINAL_WORDS.indexOf(l.group(2).toLowerCase(Locale.ROOT)) + 1;
            // A world whose layered realm has another name keeps it ("3rd layer of Body Tempering")
            return ordinal(n) + " layer of " + (l.group(3) != null ? l.group(3) : "Qi Condensation");
        }
        String name = REALMS.stream().filter(x -> x.equalsIgnoreCase(r.group(2))).findFirst().orElse(r.group(2));
        String stage = r.group(1) != null ? r.group(1) : r.group(3);
        if (stage == null || name.equals("Qi Condensation")) return name;
        stage = stage.toLowerCase(Locale.ROOT).equals("mid") ? "middle" : stage.toLowerCase(Locale.ROOT);
        return stage + " " + name;
    }

    /**
     * A level's place in order, to measure a gap: Qi Condensation's layers are 1 to 9, and each later realm's stages
     * follow (early, middle, late; peak counts as late). A realm named without its stage has a realm but no step.
     */
    private record Step(int realm, Integer step) {}

    private static Step stepOf(String level) {
        if (level == null) return null;
        Matcher l = LAYER.matcher(level);
        if (l.find()) return new Step(0, Integer.parseInt(l.group(1)));
        for (int i = 1; i < REALMS.size(); i++) {
            if (!level.toLowerCase(Locale.ROOT).contains(REALMS.get(i).toLowerCase(Locale.ROOT))) continue;
            String s = level.toLowerCase(Locale.ROOT);
            Integer step = s.startsWith("early") ? 1 : s.startsWith("middle") ? 2 : s.startsWith("late") || s.startsWith("peak") ? 3 : null;
            return new Step(i, step);
        }
        return null;
    }

    /** A cast entry: a paragraph of the world that starts with someone's name ("Han Ba is an outer disciple ..."). */
    private static final Pattern CAST_ENTRY = Pattern.compile("^([A-Z][\\p{L}'-]+(?: [A-Z][\\p{L}'-]+){0,2}) is (?:an?|the) ");

    /**
     * The world's cast and the level each has as the world gives it: the number and realm, or, for someone the world
     * gives no layer, what it says of their realm and pace ("Still a mortal applicant ... a layer every four to six months").
     */
    static Map<String, String> castLevels(String world) {
        Map<String, String> cast = new LinkedHashMap<>();
        if (world == null) return cast;
        for (String para : world.split("\\n\\s*\\n|\\\\n\\\\n")) {
            String p = para.trim();
            Matcher name = CAST_ENTRY.matcher(p);
            if (!name.find()) continue;
            String level = levelIn(p);
            if (level == null) {
                List<String> said = new ArrayList<>();
                for (String sentence : p.split("(?<=\\.)\\s+")) {
                    if (sentence.matches("(?i).*\\b(mortal|layer|realm|grows?|cultivat\\w*)\\b.*")) said.add(sentence.trim());
                }
                if (said.isEmpty()) continue;
                level = String.join(" ", said);
            }
            cast.putIfAbsent(name.group(1), cut(level, 300));
        }
        return cast;
    }

    /**
     * Beside a message that fights: the levels the story and the world already gave the people in the scene, the gap to
     * the player, and the rules that bind the outcome. Story 26: a woman matching the cast's Lu Qingyin (a mortal applicant
     * on Day 3, a layer every four to six months) was made "at least the 5th layer" on the spot, sensed by a 3rd-layer
     * player with no spiritual sense, and then shattered, winded and floored in one reply by a 3-day sword art.
     */
    static String fightNote(String playerRank, Map<String, String> relationships, Map<String, String> cast, String scene) {
        String plain = scene == null ? "" : scene.toLowerCase(Locale.ROOT);
        String myLevel = levelIn(playerRank);
        Step mine = stepOf(myLevel);
        List<String> levels = new ArrayList<>();
        Set<String> named = new HashSet<>();
        for (Map.Entry<String, String> e : relationships.entrySet()) {
            String name = e.getKey().replaceAll("\\s*\\(.*\\)\\s*$", "").trim();
            String level = levelIn(e.getValue());
            if (name.isEmpty() || !plain.contains(name.toLowerCase(Locale.ROOT))) continue;
            if (level == null) level = cast.get(name);
            if (level == null) continue;
            levels.add(levelLine(name, level, mine));
            named.add(name);
        }
        for (Map.Entry<String, String> e : cast.entrySet()) {
            if (named.contains(e.getKey()) || !plain.contains(e.getKey().toLowerCase(Locale.ROOT))) continue;
            levels.add(levelLine(e.getKey(), e.getValue(), mine));
        }
        String player = myLevel != null ? " They are at " + withArticle(myLevel) + "."
                : playerRank == null || playerRank.isBlank() ? "" : " They are at the " + playerRank.trim() + ".";
        return "This message fights." + player + (levels.isEmpty() ? "" : " Levels already given: " + String.join("; ", levels) + ".")
                + " Everyone else in the fight has the level the world's cast gives them (someone matching a cast member's "
                + "looks, dress and manner is that person, moved on only at the pace the world gives them) or one that fits "
                + "their role, and keeps it; never a level made up to suit the moment. The narration states another's level "
                + "only as the player's character could know it under the world's rules. The world's rules on how far apart "
                + "levels are in a fight decide what this move can do: against a weaker foe it can win quickly; against an "
                + "equal or stronger one the move is an attempt that the foe sees and answers, it lands only partly if at all, "
                + "and the fight is still undecided when this reply ends. Against someone two or more layers above, the "
                + "player's character's strength, speed and grip simply lose: a hold breaks, a blow is shrugged off, and only a "
                + "trick or preparation the story has set up can work.";
    }

    private static String levelLine(String name, String level, Step mine) {
        Step theirs = stepOf(level);
        if (theirs == null || mine == null) return name + ": " + level;
        String rel;
        if (theirs.realm() != mine.realm()) {
            int realms = Math.abs(theirs.realm() - mine.realm());
            rel = (realms == 1 ? "a whole realm " : realms + " whole realms ") + (theirs.realm() > mine.realm() ? "above" : "below") + " them";
        } else if (theirs.step() == null || mine.step() == null) {
            rel = "the same realm as them";
        } else {
            int gap = theirs.step() - mine.step();
            String unit = theirs.realm() == 0 ? "layer" : "stage";
            rel = gap == 0 ? "the same " + unit + " as them"
                    : Math.abs(gap) + " " + unit + (Math.abs(gap) == 1 ? " " : "s ") + (gap > 0 ? "above" : "below") + " them";
        }
        return name + ": " + level + " (" + rel + ")";
    }

    /** "the 3rd layer of Qi Condensation", "early Foundation Establishment", "Golden Core". */
    private static String withArticle(String level) {
        return level.contains(" layer ") ? "the " + level : level;
    }

    /**
     * Beside every message: their level in full. Story 26's panel said "Cultivation Level: 3rd layer" where the memory
     * had "3rd layer of Qi Condensation"; the player asked (2026-11-22) that every level be written in full.
     */
    static String rankNote(String rank) {
        // Only a cultivation world's rank: a guild rank or a mortal has no realm to spell out
        String level = blank(rank) ? null : levelIn(rank);
        if (level == null) return null;
        return "Their cultivation level: " + level + ". Write every level in full with its realm, theirs and everyone "
                + "else's, on panels too: \"3rd layer of Qi Condensation\", never \"3rd layer\"; the realms after Qi "
                + "Condensation have stages, not layers (\"early Foundation Establishment\", \"late Golden Core\").";
    }

    /** The first date a reply showed: the story's first day. */
    static String firstPanelDate(List<DtStoryMessage> all) {
        for (DtStoryMessage m : all) {
            if (!NARRATOR.equals(m.getRole())) continue;
            String date = panelDate(m.getContent());
            if (date != null) return date;
        }
        return null;
    }

    /** The System shop as last listed, when the player's message asks for the shop. */
    static String shopNote(Ledger ledger, String today, String input) {
        if (ledger == null || blank(ledger.shop()) || input == null || !SHOP_WORDS.matcher(input).find()) return null;
        Integer then = dayNumber(ledger.shopDate());
        Integer now = dayNumber(today);
        String since = then == null || now == null ? "" : " (" + Math.max(0, now - then) + " days ago, on " + ledger.shopDate() + ")";
        return "The System shop as last listed" + since + ":\n" + ledger.shop() + "\nUnless the world's refresh time has "
                + "passed since then, show exactly this list, less anything bought since.";
    }

    /** A line of a world's CALENDAR section: "Every month, days 10, 20 and 30: ...", "Month 9: ...", "Year 2, month 6, day 1: ...". */
    private static final Pattern CALENDAR_LINE = Pattern.compile(
            "(?i)^\\s*(?:-\\s*)?(?:every month, days? ([\\d, and]+)|(?:year (\\d+), )?month (\\d+)(?:, days? ([\\d, and]+))?)\\s*:\\s*(.+)$");

    /** One event in a world's calendar; null fields mean every year, or the whole month. */
    record CalendarEvent(Integer year, Integer month, Set<Integer> days, String text) {
        boolean on(int y, int m, int d) {
            return (year == null || year == y) && (month == null || month == m) && (days == null || days.contains(d));
        }
    }

    /** The CALENDAR section of a world's text, one event a line, up to the next blank line or divider. */
    static List<CalendarEvent> calendarOf(String world) {
        List<CalendarEvent> out = new ArrayList<>();
        if (world == null) return out;
        int at = world.indexOf("\nCALENDAR");
        if (at < 0) return out;
        String[] lines = world.substring(at + 1).split("\n");
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.startsWith("━")) break;
            Matcher m = CALENDAR_LINE.matcher(line);
            if (!m.matches()) continue;
            Set<Integer> days = null;
            String dayList = m.group(1) != null ? m.group(1) : m.group(4);
            if (dayList != null) {
                days = new HashSet<>();
                for (String n : dayList.split("[^\\d]+")) if (!n.isEmpty()) days.add(Integer.parseInt(n));
            }
            out.add(new CalendarEvent(m.group(2) == null ? null : Integer.valueOf(m.group(2)),
                    m.group(3) == null ? null : Integer.valueOf(m.group(3)), days, m.group(5).trim().replaceAll("\\.+$", "")));
        }
        return out;
    }

    /**
     * The world's calendar around the last panel's date: what falls on that day and the next two, and what lasts the whole
     * month, so ration days, rest days and yearly events happen on their dates without the narrator having to notice.
     */
    static String calendarNote(String world, String today) {
        Integer n = dayNumber(today);
        List<CalendarEvent> events = calendarOf(world);
        if (n == null || events.isEmpty()) return null;
        // Story 23: "If this reply reaches one of these days, it happens" was ignored, and the next morning's rest day
        // became a work day; a day named plainly as "today" was written right.
        List<String> lines = new ArrayList<>();
        for (int k = 0; k <= 2; k++) {
            int d = n + k;
            int y = (d - 1) / 360 + 1, m = (d - 1) % 360 / 30 + 1, day = (d - 1) % 30 + 1;
            for (CalendarEvent e : events) {
                if (e.days() == null || !e.on(y, m, day)) continue;
                lines.add(k == 0 ? "Today, Day " + day + ", Month " + m + ", is: " + e.text() + ". Write today that way"
                        : "If this reply goes on to Day " + day + ", Month " + m + ", that day is: " + e.text()
                        + ". Write it that way, never as an ordinary day");
            }
            if (k == 0) {
                for (CalendarEvent e : events) {
                    if (e.days() == null && e.on(y, m, day)) lines.add("All of Month " + m + " is: " + e.text());
                }
            }
        }
        if (lines.isEmpty()) return null;
        return "The world's calendar (the last panel's date is " + today + "). " + String.join(". ", lines) + ".";
    }

    /** A message that does something, not just "...", "ok" or "go on", which asks the story to move. */
    static boolean actsOnItsOwn(String input) {
        String t = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        return t.codePoints().filter(Character::isLetter).count() > 3 && !t.matches("(ok(ay)?|go on|continue|next)[.!]*");
    }

    /** Whether the player hasn't sent anything before the message at playerSeq. */
    static boolean isFirstReply(List<DtStoryMessage> all, int playerSeq) {
        return all.stream().noneMatch(m -> PLAYER.equals(m.getRole()) && m.getSeq() < playerSeq);
    }

    /** Writes the reply to the player's message and saves both. existingPlayer is set when rewriting a reply. */
    private StoryTurn reply(DtStory story, String input, DtStoryMessage existingPlayer, Consumer<String> onDelta) {
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(story.getId());
        int playerSeq = existingPlayer != null ? existingPlayer.getSeq() : nextSeq(all);
        // Taken before any command changes the extras, so rewinding this turn undoes it.
        String snapshot = GameDefs.write(snapshot(story.getId()));
        if ("board".equals(commandOf(input))) {
            if (!hasGuildBoard(story)) throw noGuildBoard();
            return boardTurn(story, input, existingPlayer, onDelta, all, playerSeq, snapshot);
        }
        // /leads is written by the code from the director's list: no narrator, no time, no memory change
        if ("leads".equals(commandOf(input))) {
            Ledger shown = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty();
            // AI-only: no director writes leads, so they are the memory's open threads the player's character knows of
            String text = story.isAiOnly() ? leadsPanel(threadLeads(story.getId()), shown.known()) : leadsPanel(shown.leads(), shown.known());
            onDelta.accept(text);
            List<String> kept = latestSuggestions(all);
            DtStoryMessage[] pair = new DtStoryMessage[2];
            tx.executeWithoutResult(st -> {
                DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, STORY, input);
                player.setStateBefore(snapshot);
                pair[0] = messages.save(player);
                pair[1] = messages.save(narratorMessage(story, playerSeq + 1, STORY, text, kept));
            });
            return new StoryTurn(List.of(toMessage(pair[0]), toMessage(pair[1])), kept);
        }
        // A daily spin is rolled and written by the code, with no narrator: always exactly what was rolled
        if ("spin".equals(commandOf(input)) && StorySpin.spinWorld(premiseOf(story)) && !story.isAiOnly()) {
            return spinTurn(story, input, existingPlayer, onDelta, all, playerSeq, snapshot);
        }
        // Cultivation Life: a realm breakthrough is rolled and written by the code (docs/games/cultivation/01-design.md)
        if ("breakthrough".equals(commandOf(input)) && extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().cultivation() != null) {
            return breakthroughTurn(story, input, existingPlayer, onDelta, all, playerSeq, snapshot);
        }
        // /stat: the AI writes the player's status out of the story, from the saved state; nothing in the story changes
        if (STAT_COMMANDS.contains(commandOf(input))) {
            return statTurn(story, input, existingPlayer, onDelta, all, playerSeq, snapshot);
        }
        Plan plan = plan(story, input);
        if (OOC.equals(plan.kind())) return askAiTurn(story, input, plan.question(), existingPlayer, onDelta, all, playerSeq, snapshot);

        List<Turn> conversation = history(story, all);
        GeminiClient.Streamed written;
        List<String> suggested;
        if (OOC.equals(plan.kind())) {
            conversation.add(new Turn("user", story.getAvatarName() + ": /AskAI " + plan.question()));
            written = gemini.stream(story.getAiModel(), "story-askai", system(story, StoryPrompts.ASK_AI), merge(conversation),
                    StoryPrompts.replyTokens(story.getReplyLength()), onDelta);
            // A question doesn't move the story, so the last suggestions still apply.
            suggested = latestSuggestions(all);
        } else {
            String directive = isFirstReply(all, playerSeq)
                    ? (plan.directive() == null ? "" : plan.directive() + " ") + (story.isAiOnly() ? FIRST_REPLY_AI_ONLY : FIRST_REPLY) : plan.directive();
            if (directive == null && actsOnItsOwn(input)) directive = story.isAiOnly() ? OWN_TIME_AI_ONLY : OWN_TIME;
            String counts = turnNotes(story, all, input);
            if (counts != null) directive = (directive == null ? "" : directive + " ") + counts;
            // LoRA first (the player, 2 Dec): a new woman is written with the looks of a face kept free for her
            try {
                String newFaces = lookKeeper.newFacesNote(story.getId());
                if (newFaces != null) directive = (directive == null ? "" : directive + " ") + newFaces;
            } catch (RuntimeException e) {
                log.warn("Story {}: no faces offered this reply: {}", story.getId(), e.getMessage());
            }
            PovPerson pov = povPersonOf(story.getId(), povBefore(all, playerSeq, input, story.getAvatarName()));
            if (pov != null) directive = (directive == null ? "" : directive + " ") + povNote(pov.name(), story.getAvatarName(), pov.card());
            String said = playerLine(story.getAvatarName(), pov == null ? null : pov.name(), input) + (directive == null ? "" : "\n(" + directive + ")");
            conversation.add(new Turn("user", said));
            // Cultivation Life v2: the narrator lists what the world did after the story; the reader never sees it
            boolean v2 = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().world() != null;
            written = gemini.stream(story.getAiModel(), "story", system(story, null, worldFor(story, input, all))
                            + (v2 ? com.cerouno.mythrift.games.ng.world.ChangeLines.INSTRUCTION : ""), merge(conversation),
                    StoryPrompts.replyTokens(story.getReplyLength()) + (v2 ? V2_LINE_TOKENS : 0),
                    v2 ? com.cerouno.mythrift.games.ng.world.ChangeLines.hiding(onDelta) : onDelta);
            if (v2) {
                com.cerouno.mythrift.games.ng.world.ChangeLines.Split split = com.cerouno.mythrift.games.ng.world.ChangeLines.split(written.text());
                log.info("Story {}: v2 narrator lines ({}): {}", story.getId(), split.marked() ? "written" : "none written", split.raw());
                narratorLines.put(story.getId() + ":" + (playerSeq + 1), split);
                written = new GeminiClient.Streamed(split.visible(), written.cutOff(), written.model());
            }
            // A cut-away (/meanwhile, /daydream, /reputation) isn't the player's own scene, so their last suggestions still
            // apply. Otherwise suggestFor writes new ones once the reply has been shown, so the player can type straight away.
            suggested = isCutaway(input) ? latestSuggestions(all) : List.of();
        }

        DtStoryMessage[] saved = new DtStoryMessage[2];
        GeminiClient.Streamed reply0 = written;
        tx.executeWithoutResult(status -> {
            GeminiClient.Streamed written1 = reply0;
            DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, plan.kind(), input);
            player.setStateBefore(snapshot);
            saved[0] = messages.save(player);
            // An AI-only reply the cap cut ends at its last whole paragraph, so the player has a place to act; Continue
            // still brings the rest (Her Only Disciple, 2026-11-24: replies cut mid-sentence again and again)
            String text = story.isAiOnly() && written1.cutOff() && STORY.equals(plan.kind()) ? toLastParagraph(written1.text()) : written1.text();
            DtStoryMessage reply = narratorMessage(story, playerSeq + 1, plan.kind(), text, suggested);
            reply.setCutOff(written1.cutOff());
            saved[1] = messages.save(reply);
        });
        // /reputation and /daydream don't move the story, so the memory stays as it is.
        // A cut-away keeps the player's last suggestions, so its memory keeper writes none.
        if (STORY.equals(plan.kind()) && !isPanelOnly(input)) {
            // While the player watches someone else's story, there is nothing for their own character to choose
            boolean watching = povBefore(all, playerSeq, input, story.getAvatarName()) != null;
            keepMemoryLater(story.getId(), input, written.text(), playerSeq + 1, keeperSuggestions && !isCutaway(input) && !watching);
        }
        return new StoryTurn(List.of(toMessage(saved[0]), toMessage(saved[1])), suggested);
    }

    private static final Set<String> CUTAWAYS = Set.of("meanwhile", "daydream", "reputation", "rep", "system", "map", "shop", "spin", "leads");
    /** Replies that move nothing, so the memory keeper skips them. /shop is not one: its listing is saved by the keeper. */
    private static final Set<String> PANEL_ONLY = Set.of("daydream", "reputation", "rep", "system", "map", "leads");

    private static String commandOf(String input) {
        if (input == null || !input.startsWith("/")) return "";
        return input.substring(1).split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
    }

    /** A reply that shows something other than the player's own scene. */
    private static boolean isCutaway(String input) {
        return CUTAWAYS.contains(commandOf(input));
    }

    private static boolean isPanelOnly(String input) {
        return PANEL_ONLY.contains(commandOf(input));
    }

    // ----- Point of view (/changepov, the player 2026-11-25) -----
    // The story can follow someone else until /changepov names the player's character again. The player watches: the
    // narrator plays that person in full, their secrets included, and the player's messages are directions. Nothing is
    // stored: the point of view is the last /changepov in the messages, so a rewind undoes a switch with the message.

    static final Set<String> POV_COMMANDS = Set.of("changepov", "pov");

    /** The name the story follows after this message, from the one before: null is the player's own character. */
    static String povStep(String pov, String content, String avatar) {
        if (content == null || !POV_COMMANDS.contains(commandOf(content))) return pov;
        String[] parts = content.trim().substring(1).split("\\s+", 2);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        if (arg.isEmpty()) return pov;
        return avatar != null && arg.equalsIgnoreCase(avatar.trim()) ? null : arg;
    }

    /** Whom the story follows after the player's messages before seq, then input when given. */
    static String povBefore(List<DtStoryMessage> all, int seq, String input, String avatar) {
        String pov = null;
        for (DtStoryMessage m : all) {
            if (m.getSeq() >= seq) break;
            if (PLAYER.equals(m.getRole())) pov = povStep(pov, m.getContent(), avatar);
        }
        return input == null ? pov : povStep(pov, input, avatar);
    }

    /** Whom the story followed at each message, in order: a reply carries its player message's. */
    static String[] povTrack(List<DtStoryMessage> all, String avatar) {
        String[] out = new String[all.size()];
        String pov = null;
        for (int i = 0; i < all.size(); i++) {
            DtStoryMessage m = all.get(i);
            if (PLAYER.equals(m.getRole())) pov = povStep(pov, m.getContent(), avatar);
            out[i] = pov;
        }
        return out;
    }

    /** A player's message as the narrator and the memory read it: their character's words, or directions while watching. */
    static String playerLine(String avatar, String pov, String content) {
        return pov == null ? avatar + ": " + content : "The player (watching " + pov + "'s story, directing): " + content;
    }

    /** The narrator's rules while the story follows someone else; card is their whole card, secret included, if they have one. */
    static String povNote(String pov, String avatar, String card) {
        return "Point of view: the story now follows " + pov + ", not " + avatar + " (the player switched it with /changepov). "
                + "Tell it in the third person from " + pov + "'s point of view: what they see, do, think and feel, with their "
                + "private thoughts, plans, past and secrets shown openly whenever the scene touches them, and what they know of "
                + "the hidden truths too. The player only watches: you play " + pov + " in full, real choices and decisions "
                + "included, by their nature, wants and what they know. The player's message is a direction or a wish for what "
                + "happens next in " + pov + "'s story: follow it as far as " + pov + " would plausibly go; a bare continue means "
                + "move their story on by their own wants. " + avatar + ", if he is in the scene, does only small, obvious things "
                + "in character (talking, reacting) and makes no real decision; " + pov + " knows of him only what they know, "
                + "and the narration uses the names " + pov + " knows. End at a natural pause in " + pov + "'s scene."
                + (card == null ? "" : " Who " + pov + " is (their whole card): " + card);
    }

    /** The memory step's rule for an exchange told from someone else's point of view. */
    static String povKeeperNote(String pov, String avatar) {
        return "(Point of view: this exchange was told from " + pov + "'s point of view, while the player watched; the player's "
                + "line is a direction, not " + avatar + "'s words. " + avatar + " sees and learns only what happens in front of "
                + "him: never record what only " + pov + " saw, thought, planned or hid as known to him, and change his status, "
                + "goal and threads only for what happened to him. What " + pov + " did, learned and now wants goes on "
                + pov + "'s card.)";
    }

    /**
     * The same rule for the memories: the local test (2026-11-25) wrote a Temporary memory after the switch back saying
     * Lei Jing's secret curse "may provide an opening for a deal", as if the player's character knew of it.
     */
    static String povMemoriesNote(String avatar) {
        return "(Exchanges marked as told from someone's point of view were only watched by the player. " + avatar + " doesn't "
                + "know what only that person saw, thought, planned or hid: in every memory, Temporary or long, write it as theirs "
                + "alone (\"unknown to " + avatar + "\"), never as something he knows, suspects or can use.)";
    }

    /** The person the story follows: their name as the cards have it, and their whole card (null without one). */
    record PovPerson(String name, String card) {
    }

    private PovPerson povPersonOf(Long storyId, String pov) {
        if (pov == null) return null;
        List<StoryCast.Card> cards = cardsOf(storyId);
        StoryCast.Card c = povPerson(cards, pov);
        if (c == null) return new PovPerson(pov, null);
        return new PovPerson(blank(c.name) ? c.label : c.name, StoryCast.directorLine(c, cards));
    }

    /** Someone a /changepov names: their name or label, or the one card whose name holds it. */
    static StoryCast.Card povPerson(List<StoryCast.Card> cards, String who) {
        StoryCast.Card c = StoryCast.find(cards, who);
        if (c != null || blank(who)) return c;
        String key = who.trim().toLowerCase(Locale.ROOT);
        List<StoryCast.Card> holding = cards.stream().filter(k -> (k.name != null && k.name.toLowerCase(Locale.ROOT).contains(key))
                || (k.label != null && k.label.toLowerCase(Locale.ROOT).contains(key))).toList();
        return holding.size() == 1 ? holding.get(0) : null;
    }

    /** Joins a cut-off reply and its continuation, with a space only where one is missing. */
    private static String join(String start, String more) {
        if (start.isEmpty() || more.isEmpty()) return start + more;
        char first = more.charAt(0);
        boolean glue = Character.isWhitespace(start.charAt(start.length() - 1)) || ".,;:!?)'\"’”—-".indexOf(first) >= 0;
        return start + (glue ? "" : " ") + more;
    }

    /** Slash commands become an instruction to the narrator, as ooc.ai's do; /askai steps out of the story. */
    private Plan plan(DtStory story, String input) {
        CultState over = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().cultivation();
        if (over != null && over.fxOrEmpty().ended() != null && !List.of("askai", "ask", "ooc").contains(commandOf(input))) {
            throw bad(over.fxOrEmpty().ended() + " The story has ended: rewind to go back.");
        }
        if (!input.startsWith("/")) {
            CultState cult = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().cultivation();
            if (cult != null && cult.here() != null) {
                throw bad("He is in his space: leave it first (/leave), or act there.");
            }
            return new Plan(STORY, null, null);
        }
        String[] parts = input.substring(1).split("\\s+", 2);
        String command = parts[0].toLowerCase(Locale.ROOT);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        // Cultivation Life: while he is in his space the story waits; /leave brings him out, /home takes him back
        CultState cultNow = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().cultivation();
        if (cultNow != null && cultNow.space() != null) {
            boolean inside = cultNow.here() != null;
            if (command.equals("leave")) {
                if (!inside) throw bad("He isn't in his space.");
                Integer today = dayNumber(extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().today());
                List<StoryCast.Card> leaveCards = cardsOf(story.getId());
                String said = CultivationChat.transcript(chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(story.getId()), leaveCards, 12);
                return new Plan(STORY, CultivationSpace.leaveNote(cultNow, story.getAvatarName(), arg, today, leaveCards)
                        + (said == null ? "" : " What was said inside (don't replay it; it may colour how people act now, and a private "
                        + "talk stays private): " + said.replace("\n", " / ")), null);
            }
            if (command.equals("home")) {
                if (inside) throw bad("He is already in his space.");
                Integer today = dayNumber(extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty().today());
                return new Plan(STORY, CultivationSpace.homeNote(cultNow, story.getAvatarName(), today), null);
            }
        }
        return switch (command) {
            case "take" -> {
                if (!hasGuildBoard(story)) throw noGuildBoard();
                Contract chosen = takeContract(story, arg);
                yield new Plan(STORY, "The player's character takes the guild contract \"" + chosen.title() + "\" (" + chosen.rank()
                        + " rank, reward " + chosen.reward() + ", client " + chosen.client() + "): " + chosen.details()
                        + " Play taking it: the clerk or client confirms the terms and anything the party should know, and the "
                        + "party gets ready. Don't skip ahead to the job itself.", null);
            }
            case "spin" -> {
                // AI-only: the AI rolls it by the world's own spin rules (the player chose fully AI, 2026-11-24)
                if (story.isAiOnly()) {
                    yield new Plan(STORY, "Don't continue the story, and let no time pass. The player takes their daily spin"
                            + (arg.isEmpty() ? "" : " (" + arg + ")") + ": roll it yourself exactly as the world's rules for the spin say "
                            + "(tiers, chances, prizes, how many are saved), honestly and at random, never favouring the player, and show "
                            + "it as the world's System panel shows a spin, with every count that changes and its sum.", null);
                }
                if (!StorySpin.spinWorld(premiseOf(story))) {
                    yield new Plan(STORY, "The player typed /spin, but their power has no spin. Don't continue the story; say so "
                            + "in one short line out of the story.", null);
                }
                yield new Plan(STORY, "Don't continue the story, and let no time pass. Say in one cold System line that the spin was taken.", null);
            }
            case "askai", "ask", "ooc" -> {
                if (arg.isEmpty()) throw bad("Add your question after /askai.");
                yield new Plan(OOC, null, arg);
            }
            // The Continue button: the player lets the story run, so for this reply the narrator plays their character too.
            // The Continue button: the player reads along like a novel and steps in only now and then, so the narrator plays
            // their character too, decisions included. The pacing rules still hold.
            case "continue" -> povBefore(messages.findByStoryIdOrderBySeqAsc(story.getId()), Integer.MAX_VALUE, null, story.getAvatarName()) != null
                    ? new Plan(STORY, "The player lets this story go on by itself: move it on by the followed person's own wants "
                    + "and plans, one scene's worth, with something new happening before any pause." + (arg.isEmpty() ? "" : " Also: " + arg), null)
                    : new Plan(STORY, "The player is reading along and lets the story go on by itself. Move the story: other "
                    + "characters act, speak and follow their own plans, and the world moves. The player's character does only small, "
                    + "obvious things, the way their details and personality say they would: walking on, working, reacting, a short "
                    + "reply in passing. They make no real choice: no decision, promise, attack, confession or answer that matters. "
                    + "Something new must happen in this reply before any pause, sized to today: a conversation, a chore, a "
                    + "small discovery, someone's own plan moving. A beat in the plot notes still waits for the day it names. When a real choice for them comes up, end the reply "
                    + "on it, without listing options. If the last reply already ended on a choice they haven't made, they hesitate: "
                    + "the others don't wait, and the situation changes around them (someone presses them, acts first, or something "
                    + "interrupts), still without choosing for them. Keep the story's pace: one scene's worth of story, lived in the moment. When the "
                    + "current scene is truly over, you may move on to the next one a short while later (that evening, the next "
                    + "morning), but never jump past days the story would live through, and never past a date the story has set."
                    + (arg.isEmpty() ? "" : " Also: " + arg), null);
            case "timeskip", "skip" -> new Plan(STORY, "Skip ahead " + (arg.isEmpty() ? "to the next meaningful moment" : arg)
                    + ". If danger is active or someone is waiting on the player's character, don't skip: say so in a panel and replay the "
                    + "moment. Only if the latest scene already shows them there, or that time has already come, say so in one short line "
                    + "of the story and carry on from the present moment; never answer with a note in brackets. Otherwise open with a panel "
                    + "naming the time that passed, sum up the journey and what everyone did meanwhile (keeping the destination and plans "
                    + "the memory records), and stop at exactly the moment the player named, such as the arrival. Never skip past or "
                    + "summarise moments the player would want to play: a burial, breaking bad news to someone, a reunion, a decision. "
                    + "Arrive just before them and let them happen in the scene.", null);
            case "progress" -> new Plan(STORY, "Move the story to its next significant development now: a revelation, an arrival, an "
                    + "attack or an offer that follows from what has happened." + (arg.isEmpty() ? "" : " " + arg), null);
            case "luckyroll", "luck", "roll" -> {
                int roll = ThreadLocalRandom.current().nextInt(1, 101);
                String label = roll >= 90 ? "a stroke of fortune" : roll >= 65 ? "a good break" : roll >= 35 ? "an ordinary turn"
                        : roll >= 11 ? "a bad break" : "a disaster";
                yield new Plan(STORY, "The player rolled their luck: " + roll + "/100, " + label + ". Open with a panel showing the roll, "
                        + "then let this fortune shape what happens next." + (arg.isEmpty() ? "" : " It applies to: " + arg), null);
            }
            case "meanwhile" -> new Plan(STORY, "Cut away from the player's character for this reply. Show what "
                    + (arg.isEmpty() ? "an important character or group who isn't in the scene" : arg)
                    + " is doing right now, somewhere else, following their own goals. Open with a panel titled MEANWHILE and the place. "
                    + "The player's character doesn't see this, and it doesn't change their scene.", null);
            case "reputation", "rep" -> new Plan(STORY, "Don't continue the story. Show the player's reputation as a panel titled "
                    + "Reputation: one entry for each group or person who knows of them, with a score from -100 to +100, a line starting "
                    + "\"Why:\" with the reason, and a line starting \"They say:\" with a short quote of what they say about the player's "
                    + "character. Use only what the story so far has shown.", null);
            case "daydream" -> {
                if (arg.isEmpty()) throw bad("Add whose daydream you want, such as /daydream Yuki.");
                yield new Plan(STORY, "Write only a short private moment from " + arg + "'s point of view, in third person, under 200 "
                        + "words: what they are privately thinking about the player's character right now. Open with a panel titled with "
                        + "their name and the word daydream. Nothing changes in the scene.", null);
            }
            case "system" -> new Plan(STORY, "Don't continue the story, and let no time pass. The player calls their power: show "
                    + "its full panel now, exactly as the world lays it out, with the true numbers given here. If the world gives "
                    + "their power no panel, say so in one short line out of the story and invent none."
                    + (arg.isEmpty() ? "" : " They also ask: " + arg), null);
            case "shop" -> new Plan(STORY, "Don't continue the story, and let no time pass. The player opens their power's shop: "
                    + "show it as the world lays it out, with its list, prices and stock. If the world gives their power no shop, say "
                    + "so in one short line out of the story and invent none." + (arg.isEmpty() ? "" : " Also: " + arg), null);
            case "map" -> new Plan(STORY, mapDirective(stories.findById(story.getId()).map(this::extrasOf)
                    .map(StoryExtras::status).orElse(null)), null);
            case "summary", "recap" -> new Plan(OOC, null, "Sum up for the player, out of character, where the story stands now: "
                    + "where their character is and what they are doing, their power, standing and belongings, the people who "
                    + "matter to them and how things stand with each, the open threads and dangers, and the plot so far in a few "
                    + "short paragraphs. Use only what their character has seen or learned; never the plot notes, secrets or "
                    + "anything they don't know." + (arg.isEmpty() ? "" : " Focus on: " + arg));
            case "changepov", "pov" -> {
                String avatar = story.getAvatarName();
                if (arg.isEmpty()) throw bad("Add whose story to follow, such as /changepov Lei Jing, or /changepov " + avatar + " to come back.");
                List<DtStoryMessage> before = messages.findByStoryIdOrderBySeqAsc(story.getId());
                String now = povBefore(before, Integer.MAX_VALUE, null, avatar);
                if (arg.equalsIgnoreCase(avatar.trim())) {
                    if (now == null) throw bad("The story already follows " + avatar + ".");
                    yield new Plan(STORY, "Change the point of view back to " + avatar + ": from this reply the story follows him "
                            + "again. Open with a panel titled POV: " + avatar + " and the place, pick up where he is at this same "
                            + "moment, and tell in a line or two what he did meanwhile (small, ordinary things only). He knows "
                            + "nothing of what only " + now + " saw, thought or kept secret. Stop at the first point where he would "
                            + "speak, act or decide.", null);
                }
                StoryCast.Card who = povPerson(cardsOf(story.getId()), arg);
                if (who == null) throw bad("No one called \"" + arg + "\" in this story yet. Use a name from the People tab.");
                String name = blank(who.name) ? who.label : who.name;
                if (name.equalsIgnoreCase(now == null ? "" : now)) throw bad("The story already follows " + name + ".");
                yield new Plan(STORY, "Change the point of view: from this reply the story follows " + name + " instead of "
                        + (now == null ? avatar : now) + ". Open with a panel titled POV: " + name + " and the place, show where "
                        + name + " is and what they are doing at this same moment in the story, and go on from there.", null);
            }
            default -> new Plan(STORY, "The player typed the command \"" + input + "\". Follow what it clearly intends.", null);
        };
    }

    /**
     * /spin, /spin 5, /spin all in a daily-spin world: rolled, written and applied by the code, with no narrator call. A
     * local play (2026-11-22) had the narrator rename prizes and count pills as Qi Points on arrival, so the code writes the
     * System's notice itself (the player chose a cold notice), adds the Qi Points to the count, puts the prizes in the
     * status's items, and keeps the saved spins and pity in the ledger. The snapshot was taken before, so a rewind or
     * rewrite gives the spins back for a new roll, as the player chose.
     */
    private static final int ASKAI_TOKENS = 3000;
    private static final String ASKAI_PANEL = "━━━━━━━━━━━━━━━━━━━━\n📢 AskAI — Out of Character Response\n━━━━━━━━━━━━━━━━━━━━\n";

    /**
     * /askai out of the story: an answer, and when the player asks for it, corrections the code applies to the saved state,
     * listed in the reply (the player, 2026-11-23: "why do I suddenly have this money, fix it", fixed through the AI and the
     * database, not fix-deploy cycles). One call, or two when the last scene is rewritten. Rewinding the turn undoes the
     * corrections to the memory; a rewritten scene keeps its new words.
     */
    private StoryTurn askAiTurn(DtStory story, String input, String question, DtStoryMessage existingPlayer, Consumer<String> onDelta,
                                List<DtStoryMessage> all, int playerSeq, String snapshot) {
        StoryExtras x = extrasOf(stories.findById(story.getId()).orElse(story));
        Ledger l = x.ledgerOrEmpty();
        String today = later(lastPanelDate(all), l.today());
        List<DtStoryArchive> stored = archive.findByStoryIdOrderBySeqAscIdAsc(story.getId()).stream().filter(a -> a.getRetractedSeq() == null).toList();
        StringBuilder user = new StringBuilder("# Latest scenes\n").append(recentText(story, 10));
        String records = recordsForAskAi(stored, question);
        if (records != null) user.append("\n\n# Archive records (id in brackets)\n").append(records);
        String deals = dealsForKeeper(l);
        if (deals != null) user.append("\n\n# Open deals\n").append(deals);
        if (l.lost() != null && !l.lost().isEmpty()) user.append("\n\n# Lost\n- ").append(String.join("\n- ", l.lost()));
        if (!blank(l.role())) user.append("\n\n# Role\n").append(l.role());
        if (today != null) user.append("\n\n# Today\n").append(today);
        user.append("\n\n# The player asks\n").append(question);
        AskAiReply r = gemini.json(story.getAiModel(), "story-askai", system(story, StoryPrompts.ASK_AI_FIX), user.toString(), ASKAI_SCHEMA,
                AskAiReply.class, ASKAI_TOKENS);
        if (r == null || blank(r.answer())) throw unavailableAnswer();
        int seq = playerSeq + 1;
        List<String> changed = new ArrayList<>();
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> changed.addAll(applyFixes(s, r.fixes(), seq, today))));
        String rewritten = Boolean.TRUE.equals(r.rewriteLastReply()) && !blank(r.rewriteHow()) ? rewriteLastScene(story, all, r.rewriteHow()) : null;
        // The panel marks it out of the story; Flash-Lite left it off (a local test, 2026-11-23)
        StringBuilder text = new StringBuilder(r.answer().contains("AskAI") ? "" : ASKAI_PANEL).append(r.answer().trim());
        if (!changed.isEmpty()) text.append("\n\nFixed:\n- ").append(String.join("\n- ", changed));
        if (rewritten != null) text.append("\n\nThe last scene was rewritten with the correction.");
        if (!changed.isEmpty() || rewritten != null) log.info("Story {}: /askai fixed: {}{}", story.getId(), changed, rewritten != null ? "; scene rewritten" : "");
        onDelta.accept(text.toString());
        List<String> kept = latestSuggestions(all);
        DtStoryMessage[] pair = new DtStoryMessage[2];
        tx.executeWithoutResult(st -> {
            DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, OOC, input);
            player.setStateBefore(snapshot);
            pair[0] = messages.save(player);
            pair[1] = messages.save(narratorMessage(story, seq, OOC, text.toString(), kept));
        });
        return new StoryTurn(List.of(toMessage(pair[0]), toMessage(pair[1])), kept);
    }

    private static BusinessException unavailableAnswer() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "The AI couldn't answer that. Try again.");
    }

    /** The archive records most likely to matter to the question, and the newest, with their ids, for /askai to read and fix. */
    static String recordsForAskAi(List<DtStoryArchive> stored, String question) {
        if (stored.isEmpty()) return null;
        List<StoryRecall.Row> rows = new ArrayList<>();
        java.util.Map<Integer, List<DtStoryArchive>> bySeq = new java.util.HashMap<>();
        for (DtStoryArchive a : stored) {
            rows.add(new StoryRecall.Row(a.getSeq(), a.getStoryDate(), a.getDayNumber(), a.getSummary(), StoryRecall.split(a.getPeople()),
                    StoryRecall.split(a.getPlaces()), StoryRecall.split(a.getThings()), StoryRecall.split(a.getWords()), a.getKind(),
                    a.getImportance() == null ? 1 : a.getImportance()));
            bySeq.computeIfAbsent(a.getSeq(), k -> new ArrayList<>()).add(a);
        }
        Set<DtStoryArchive> picked = new java.util.LinkedHashSet<>();
        StoryRecall.Moment m = new StoryRecall.Moment(question, null, List.of(), List.of(), null, true);
        for (StoryRecall.Scored s : StoryRecall.recall(rows, m, Integer.MAX_VALUE)) {
            for (DtStoryArchive a : bySeq.get(s.row().seq())) if (a.getSummary().equals(s.row().summary())) picked.add(a);
        }
        picked.addAll(stored.subList(Math.max(0, stored.size() - 8), stored.size()));
        StringBuilder out = new StringBuilder();
        picked.stream().sorted(java.util.Comparator.comparingInt(DtStoryArchive::getSeq)).forEach(a -> out.append("[").append(a.getId())
                .append("] ").append(a.getStoryDate() == null ? "" : a.getStoryDate() + ": ").append(a.getSummary()).append("\n"));
        return out.toString().trim();
    }

    /** Applies /askai's corrections to the saved state and says each in a line. Name and sex are never touched. */
    private List<String> applyFixes(DtStory s, AskAiFixes f, int seq, String today) {
        List<String> out = new ArrayList<>();
        if (f == null) return out;
        StoryExtras x = extrasOf(s);
        StatusFields st = x.status() == null ? new StatusFields("none", List.of(), List.of(), null, null, List.of(), List.of()) : x.status();
        String money = st.money(), power = st.power(), rank = st.rank();
        if (!blank(f.money()) && !f.money().trim().equals(money)) {
            out.add("money: " + money + " → " + f.money().trim());
            money = f.money().trim();
        }
        if (!blank(f.power()) && !f.power().trim().equals(power)) {
            out.add("counts: " + power + " → " + f.power().trim());
            power = f.power().trim();
        }
        if (!blank(f.rank()) && !f.rank().trim().equals(rank)) {
            out.add("level: " + rank + " → " + f.rank().trim());
            rank = f.rank().trim();
        }
        List<String> items = changeList(st.items(), f.itemsAdd(), f.itemsRemove(), "items", out);
        List<String> arts = changeList(st.arts(), f.artsAdd(), f.artsRemove(), "arts", out);
        List<String> injuries = changeList(st.injuries(), f.injuriesAdd(), f.injuriesRemove(), "injuries", out);
        StatusFields fixed = new StatusFields(money, items, injuries, rank, power, arts, st.places());
        Ledger ledger = x.ledgerOrEmpty();
        if (!blank(f.role()) && !f.role().trim().equals(ledger.role())) {
            out.add("role: " + f.role().trim());
            ledger = ledger.withRole(cut(f.role().trim(), 300));
        }
        if (f.dealsEnded() != null && !f.dealsEnded().isEmpty()) {
            Ledger before = ledger;
            ledger = withDealUpdates(ledger, null, f.dealsEnded(), null, today);
            if (ledger != before) out.add("deals: " + f.dealsEnded().size() + " marked ended");
        }
        if (!blank(f.goal()) && !f.goal().trim().equals(goalOf(s.getId()))) {
            saveGoal(s, cut(f.goal().trim(), 500));
            out.add("goal: " + f.goal().trim());
        }
        if (f.people() != null && !f.people().isEmpty()) {
            List<StoryCast.Card> cards = cardsOf(s.getId());
            boolean any = false;
            for (PersonFix p : f.people()) {
                StoryCast.Card c = p == null ? null : StoryCast.find(cards, p.name());
                if (c == null) continue;
                List<String> what = new ArrayList<>();
                if (!blank(p.feeling())) {
                    c.feeling = cut(p.feeling().trim(), 300);
                    what.add("feeling");
                }
                if (!blank(p.mood())) {
                    c.mood = cut(p.mood().trim(), 120);
                    what.add("mood");
                }
                if (p.knowsRemove() != null) {
                    for (String k : p.knowsRemove()) {
                        if (blank(k)) continue;
                        if (c.knows.removeIf(kn -> kn.fact != null && (StoryRecall.named(kn.fact, k) || StoryRecall.named(k, kn.fact)))) what.add("forgets \"" + k.trim() + "\"");
                    }
                }
                if (p.knowsAdd() != null) {
                    for (String k : p.knowsAdd()) {
                        if (blank(k)) continue;
                        StoryCast.learn(c, new StoryCast.Know(cut(k.trim(), 250), "corrected with /askai"));
                        what.add("knows \"" + k.trim() + "\"");
                    }
                }
                if (!what.isEmpty()) {
                    any = true;
                    out.add(StoryCast.display(c) + ": " + String.join(", ", what));
                }
            }
            if (any) saveCards(s, cards, List.of());
        }
        if (f.retractRecords() != null) {
            for (Long id : f.retractRecords()) {
                if (id == null) continue;
                archive.findById(id).filter(a -> a.getStory().getId().equals(s.getId()) && a.getRetractedSeq() == null).ifPresent(a -> {
                    a.setRetractedSeq(seq);
                    archive.save(a);
                    out.add("memory marked wrong: \"" + cut(a.getSummary(), 120) + "\"");
                });
            }
        }
        if (f.addRecords() != null && !f.addRecords().isEmpty()) {
            List<ArchiveRecord> recs = f.addRecords().stream().filter(r -> r != null && !blank(r.summary())).toList();
            saveRecords(s, seq, today, recs);
            for (ArchiveRecord r : recs.subList(0, Math.min(recs.size(), MAX_RECORDS_A_TURN))) out.add("memory added: \"" + cut(r.summary().trim(), 120) + "\"");
        }
        if (!fixed.equals(st) || ledger != x.ledgerOrEmpty()) {
            s.setExtras(GameDefs.write(new StoryExtras(fixed, x.contract(), x.contractsDone(), x.board(), x.boardSeq(), x.hiddenArc(),
                    x.arc(), x.arcSeq(), ledger)));
            stories.save(s);
        }
        return out;
    }

    /** A list with entries added and removed (an entry is removed by any way of writing it), each change said in a line. */
    static List<String> changeList(List<String> list, List<String> add, List<String> remove, String label, List<String> out) {
        List<String> now = new ArrayList<>(list == null ? List.of() : list);
        if (remove != null) {
            for (String r : remove) {
                if (blank(r)) continue;
                if (now.removeIf(i -> sameItem(i, r))) out.add(label + ": removed " + r.trim());
            }
        }
        if (add != null) {
            for (String a : add) {
                if (blank(a) || now.stream().anyMatch(i -> sameItem(i, a))) continue;
                now.add(cut(a.trim(), 200));
                out.add(label + ": added " + a.trim());
            }
        }
        return now;
    }

    /** The last story reply written again with a correction; returns the new text, or null when there is none to rewrite. */
    private String rewriteLastScene(DtStory story, List<DtStoryMessage> all, String correction) {
        int at = -1;
        for (int i = all.size() - 1; i >= 0; i--) {
            DtStoryMessage m = all.get(i);
            if (NARRATOR.equals(m.getRole()) && STORY.equals(m.getKind())) {
                at = i;
                break;
            }
        }
        if (at <= 0) return null;
        DtStoryMessage reply = all.get(at);
        List<Turn> conversation = history(story, all.subList(0, at));
        conversation.add(new Turn("user", "(Write your reply to this again with this correction: " + correction + ". Keep everything else "
                + "that happened, in the same length and style.)"));
        String text = gemini.text(story.getAiModel(), "story", system(story, null), merge(conversation),
                StoryPrompts.replyTokens(story.getReplyLength()));
        tx.executeWithoutResult(st -> messages.findById(reply.getId()).ifPresent(m -> {
            m.setContent(text);
            messages.save(m);
        }));
        return text;
    }

    static final Set<String> STAT_COMMANDS = Set.of("stat", "stats", "status");
    private static final int STAT_TOKENS = 1400;

    /** What /stat asks about: "" for the whole sheet, else the rest of the command ("items", "Bai Wanqing"). */
    static String statTopic(String input) {
        String t = input == null ? "" : input.trim();
        int at = t.indexOf(' ');
        return at < 0 ? "" : t.substring(at + 1).trim();
    }

    /**
     * /stat: the AI writes the player's status from what is saved, out of the story (the player, 2026-11-23: no fixed fields,
     * the AI shows what matters; "/stat items" shows only items). One call, no time passes, nothing in the story changes,
     * and the narrator never sees it.
     */
    private StoryTurn statTurn(DtStory story, String input, DtStoryMessage existingPlayer, Consumer<String> onDelta,
                               List<DtStoryMessage> all, int playerSeq, String snapshot) {
        String topic = statTopic(input);
        StoryExtras x = extrasOf(stories.findById(story.getId()).orElse(story));
        Ledger l = x.ledgerOrEmpty();
        String today = later(lastPanelDate(all), l.today());
        StringBuilder data = new StringBuilder("# The player's character\nName: ").append(story.getAvatarName());
        if (!blank(story.getAvatarSex())) data.append("\nSex: ").append(story.getAvatarSex());
        if (!blank(story.getAvatarProfile())) data.append("\nDetails: ").append(story.getAvatarProfile());
        if (!blank(story.getAvatarPower())) data.append("\nSpecial power: ").append(story.getAvatarPower());
        if (today != null) data.append("\nToday: ").append(today);
        if (!blank(l.role())) data.append("\nRole: ").append(l.role());
        data.append("\n\n").append(memoryBlock(story.getId(), Reader.CHARACTER));
        String deals = dealsForKeeper(l);
        if (deals != null) data.append("\n\n# Open deals and promises\n").append(deals);
        if (l.lost() != null && !l.lost().isEmpty()) data.append("\n\n# Lost\n- ").append(String.join("\n- ", l.lost()));
        if (l.leads() != null && !l.leads().isEmpty()) data.append("\n\n# Leads\n- ").append(String.join("\n- ", l.leads()));
        if (l.known() != null && !l.known().isEmpty()) data.append("\n\n# What they know of what is going on\n- ").append(String.join("\n- ", l.known()));
        if (!topic.isEmpty()) {
            String recalled = recallSection(story, all, topic, l, today, 0, "Archive records that match the request");
            if (recalled != null) data.append("\n\n# ").append(recalled);
        }
        data.append("\n\n# The request\n").append(topic.isEmpty() ? "/stat: the whole status sheet" : "/stat " + topic);
        GeminiClient.Streamed written = gemini.stream(story.getAiModel(), "story-stat", StoryPrompts.STAT,
                List.of(new Turn("user", data.toString())), STAT_TOKENS, onDelta);
        List<String> kept = latestSuggestions(all);
        DtStoryMessage[] pair = new DtStoryMessage[2];
        tx.executeWithoutResult(st -> {
            DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, OOC, input);
            player.setStateBefore(snapshot);
            pair[0] = messages.save(player);
            pair[1] = messages.save(narratorMessage(story, playerSeq + 1, OOC, written.text(), kept));
        });
        return new StoryTurn(List.of(toMessage(pair[0]), toMessage(pair[1])), kept);
    }

    /** "/home with Xiao Hu, Lin Yue": the cards of the people who come along. */
    static List<Long> withWhom(String input, List<StoryCast.Card> cards) {
        String arg = input == null ? "" : input.replaceFirst("(?i)^/home\\s*", "").replaceFirst("(?i)^with\\s+", "");
        List<Long> out = new ArrayList<>();
        for (String name : arg.split("\\s*(,|\\band\\b)\\s*")) {
            StoryCast.Card c = name.isBlank() ? null : Cultivation.cardNamed(cards, name.trim());
            if (c != null && c.id != null && !out.contains(c.id)) out.add(c.id);
        }
        return out;
    }

    /** /breakthrough: the realm gate and any tribulation, rolled by the code; the next reply narrates what it says. */
    private StoryTurn breakthroughTurn(DtStory story, String input, DtStoryMessage existingPlayer, Consumer<String> onDelta,
                                       List<DtStoryMessage> all, int playerSeq, String snapshot) {
        StoryExtras x = extrasOf(stories.findById(story.getId()).orElse(story));
        Ledger ledger = x.ledgerOrEmpty();
        Integer today = dayNumber(ledger.today());
        Cultivation.Gate gate = Cultivation.breakthrough(story.getId(), Cultivation.dated(ledger.cultivation(), today), story.getAvatarName(),
                today, ThreadLocalRandom.current());
        String text = gate.text();
        onDelta.accept(text);
        List<String> suggested = latestSuggestions(all);
        List<String> marks = new ArrayList<>();
        CultState gated = gate.state().withHero(CultivationStanding.marked(ledger.cultivation().hero(), gate.state().hero(), marks));
        Ledger after0 = ledger.withCultivation(CultivationStanding.promoted(gated, marks));
        Ledger after = ledger.system() == null ? after0
                : after0.withSystem(CultivationSystem.after(story.getId(), ledger.system(), ledger.cultivation().hero(), gate.state().hero(), today,
                        blessingsOn(gate.state())));
        StatusFields status = gate.tried() ? Cultivation.statusOf(x.status(), gate.state(), today) : x.status();
        DtStoryMessage[] pair = new DtStoryMessage[2];
        tx.executeWithoutResult(st -> {
            DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, STORY, input);
            player.setStateBefore(snapshot);
            pair[0] = messages.save(player);
            pair[1] = messages.save(narratorMessage(story, playerSeq + 1, STORY, text, suggested));
            stories.findById(story.getId()).ifPresent(s -> {
                StoryExtras now = extrasOf(s);
                s.setExtras(GameDefs.write(new StoryExtras(status, now.contract(), now.contractsDone(), now.board(), now.boardSeq(),
                        now.hiddenArc(), now.arc(), now.arcSeq(), after)));
                stories.save(s);
            });
        });
        return new StoryTurn(List.of(toMessage(pair[0]), toMessage(pair[1])), suggested);
    }

    private StoryTurn spinTurn(DtStory story, String input, DtStoryMessage existingPlayer, Consumer<String> onDelta,
                               List<DtStoryMessage> all, int playerSeq, String snapshot) {
        String[] parts = input.substring(1).split("\\s+", 2);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        StoryExtras x = extrasOf(stories.findById(story.getId()).orElse(story));
        Ledger ledger = x.ledgerOrEmpty();
        // The first spin is there the moment the System wakes, before any day has been counted
        boolean first = ledger.spins() == null && ledger.spinDay() == null;
        int saved = first ? 1 : ledger.spinsSaved();
        int sinceRare = ledger.sinceRare() == null ? 0 : ledger.sinceRare();
        String text;
        StatusFields card = x.status();
        Ledger after = ledger;
        if (saved <= 0) {
            text = StorySpin.noneReadyBlock(sinceRare);
        } else {
            int n = arg.equalsIgnoreCase("all") ? saved : arg.matches("\\d+") ? Math.max(1, Math.min(saved, Integer.parseInt(arg))) : 1;
            String power = card == null ? null : card.power();
            Matcher needs = power == null ? null : BREAKTHROUGH_NEEDS.matcher(power);
            Matcher main = power == null ? null : MAIN_COUNT.matcher(power);
            int b = needs != null && needs.find() ? number(needs.group(1)) : 100;
            int have = main != null && main.find() ? number(main.group(2)) : 0;
            Integer at = StorySpin.position(card == null ? null : card.rank());
            Integer cap = StorySpin.methodCap(card == null ? null : card.arts());
            String owned = card == null ? "" : String.join("; ", card.items() == null ? List.of() : card.items())
                    + "; " + String.join("; ", card.arts() == null ? List.of() : card.arts());
            StorySpin.Rolled rolled = StorySpin.roll(ThreadLocalRandom.current(), n, b, at == null ? 1 : Math.max(1, at), cap,
                    sinceRare, ledger.sinceEpic() == null ? 0 : ledger.sinceEpic(), owned);
            int left = saved - n;
            text = StorySpin.block(rolled, have, left, rolled.sinceRare());
            card = spinApplied(card, rolled, have);
            String counted = first ? later(lastPanelDate(all), ledger.today()) : ledger.spinDay();
            after = ledger.withSpins(left, counted, rolled.sinceRare(), rolled.sinceEpic());
            log.info("Story {}: {} spin(s): {} (+{} Qi Points), {} left", story.getId(), n,
                    rolled.results().stream().map(r -> r.tier().label).toList(), rolled.totalQi(), left);
        }
        onDelta.accept(text);
        List<String> suggested = latestSuggestions(all);
        StatusFields status = card;
        Ledger ledgerAfter = after;
        DtStoryMessage[] saved2 = new DtStoryMessage[2];
        String reply = text;
        tx.executeWithoutResult(st -> {
            DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, STORY, input);
            player.setStateBefore(snapshot);
            saved2[0] = messages.save(player);
            saved2[1] = messages.save(narratorMessage(story, playerSeq + 1, STORY, reply, suggested));
            stories.findById(story.getId()).ifPresent(s -> {
                StoryExtras now = extrasOf(s);
                s.setExtras(GameDefs.write(new StoryExtras(status, now.contract(), now.contractsDone(), now.board(), now.boardSeq(),
                        now.hiddenArc(), now.arc(), now.arcSeq(), ledgerAfter)));
                stories.save(s);
            });
        });
        return new StoryTurn(List.of(toMessage(saved2[0]), toMessage(saved2[1])), suggested);
    }

    private static final Pattern BODY_STAGE = Pattern.compile("(?i)body tempering:\\s*(Copper Skin|Iron Bone|Jade Marrow)");

    private static final Pattern RATE = Pattern.compile("(?i)\\b(training|seclusion)\\s*:?\\s*(\\d+)\\s*/\\s*day");

    /** The METHODS AND ARTS table of the "Echoes" worlds: rank and grade to multiplier. */
    private static final Map<String, Double> METHOD_MULTIPLIERS = Map.ofEntries(
            Map.entry("mortal low", 0.8), Map.entry("mortal mid", 0.9), Map.entry("mortal high", 1.0),
            Map.entry("yellow low", 1.5), Map.entry("yellow mid", 1.65), Map.entry("yellow high", 1.9),
            Map.entry("profound low", 2.0), Map.entry("profound mid", 2.2), Map.entry("profound high", 2.5),
            Map.entry("earth low", 3.0), Map.entry("earth mid", 3.3), Map.entry("earth high", 3.75),
            Map.entry("heaven low", 5.0), Map.entry("heaven mid", 5.5), Map.entry("heaven high", 6.25));
    private static final Pattern METHOD_RANK = Pattern.compile("(?i)\\b(mortal|yellow|profound|earth|heaven)\\s+(low|mid|high)\\b");
    private static final Pattern MULTIPLIER = Pattern.compile("×\\s*(\\d+(?:\\.\\d+)?)");

    /**
     * A cultivation method recorded with the no-method ×0.5 gets its rank's own multiplier. A local play (2026-11-22): the
     * memory step wrote "Azure Mist Breathing Art (cultivation method, Mortal high, ×0.5, ...)" from the panel's no-method
     * line, though told not to, and the panel kept "Method: none (×0.5)" and half the training for days.
     */
    static List<String> fixedMethods(List<String> arts) {
        if (arts == null) return null;
        List<String> out = new ArrayList<>();
        for (String a : arts) {
            String fixed = a;
            if (a != null && a.toLowerCase(Locale.ROOT).contains("method")) {
                // A method never carries practice days; only combat arts do (story 30's manual had an invented 14)
                fixed = PRACTICE_ON_METHOD.matcher(fixed).replaceAll("");
                Matcher rank = METHOD_RANK.matcher(a);
                if (rank.find()) {
                    String key = rank.group(1).toLowerCase(Locale.ROOT);
                    Double right = METHOD_MULTIPLIERS.get(key + " " + rank.group(2).toLowerCase(Locale.ROOT));
                    // Any multiplier the memory wrote gives way to the table's (a second play wrote ×0.75, the dormitory's)
                    Matcher mult = MULTIPLIER.matcher(fixed);
                    if (right != null && mult.find()) {
                        fixed = fixed.substring(0, mult.start()) + "×" + trimNumber(right) + fixed.substring(mult.end());
                    } else if (right != null) {
                        // None written at all (story 30's Profound manual): the table's, after the rank
                        Matcher at = METHOD_RANK.matcher(fixed);
                        if (at.find()) fixed = fixed.substring(0, at.end()) + ", ×" + trimNumber(right) + fixed.substring(at.end());
                    }
                    // And how far it carries, by rank ("up to the 1st layer" was written for a Mortal method)
                    Matcher reach = METHOD_REACH.matcher(fixed);
                    String carries = METHOD_CARRIES.get(key);
                    if (carries != null && reach.find()) {
                        fixed = fixed.substring(0, reach.start(1)) + carries + fixed.substring(reach.end(1));
                    } else if (carries != null) {
                        Matcher x = MULTIPLIER.matcher(fixed);
                        if (x.find()) fixed = fixed.substring(0, x.end()) + ", up to " + carries + fixed.substring(x.end());
                    }
                }
            }
            out.add(fixed);
        }
        return out;
    }

    /** How a world describes a method: "The Azure Mist Breathing Art is a Mortal high method (×1, up to the 3rd layer)". */
    private static final Pattern WORLD_METHOD_IS = Pattern.compile(
            "(?i)\\b(?:the\\s+)?([A-Z][A-Za-z' ]{3,40}?)\\s+is\\s+an?\\s+(Mortal|Yellow|Profound|Earth|Heaven)\\s+(low|mid|high)\\s+(?:cultivation\\s+)?method");
    /** Or in a list: "Azure Tide Sutra (Yellow low cultivation method, water, ×1.5 up to the 6th layer)". */
    private static final Pattern WORLD_METHOD_LIST = Pattern.compile(
            "(?i)\\b([A-Z][A-Za-z' ]{3,40}?)\\s*\\((Mortal|Yellow|Profound|Earth|Heaven)\\s+(low|mid|high)\\s+cultivation\\s+method");

    /**
     * A cultivation method he holds that the world describes is one he knows. A local play (2026-11-22) kept the Azure Mist
     * Breathing Art as a booklet in his items for days of training with it, so the panel kept "Method: none (×0.5)" and
     * half the training, though the world says it applies from the day after registration.
     */
    static List<String> methodsFromItems(List<String> items, List<String> arts, String world) {
        if (items == null || world == null) return arts;
        List<String> out = new ArrayList<>(arts == null ? List.of() : arts);
        String known = String.join(" ", out).toLowerCase(Locale.ROOT);
        for (Pattern p : List.of(WORLD_METHOD_IS, WORLD_METHOD_LIST)) {
            Matcher m = p.matcher(world);
            while (m.find()) {
                String name = m.group(1).trim().replaceFirst("(?i)^the\\s+", "");
                if (known.contains(name.toLowerCase(Locale.ROOT))) continue;
                boolean held = items.stream().anyMatch(i -> i != null && i.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT)));
                if (!held) continue;
                String rank = m.group(2).substring(0, 1).toUpperCase(Locale.ROOT) + m.group(2).substring(1).toLowerCase(Locale.ROOT);
                String grade = m.group(3).toLowerCase(Locale.ROOT);
                Double mult = METHOD_MULTIPLIERS.get(rank.toLowerCase(Locale.ROOT) + " " + grade);
                String reach = METHOD_CARRIES.get(rank.toLowerCase(Locale.ROOT));
                if (mult == null || reach == null) continue;
                out.add(name + " (cultivation method, " + rank + " " + grade + ", ×" + trimNumber(mult) + ", up to " + reach + ")");
                known += " " + name.toLowerCase(Locale.ROOT);
            }
        }
        return out;
    }

    private static final Pattern METHOD_REACH = Pattern.compile("(?i)up to\\s+([^,)]+)");

    /** Study days before a new method's rate applies, by rank, as the world's METHODS AND ARTS sets them. */
    private static final Map<String, Integer> STUDY_DAYS = Map.of("mortal", 1, "yellow", 3, "profound", 7, "earth", 15, "heaven", 30);
    private static final Pattern STUDYING = Pattern.compile("(?i),?\\s*studying since (Day \\d+, Month \\d+(?:, Year \\d+)?), (\\d+) days?");
    private static final Pattern PRACTICE_ON_METHOD = Pattern.compile("(?i),?\\s*\\d+\\s+practice days?");

    /**
     * A cultivation method new since the last count is being studied from today, for its rank's study days; a method
     * never carries practice days (only combat arts do). Story 30 (2026-11-23): a Profound manual was recorded with an
     * invented "14 practice days", and the narrator squeezed its 7 days of study into one night.
     */
    static List<String> withStudy(List<String> before, List<String> now, String today) {
        if (now == null) return null;
        java.util.Set<String> known = new HashSet<>();
        if (before != null) for (String a : before) known.add(artName(a).toLowerCase(Locale.ROOT));
        List<String> out = new ArrayList<>();
        for (String a : now) {
            String art = a;
            if (art != null && art.toLowerCase(Locale.ROOT).contains("cultivation method")) {
                art = PRACTICE_ON_METHOD.matcher(art).replaceAll("");
                Matcher rank = METHOD_RANK.matcher(art);
                if (today != null && !known.contains(artName(art).toLowerCase(Locale.ROOT)) && !STUDYING.matcher(art).find() && rank.find()) {
                    Integer days = STUDY_DAYS.get(rank.group(1).toLowerCase(Locale.ROOT));
                    int close = art.lastIndexOf(')');
                    if (days != null && close > 0) art = art.substring(0, close) + ", studying since " + today + ", " + days + " days" + art.substring(close);
                }
            }
            out.add(art);
        }
        return out;
    }

    /** A method whose study days have passed by today is learned: the studying clause goes, and its rate applies. */
    static List<String> studyDone(List<String> arts, String today) {
        if (arts == null || today == null) return arts;
        Integer now = dayNumber(today);
        List<String> out = new ArrayList<>();
        for (String a : arts) {
            Matcher m = a == null ? null : STUDYING.matcher(a);
            if (m != null && m.find() && now != null) {
                Integer since = dayNumber(m.group(1));
                if (since != null && now - since >= Integer.parseInt(m.group(2))) {
                    out.add(a.substring(0, m.start()) + a.substring(m.end()));
                    continue;
                }
            }
            out.add(a);
        }
        return out;
    }

    /** Beside every message while a method is being studied: which day of how many, and from when it applies. */
    static String studyNote(List<String> arts, String today) {
        if (arts == null || today == null) return null;
        Integer now = dayNumber(today);
        List<String> lines = new ArrayList<>();
        for (String a : arts) {
            Matcher m = a == null ? null : STUDYING.matcher(a);
            if (m == null || !m.find() || now == null) continue;
            Integer since = dayNumber(m.group(1));
            if (since == null) continue;
            int days = Integer.parseInt(m.group(2));
            int done = Math.max(0, now - since);
            lines.add(a.split("\\(")[0].trim() + " is still being studied: " + done + " of " + days + " study days done, usable from "
                    + StoryCast.dateOf(since + days) + ". Until then it gives nothing and the current method's rates stand; a few "
                    + "hours or one night of study is never more than one study day, and the story's date moves only with the days that pass.");
        }
        return lines.isEmpty() ? null : String.join(" ", lines);
    }
    private static final Map<String, String> METHOD_CARRIES = Map.of("mortal", "the 3rd layer", "yellow", "the 6th layer",
            "profound", "the 9th layer", "earth", "late Foundation Establishment", "heaven", "beyond");

    /**
     * The breakthrough requirement stays on the power line until a breakthrough moves it: a second local play had the
     * memory step drop "breakthrough needs 100", and with it the rates' sum.
     */
    static String keepRequirement(String before, String now) {
        if (blank(before) || blank(now) || BREAKTHROUGH_NEEDS.matcher(now).find()) return now;
        Matcher was = Pattern.compile("(?i)(?:breakthrough|level up)[^;]*?\\d[\\d,]*[^;]*").matcher(before);
        if (!was.find()) return now;
        Matcher main = MAIN_COUNT.matcher(now);
        if (!main.find()) return now + "; " + was.group().trim();
        return now.substring(0, main.end()) + "; " + was.group().trim() + now.substring(main.end());
    }

    private static String trimNumber(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    /** A world whose rates are shares of the next breakthrough ("2% and 4% of the next breakthrough's cost"). */
    private static final Pattern SHARE_RATES = Pattern.compile("(?i)2%\\s*and\\s*4%\\s*of the next breakthrough");
    private static final Pattern ROOT = Pattern.compile("(?i)\\broot\\s+([a-z]+)\\s*×\\s*(\\d+(?:\\.\\d+)?)");

    /**
     * The training and seclusion rates worked out in code where the world sets them as shares of the next breakthrough:
     * 2% and 4% of it, times the method (×0.5 with none) and the root on the power line (×1 if none is written), halves up.
     */
    static String computedRates(String power, List<String> arts, String world) {
        if (blank(power) || world == null || !SHARE_RATES.matcher(world).find()) return power;
        Matcher needs = BREAKTHROUGH_NEEDS.matcher(power);
        if (!needs.find()) return power;
        double b = number(needs.group(1));
        // One method at a time: the best one known; none at all is ×0.5
        Double best = null;
        if (arts != null) {
            for (String a : arts) {
                if (a == null || !a.toLowerCase(Locale.ROOT).contains("method")) continue;
                // A method still being studied gives nothing yet
                if (STUDYING.matcher(a).find()) continue;
                Matcher m = MULTIPLIER.matcher(a);
                if (m.find()) best = best == null ? Double.parseDouble(m.group(1)) : Math.max(best, Double.parseDouble(m.group(1)));
            }
        }
        double method = best == null ? 0.5 : best;
        Matcher root = ROOT.matcher(power);
        double r = root.find() ? Double.parseDouble(root.group(2)) : 1.0;
        long training = Math.round(b * 0.02 * method * r), seclusion = Math.round(b * 0.04 * method * r);
        Matcher rate = RATE.matcher(power);
        StringBuilder sb = new StringBuilder();
        while (rate.find()) {
            long value = rate.group(1).equalsIgnoreCase("training") ? training : seclusion;
            rate.appendReplacement(sb, rate.group(1) + " " + value + "/day");
        }
        rate.appendTail(sb);
        return sb.toString();
    }

    private static final List<String[]> ROOT_STEPS = List.of(
            new String[]{"five", "0.6"}, new String[]{"four", "0.8"}, new String[]{"triple", "1"},
            new String[]{"double", "1.3"}, new String[]{"single", "1.6"});

    /** One step better root on the power line: triple ×1 → double ×1.3, and so on; "root double ×1.3" added if none. */
    static String rootStepUp(String power) {
        Matcher m = ROOT.matcher(power);
        if (!m.find()) return power + "; root double ×1.3";
        for (int i = 0; i < ROOT_STEPS.size() - 1; i++) {
            if (ROOT_STEPS.get(i)[0].equalsIgnoreCase(m.group(1))) {
                String[] next = ROOT_STEPS.get(i + 1);
                return power.substring(0, m.start()) + "root " + next[0] + " ×" + next[1] + power.substring(m.end());
            }
        }
        return power;
    }

    /**
     * The status after the spins: their Qi Points added to the count, their prizes in the items, and a root upgrade's ×1.3
     * on the training and seclusion rates (one step, as triple to double).
     */
    static StatusFields spinApplied(StatusFields card, StorySpin.Rolled rolled, int have) {
        // The first spin can come before the memory has written any status: start one, so its prize isn't lost
        if (card == null) card = new StatusFields(null, List.of(), List.of(), null, null, null, null);
        StatusFields out = card;
        String power = card.power();
        if (blank(power)) {
            if (rolled.totalQi() > 0) out = out.withPower("Qi Points " + (have + rolled.totalQi()));
        } else {
            Matcher main = MAIN_COUNT.matcher(power);
            if (main.find() && rolled.totalQi() > 0) {
                power = power.substring(0, main.start(2)) + (have + rolled.totalQi()) + power.substring(main.end(2));
            }
            if (rolled.results().stream().anyMatch(StorySpin.Result::rootUp)) {
                power = rootStepUp(power);
                Matcher r = RATE.matcher(power);
                StringBuilder sb = new StringBuilder();
                while (r.find()) r.appendReplacement(sb, r.group(1) + " " + Math.round(Integer.parseInt(r.group(2)) * 1.3) + "/day");
                r.appendTail(sb);
                power = sb.toString();
            }
            out = out.withPower(power);
        }
        List<String> items = new ArrayList<>(card.items() == null ? List.of() : card.items());
        List<String> arts = new ArrayList<>(out.arts() == null ? List.of() : out.arts());
        for (StorySpin.Result r : rolled.results()) {
            if (r.keep() == null) continue;
            // A body stage is something he is, not something he carries: it goes with his arts, as the world lists it
            // (story 30's Copper Skin went into the items, where the power note couldn't see it)
            Matcher body = BODY_STAGE.matcher(r.keep());
            if (body.find()) {
                arts.removeIf(a -> a != null && a.toLowerCase(Locale.ROOT).contains("(body tempering"));
                arts.add(body.group(1) + " (body tempering: takes blows as if one layer higher)");
            } else {
                items.add(r.keep());
            }
        }
        return new StatusFields(out.money(), items, out.injuries(), out.rank(), out.power(), arts, out.places());
    }

    /** The places and maps the player's character knows, for /map; nothing they haven't been to or learned of. */
    static String mapDirective(StatusFields status) {
        List<String> places = status == null || status.places() == null ? List.of() : status.places();
        List<String> maps = status == null || status.items() == null ? List.of()
                : status.items().stream().filter(i -> i.toLowerCase(Locale.ROOT).contains("map")).toList();
        return "Don't continue the story, and let no time pass. Show a panel titled Map: first where they are now; then "
                + "every place they know, grouped by region, each with a few words and how far it is from here by the world's "
                + "own travel times; then the maps they own. The places they know: "
                + (places.isEmpty() ? "only those the story so far has shown them" : String.join("; ", places)) + ". "
                + "Maps they own: " + (maps.isEmpty() ? "none" : String.join("; ", maps)) + ". Never add a place they have not "
                + "been to or learned of, even one the world knows.";
    }

    // ----- What the narrator reads, in ooc.ai's order -----

    /** Platform rules, writing style, creator prompt, player, user note, memories and summary. The stable parts come first, for caching. */
    private String system(DtStory story, String extra) {
        return system(story, extra, null);
    }

    /** world: the parts of the world this scene needs (the codex), or null for the whole world as the creator wrote it. */
    private String system(DtStory story, String extra, String world) {
        StringBuilder out = new StringBuilder(StoryPrompts.narrator(presetStore.extras(story.getPreset()).thirdPerson(), story.isAiOnly()));
        out.append("\n\nWriting style: ").append(StoryPrompts.styleGuide(story.getWritingStyle()));
        out.append("\n\n# The story, as its creator wrote it\n").append(world != null ? world : premiseOf(story));
        // As ooc.ai sends the avatar: the name and the player's own details, word for word.
        out.append("\n\n# The player's character\nName: ").append(story.getAvatarName());
        if (!blank(story.getAvatarSex())) out.append("\nSex: ").append(story.getAvatarSex());
        if (!blank(story.getAvatarProfile())) out.append("\nNotes: ").append(story.getAvatarProfile());
        if (!blank(story.getAvatarPower())) out.append("\nSkill: ").append(story.getAvatarPower());
        // As ooc.ai answered, fighting ability comes from the avatar's details. When they name none, say so plainly, or the
        // narrator reads a confident personality as combat skill.
        if (!mentionsFighting(story.getAvatarProfile())) {
            out.append("\nFighting ability: none stated. Without the special skill they fight like an untrained ordinary person: "
                    + "clumsy with weapons, slower than trained fighters, and easily outmatched by armed opponents.");
        }
        if (!blank(story.getWorldNotes())) out.append("\n\n# User note\n").append(story.getWorldNotes());
        out.append("\n\n").append(memoryBlock(story.getId()));
        // Story turns only: an out-of-character answer must never see the motives or the hidden plot. The secrets themselves
        // never reach the narrator; the director passes on one piece at a time in the plot notes.
        if (extra == null) {
            String motives = presetOf(story).map(Preset::motives).orElse(null);
            if (!blank(motives)) out.append("\n\n").append(StoryPrompts.storyMotives(motives));
            String images = imageNotes(story);
            if (images != null) out.append("\n\n").append(images);
            String arc = arcNotes(story);
            if (arc != null) out.append("\n\n").append(arc);
            // AI-only: no director holds the secrets, so the narrator keeps them and lets them out slowly, as ooc.ai does
            // (the player chose, 2026-11-24). Never in an out-of-character answer, so /askai can't spoil them.
            String secrets = story.isAiOnly() ? secretsOf(story) : null;
            if (!blank(secrets)) out.append("\n\n").append(StoryPrompts.hiddenTruths(secrets));
        }
        if (story.isAiOnly()) out.append("\n\n").append(StoryPrompts.NARRATOR_AI_ONLY);
        if (extra != null) out.append("\n\n").append(extra);
        return out.toString();
    }

    /** The scene pictures this story still has unused, or null. */
    private String imageNotes(DtStory story) {
        List<StoryPresets.SceneImage> images = StoryPresets.find(story.getPreset()).map(Preset::images).orElse(List.of());
        if (images.isEmpty()) return null;
        String told = messages.findByStoryIdOrderBySeqAsc(story.getId()).stream()
                .filter(m -> NARRATOR.equals(m.getRole())).map(DtStoryMessage::getContent).reduce("", String::concat);
        List<String[]> unused = images.stream().filter(i -> !told.contains("[[image:" + i.key() + "]]"))
                .map(i -> new String[]{i.key(), i.when()}).toList();
        return unused.isEmpty() ? null : StoryPrompts.imageNotes(unused);
    }

    /** The hidden director's current beat for the narrator, or null when the arc is off or not planned yet. */
    private String arcNotes(DtStory story) {
        StoryExtras x = extrasOf(story);
        ArcPlan arc = x.arc();
        if (!x.hiddenArc() || arc == null || arc.ended()) return null;
        int at = Math.max(1, Math.min(arc.currentBeat() == null ? 1 : arc.currentBeat(), arc.beats().size()));
        ArcBeat beat = arc.beats().get(at - 1);
        // Names of people not met yet never reach the narrator or the board, so they can't turn up early or on someone else.
        java.util.function.UnaryOperator<String> hide = text -> redactNames(text, arc.notYetMet());
        return StoryPrompts.arcNotes(List.of(), hide.apply(beat.when()), hide.apply(beat.clueFirst()), hide.apply(beat.whatHappens()),
                hide.apply(beat.ifPlayer()), hide.apply(beat.reveals()), hide.apply(arc.mayReveal()), hide.apply(arc.offscreen()),
                hide.apply(arc.cutaway()));
    }

    /** Replaces each name (and each part of it, such as "Vane" in "Baron Vane") with "someone not met yet". */
    static String redactNames(String text, List<String> names) {
        if (text == null || names == null) return text;
        String out = text;
        for (String name : names) {
            if (blank(name)) continue;
            String full = name.replaceAll("\\s*\\(.*\\)\\s*$", "").trim();
            out = out.replaceAll("(?i)\\b" + java.util.regex.Pattern.quote(full) + "\\b", "someone not met yet");
            for (String part : full.split("\\s+")) {
                // Single words long enough to be a name, not titles such as "the" or "of".
                if (part.length() >= 3 && Character.isUpperCase(part.charAt(0)) && !TITLES.contains(part.toLowerCase(Locale.ROOT))) {
                    out = out.replaceAll("\\b" + java.util.regex.Pattern.quote(part) + "\\b", "someone not met yet");
                }
            }
        }
        return out.replaceAll("(someone not met yet[\\s,]*){2,}", "someone not met yet ");
    }

    private static final Set<String> TITLES = Set.of("baron", "lord", "lady", "sir", "king", "queen", "duke", "captain", "guildmaster",
            "master", "scholar", "the", "and", "brother", "sister", "father", "mother", "high", "priest", "count", "countess");

    private static final java.util.regex.Pattern FIGHTING = java.util.regex.Pattern.compile(
            "\\b(fight|fighter|fighting|combat|martial|sword|swords|swordsman|swordsmen|swordman|blade|warrior|soldier|knight|mercenary|assassin|"
                    + "trained|training|veteran|brawler|archer|spear|spearman|duelist|boxer|kung|karate|military|army|hunter|killer)\\b",
            java.util.regex.Pattern.CASE_INSENSITIVE);

    private static boolean mentionsFighting(String details) {
        return details != null && FIGHTING.matcher(details).find();
    }

    private String memoryBlock(Long storyId) {
        return memoryBlock(storyId, Reader.NARRATOR);
    }

    private String memoryBlock(Long storyId, boolean forCharacter) {
        return memoryBlock(storyId, forCharacter ? Reader.CHARACTER : Reader.NARRATOR);
    }

    /** Who reads the memory: each sees the people's cards their own way (docs/games/story/01-npc-registry.md). */
    enum Reader { NARRATOR, CHARACTER, KEEPER, DIRECTOR }

    /** CHARACTER: only what the player's character knows, so threads they didn't witness ("(unseen)") are left out. */
    private String memoryBlock(Long storyId, Reader reader) {
        boolean forCharacter = reader == Reader.CHARACTER;
        List<DtStoryMemory> all = memories.findByStoryIdOrderBySeqAscIdAsc(storyId);
        List<StoryCast.Card> cards = cardsOf(storyId);
        StringBuilder out = new StringBuilder("# Memories\n## Long-term");
        List<DtStoryMemory> longTerm = all.stream().filter(m -> LONG.equals(m.getKind())).toList();
        if (longTerm.isEmpty()) out.append("\n(None yet.)");
        for (DtStoryMemory m : longTerm) {
            out.append("\n- ").append(blank(m.getTitle()) ? "" : m.getTitle() + ": ").append(m.getEntry());
        }
        if (cards.isEmpty()) {
            out.append("\n\n## Relationships");
            List<DtStoryEntry> rels = entries.findByStoryIdAndKindOrderByIdAsc(storyId, RELATIONSHIP);
            if (rels.isEmpty()) out.append("\n(None yet.)");
            for (DtStoryEntry e : rels) out.append("\n- ").append(e.getName()).append(": ").append(e.getBody());
        } else {
            out.append(peopleSection(cards, reader));
        }
        out.append("\n\n## Open threads");
        List<DtStoryEntry> threads = entries.findByStoryIdAndKindOrderByIdAsc(storyId, THREAD).stream()
                .filter(e -> !forCharacter || !e.getBody().toLowerCase(Locale.ROOT).contains("(unseen)")).toList();
        if (threads.isEmpty()) out.append("\n(None yet.)");
        // The newest ones, so a long story's list stays short.
        for (DtStoryEntry e : threads.subList(Math.max(0, threads.size() - MAX_THREADS_SHOWN), threads.size())) {
            out.append("\n- ").append(e.getName()).append(": ").append(e.getBody());
        }
        String goal = goalOf(storyId);
        out.append("\n\n## Goal\n").append(goal == null ? "(None yet.)" : goal);
        StoryExtras x = stories.findById(storyId).map(this::extrasOf).orElse(StoryExtras.empty());
        out.append("\n\n## Status");
        StatusFields s = x.status();
        if (s == null) {
            out.append("\n(Not recorded yet.)");
        } else {
            out.append("\nMoney: ").append(blank(s.money()) ? "none" : s.money())
                    .append("\nItems: ").append(s.items() == null || s.items().isEmpty() ? "none" : String.join("; ", s.items()))
                    .append("\nInjuries: ").append(s.injuries() == null || s.injuries().isEmpty() ? "none" : String.join("; ", s.injuries()))
                    .append("\nRank: ").append(blank(s.rank()) ? "none" : s.rank());
            if (!blank(s.power())) out.append("\nPower: ").append(s.power());
            if (s.arts() != null && !s.arts().isEmpty()) out.append("\nArts: ").append(String.join("; ", s.arts()));
            if (s.places() != null && !s.places().isEmpty()) out.append("\nPlaces: ").append(String.join("; ", s.places()));
        }
        if (x.contract() != null) {
            Contract c = x.contract();
            out.append("\n\n## Active contract\n").append(c.title()).append(" (").append(c.rank()).append(" rank, reward ")
                    .append(c.reward()).append("). Client: ").append(c.client()).append(". ").append(c.details());
        }
        // The Temporary batch: the most recent stretch of the story, as ooc.ai's summary block.
        List<DtStoryMemory> temporary = all.stream().filter(m -> TEMP.equals(m.getKind())).toList();
        if (!temporary.isEmpty()) {
            out.append("\n\n# Summary");
            for (DtStoryMemory m : temporary) out.append("\n").append(blank(m.getTitle()) ? "" : m.getTitle() + ": ").append(m.getEntry());
        }
        // A name not heard yet never reaches the narrator or the player's own mind, wherever the memory wrote it
        // AI-only stories keep names by a rule the AI follows, not by code (the player chose, 2026-11-24)
        boolean hide = (reader == Reader.NARRATOR || reader == Reader.CHARACTER)
                && !stories.findById(storyId).map(DtStory::isAiOnly).orElse(false);
        return hide ? StoryCast.hideNames(cards, out.toString()) : out.toString();
    }

    // ----- The NPC registry (docs/games/story/01-npc-registry.md) -----

    /** The people part of the memory, for each reader. The narrator gets the full cards of those here beside the message. */
    private static String peopleSection(List<StoryCast.Card> cards, Reader reader) {
        StringBuilder out = new StringBuilder();
        switch (reader) {
            case KEEPER -> {
                out.append("\n\n## People (cards, by id)");
                for (StoryCast.Card c : cards) out.append("\n").append(StoryCast.keeperLine(c));
            }
            case DIRECTOR -> {
                out.append("\n\n## People (cards, by id; only you see secrets, purposes and unmet names)");
                for (StoryCast.Card c : cards) out.append("\n").append(StoryCast.directorLine(c, cards));
            }
            case CHARACTER -> {
                out.append("\n\n## People they know");
                List<StoryCast.Card> met = cards.stream().filter(StoryCast.Card::met).toList();
                if (met.isEmpty()) out.append("\n(None yet.)");
                for (StoryCast.Card c : met) out.append("\n").append(StoryCast.characterLine(c, cards));
            }
            case NARRATOR -> {
                out.append("\n\n## People met (the full cards of those in the scene come beside the player's message)");
                List<StoryCast.Card> met = cards.stream().filter(StoryCast.Card::met).toList();
                if (met.isEmpty()) out.append("\n(None yet.)");
                for (StoryCast.Card c : met) out.append("\n").append(StoryCast.awayLine(c, cards));
                List<StoryCast.Card> coming = cards.stream().filter(c -> Boolean.TRUE.equals(c.planned) && !c.met()).toList();
                if (!coming.isEmpty()) {
                    out.append("\n\n## People the plot may bring in when it fits (not met yet; their name isn't known until said)");
                    for (StoryCast.Card c : coming) out.append("\n").append(StoryCast.hereCard(c, cards, "the player's character"));
                }
            }
        }
        return out.toString();
    }

    /** Writes cards back as rows, from a snapshot or another story. */
    private void putCards(DtStory story, List<RelationshipSnap> rows) {
        for (RelationshipSnap r : rows) {
            DtStoryCharacter row = new DtStoryCharacter();
            row.setStory(story);
            row.setName(r.name());
            row.setCard(r.line());
            row.setRelationScore(0);
            characters.save(row);
        }
    }

    /** The cards of a story, each with its row id. */
    private List<StoryCast.Card> cardsOf(Long storyId) {
        List<StoryCast.Card> out = new ArrayList<>();
        for (DtStoryCharacter e : characters.findByStoryIdOrderByIdAsc(storyId)) {
            StoryCast.Card c = GameDefs.read(e.getCard(), StoryCast.Card.class);
            if (c == null) continue;
            c.id = e.getId();
            if (c.knows == null) c.knows = new ArrayList<>();
            if (c.bonds == null) c.bonds = new ArrayList<>();
            out.add(c);
        }
        return out;
    }

    /** Saves the cards (new ones get their ids), deletes those merged away, and refreshes the panel's entries. */
    private void saveCards(DtStory story, List<StoryCast.Card> cards, List<StoryCast.Card> gone) {
        mirrorEntries(story, cards);
        Map<Long, DtStoryCharacter> rows = new java.util.HashMap<>();
        for (DtStoryCharacter e : characters.findByStoryIdOrderByIdAsc(story.getId())) rows.put(e.getId(), e);
        for (StoryCast.Card c : gone) {
            if (c.id != null && rows.containsKey(c.id)) characters.delete(rows.remove(c.id));
        }
        characters.flush();
        Set<String> keys = new HashSet<>();
        for (StoryCast.Card c : cards) {
            String base = cut(blank(c.name) ? (blank(c.label) ? "someone" : c.label) : c.name, 90);
            String key = base;
            for (int n = 2; !keys.add(key.toLowerCase(Locale.ROOT)); n++) key = base + " #" + n;
            DtStoryCharacter row = c.id == null ? null : rows.get(c.id);
            if (row == null) {
                row = new DtStoryCharacter();
                row.setStory(story);
                row.setRelationScore(0);
            }
            row.setName(key);
            c.id = null;
            row.setCard(GameDefs.write(c));
            // Most cards have no whereabouts yet (a local play found this: every memory step failed on the null)
            row.setWhereabouts(c.whereabouts == null ? null : cut(c.whereabouts, 250));
            row = characters.save(row);
            c.id = row.getId();
        }
        characters.flush();
    }

    /** Each met person's relationship entry, the player-side view the panel shows and the player can edit. */
    private void mirrorEntries(DtStory story, List<StoryCast.Card> cards) {
        List<DtStoryEntry> rels = entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), RELATIONSHIP);
        for (StoryCast.Card c : cards) {
            if (!c.met() || Boolean.TRUE.equals(c.dismissed)) continue;
            String line = StoryCast.mirrorLine(c, cards);
            if (line.isEmpty()) continue;
            String name = cut(StoryCast.mirrorName(c), 150);
            DtStoryEntry e = rels.stream().filter(x -> c.entryName != null && x.getName().equalsIgnoreCase(c.entryName)).findFirst()
                    .or(() -> rels.stream().filter(x -> x.getName().equalsIgnoreCase(name)).findFirst())
                    .orElse(null);
            if (e == null) {
                e = new DtStoryEntry();
                e.setStory(story);
                e.setKind(RELATIONSHIP);
                e.setStatus("active");
                rels.add(e);
            }
            if (name.equals(e.getName()) && line.equals(e.getBody())) {
                c.entryName = name;
                continue;
            }
            e.setName(name);
            e.setBody(line);
            e.setKnown(line);
            entries.save(e);
            c.entryName = name;
        }
    }

    private static final int SEED_TOKENS = 8000;

    /**
     * Once per story: the world's cast made into cards, then the relationship lines from before cards bound to them or
     * kept as incidental cards. Runs on the memory step's thread, before the memory step, so its first turn has cards.
     */
    private static final int CODEX_LABEL_TOKENS = 4000;
    /** Added entries go after the creator's sections. */
    private static final int ADDED_POSITION = 1000;

    /** The choice the player picked for a story that offers some; one is required then, and none is taken otherwise. */
    static PresetChoice chosenOf(StoryPresetStore.Extras extras, Integer choice) {
        if (extras.choices().isEmpty()) return null;
        if (choice == null || choice < 0 || choice >= extras.choices().size()) throw bad("Choose one first.");
        return extras.choices().get(choice);
    }

    public record GeneratedWorld(String world, String secrets) {
    }

    /**
     * Plain words, nothing of any one story, drawn at random for each generated world: two worlds built from the same seed
     * gave both elders the same hidden trouble (local test, 2026-11-24), so each game gets a few words to push it elsewhere.
     */
    static final List<String> INSPIRATION = List.of("salt", "debt", "lantern", "flood", "twin", "mirror", "orchard", "exile", "ledger",
            "bell", "drought", "silk", "wager", "festival", "ash", "pilgrim", "ferry", "rumour", "bridge", "inheritance", "comet",
            "kiln", "oath", "masquerade", "harvest", "map", "monsoon", "tea", "forgery", "lighthouse", "orphanage", "snow", "copper",
            "chess", "tide", "betrothal", "plague", "music", "cave", "statue", "auction", "letter", "fox", "ink", "boat", "quarry",
            "garden", "drum", "spice", "theatre", "well", "kite", "moth", "frost", "caravan", "dowry", "embroidery", "rival",
            "apprentice", "funeral", "mountain pass", "riddle", "jade", "smuggler", "lotus", "wolf", "wine", "scholar", "fire",
            "island", "loom", "candle", "border", "shrine", "rain", "pearl", "cooking", "tax", "mask", "river", "honey", "bone",
            "scroll", "mist", "horse", "lute", "storm", "bamboo", "hunger", "pottery", "prophecy", "fishing", "ghost story", "game",
            "clock", "feather", "marsh", "crane", "medicine", "lost child", "coin", "poem", "lightning", "ruins", "perfume");

    static List<String> inspiration(java.util.Random random, int count) {
        List<String> all = new ArrayList<>(INSPIRATION);
        java.util.Collections.shuffle(all, random);
        return all.subList(0, Math.min(count, all.size()));
    }

    private static final int WORLD_GEN_TOKENS = 12000;

    /**
     * A game whose world is generated (the player, 2026-11-24, Her Only Disciple: the starting point can stay the same, but
     * the sect, its people and its plots must be new every game). One call writes this game's world from the creator's seed,
     * the player's choice and the preset's brief; the world goes in premise (read after the seed by premiseOf, then split
     * into the codex like any world) and the secrets to the director only. Then the narrator writes the opening.
     */
    private StoryView startGenerated(DtStory saved, Preset preset, StoryPresetStore.Extras extras, PresetChoice chosen) {
        lock(saved.getId());
        usageTracker.start();
        try {
            String user = "# The creator's seed (fixed in every game)\n" + preset.creatorPrompt()
                    + (chosen == null ? "" : "\n\n# What the player chose for this game\n" + chosen.title() + ": " + chosen.text())
                    + "\n\n# The player's character\n" + saved.getAvatarName()
                    + "\n\n# What to build for this game\n" + extras.generate()
                    + "\n\n# This game's inspiration words\n" + String.join(", ", inspiration(ThreadLocalRandom.current(), 6));
            GeneratedWorld w = gemini.json(saved.getAiModel(), "story-world", StoryPrompts.WORLD_GEN, user, WORLD_GEN_SCHEMA,
                    GeneratedWorld.class, WORLD_GEN_TOKENS);
            if (w == null || blank(w.world())) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The world couldn't be made just now. Try New Play again.");
            String gift = chosen == null || blank(chosen.text()) ? "" : extras.choiceHeading() + "\n\n" + chosen.text().trim() + "\n\n";
            saved.setPremise(gift + w.world().trim());
            saved.setWorldSecrets(blank(w.secrets()) ? null : w.secrets().trim());
            tx.executeWithoutResult(status -> stories.save(saved));
            log.info("Story {}: world generated, {} chars, {} chars of secrets", saved.getId(), w.world().length(),
                    w.secrets() == null ? 0 : w.secrets().length());
            String brief = blank(preset.prologue()) ? "" : " " + preset.prologue().trim();
            // Cultivation Life: the opening gets the game's numbers as every reply does (the 1 Dec QA: with none, the System's
            // panel in the opening made up a "Cripple Grade" root for a time variant one)
            Ledger led0 = extrasOf(saved).ledgerOrEmpty();
            if (led0.cultivation() != null) {
                brief += "\n\n" + Cultivation.note(saved.getId(), led0.cultivation(), List.of(), null, saved.getAvatarName(), "(The story begins.)", 1);
                if (led0.system() != null) brief += "\n\n" + Cultivation.systemStatus(led0.cultivation(), null, saved.getAvatarName());
            }
            // An opening sets the whole scene, so it gets twice a reply's room; one the cap still cuts is marked, so the page
            // offers Continue generating as for any reply (story 49, 2026-11-24: cut mid-sentence with no way on)
            GeminiClient.Streamed opening = gemini.stream(saved.getAiModel(), "story", system(saved, null),
                    List.of(new Turn("user", "(Begin the story. Write the opening scene." + brief + ")")),
                    StoryPrompts.replyTokens(saved.getReplyLength()) * 2, delta -> { });
            String scene = opening.text();
            if (blank(scene)) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "The opening couldn't be written just now. Try New Play again.");
            tx.executeWithoutResult(status -> {
                DtStoryMessage first = newMessage(saved, 1, NARRATOR, STORY, scene);
                first.setCutOff(opening.cutOff());
                messages.save(first);
                // No starting goal means the player sets their own (Her Only Disciple, 2026-11-24)
                if (!blank(preset.goal())) saveGoal(saved, preset.goal());
                for (var r : preset.relationships()) saveRelationship(saved, r.name(), r.line());
            });
            keepMemoryLater(saved.getId(), "(The story begins.)", scene, 1, false);
        } catch (RuntimeException e) {
            // A game with no world or no opening is useless, so it goes rather than sitting empty in the list.
            tx.executeWithoutResult(status -> deleteAll(saved.getId()));
            throw e;
        } finally {
            usageTracker.finish(null, null);
            busy.remove(saved.getId());
        }
        return view(saved.getId());
    }

    private static final Map<String, Object> WORLD_GEN_SCHEMA = obj(ordered(
            "world", Map.of("type", "string"), "secrets", Map.of("type", "string")), List.of("world", "secrets"));

    /**
     * The world codex, once a story is under way (docs/games/story/04-world-codex.md): the creator's world split into its
     * sections, each tagged by one small call as core (every scene needs it) or by the words a scene would touch it by. A
     * world of one section stays whole. A failed tagging leaves every section core, which is the whole world as before.
     */
    private void seedCodex(DtStory story) {
        if (codex.existsByStoryId(story.getId())) return;
        List<StoryCodex.Section> sections = StoryCodex.split(premiseOf(story));
        if (sections.size() < 2) return;
        StringBuilder list = new StringBuilder();
        for (StoryCodex.Section s : sections) {
            list.append(s.position()).append(". ").append(s.title()).append(": ")
                    .append(StoryCodex.gist(s.body())).append("\n\n");
        }
        Map<Integer, StoryCodex.Label> labels = new java.util.HashMap<>();
        try {
            StoryCodex.Labels reply = gemini.json(story.getAiModel(), "story-codex", StoryPrompts.CODEX_LABEL, list.toString().trim(),
                    CODEX_LABEL_SCHEMA, StoryCodex.Labels.class, CODEX_LABEL_TOKENS);
            if (reply != null && reply.sections() != null) {
                for (StoryCodex.Label l : reply.sections()) if (l != null && l.index() != null) labels.put(l.index(), l);
            }
        } catch (RuntimeException e) {
            log.warn("Story {}: the world's sections weren't tagged, all kept: {}", story.getId(), e.getMessage());
        }
        tx.executeWithoutResult(st -> stories.findById(story.getId()).ifPresent(s -> {
            if (codex.existsByStoryId(s.getId())) return;
            for (StoryCodex.Section sec : sections) {
                StoryCodex.Label l = labels.get(sec.position());
                DtStoryCodex c = new DtStoryCodex();
                c.setStory(s);
                c.setSeq(0);
                c.setEntry(cut(sec.title(), 150));
                c.setKind("section");
                c.setTags(l == null ? null : StoryRecall.join(l.tags(), 500));
                c.setBody(sec.body());
                c.setCore(l == null || !Boolean.FALSE.equals(l.core()));
                c.setPosition(sec.position());
                c.setSource("world");
                codex.save(c);
            }
        }));
        long core = sections.stream().filter(sec -> labels.get(sec.position()) == null || !Boolean.FALSE.equals(labels.get(sec.position()).core())).count();
        log.info("Story {}: the world split into {} sections, {} always sent", story.getId(), sections.size(), core);
    }

    private List<StoryCodex.Piece> codexPieces(Long storyId) {
        return codex.findByStoryIdOrderByPositionAscIdAsc(storyId).stream()
                .map(c -> new StoryCodex.Piece(c.getEntry(), c.getKind(), StoryRecall.split(c.getTags()), c.getBody(),
                        Boolean.TRUE.equals(c.getCore()), c.getPosition(), c.getSeq())).toList();
    }

    /**
     * The world the narrator gets this turn: the core sections and what the moment touches, or null (the whole world) for a
     * story with no codex yet.
     */
    private String worldFor(DtStory story, String input, List<DtStoryMessage> all) {
        List<StoryCodex.Piece> pieces = codexPieces(story.getId());
        if (pieces.isEmpty()) return null;
        StoryExtras x = extrasOf(story);
        DtStoryMessage lastReply = null;
        for (DtStoryMessage m : all) if (NARRATOR.equals(m.getRole()) && STORY.equals(m.getKind())) lastReply = m;
        List<String> places = x.status() == null || x.status().places() == null ? List.of() : x.status().places();
        StoryCodex.Moment moment = new StoryCodex.Moment(input, lastReply == null ? null : withoutMeanwhile(lastReply.getContent()),
                x.ledgerOrEmpty().role(), places.isEmpty() ? null : places.get(places.size() - 1));
        String world = StoryCodex.select(pieces, moment);
        log.info("Story {}: world sent {} of {} chars", story.getId(), world.length(), premiseOf(story).length());
        return world;
    }

    /** The world entries added so far, by name and a line each, for the memory step and the director to add to, not repeat. */
    private String worldEntriesNote(Long storyId) {
        List<StoryCodex.Piece> added = StoryCodex.merged(codexPieces(storyId)).stream().filter(p -> !"section".equals(p.kind())).toList();
        if (added.isEmpty()) return codex.existsByStoryId(storyId) ? "\n\n# World entries so far\n(none added yet)" : "";
        StringBuilder out = new StringBuilder("\n\n# World entries so far");
        for (StoryCodex.Piece p : added) out.append("\n- ").append(p.entry()).append(" (").append(p.kind()).append("): ")
                .append(cut(p.body().replaceAll("\\s+", " "), 160));
        return out.toString();
    }

    /** Entries the memory step or the director adds to the world, at this turn's seq so a rewind takes them back. */
    private void saveWorld(DtStory story, int seq, List<WorldEntry> added, String source) {
        if (added == null) return;
        int saved = 0;
        for (WorldEntry a : added) {
            if (a == null || blank(a.entry()) || blank(a.text()) || saved >= 4) continue;
            DtStoryCodex c = new DtStoryCodex();
            c.setStory(story);
            c.setSeq(seq);
            c.setEntry(cut(a.entry().trim(), 150));
            c.setKind(blank(a.kind()) ? "lore" : cut(a.kind().trim().toLowerCase(Locale.ROOT), 40));
            c.setTags(StoryRecall.join(a.tags(), 500));
            c.setBody(cut(a.text().trim(), 4000));
            c.setCore(false);
            c.setPosition(ADDED_POSITION);
            c.setSource(source);
            codex.save(c);
            saved++;
        }
        if (saved > 0) log.info("Story {}: {} added {} world entr{} at seq {}", story.getId(), source, saved, saved == 1 ? "y" : "ies", seq);
    }

    private static final int MAX_CAST_TRIES = 3;
    private final Map<Long, Integer> castTries = new ConcurrentHashMap<>();

    private void seedCast(DtStory story, int seq) {
        StoryExtras x = extrasOf(story);
        if (Boolean.TRUE.equals(x.ledgerOrEmpty().castSeeded())) return;
        List<StoryCast.Card> cards = cardsOf(story.getId());
        String asOf = firstPanelDate(messages.findByStoryIdOrderBySeqAsc(story.getId()));
        try {
            String world = premiseOf(story);
            String motives = presetOf(story).map(Preset::motives).orElse(null);
            String user = "# The world\n" + world + (blank(motives) ? "" : "\n\n# How the people behave\n" + motives)
                    + "\n\n# The player's character (leave out)\n" + story.getAvatarName();
            StoryCast.SeedReply seed = gemini.json(story.getAiModel(), "story-cast", StoryPrompts.CAST_SEED, user, SEED_SCHEMA,
                    StoryCast.SeedReply.class, SEED_TOKENS);
            if (seed != null && seed.people() != null) {
                for (StoryCast.SeedPerson p : seed.people()) {
                    if (p == null || blank(p.name()) || p.name().equalsIgnoreCase(story.getAvatarName())) continue;
                    if (StoryCast.find(cards, p.name()) != null) continue;
                    cards.add(StoryCast.fromSeed(p, asOf));
                }
            }
        } catch (RuntimeException e) {
            // Not marked done, so the next turn tries again (story 36, 2026-11-24: Gemini's high demand failed the call and
            // the story was left with no cards for good)
            // At most three tries: in the model comparison (2026-11-24) a model that couldn't finish the call was asked again
            // every turn, nearly half the bill
            int tries = castTries.merge(story.getId(), 1, Integer::sum);
            if (tries < MAX_CAST_TRIES) {
                log.warn("Story {}: cast not read from the world (try {}), trying again next turn: {}", story.getId(), tries, e.getMessage());
                return;
            }
            log.warn("Story {}: cast not read from the world after {} tries, going on without it: {}", story.getId(), tries, e.getMessage());
        }
        for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), RELATIONSHIP)) {
            if (cards.stream().anyMatch(c -> e.getName().equalsIgnoreCase(c.entryName))) continue;
            StoryCast.fromRelationship(cards, e.getName(), e.getBody(), Math.max(0, seq - 2));
        }
        long cast = cards.stream().filter(c -> StoryCast.CAST.equals(c.source)).count();
        log.info("Story {}: {} cards ({} from the world's cast)", story.getId(), cards.size(), cast);
        tx.executeWithoutResult(status -> stories.findById(story.getId()).ifPresent(s -> {
            saveCards(s, cards, List.of());
            StoryExtras now = extrasOf(s);
            s.setExtras(GameDefs.write(new StoryExtras(now.status(), now.contract(), now.contractsDone(), now.board(), now.boardSeq(),
                    now.hiddenArc(), now.arc(), now.arcSeq(), now.ledgerOrEmpty().withCastSeeded())));
            stories.save(s);
        }));
    }

    /**
     * Why the director should run after this turn, or null: someone appeared with no card, the player moved to a new place
     * or day, or the current beat happened. The player picked (2026-11-22) running it when something happens, not on a
     * timer alone.
     */
    static String directorDue(List<StoryCast.Card> cards, MemoryUpdate update, String started, String day) {
        for (StoryCast.Card c : cards) {
            if (Boolean.FALSE.equals(c.reviewed)) return NEW_PERSON + StoryCast.display(c);
        }
        if (update != null && Boolean.TRUE.equals(update.beatHappened())) return "the current beat happened";
        // A new place or day no longer calls it: story 30 was replanned five times in a few days, every plan a chase
        return null;
    }

    static final String NEW_PERSON = "a new person: ";
    static final String NEW_ROLE = "a new role: ";

    /**
     * A real change of place in the world, not the same role filled in: the position before the first comma or semicolon
     * shares less than half its words ("Outer disciple applicant of the Azure Mist Sect" to "Outer disciple of the Azure Mist
     * Sect, Seventh Dormitory" called the director in a local play for nothing; "... disciple" to "Rogue cultivator" should).
     */
    static boolean roleShifted(String was, String now) {
        if (blank(was) || blank(now)) return false;
        Set<String> a = roleWords(was), b = roleWords(now);
        if (a.isEmpty() || b.isEmpty()) return !was.trim().equalsIgnoreCase(now.trim());
        Set<String> both = new HashSet<>(a);
        both.retainAll(b);
        Set<String> all = new HashSet<>(a);
        all.addAll(b);
        return both.size() * 2 < all.size();
    }

    private static Set<String> roleWords(String role) {
        String head = role.split("[;,]")[0].toLowerCase(Locale.ROOT);
        Set<String> out = new HashSet<>();
        for (String w : head.split("[^\\p{L}]+")) if (w.length() >= 4) out.add(w);
        return out;
    }

    /**
     * Whether the director runs now: the first plan, the 6-turn fallback, or something that happened. A new person is
     * placed at once; a new day, place or beat waits until a turn after the last plan, so a run of quick time skips
     * doesn't replan every message.
     */
    static boolean directorRunsNow(ArcPlan arc, Integer arcSeq, int seq, String due) {
        if (arc == null) return seq >= ARC_FIRST_SEQ;
        int since = seq - (arcSeq == null ? 0 : arcSeq);
        if (since >= ARC_EVERY_SEQ) return true;
        if (due == null) return false;
        return due.startsWith(NEW_PERSON) || due.startsWith(NEW_ROLE) || due.startsWith(NEW_DEAL) || due.startsWith(NEW_LOOSE)
                || due.startsWith(DEAL_SHAKEN)
                ? since >= 2 : since >= 8;
    }

    /** People seen in the last this many messages count as "around" the hero. */
    private static final int AROUND_SEQ = 40;

    /**
     * For the director: the hero has passed everyone around him, so the plot pulls him outward to the next region the
     * world names. The player picked this (2026-11-22) for the daily spin's fast growth.
     */
    static String outgrownNote(String avatar, String rank, List<StoryCast.Card> cards, int seq) {
        Integer hero = StorySpin.position(rank);
        if (hero == null) return null;
        StoryCast.Card strongest = null;
        Integer best = null;
        for (StoryCast.Card c : cards) {
            if (!c.met() || c.dead() || c.lastSeq == null || c.lastSeq < seq - AROUND_SEQ) continue;
            Integer p = StorySpin.position(c.level);
            if (p != null && (best == null || p > best)) {
                best = p;
                strongest = c;
            }
        }
        // Level with the strongest counts too: story 30 reached early Golden Core beside the sect's elders and was still
        // planned a sect civil war (the player, 2026-11-23: the sect is just the starting point)
        if (strongest == null || hero < best) return null;
        return avatar + " is now at " + rank.trim() + ", level with or past everyone around him (the strongest he has met lately: "
                + StoryCast.display(strongest) + ", " + strongest.level + "). Plan the next beats to pull him outward to the "
                + "next region the world names, by giving him a reason to go: an invitation, a teacher, a treasure or ruin "
                + "that calls, a rival who went ahead. Never by hunting or cornering him, and never hold him back to keep him here.";
    }

    /** The current beat's event for the memory step, names of people not met yet hidden, or null. */
    private String currentPlotEvent(DtStory story) {
        StoryExtras x = extrasOf(story);
        ArcPlan arc = x.arc();
        if (!x.hiddenArc() || arc == null || arc.ended()) return null;
        int at = Math.max(1, Math.min(arc.currentBeat() == null ? 1 : arc.currentBeat(), arc.beats().size()));
        ArcBeat beat = arc.beats().get(at - 1);
        return redactNames(beat.whatHappens(), arc.notYetMet());
    }

    /** Each side's level and arts for the people here, and what the gap means, beside every message (not only a fight's). */
    private String powerHereNote(DtStory story, List<DtStoryMessage> all, String input, StatusFields s) {
        if (s == null || blank(s.rank())) return null;
        List<StoryCast.Card> cards = cardsOf(story.getId());
        if (cards.isEmpty()) return null;
        int lastReply = all.stream().filter(m -> NARRATOR.equals(m.getRole())).mapToInt(DtStoryMessage::getSeq).max().orElse(0);
        return StoryCast.powerHere(story.getAvatarName(), s.rank(), s.arts(), StoryCast.present(cards, lastReply, input), cards,
                StoryCast.concealment(s.items()));
    }

    /** The full cards of the people in this scene, beside the player's message, as game mode's "People in this scene". */
    /**
     * The retriever's pick from the archive for this turn (docs/games/story/03-archive.md): plain code, no AI call. Records
     * from the messages the narrator already sees in full are left out.
     */
    private String recallNote(DtStory story, List<DtStoryMessage> all, String input, Ledger ledger, String today) {
        return recallSection(story, all, input, ledger, today, HISTORY_MESSAGES, null);
    }

    /** The retriever's pick, leaving out the last `seen` messages the reader already has in full; header null for the narrator's. */
    private String recallSection(DtStory story, List<DtStoryMessage> all, String input, Ledger ledger, String today, int seen,
                                 String header) {
        List<DtStoryArchive> stored = archive.findByStoryIdOrderBySeqAscIdAsc(story.getId()).stream().filter(a -> a.getRetractedSeq() == null).toList();
        if (stored.isEmpty()) return null;
        List<StoryRecall.Row> rows = stored.stream().map(a -> new StoryRecall.Row(a.getSeq(), a.getStoryDate(), a.getDayNumber(),
                a.getSummary(), StoryRecall.split(a.getPeople()), StoryRecall.split(a.getPlaces()), StoryRecall.split(a.getThings()),
                StoryRecall.split(a.getWords()), a.getKind(), a.getImportance() == null ? 1 : a.getImportance())).toList();
        List<StoryCast.Card> cards = cardsOf(story.getId());
        DtStoryMessage lastReply = null;
        for (DtStoryMessage m : all) if (NARRATOR.equals(m.getRole())) lastReply = m;
        List<String> present = new ArrayList<>();
        for (StoryCast.Card c : StoryCast.present(cards, lastReply == null ? 0 : lastReply.getSeq(), input)) {
            if (!blank(c.name)) present.add(c.name);
            if (!blank(c.label)) present.add(c.label);
        }
        List<String> dealPeople = openDeals(ledger).stream().map(Deal::by).filter(b -> !blank(b)).toList();
        int lastSeq = all.isEmpty() ? 0 : all.get(all.size() - 1).getSeq();
        StoryRecall.Moment moment = new StoryRecall.Moment(input, lastReply == null ? null : withoutMeanwhile(lastReply.getContent()),
                present, dealPeople, dayNumber(today), header != null);
        List<StoryRecall.Scored> picked = StoryRecall.recall(rows, moment, lastSeq - seen + 1);
        if (picked.isEmpty()) return null;
        log.info("Story {}: recalled {} of {}{}: {}", story.getId(), picked.size(), rows.size(), header == null ? "" : " for the inner mind",
                StoryRecall.explain(picked));
        String section = StoryRecall.section(story.getAvatarName(), picked, header);
        return story.isAiOnly() ? section : StoryCast.hideNames(cards, section);
    }

    private static final int MAX_LOST = 12;

    /** An item as listed, without its notes in brackets ("ring (worn)"). */
    private static String itemName(String item) {
        return item == null ? "" : item.replaceAll("\\(.*?\\)", " ").trim();
    }

    /** The item of a lost line ("whetstone — Day 10: ..."). */
    private static String lostItem(String line) {
        int at = line.indexOf(" — ");
        return at < 0 ? line.trim() : line.substring(0, at).trim();
    }

    /** One item written two ways ("whetstone", "cheap whetstone"). */
    static boolean sameItem(String a, String b) {
        String x = itemName(a), y = itemName(b);
        return !x.isEmpty() && !y.isEmpty() && (StoryRecall.named(x, y) || StoryRecall.named(y, x));
    }

    /**
     * Items the turn dropped from the list join the lost list, with how from the turn's archive record that names them;
     * items held again leave it (the player, 2026-11-23: a whetstone stolen on Day 10 was given away on Day 17).
     */
    static Ledger withLostItems(Ledger ledger, List<String> before, List<String> after, String date, List<ArchiveRecord> records) {
        List<String> was = ledger.lost() == null ? List.of() : ledger.lost();
        List<String> now = after == null ? List.of() : after;
        List<String> out = new ArrayList<>();
        for (String l : was) if (now.stream().noneMatch(i -> sameItem(i, lostItem(l)))) out.add(l);
        if (before != null) {
            for (String b : before) {
                String item = itemName(b);
                if (item.isEmpty() || now.stream().anyMatch(i -> sameItem(i, item))) continue;
                String how = null;
                if (records != null) {
                    for (ArchiveRecord r : records) {
                        if (r == null || blank(r.summary())) continue;
                        boolean names = r.things() != null && r.things().stream().anyMatch(t -> sameItem(t, item))
                                || StoryRecall.named(r.summary(), item);
                        if (names) {
                            how = r.summary().trim();
                            break;
                        }
                    }
                }
                String when = date == null ? "" : date.replaceAll(",\\s*Year \\d+\\s*$", "") + ": ";
                out.removeIf(l -> sameItem(lostItem(l), item));
                out.add(cut(item + " — " + when + (how == null ? "it left their things" : how), 300));
            }
        }
        while (out.size() > MAX_LOST) out.remove(0);
        return out.equals(was) ? ledger : ledger.withLost(out);
    }

    /**
     * For the narrator, right beside the player's message: an item the message uses that the character had and lost, with
     * how, and what to do. The rule alone ("they can't use items they don't have") didn't stop Flash-Lite in story 66.
     */
    static String lostNote(Ledger ledger, List<String> items, String input, String avatar) {
        if (ledger == null || ledger.lost() == null || ledger.lost().isEmpty() || blank(input)) return null;
        List<String> held = items == null ? List.of() : items;
        List<String> parts = new ArrayList<>();
        for (String l : ledger.lost()) {
            String item = lostItem(l);
            if (!StoryRecall.named(input, item) || held.stream().anyMatch(i -> sameItem(i, item))) continue;
            int at = l.indexOf(" — ");
            String how = at < 0 ? "" : " (" + l.substring(at + 3).trim() + ")";
            parts.add(avatar + " no longer has the " + item + how + ". " + avatar + " reaches for it and remembers it is gone; play "
                    + "that moment, and the " + item + " does not appear.");
        }
        return parts.isEmpty() ? null : String.join(" ", parts);
    }

    private static final int MAX_RECORDS_A_TURN = 3;

    /** The memory step's records for the archive, at most three a turn, each with the story's date. */
    private void saveRecords(DtStory story, int seq, String date, List<ArchiveRecord> records) {
        if (records == null) return;
        int saved = 0;
        for (ArchiveRecord r : records) {
            if (r == null || blank(r.summary()) || saved >= MAX_RECORDS_A_TURN) continue;
            DtStoryArchive a = new DtStoryArchive();
            a.setStory(story);
            a.setSeq(seq);
            a.setStoryDate(date);
            a.setDayNumber(dayNumber(date));
            a.setSummary(cut(r.summary().trim(), 600));
            a.setPeople(StoryRecall.join(r.people(), 500));
            a.setPlaces(StoryRecall.join(r.places(), 300));
            a.setThings(StoryRecall.join(r.things(), 300));
            a.setWords(StoryRecall.join(r.words(), 300));
            a.setKind(blank(r.kind()) ? null : cut(r.kind().trim(), 60));
            a.setImportance(r.importance() == null ? 1 : Math.max(1, Math.min(5, r.importance())));
            archive.save(a);
            saved++;
        }
        if (saved > 0) log.info("Story {}: archived {} record(s) at seq {}", story.getId(), saved, seq);
    }

    private String peopleHereNote(DtStory story, List<DtStoryMessage> all, String input) {
        List<StoryCast.Card> cards = cardsOf(story.getId());
        if (cards.isEmpty()) return null;
        int lastReply = all.stream().filter(m -> NARRATOR.equals(m.getRole())).mapToInt(DtStoryMessage::getSeq).max().orElse(0);
        List<StoryCast.Card> here = StoryCast.present(cards, lastReply, input);
        if (here.isEmpty()) return null;
        StringBuilder out = new StringBuilder("People here, as their cards give them:");
        for (StoryCast.Card c : here) out.append("\n").append(StoryCast.hereCard(c, cards, story.getAvatarName(), !story.isAiOnly()));
        return out.toString();
    }

    /** The last 20 messages, the player's prefixed with their character's name, as ooc.ai sends them. */
    private static final Pattern SPIN_LINE = Pattern.compile("(?m)^[ \\t]*Daily spin:.*(\\r?\\n)?");

    /**
     * An old reply's spin count is stale by the next turn, and the narrator copied it: story 30 (2026-11-23) showed
     * "none ready" for four replies after a breakthrough had saved one. Old replies reach the narrator without it.
     */
    static String stalePanelLines(String reply) {
        return reply == null ? null : SPIN_LINE.matcher(reply).replaceAll("");
    }

    private List<Turn> history(DtStory story, List<DtStoryMessage> all) {
        return history(story, all, false);
    }

    /**
     * The story so far for the narrator. Out-of-story messages (/askai, /stat) are left out unless asked for, so they never
     * change the story (the player, 2026-11-23: they are "a category out of the story response").
     */
    private List<Turn> history(DtStory story, List<DtStoryMessage> all, boolean withOutOfStory) {
        List<Turn> out = new ArrayList<>();
        int chars = 0;
        String[] pov = povTrack(all, story.getAvatarName());
        for (int i = all.size() - 1; i >= 0 && out.size() < HISTORY_MESSAGES; i--) {
            DtStoryMessage m = all.get(i);
            if (!withOutOfStory && OOC.equals(m.getKind())) continue;
            String text = PLAYER.equals(m.getRole()) ? playerLine(story.getAvatarName(), pov[i], m.getContent()) : stalePanelLines(m.getContent());
            chars += text.length();
            if (chars > HISTORY_CHARS && !out.isEmpty()) break;
            out.add(0, new Turn(PLAYER.equals(m.getRole()) ? "user" : "model", text));
        }
        return out;
    }

    /** Gemini wants the conversation to start with the user and alternate, so same-role neighbours are joined. */
    private static List<Turn> merge(List<Turn> turns) {
        List<Turn> out = new ArrayList<>();
        if (!turns.isEmpty() && !"user".equals(turns.get(0).role())) out.add(new Turn("user", "(The story begins.)"));
        for (Turn t : turns) {
            if (!out.isEmpty() && out.get(out.size() - 1).role().equals(t.role())) {
                Turn prev = out.remove(out.size() - 1);
                out.add(new Turn(t.role(), prev.text() + "\n\n" + t.text()));
            } else {
                out.add(t);
            }
        }
        return out;
    }

    /** Three replies the player might send next. A failure here never fails the turn. */
    private List<String> suggest(DtStory story, String scene) {
        try {
            // The avatar's details, as on ooc.ai, so the suggestions sound like the player's character.
            // What they carry: the memory's "Next Steps" records their items, money and injuries; the scene shows anything newer.
            String nextSteps = memories.findByStoryIdOrderBySeqAscIdAsc(story.getId()).stream()
                    .filter(m -> TEMP.equals(m.getKind()) && "Next Steps".equalsIgnoreCase(m.getTitle()))
                    .map(DtStoryMemory::getEntry).reduce((a, b) -> b).orElse(null);
            // The status card is the surest record of what they carry; the scene shows anything newer.
            StatusFields status = stories.findById(story.getId()).map(this::extrasOf).map(StoryExtras::status).orElse(null);
            String carry = status == null || status.items() == null ? null
                    : (status.items().isEmpty() ? "nothing but their clothes" : String.join("; ", status.items()));
            String who = "## The player's character\nName: " + story.getAvatarName()
                    + (blank(story.getAvatarProfile()) ? "" : "\nDetails: " + story.getAvatarProfile())
                    + (carry != null ? "\nWhat they carry: " + carry + ", plus anything the latest scene shows them picking up."
                    : "\nWhat they carry: only what the latest scene or the situation below shows them holding or owning; "
                    + "otherwise nothing but their clothes.")
                    + (nextSteps == null ? "" : "\nSituation: " + nextSteps);
            Suggestions s = gemini.json(story.getAiModel(), "story-suggest", StoryPrompts.SUGGESTER, who + "\n\n## The latest scene\n" + scene, SUGGESTIONS_SCHEMA,
                    Suggestions.class, SUGGEST_TOKENS);
            if (s == null || s.suggestions() == null) return List.of();
            return s.suggestions().stream().filter(x -> !blank(x)).map(String::trim).limit(3).toList();
        } catch (RuntimeException e) {
            log.warn("Suggestions skipped: {}", e.getMessage());
            return List.of();
        }
    }

    // ----- The memory keeper, run after the reply -----

    /**
     * Runs the memory keeper after the reply. withSuggestions: the same request also writes the reply's suggestions, which
     * suggestFor waits for and which are saved on the reply at seq.
     */
    private void keepMemoryLater(Long storyId, String input, String scene, int seq, boolean withSuggestions) {
        CompletableFuture<List<String>> suggested = withSuggestions ? new CompletableFuture<>() : null;
        if (suggested != null) pendingSuggestions.put(storyId, suggested);
        CompletableFuture<Void> previous = keeping.getOrDefault(storyId, CompletableFuture.completedFuture(null));
        CompletableFuture<Void> next = previous.handle((v, e) -> null).thenRunAsync(() -> {
            usageTracker.start();
            List<String> written = List.of();
            try {
                stories.findById(storyId).ifPresent(this::seedCodex);
                stories.findById(storyId).ifPresent(st -> seedCast(st, seq));
                written = keepMemory(storyId, input, scene, seq, withSuggestions);
                if (suggested != null) suggested.complete(written);
                rollUp(storyId);
                planArc(storyId, seq);
            } catch (RuntimeException e) {
                log.warn("Story {}: memory not updated: {}", storyId, e.getMessage(), e);
            } finally {
                usageTracker.finish(null, null);
                if (suggested != null) suggested.complete(written);
            }
        }, keeper);
        keeping.put(storyId, next);
        // How anyone new in the scene looks, saved for their pictures. Off the memory's chain, so a turn never waits on it.
        next.thenRunAsync(() -> {
            usageTracker.start();
            try {
                lookKeeper.recordLooks(storyId, scene);
            } catch (RuntimeException | Error e) {
                log.warn("Story {}: looks not recorded: {}", storyId, e.toString());
            } finally {
                usageTracker.finish(null, null);
            }
        });
    }

    /** Waits for the memory keeper so a turn, edit or retry reads the memory it wrote. */
    private void awaitMemory(Long storyId) {
        CompletableFuture<Void> pending = keeping.get(storyId);
        if (pending == null) return;
        try {
            pending.get(90, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Story {}: gave up waiting for the memory keeper: {}", storyId, e.getMessage());
        }
        keeping.remove(storyId, pending);
        // The turn loaded the story before waiting, and the request keeps that copy: read what the memory just wrote.
        // Story 30 (2026-11-23): a /system right after a slow breakthrough showed the spin count from before its bonus.
        if (em != null) {
            try {
                tx.executeWithoutResult(status -> {
                    DtStory s = em.find(DtStory.class, storyId);
                    if (s != null) em.refresh(s);
                });
            } catch (RuntimeException e) {
                log.warn("Story {}: could not reread the story after the memory: {}", storyId, e.getMessage());
            }
        }
    }

    /**
     * The exchanges after the current Temporary batch and before the newest one. A batch is written at most every few turns,
     * so without these the turns in between would never reach the memory.
     */
    private String sinceLastBatch(DtStory story, int seq) {
        int lastBatchSeq = memories.findByStoryIdOrderBySeqAscIdAsc(story.getId()).stream()
                .filter(m -> TEMP.equals(m.getKind())).mapToInt(DtStoryMemory::getSeq).max().orElse(0);
        List<String> lines = new ArrayList<>();
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(story.getId());
        String[] pov = povTrack(all, story.getAvatarName());
        for (int i = 0; i < all.size(); i++) {
            DtStoryMessage m = all.get(i);
            if (m.getSeq() <= lastBatchSeq || m.getSeq() >= seq - 1 || OOC.equals(m.getKind())) continue;
            lines.add(PLAYER.equals(m.getRole()) ? playerLine(story.getAvatarName(), pov[i], m.getContent())
                    : (pov[i] == null ? "Narrator:\n" : "Narrator (from " + pov[i] + "'s point of view):\n") + withoutMeanwhile(m.getContent()));
        }
        if (lines.isEmpty()) return "";
        List<String> recent = lines.subList(Math.max(0, lines.size() - KEEPER_EARLIER_MESSAGES), lines.size());
        boolean watched = recent.stream().anyMatch(l -> l.startsWith("Narrator (from "));
        return "\n\n# Earlier exchanges since the current Temporary memories (not in the memory yet)\n" + String.join("\n\n", recent)
                + (watched ? "\n" + povMemoriesNote(story.getAvatarName()) : "");
    }

    /** An AI-only story's close people who may do something off-screen, for the memory step (2026-11-27); else empty. */
    private String awayForKeeper(DtStory story, int seq) {
        if (!story.isAiOnly() || characters.findByStoryIdOrderByIdAsc(story.getId()).isEmpty()) return "";
        String list = StoryCast.awayList(cardsOf(story.getId()), seq);
        return list == null ? "" : "\n\n# Close people away from the scene" + list;
    }

    /**
     * Cultivation Life (phase 3): on his /leave, what was said in his space this stay, so the memory step saves it to the
     * cards (feelings, promises, what each person now knows, only from their own thread). Null otherwise.
     */
    private String chatForKeeper(Long storyId, String input) {
        if (!"leave".equals(commandOf(input))) return "";
        String said = CultivationChat.transcript(chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(storyId), cardsOf(storyId), 40);
        if (said == null) return "";
        return "\n\n# Talk inside his space this stay, before the newest exchange (record it like a scene: feelings, promises, "
                + "what each person learned; each person knows only what was said in front of them; money and things handed over "
                + "in it, and fights fought in it, are already counted by the game: never report them again)\n" + said;
    }

    /** Updates the memory from the newest exchange. Returns the suggestions it wrote (withSuggestions), else an empty list. */
    private List<String> keepMemory(Long storyId, String input, String scene, int seq, boolean withSuggestions) {
        DtStory story = stories.findById(storyId).orElse(null);
        if (story == null) return List.of();
        String who = !withSuggestions ? "" : (blank(story.getAvatarProfile()) ? "" : "\nDetails: " + story.getAvatarProfile());
        String earlier = sinceLastBatch(story, seq);
        // Without the MEANWHILE scene, which only the reader saw: a local play (2026-11-23) had the memory step record a
        // secret formation shown there as something the player knew
        // While the story follows someone else (/changepov), what only they saw, thought or hid isn't the player's character's
        String pov = povBefore(messages.findByStoryIdOrderBySeqAsc(storyId), seq, null, story.getAvatarName());
        String newest = playerLine(story.getAvatarName(), pov, input) + "\n\nNarrator:\n" + withoutMeanwhile(scene)
                + (pov == null ? "" : "\n\n" + povKeeperNote(pov, story.getAvatarName()) + "\n" + povMemoriesNote(story.getAvatarName()));
        boolean hasCards = !characters.findByStoryIdOrderByIdAsc(storyId).isEmpty();
        String event = currentPlotEvent(story);
        // The date, so what someone learns says when ("he told her at the cistern, Day 25", not "Day 2")
        String today = later(lastPanelDate(messages.findByStoryIdOrderBySeqAsc(storyId)), extrasOf(story).ledgerOrEmpty().today());
        String user = memoryBlock(storyId, Reader.KEEPER) + "\n\n# The player's character\n" + story.getAvatarName() + who
                + (today == null ? "" : "\n\n# Today\n" + today)
                + "\n\n# Their role now\n" + (blank(extrasOf(story).ledgerOrEmpty().role()) ? "none recorded yet" : extrasOf(story).ledgerOrEmpty().role())
                + roleAge(extrasOf(story).ledgerOrEmpty())
                + homeNames(extrasOf(story).ledgerOrEmpty())
                + (event == null ? "" : "\n\n# Current plot event\n" + event)
                + (dealsForKeeper(extrasOf(story).ledgerOrEmpty()) == null ? "" : "\n\n# Deals in force\n" + dealsForKeeper(extrasOf(story).ledgerOrEmpty()))
                + (looseList(extrasOf(story).ledgerOrEmpty()) == null ? "" : "\n\n# Unexplained so far\n" + looseList(extrasOf(story).ledgerOrEmpty()))
                + worldEntriesNote(storyId)
                + keeperCorrections(story, seq) + awayForKeeper(story, seq)
                + (story.isAiOnly() ? StoryChapters.forKeeper(extrasOf(story).ledgerOrEmpty().chaptersOrEmpty()) : "")
                + (extrasOf(story).ledgerOrEmpty().cultivation() == null ? ""
                        : Cultivation.forKeeper(extrasOf(story).ledgerOrEmpty().cultivation(), story.getAvatarName()))
                + (extrasOf(story).ledgerOrEmpty().world() == null ? ""
                        : CultivationWorld.forKeeper(CultivationWorld.syncCards(extrasOf(story).ledgerOrEmpty().world(), cardsOf(storyId))))
                + earlier + chatForKeeper(storyId, input) + "\n\n# Newest exchange\n" + newest;
        boolean cultivates = extrasOf(story).ledgerOrEmpty().cultivation() != null;
        // Cultivation Life v2: the numbers alone, and the changes in the blocks' words beside them (the build plan of 1 Dec)
        boolean v2 = cultivates && extrasOf(story).ledgerOrEmpty().world() != null;
        String aiOnlyRules = story.isAiOnly() ? StoryPrompts.KEEPER_AI_ONLY + StoryPrompts.KEEPER_CHAPTERS
                + (v2 ? StoryPrompts.KEEPER_CULTIVATION_V2 + com.cerouno.mythrift.games.ng.world.ChangeForm.INSTRUCTION
                : cultivates ? StoryPrompts.KEEPER_CULTIVATION : "") : "";
        String keeperPrompt = StoryPrompts.memoryKeeper(story.isAiOnly()) + (hasCards ? StoryPrompts.keeperPeople(story.isAiOnly()) : "") + aiOnlyRules;
        // An AI-only story's own memory rules for the suggestions path too: KEEPER_WITH_SUGGESTIONS carries the System
        // stories' examples (Qi Points, missions) that Her Only Disciple must never see
        String suggestPrompt = story.isAiOnly()
                ? StoryPrompts.memoryKeeper(true) + StoryPrompts.SUGGESTIONS_PART + aiOnlyRules
                : StoryPrompts.KEEPER_WITH_SUGGESTIONS + aiOnlyRules;
        MemoryUpdate update = withSuggestions
                ? keeperTwice(story, "story-keeper", suggestPrompt, user,
                        v2 ? MEMORY_WITH_SUGGESTIONS_SCHEMA_V2 : cultivates ? MEMORY_WITH_SUGGESTIONS_SCHEMA_CULT : story.isAiOnly() ? MEMORY_WITH_SUGGESTIONS_SCHEMA_AI : MEMORY_WITH_SUGGESTIONS_SCHEMA,
                        KEEPER_TOKENS + SUGGEST_TOKENS + (cultivates ? CULT_TOKENS : 0))
                : keeperTwice(story, "story-memory", keeperPrompt, user,
                        v2 ? MEMORY_SCHEMA_V2 : cultivates ? MEMORY_SCHEMA_CULT : story.isAiOnly() ? MEMORY_SCHEMA_AI : MEMORY_SCHEMA, KEEPER_TOKENS + (cultivates ? CULT_TOKENS : 0));
        if (update == null) return List.of();
        // v2: the two reads compared, and what only one names (or his role names) asked of the reply (build plan, steps 5-6)
        List<com.cerouno.mythrift.games.ng.world.Change> v2Changes = v2 ? v2Read(story, update, scene, input, seq) : null;
        // Cultivation Life: each person's place in the world, for their wealth (the player, 2 Dec)
        Map<Long, String> judgedTiers = cultivates ? judgeTiers(story) : Map.of();
        Opening[] taken = {null};
        com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterArc[] finishedChapter = {null};
        // Cultivation Life: milestones this turn brought, named once it is saved (phase 4)
        @SuppressWarnings("unchecked")
        List<String>[] namesDue = new List[]{List.of()};
        List<String> suggested = update.suggestions() == null ? List.of()
                : update.suggestions().stream().filter(x -> !blank(x)).map(String::trim).limit(3).toList();
        // His /leave: what the stay's chat already counted, read before the talk is kept (the 1 Dec QA)
        List<DtStoryChat> leaveStay = "leave".equals(commandOf(input)) ? chats.findByStoryIdAndKeptSeqIsNullOrderByIdAsc(storyId) : List.of();
        tx.executeWithoutResult(status -> {
            // Cultivation Life: his /leave saved what was said inside; a rewind of this turn unsaves it
            if ("leave".equals(commandOf(input))) chats.keepAll(storyId, seq);
            if (!suggested.isEmpty()) {
                messages.findByStoryIdOrderBySeqAsc(storyId).stream()
                        .filter(m -> m.getSeq() == seq && NARRATOR.equals(m.getRole()))
                        .findFirst().ifPresent(m -> {
                            m.setSuggestions(GameDefs.write(suggested));
                            messages.save(m);
                        });
            }
            DtStory current = stories.findById(storyId).orElse(null);
            if (current == null) return;
            List<TitledMemory> batch = update.newTemporary() == null ? List.of()
                    : update.newTemporary().stream().filter(t -> t != null && !blank(t.summary())).toList();
            // As on ooc.ai, a new batch only every few turns: at most one per 3 turns, unless time was skipped.
            int lastBatchSeq = memories.findByStoryIdOrderBySeqAscIdAsc(storyId).stream()
                    .filter(m -> TEMP.equals(m.getKind())).mapToInt(DtStoryMemory::getSeq).max().orElse(Integer.MIN_VALUE / 2);
            boolean timeSkipped = "timeskip".equals(commandOf(input)) || "skip".equals(commandOf(input));
            if (!batch.isEmpty() && (timeSkipped || seq - lastBatchSeq >= BATCH_MIN_GAP_SEQ)) {
                // The old batch moves into Long-term word for word; its "Next Steps" is out of date, so it is replaced, not kept.
                // If the new batch forgot its own "Next Steps", the old one stays: it holds the money, items and injuries.
                boolean newNextSteps = batch.stream().anyMatch(t -> t.title() != null && "Next Steps".equalsIgnoreCase(t.title().trim()));
                for (DtStoryMemory old : memories.findByStoryIdOrderBySeqAscIdAsc(storyId)) {
                    if (!TEMP.equals(old.getKind())) continue;
                    if ("Next Steps".equalsIgnoreCase(old.getTitle())) {
                        if (!newNextSteps) {
                            log.info("Story {}: the new memory batch has no Next Steps, keeping the previous one", storyId);
                            continue;
                        }
                        // Hidden rather than deleted, so rewriting this turn can bring it back.
                        old.setKind(REPLACED);
                        memories.save(old);
                        continue;
                    }
                    old.setKind(LONG);
                    memories.save(old);
                }
                for (TitledMemory t : batch) {
                    DtStoryMemory m = new DtStoryMemory();
                    m.setStory(current);
                    m.setSeq(seq);
                    m.setKind(TEMP);
                    m.setTitle(blank(t.title()) ? null : cut(t.title().trim(), 150));
                    m.setEntry(t.summary().trim());
                    memories.save(m);
                }
            }
            List<StoryCast.Card> cards = cardsOf(storyId);
            if (update.relationships() != null && cards.isEmpty()) {
                for (RelationshipUpdate r : update.relationships()) {
                    if (r == null || blank(r.name()) || blank(r.line())) continue;
                    if (!blank(r.formerly())) renameRelationship(current, r.formerly().trim(), cut(r.name().trim(), 150));
                    saveRelationship(current, cut(r.name().trim(), 150), r.line().trim());
                }
            }
            if (update.threads() != null) {
                for (ThreadUpdate t : update.threads()) {
                    if (t == null || blank(t.name())) continue;
                    if (Boolean.TRUE.equals(t.resolved())) {
                        resolveThread(current, t.name().trim());
                    } else if (!blank(t.line())) {
                        saveThread(current, cut(t.name().trim(), 150), t.line().trim());
                    }
                }
            }
            if (!blank(update.goal())) saveGoal(current, update.goal().trim());
            // The status card, and a finished contract leaves the active slot and counts towards the total.
            StoryExtras x = extrasOf(current);
            // AI-only: the sheet is what the AI wrote by the world's rules; none of the code counts or guards below
            boolean ai = current.isAiOnly();
            StatusFields card = update.status() != null ? cleanStatus(update.status()) : x.status();
            // A keeper that left the arts out hasn't lost them
            if (card != null && card.arts() == null && x.status() != null) card = card.withArts(x.status().arts());
            // What was learned stays learned: a local play (2026-11-23) left the sect, the reply said "you leave the Breathing
            // Art behind", and the method was dropped, halving every rate
            if (!ai && card != null && x.status() != null) card = card.withArts(keepArts(x.status().arts(), card.arts()));
            // Places are never forgotten: anything the keeper left out stays on the list
            if (card != null && x.status() != null) card = card.withPlaces(keepPlaces(x.status().places(), card.places()));
            String powerBefore = x.status() == null ? null : x.status().power();
            if (!ai) card = withPanelBreakthrough(storyId, card, scene, input, powerBefore);
            Ledger ledger = x.ledgerOrEmpty();
            String knownBefore = x.ledgerOrEmpty().today();
            String day = panelDate(scene);
            // A reply can move days on without writing the date line: story 30's "I spent 7 days" went from Day 6 to
            // Day 12 with no date shown, and the code stayed on Day 6 (no spins, no study days). The memory step's date
            // is taken when it is later.
            // Cultivation Life: stepping out of his space takes a moment, so the memory step can't move the date then (30 Nov test)
            String told = update.today() == null || "leave".equals(commandOf(input)) ? null : panelDate("Date: " + update.today());
            if (told != null && (day == null || dayNumber(told) > dayNumber(day))) {
                Integer tNum = dayNumber(told), before = dayNumber(later(lastPanelDate(messages.findByStoryIdOrderBySeqAsc(storyId)), knownBefore));
                if (before == null || tNum >= before) {
                    if (day == null || !day.equals(told)) log.info("Story {}: the date moved to {} (the reply showed {})", storyId, told, day);
                    day = told;
                }
            }
            // A reply without a panel (the shop shown alone) is still on the last panel's day
            String listedOn = day != null ? day : later(lastPanelDate(messages.findByStoryIdOrderBySeqAsc(storyId)), knownBefore);
            List<PowerChange> changes = withoutPenaltyGains(storyId, newestOnly(storyId, update.powerChanges(), newest, earlier));
            String started = later(lastPanelDate(messages.findByStoryIdOrderBySeqAsc(storyId).stream().filter(m -> m.getSeq() < seq).toList()), knownBefore);
            String trainingDay = trainingDay(started, day, input);
            if (!ai) {
                changes = trainingOncePerDay(storyId, changes, ledger.trainedOn(), started, trainingDay, powerBefore);
                if (trainingDay != null && changes.stream().anyMatch(c -> isTraining(c, powerBefore))) ledger = ledger.withTrainedOn(trainingDay);
                card = withinMethodReach(storyId, x.status(), card, premiseOf(current));
                card = oncePerDay(storyId, x.status(), card, ledger.roseOn(), listedOn);
            }
            boolean rose = x.status() != null && card != null && rankRose(x.status().rank(), card.rank());
            // The shop stocks what suits the current stage, so a breakthrough restocks it (story 26 reached the 3rd layer,
            // where its method stops, and was still offered the 1st layer's list with a manual that only reached the 2nd)
            if (rose) ledger = ledger.withShop(null, null).withRose(card.rank(), listedOn);
            // A daily-spin world: one spin for each new day the story reached and one for a breakthrough, saved with no cap
            if (!ai && StorySpin.spinWorld(premiseOf(current))) {
                // A first spin taken before any date was shown already counted that day
                String lastSpinDay = ledger.spinDay() == null && ledger.spins() != null ? listedOn : ledger.spinDay();
                int spins = StorySpin.accrue(ledger.spinsSaved(), lastSpinDay, listedOn, rose);
                if (spins != ledger.spinsSaved()) log.info("Story {}: spins saved {} -> {}", storyId, ledger.spinsSaved(), spins);
                // A reply that wrote another total is corrected to the count, so the story stays true when read back
                String fixed = spinTotalFixed(scene, spins);
                if (fixed != null) {
                    int total = spins;
                    messages.findByStoryIdOrderBySeqAsc(storyId).stream().filter(m -> m.getSeq() == seq && NARRATOR.equals(m.getRole()))
                            .findFirst().ifPresent(m -> {
                                String corrected = spinTotalFixed(m.getContent(), total);
                                if (corrected != null) {
                                    log.info("Story {}: the reply's spin total corrected to {}", storyId, total);
                                    m.setContent(corrected);
                                    messages.save(m);
                                }
                            });
                }
                ledger = ledger.withSpins(spins, listedOn != null ? listedOn : ledger.spinDay(), ledger.sinceRare(), ledger.sinceEpic());
            }
            if (!ai) card = countPower(powerBefore, card, changes, rose);
            if (!ai && rose) card = nextRequirement(storyId, powerBefore, card, scene);
            if (!ai) card = countPractice(x.status() == null ? null : x.status().arts(), card, changes);
            // A method's multiplier and the rates come from the world's tables, not from what a panel last said
            if (!ai && card != null) {
                card = card.withArts(fixedMethods(methodsFromItems(card.items(), card.arts(), premiseOf(current))));
                card = card.withArts(studyDone(withStudy(x.status() == null ? null : x.status().arts(), card.arts(), listedOn), listedOn));
                if (!rose) card = card.withPower(keepRequirement(powerBefore, card.power()));
                card = card.withPower(computedRates(card.power(), card.arts(), premiseOf(current)));
            }
            if (card != null && !blank(card.power()) && update.status() != null && !card.power().equals(update.status().power())) {
                log.info("Story {}: power counted as \"{}\" (keeper wrote \"{}\")", storyId, card.power(), update.status().power());
            }
            String shop = shopListing(scene);
            // Showing the same list again keeps the day it was first listed, so the refresh still comes
            if (shop != null && !sameListing(shop, ledger.shop())) ledger = ledger.withShop(shop, listedOn);
            boolean finished = Boolean.TRUE.equals(update.contractDone()) && x.contract() != null;
            if (finished) log.info("Story {}: contract \"{}\" finished", storyId, x.contract().title());
            // The director's scene for the reader is shown once: when a reply has carried a MEANWHILE section, it is done.
            ArcPlan arc = x.arc() != null && !blank(x.arc().cutaway()) && scene != null && scene.contains("MEANWHILE")
                    ? x.arc().withoutCutaway() : x.arc();
            // The people: bound to their cards, what they learned, and the calendar moving cultivators on
            if (!cards.isEmpty()) {
                StoryCast.applyPeople(storyId, cards, update.people(), seq, current.isAiOnly());
                if (current.isAiOnly()) StoryCast.applyAway(storyId, cards, update.away(), seq);
                // The check after the reply (2026-11-23): a win the world's rules don't allow is logged, so how often the
                // narrator hands one out is known, not guessed
                if (!blank(update.upset())) log.warn("Story {}: an upset at seq {}: {}", storyId, seq, update.upset().trim());
                if (!current.isAiOnly()) StoryCast.grow(storyId, cards, listedOn);
                saveCards(current, cards, List.of());
                String due = ai ? null : directorDue(cards, update, started, day);
                if (due != null) {
                    log.info("Story {}: the director is due: {}", storyId, due);
                    ledger = ledger.withDirectorDue(due);
                }
            }
            ledger = ledger.withToday(later(listedOn, knownBefore));
            // Protected time and deals (the player asked, 2026-11-23: a granted free month was broken the next day)
            String safe = update.safeUntil() == null ? null : panelDate("Date: " + update.safeUntil());
            if (safe != null && dayNumber(safe) != null && (ledger.safeUntil() == null || dayNumber(safe) > dayNumber(ledger.safeUntil()))) {
                log.info("Story {}: protected until {} ({})", storyId, safe, update.safeWhy());
                ledger = ledger.withSafe(safe, blank(update.safeWhy()) ? null : cut(update.safeWhy().trim(), 200));
            }
            // Deals and their ends, so the director can decide each one's fate at once (the player, 2026-11-23)
            boolean undecidedBefore = openDeals(ledger).stream().anyMatch(d -> blank(d.fate()));
            List<Deal> shakenBefore = openDeals(ledger);
            ledger = withDealUpdates(ledger, update.deals(), update.dealsEnded(), update.dealEvents(), later(listedOn, knownBefore));
            if (update.dealEvents() != null && !update.dealEvents().isEmpty()) {
                log.info("Story {}: deal events: {}", storyId, update.dealEvents());
                // A lasting deal the story strained or mended since its fate was decided calls the director to look again
                for (DealEvent e : update.dealEvents()) {
                    if (e == null || e.number() == null || e.number() < 1 || e.number() > shakenBefore.size()) continue;
                    Deal d = shakenBefore.get(e.number() - 1);
                    if (d.lastingDeal() && !blank(d.fate()) && ledger.directorDue() == null) {
                        ledger = ledger.withDirectorDue(DEAL_SHAKEN + d.terms());
                    }
                }
            }
            if (update.dealsEnded() != null && !update.dealsEnded().isEmpty()) log.info("Story {}: deals ended: {}", storyId, update.dealsEnded());
            if (!undecidedBefore && openDeals(ledger).stream().anyMatch(d -> blank(d.fate()))) {
                log.info("Story {}: new deals: {}", storyId, update.deals());
                if (ledger.directorDue() == null) ledger = ledger.withDirectorDue(NEW_DEAL + openDeals(ledger).get(openDeals(ledger).size() - 1).terms());
            }
            // Things that struck the player with no cause shown, for the director to answer (story 30: the broken blades)
            ledger = withLooseEnds(ledger, update.unexplained(), update.explained());
            if (update.unexplained() != null && update.unexplained().stream().anyMatch(u -> !blank(u))) {
                log.info("Story {}: unexplained: {} (answered: {})", storyId, update.unexplained(), update.explained());
                if (ledger.directorDue() == null) ledger = ledger.withDirectorDue(NEW_LOOSE + update.unexplained().stream().filter(u -> !blank(u)).findFirst().orElse(""));
            }
            if (!blank(update.role()) && !update.role().trim().equalsIgnoreCase(blank(ledger.role()) ? "" : ledger.role().trim())) {
                log.info("Story {}: role now \"{}\" (was \"{}\")", storyId, update.role().trim(), ledger.role());
                // A new place in the world brings new leads and plots that fit it (a local play left the sect and /leads
                // still offered the sect's exchange hall)
                if (roleShifted(ledger.role(), update.role()) && ledger.directorDue() == null) ledger = ledger.withDirectorDue(NEW_ROLE + update.role().trim());
                ledger = ledger.withRole(cut(update.role().trim(), 300));
            }
            saveRecords(current, seq, later(listedOn, knownBefore), update.records());
            saveWorld(current, seq, update.world(), "story");
            // The panel's edits have now reached a story turn and its memory
            entries.findByStoryIdAndKindOrderByIdAsc(storyId, PANEL_NOTE).forEach(entries::delete);
            Ledger lostBefore = ledger;
            if (!ai) ledger = withLostItems(ledger, x.status() == null ? null : x.status().items(), card == null ? null : card.items(),
                    later(listedOn, knownBefore), update.records());
            if (ledger != lostBefore) log.info("Story {}: lost items now {}", storyId, ledger.lost());
            if (update.plotKnown() != null && !update.plotKnown().isEmpty()) {
                ledger = withKnownFacts(ledger, update.plotKnown());
                log.info("Story {}: the player now knows: {}", storyId, update.plotKnown());
            }
            // Chapters he chose move only on what he spends on them; a dated one keeps its day (2026-11-29)
            if (ai) {
                StoryChapters.After moved = StoryChapters.after(storyId, ledger.chaptersOrEmpty(), update.chapter(),
                        dayNumber(later(listedOn, knownBefore)), seq);
                ledger = ledger.withChapters(moved.chapters());
                taken[0] = moved.taken();
                finishedChapter[0] = moved.finished();
            }
            // Cultivation Life: time, cultivation, the fight with its rolls, things, money and people, all counted by the code
            if (ledger.cultivation() != null) {
                log.info("Story {}: cultivation report: {}", storyId, update.cultivation() == null ? "none" : cut(GameDefs.write(update.cultivation()), 600));
                Integer dayAfter = dayNumber(later(listedOn, knownBefore));
                // An ambush waiting (the road, phase 5) is danger he didn't seek: its fight counts all the same
                boolean ambushed = CultivationStanding.ambushing(ledger.standingOrEmpty());
                // v2: the agreed changes through the eleven rules; what they did to him reaches the sheet as today's effects
                com.cerouno.mythrift.games.ng.world.WorldRules.Batch v2Batch = null;
                // his /leave: a fight the stay's chat already counted isn't fought again (v2: money and things match in the world)
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate report = leaveStay.isEmpty() ? update.cultivation()
                        : CultivationChat.notCountedTwice(storyId, update.cultivation(), leaveStay);
                if (ledger.world() != null && v2Changes != null) {
                    // v2 never costs the turn: if it fails, this turn goes by today's reading alone (story 78, 2 Dec: a v2
                    // failure lost his /leave, so he stayed in the house)
                    try {
                        com.cerouno.mythrift.games.ng.world.World w0 = com.cerouno.mythrift.games.ng.world.WorldRules.tidyPlaces(
                                CultivationWorld.syncCards(ledger.world(), cards));
                        List<String> scenePeople = StoryCast.present(cards, seq, input).stream().map(StoryCast::display).toList();
                        var ctx = com.cerouno.mythrift.games.ng.world.WorldRules.Ctx.at(dayAfter == null ? 0 : dayAfter,
                                        ledger.cultivation().minuteNow(), "memory")
                                .withHero(CultivationWorld.heroCopper(ledger.cultivation()), CultivationWorld.heroItems(ledger.cultivation()))
                                .withScene(scenePeople);
                        var v2b = com.cerouno.mythrift.games.ng.world.WorldRules.applyAll(w0, v2Changes, ctx);
                        report = CultivationWorld.withBridged(report, CultivationWorld.bridge(v2b, w0));
                        v2Batch = v2b;
                        log.info("Story {}: v2 applied: {}", storyId, v2Batch.lines());
                        for (var r : v2Batch.refused()) log.info("Story {}: v2 refused: {}", storyId, r.why());
                    } catch (RuntimeException e) {
                        log.error("Story {}: v2 failed this turn, today's reading alone applies", storyId, e);
                        v2Batch = null;
                    }
                }
                Cultivation.Applied applied = Cultivation.apply(storyId, ledger.cultivation(), report, dayNumber(knownBefore),
                        dayAfter, cards, Cultivation.rolled(storyId, seq), ambushed && input != null ? "ambush: " + input : input, newest);
                CultState moved = applied.state();
                // His home under another name, known by its people: keep the name (the player, 1 Dec)
                CultState named = CultivationSpace.learnedName(moved, cards, dayAfter);
                if (named != moved) log.info("Story {}: his home is also \"{}\"", storyId, named.at().place());
                moved = named;
                // A chapter he saw through gives its hidden reward (the player, 1 Dec)
                if (finishedChapter[0] != null && finishedChapter[0].reward() != null) {
                    CultivationSystem.Taken got = CultivationSystem.chapterReward(moved, finishedChapter[0].reward(), finishedChapter[0].title());
                    moved = CultivationSpace.noted(got.state(), List.of(got.line()), dayAfter);
                    log.info("Story {}: {}", storyId, got.line());
                }
                if ("leave".equals(commandOf(input))) {
                    ledger = ledger.withStanding(CultivationProperty.synced(moved, ledger.standingOrEmpty()));
                    moved = CultivationSpace.left(moved);
                }
                else if ("home".equals(commandOf(input))) {
                    // The player's wish (30 Nov): /home narrates the way back and stops at the door; he goes in when he has
                    // read it. When the reply took him somewhere else (something happened on the way), he isn't at the door
                    boolean reported = update.cultivation() != null && update.cultivation().at() != null
                            && update.cultivation().at().place() != null && !update.cultivation().at().place().isBlank();
                    CultState bound = moved.space() == null ? moved : moved.withSpace(CultivationSpace.withCards(moved.space(), cards));
                    if (!reported || CultivationSpace.atHome(bound, dayAfter)) moved = CultivationSpace.atDoor(moved, dayAfter);
                    else log.info("Story {}: /home ended away from home ({}): no door", storyId, update.cultivation().at().place());
                }
                if (ledger.system() != null) {
                    var sysBefore = ledger.system();
                    ledger = ledger.withSystem(CultivationSystem.after(storyId, ledger.system(), ledger.cultivation().hero(), moved.hero(), dayAfter,
                            blessingsOn(moved)));
                    var at = update.cultivation() == null ? null : update.cultivation().at();
                    if (at != null) ledger = ledger.withSystem(CultivationSystem.entered(storyId, ledger.system(), at.region(), at.hidden(), newest,
                            moved.hero(), dayAfter, blessingsOn(moved)));
                    namesDue[0] = newMilestones(sysBefore, ledger.system());
                }
                // Phase 5: fame, contribution, an auction, the demonic path's marks, promotion, and raids at home while he is away
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st = ledger.standingOrEmpty();
                var at5 = update.cultivation() == null ? null : update.cultivation().at();
                if (at5 != null) {
                    String placeAt = at5.place() == null ? "" : at5.place().toLowerCase(Locale.ROOT);
                    String homeName = moved.space() == null || moved.space().name() == null ? "" : moved.space().name().toLowerCase(Locale.ROOT)
                            .replaceFirst("^the ", "");
                    boolean atHome = moved.space() != null && (Boolean.TRUE.equals(moved.space().inside())
                            || !homeName.isEmpty() && !placeAt.isEmpty() && (placeAt.contains(homeName) || homeName.contains(placeAt)));
                    st = CultivationStanding.at(st, at5.region(), atHome);
                }
                // v2: the bridged report carries the places and sect the rules applied (story 75: the sect's cave never became one of his places)
                List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> fx5 = report == null || report.effects() == null ? List.of() : report.effects();
                List<String> said5 = new ArrayList<>();
                st = CultivationStanding.faded(st, dayAfter);
                // A place the story gave him while he has a home: another of his (the player, 30 Nov)
                if (ledger.cultivation().space() != null) {
                    for (com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect e : fx5) {
                        if (e == null || !"home".equalsIgnoreCase(e.type()) || "lose".equalsIgnoreCase(e.direction()) || e.what() == null) continue;
                        if (moved.space() != null && moved.space().name().equalsIgnoreCase(e.what().trim())) continue;
                        st = CultivationProperty.adopted(st, CultivationEffects.placeOf(e, e.source(), cards, moved.fxOrEmpty().sect()), said5);
                    }
                }
                // v2: his places follow what he holds: a place the world has him own or use that his space doesn't list yet
                // becomes one of his (story 75's sect cave, lent but never enterable)
                if (v2Batch != null) {
                    st = CultivationWorld.tidyPlaces(st, moved.space(), said5);
                    var sync = CultivationWorld.places(v2Batch.world(), moved, st, dayAfter == null ? 0 : dayAfter);
                    for (var e : sync.add()) {
                        var place = CultivationEffects.placeOf(e, e.source(), cards, moved.fxOrEmpty().sect());
                        if (e.tier() != null) place = CultivationWorld.withTier(place, e.tier());
                        if (moved.space() == null) {
                            moved = moved.withSpace(place);
                            said5.add("New home: " + place.name());
                        } else {
                            st = CultivationProperty.adopted(st, place, said5);
                        }
                    }
                    // a place he no longer holds (given away, a use that ended) leaves his places; his home goes last, below
                    for (String name : sync.gone()) {
                        if (moved.space() != null && moved.space().name().equalsIgnoreCase(name)) {
                            said5.add("No longer his: " + name);
                            moved = moved.withSpace(null);
                            continue;
                        }
                        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property> keep = new ArrayList<>();
                        for (var p : st.propertiesOrEmpty()) {
                            if (p.space() != null && name.equalsIgnoreCase(p.space().name())) said5.add("No longer his: " + name);
                            else keep.add(p);
                        }
                        st = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(st.fame(), st.home(), st.here(), st.contribution(),
                                st.auction(), st.fameDay(), st.events(), st.store(), List.copyOf(keep));
                    }
                    for (var t : sync.tiers().entrySet()) {
                        if (moved.space() != null && moved.space().name().equalsIgnoreCase(t.getKey())) {
                            moved = moved.withSpace(CultivationWorld.withTier(moved.space(), t.getValue()));
                        }
                        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property> props = new ArrayList<>();
                        for (var p : st.propertiesOrEmpty()) {
                            props.add(p.space() != null && t.getKey().equalsIgnoreCase(p.space().name())
                                    ? new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(CultivationWorld.withTier(p.space(), t.getValue()), p.store())
                                    : p);
                        }
                        st = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(st.fame(), st.home(), st.here(), st.contribution(),
                                st.auction(), st.fameDay(), st.events(), st.store(), List.copyOf(props));
                        said5.add(t.getKey() + " is tier " + t.getValue());
                    }
                }
                // He left his sect: what the sect lent him goes back to it (the player, 1 Dec)
                String sectBefore = ledger.cultivation().fxOrEmpty().sect();
                String sectNow = moved.fxOrEmpty().sect();
                if (sectBefore != null && (sectNow == null || !sectNow.equalsIgnoreCase(sectBefore))) {
                    st = CultivationProperty.sectPlacesGone(st, sectBefore, said5);
                    if (CultivationProperty.sectsPlace(moved.space(), sectBefore)) {
                        said5.add("Back to " + sectBefore + ": " + moved.space().name());
                        moved = moved.withSpace(null);
                    }
                    if (CultivationProperty.sectsPlace(moved.visiting(), sectBefore)) moved = moved.withVisiting(null);
                }
                // His home lost: his next place becomes home
                if (moved.space() == null && !st.propertiesOrEmpty().isEmpty()) {
                    CultivationProperty.Changed ch = CultivationProperty.madeHome(moved, st, st.propertiesOrEmpty().get(0).space().name());
                    if (ch.refused() == null) {
                        moved = ch.state();
                        st = ch.standing();
                        said5.add(ch.line());
                    }
                }
                st = CultivationStanding.famed(st, fx5, said5, dayAfter);
                // The ambush staged: robbed if it beat him; gone either way once fought
                if (ambushed) {
                    boolean fought = update.cultivation() != null && update.cultivation().fight() != null
                            && Boolean.TRUE.equals(update.cultivation().fight().happened());
                    if (fought && applied.lines().stream().anyMatch(t -> t.startsWith("Fight (") && t.contains("): lost"))) {
                        moved = moved.withHero(CultivationStanding.robbedOnTheRoad(moved.hero(), new java.util.Random(), said5));
                    }
                    st = CultivationStanding.ambushDone(st, dayAfter, fought);
                }
                st = CultivationStanding.contributed(st, moved, fx5, said5);
                com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect auction = fx5.stream().filter(e -> e != null && "auction".equalsIgnoreCase(e.type())).findFirst().orElse(null);
                if (auction == null && st.auction() != null && Boolean.TRUE.equals(st.auction().open())) {
                    CultivationStanding.Closed cl = CultivationStanding.closed(moved, st);
                    moved = cl.state();
                    st = cl.standing();
                    said5.addAll(cl.lines());
                }
                if (auction != null) {
                    // An auction he was invited to takes its name and answers the invitation
                    var due = CultivationStanding.auctionDue(st, dayAfter);
                    st = CultivationStanding.opened(storyId, st, moved.hero(), due != null ? due.title() : auction.what(), dayAfter, said5);
                    if (due != null) st = CultivationStanding.without(st, due);
                }
                moved = moved.withHero(CultivationStanding.marked(ledger.cultivation().hero(), moved.hero(), said5));
                moved = CultivationStanding.promoted(moved, said5);
                Integer dayBefore5 = dayNumber(knownBefore);
                st = CultivationStanding.invitations(storyId, st, dayBefore5, dayAfter, moved.fxOrEmpty().sect() != null, said5);
                // Leaving home with too much: the rest stays in the store; out in the world, what won't fit is left behind
                boolean leaving = "leave".equals(commandOf(input));
                CultivationStanding.Moved ov = CultivationStanding.overflow(moved.hero(), st, moved.space(), leaving);
                moved = moved.withHero(ov.hero());
                st = ov.standing();
                if (ov.line() != null) said5.add(ov.line());
                if (moved.here() == null && !ambushed) st = CultivationStanding.ambushes(storyId, st, moved.hero(), dayBefore5, dayAfter, said5);
                if (moved.here() == null && moved.space() != null && dayAfter != null && dayBefore5 != null && dayAfter > dayBefore5) {
                    double chance = raidChanceFor(storyId, moved, st, false, dayAfter);
                    for (int d = dayBefore5 + 1; chance > 0 && d <= Math.min(dayAfter, dayBefore5 + 3650); d++) {
                        if (CultivationRules.seeded(storyId * 13L + d * 31L + 777).nextDouble() >= chance) continue;
                        CultivationStanding.Raid r = CultivationStanding.raided(moved, st, 0, defenceFor(storyId, moved, d), "away", CultivationRules.seeded(storyId * 17L + d));
                        moved = r.state();
                        st = r.standing();
                        said5.addAll(r.lines());
                        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> inbox = new ArrayList<>(moved.inboxOrEmpty());
                        inbox.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(d, "raid", "⚔ " + r.lines().get(0) + " (" + dateOfDay(d) + ")", null, false));
                        moved = moved.withInbox(inbox);
                        break;
                    }
                }
                if (!said5.isEmpty()) {
                    log.info("Story {}: standing: {}", storyId, said5);
                    List<String> news = new ArrayList<>(moved.newsOrEmpty());
                    for (String line : said5) if (!line.startsWith("Fame in ") && !line.startsWith("Sect contribution")) news.add(line + ".");
                    moved = new CultState(moved.hero(), moved.people(), moved.minute(), moved.startAgeDays(), moved.grownDay(), moved.log(), news,
                            moved.fight(), moved.space(), moved.visiting(), moved.at(), moved.settings(), moved.inbox(), moved.fx(), moved.boost());
                }
                ledger = ledger.withStanding(st);
                // v2: the days run (uses ending, debts overdue), what the rules refused goes to the narrator, the turn is marked
                if (v2Batch != null) {
                    CultivationWorld.After after = CultivationWorld.after(storyId, v2Batch, dayAfter, moved, cards);
                    moved = after.state();
                    ledger = ledger.withWorld(after.world());
                    // phase 5: what someone spoke of without knowing it, so the next reply doesn't build on it
                    List<String> leaked = v2Leaks.remove(storyId);
                    if (leaked != null && !leaked.isEmpty()) {
                        List<String> news = new ArrayList<>(moved.newsOrEmpty());
                        news.addAll(leaked);
                        moved = new CultState(moved.hero(), moved.people(), moved.minute(), moved.startAgeDays(), moved.grownDay(), moved.log(), news,
                                moved.fight(), moved.space(), moved.visiting(), moved.at(), moved.settings(), moved.inbox(), moved.fx(), moved.boost());
                    }
                }
                // what each person has: made where missing, grown by the days since (the player, 2 Dec)
                boolean[] wealthChanged = {false};
                moved = CultivationWealth.settle(storyId, Cultivation.withPeople(moved, cards, dayAfter), cards, dayAfter, judgedTiers, wealthChanged);
                ledger = ledger.withCultivation(moved);
                if (Cultivation.syncCards(applied.state(), cards) || wealthChanged[0]) saveCards(current, cards, List.of());
                card = Cultivation.statusOf(card, moved, dayAfter);
            }
            current.setExtras(GameDefs.write(new StoryExtras(card, finished ? null : x.contract(),
                    x.contractsDone() + (finished ? 1 : 0), x.board(), x.boardSeq(), x.hiddenArc(), arc, x.arcSeq(), ledger)));
            stories.save(current);
        });
        if (story.isAiOnly()) writeChapters(storyId, seq, taken[0]);
        if (!namesDue[0].isEmpty()) nameMilestones(storyId, namesDue[0]);
        return suggested;
    }

    private static final int ASK_TOKENS = 2048;
    /** Phase 5: at most this many knowledge questions a turn. */
    private static final int LEAK_QUESTIONS = 3;

    /**
     * v2 in space chat: each hand-over the chat's reader names is asked of the talk itself, and counts only when the talk
     * shows it taken (story 75: Zhao Hu refused the 10 copper, "keep it, brother Feng", and the game paid it anyway). A
     * failed call counts nothing: a hand-over the game can't confirm is better missed than paid twice.
     */
    private List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed> takenHandOvers(DtStory story, String said,
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer> answers,
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed> handed) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed> list = handed.stream().filter(java.util.Objects::nonNull).toList();
        if (list.isEmpty()) return list;
        String hero = story.getAvatarName();
        List<com.cerouno.mythrift.games.ng.world.Compare.Doubt> doubts = new ArrayList<>();
        for (var h : list) {
            String what = "money".equalsIgnoreCase(h.type()) && h.coins() != null
                    ? com.cerouno.mythrift.games.ng.world.Money.say(com.cerouno.mythrift.games.ng.world.Money.of(h.coins().copper(), h.coins().silver(),
                    h.coins().gold(), h.coins().low()))
                    : (h.count() != null && h.count() > 1 ? h.count() + " × " : "") + h.what();
            String other = blank(h.from()) ? "someone" : h.from();
            boolean gives = "lose".equalsIgnoreCase(h.direction());
            String ask = gives ? "Did " + hero + " hand " + other + " " + what + ", and did " + other + " take and keep it (not refuse it, leave it lying or give it back)?"
                    : "Did " + other + " hand " + hero + " " + what + ", and did " + hero + " take it?";
            doubts.add(new com.cerouno.mythrift.games.ng.world.Compare.Doubt(null, "chat", ask));
        }
        StringBuilder talk = new StringBuilder(hero + ": " + said);
        for (var a : answers) talk.append("\n").append(a.name()).append(": ").append(a.text());
        try {
            var reply = gemini.json(story.getAiModel(), "story-ask", com.cerouno.mythrift.games.ng.world.Compare.ASK_SYSTEM,
                    com.cerouno.mythrift.games.ng.world.Compare.askText(talk.toString(), doubts),
                    com.cerouno.mythrift.games.ng.world.Compare.answerSchema(), com.cerouno.mythrift.games.ng.world.Compare.Answers.class, ASK_TOKENS);
            boolean fromZero = reply != null && reply.answers() != null && reply.answers().stream().anyMatch(a -> a != null && a.n() != null && a.n() == 0);
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed> out = new ArrayList<>();
            if (reply != null && reply.answers() != null) for (var a : reply.answers()) {
                if (a == null || a.n() == null || !Boolean.TRUE.equals(a.yes()) || blank(a.quote())) continue;
                int i = fromZero ? a.n() : a.n() - 1;
                if (i >= 0 && i < list.size() && !out.contains(list.get(i))) out.add(list.get(i));
            }
            for (int i = 0; i < list.size(); i++) {
                log.info("Story {}: v2 chat asked {} -> {}", story.getId(), doubts.get(i).ask(), out.contains(list.get(i)) ? "yes" : "no");
            }
            return out;
        } catch (RuntimeException e) {
            log.warn("Story {}: v2 chat hand-overs not checked, none counted: {}", story.getId(), e.getMessage());
            return List.of();
        }
    }

    /**
     * Cultivation Life v2's two reads of a turn (build plan, steps 4-6): the narrator's change lines and the memory step's
     * changes compared; what both name is kept, and what only one names, or a group his role names that the world doesn't
     * have him in (R11), is asked of the reply in one yes-or-no call. The opening tells only of what the start sheet
     * holds, so it changes nothing. Joins come first, so a sect's place is lent to a member, and leaving comes last.
     */
    private List<com.cerouno.mythrift.games.ng.world.Change> v2Read(DtStory story, MemoryUpdate update, String scene, String input, int seq) {
        var lines = narratorLines.remove(story.getId() + ":" + seq);
        v2Leaks.remove(story.getId());
        if (input != null && input.startsWith("(The story begins")) return List.of();
        Ledger l = extrasOf(stories.findById(story.getId()).orElse(story)).ledgerOrEmpty();
        List<StoryCast.Card> cards = cardsOf(story.getId());
        com.cerouno.mythrift.games.ng.world.World w0 = CultivationWorld.syncCards(l.world(), cards);
        List<com.cerouno.mythrift.games.ng.world.Change> narr = lines == null ? List.of() : lines.changes();
        List<com.cerouno.mythrift.games.ng.world.Change> mem = com.cerouno.mythrift.games.ng.world.ChangeForm.toChanges(update.changes());
        var cmp = com.cerouno.mythrift.games.ng.world.Compare.compare(w0, narr, mem);
        List<com.cerouno.mythrift.games.ng.world.Change> out = new ArrayList<>(cmp.both());
        List<com.cerouno.mythrift.games.ng.world.Compare.Doubt> doubts = new ArrayList<>();
        int taken = 0, dropped = 0;
        for (var d : cmp.doubts()) {
            switch (com.cerouno.mythrift.games.ng.world.Compare.settle(d)) {
                case TAKE -> {
                    out.add(d.change());
                    taken++;
                }
                case DROP -> dropped++;
                default -> doubts.add(d);
            }
        }
        if (taken + dropped > 0) log.info("Story {}: v2 settled without asking: {} taken, {} dropped", story.getId(), taken, dropped);
        var tried = com.cerouno.mythrift.games.ng.world.WorldRules.applyAll(w0, cmp.both(),
                com.cerouno.mythrift.games.ng.world.WorldRules.Ctx.at(0, 0, "check")).world();
        String role = !blank(update.role()) ? update.role().trim() : l.role();
        for (var q : com.cerouno.mythrift.games.ng.world.WorldCheck.roleQuestions(tried, role)) {
            doubts.add(new com.cerouno.mythrift.games.ng.world.Compare.Doubt(q.ifYes(), "check", "His role in the story is \"" + role + "\". " + q.ask()));
        }
        // Phase 5: someone here speaking of what he did where they weren't, and weren't told (R5; the Mu Rong turn)
        var leaks = com.cerouno.mythrift.games.ng.world.Compare.leakDoubts(w0, StoryCast.present(cards, seq, input).stream()
                .map(c -> c.id).filter(java.util.Objects::nonNull).toList(), LEAK_QUESTIONS);
        doubts.addAll(leaks);
        log.info("Story {}: v2 read: narrator {} ({}), memory {}, both {}, asking {} ({} on knowledge)", story.getId(), narr.size(),
                lines == null ? "none" : lines.marked() ? "written" : "not written", mem.size(), cmp.both().size(), doubts.size(), leaks.size());
        if (!doubts.isEmpty()) {
            try {
                var answers = gemini.json(story.getAiModel(), "story-ask", com.cerouno.mythrift.games.ng.world.Compare.ASK_SYSTEM,
                        com.cerouno.mythrift.games.ng.world.Compare.askText(scene, doubts, CultivationWorld.whoIsWho(w0, cards)),
                        com.cerouno.mythrift.games.ng.world.Compare.answerSchema(), com.cerouno.mythrift.games.ng.world.Compare.Answers.class, ASK_TOKENS);
                var yes = com.cerouno.mythrift.games.ng.world.Compare.confirmed(doubts, answers);
                for (var d : doubts) log.info("Story {}: v2 asked [{}] {} -> {}", story.getId(), d.by(), d.ask(), yes.contains(d.change()) ? "yes" : "no");
                List<String> leaked = new ArrayList<>();
                for (var d : leaks) {
                    if (!yes.contains(d.change())) continue;
                    yes.remove(d.change());
                    leaked.add(com.cerouno.mythrift.games.ng.world.Compare.leakNews(d));
                }
                if (!leaked.isEmpty()) {
                    log.warn("Story {}: v2 leak: {}", story.getId(), leaked);
                    v2Leaks.put(story.getId(), leaked);
                }
                out.addAll(yes);
            } catch (RuntimeException e) {
                log.warn("Story {}: v2 questions failed, only what both reads named is applied: {}", story.getId(), e.getMessage());
            }
        }
        out.sort(java.util.Comparator.comparingInt(c -> switch (c.op() == null ? "" : c.op()) {
            case "join", "rise" -> 0;
            case "leave" -> 2;
            default -> 1;
        }));
        return out;
    }

    // ----- Chapters the player chooses (docs/games/story/09-chosen-chapters.md) -----

    private static final int OPENINGS_TOKENS = 1500;
    private static final int CHAPTER_TOKENS = 2500;

    record OpeningsReply(List<Opening> openings) {
    }

    record ChapterReply(String title, String truth, List<Act> acts, com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterReward reward) {
    }

    private static final Map<String, Object> OPENINGS_SCHEMA = obj(ordered(
            "openings", Map.of("type", "array", "items", obj(ordered(
                    "title", Map.of("type", "string"), "hook", Map.of("type", "string"), "date", Map.of("type", "string"),
                    "ifIgnored", Map.of("type", "string")), List.of("title", "hook", "date", "ifIgnored")))), List.of("openings"));

    private static final Map<String, Object> CHAPTER_SCHEMA = obj(ordered(
            "title", Map.of("type", "string"), "truth", Map.of("type", "string"),
            "acts", Map.of("type", "array", "items", obj(ordered(
                    "name", Map.of("type", "string"), "about", Map.of("type", "string"), "reveal", Map.of("type", "string"),
                    "endsWhen", Map.of("type", "string")), List.of("name", "about", "reveal", "endsWhen"))),
            "reward", obj(ordered("kind", Map.of("type", "string"), "name", Map.of("type", "string"), "where", Map.of("type", "string")),
                    List.of("kind", "name", "where"))),
            List.of("title", "truth", "acts"));

    /** Cultivation Life: the chapter's hidden reward, as the writer chooses it (the player, 1 Dec). */
    private static final String CHAPTER_REWARD_BRIEF = """


            # The hidden reward
            This story's game keeps real numbers. Give reward: what this chapter holds for him if he sees it through, the kind \
            that fits its situation best: qi (a burst of cultivation: a spirit spring, a dying master's transfer), manual (a \
            technique or method: an old master's ruin, a sect library), pill (a medicine: an alchemist's hall, a grateful \
            healer), recipe (a craft's knowledge: a forge, an alchemist), gear (a weapon: a smith, a fallen champion), stones \
            (wealth: a reward, a treasury, a bounty) or blessing (a lasting gift to his body: a sacred pool, a spirit beast's \
            bond). name: what it is, in the world's words. where: one line of how it comes to him in the aftermath. It stays \
            hidden until act 5; the game sets its worth.""";

    /**
     * After the memory step of an AI-only story: the chapter for an opening he took, written once, and new openings when
     * none is under way and few are on offer. A failed call only waits for the next exchange.
     */
    private void writeChapters(Long storyId, int seq, Opening taken) {
        try {
            DtStory story = stories.findById(storyId).orElse(null);
            if (story == null) return;
            Chapters c = extrasOf(story).ledgerOrEmpty().chaptersOrEmpty();
            ChapterArc arc = null;
            if (taken != null && c.active() == null) {
                ChapterReply r = gemini.json(story.getAiModel(), "story-chapter", StoryPrompts.CHAPTER_WRITER,
                        chapterBrief(story, c) + "\n\n# The opening he took\n" + taken.title() + ": " + taken.hook()
                                + (blank(taken.date()) ? "" : "\nIt happens on " + taken.date())
                                + (extrasOf(story).ledgerOrEmpty().cultivation() == null ? "" : CHAPTER_REWARD_BRIEF),
                        CHAPTER_SCHEMA, ChapterReply.class, CHAPTER_TOKENS);
                arc = r == null ? null : StoryChapters.written(taken, r.title(), r.truth(), r.acts(), c.number(), seq,
                        extrasOf(story).ledgerOrEmpty().cultivation() == null ? null : r.reward());
                if (arc == null) log.warn("Story {}: the chapter for \"{}\" couldn't be written", storyId, taken.title());
                else log.info("Story {}: chapter {} \"{}\" written: {} acts, truth: {}", storyId, arc.number(), arc.title(), arc.size(), arc.truth());
            }
            Chapters base = arc == null ? c : StoryChapters.started(c, arc);
            List<Opening> fresh = null;
            if (StoryChapters.wantsOpenings(base, seq)) {
                OpeningsReply r = gemini.json(story.getAiModel(), "story-openings", StoryPrompts.OPENINGS_WRITER,
                        chapterBrief(story, base) + "\n\n# How many to write\n" + StoryChapters.openingsWanted(base),
                        OPENINGS_SCHEMA, OpeningsReply.class, OPENINGS_TOKENS);
                fresh = r == null ? null : r.openings();
                if (fresh != null) log.info("Story {}: openings written: {}", storyId, fresh.stream().map(Opening::title).toList());
            }
            if (arc == null && fresh == null) return;
            ChapterArc made = arc;
            List<Opening> offered = fresh;
            tx.executeWithoutResult(st -> {
                DtStory current = stories.findById(storyId).orElse(null);
                if (current == null) return;
                StoryExtras x = extrasOf(current);
                Chapters now = x.ledgerOrEmpty().chaptersOrEmpty();
                if (made != null && now.active() == null) now = StoryChapters.started(now, made);
                if (offered != null) now = StoryChapters.withOpenings(now, offered, dayNumber(x.ledgerOrEmpty().today()), seq);
                current.setExtras(GameDefs.write(new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(),
                        x.hiddenArc(), x.arc(), x.arcSeq(), x.ledgerOrEmpty().withChapters(now))));
                stories.save(current);
            });
        } catch (RuntimeException e) {
            log.warn("Story {}: chapters not written: {}", storyId, e.getMessage());
        }
    }

    /** What the chapter and openings writers know: the world, the character now, the people, the threads and past chapters. */
    private String chapterBrief(DtStory story, Chapters c) {
        StoryExtras x = extrasOf(story);
        StringBuilder user = new StringBuilder("# The story's world\n").append(cut(nonNull(premiseOf(story)), 8000))
                .append("\n\n# The player's character\n").append(story.getAvatarName());
        if (!blank(story.getAvatarProfile())) user.append("\nDetails: ").append(story.getAvatarProfile());
        StatusFields s = x.status();
        if (s != null && !blank(s.rank())) user.append("\nRank: ").append(s.rank());
        if (!blank(x.ledgerOrEmpty().role())) user.append("\nRole: ").append(x.ledgerOrEmpty().role());
        if (!blank(x.ledgerOrEmpty().today())) {
            user.append("\n\n# Today\n").append(x.ledgerOrEmpty().today());
            Integer today = dayNumber(x.ledgerOrEmpty().today());
            if (today != null) user.append("\nThe earliest date an opening may have: ").append(dateOfDay(today + 10));
        }
        List<String> threads = threadLeads(story.getId());
        if (!threads.isEmpty()) user.append("\n\n# Open threads\n- ").append(String.join("\n- ", threads));
        List<StoryCast.Card> cards = cardsOf(story.getId());
        if (!cards.isEmpty()) {
            user.append("\n\n# People");
            for (StoryCast.Card p : cards) {
                if (StoryCast.DEAD.equals(p.status)) continue;
                user.append("\n- ").append(StoryCast.display(p)).append(blank(p.role) ? "" : "; " + p.role)
                        .append(blank(p.level) ? "" : "; " + p.level).append(blank(p.want) ? "" : "; wants " + p.want)
                        .append(blank(p.feeling) ? "" : "; feels " + p.feeling);
            }
        }
        user.append("\n\n# Chapter number\n").append(c.number());
        if (!c.pastOrEmpty().isEmpty()) user.append("\n\n# Past chapters\n- ").append(String.join("\n- ", c.pastOrEmpty()));
        if (!c.openingsOrEmpty().isEmpty()) {
            user.append("\n\n# Already on offer (write different ones)\n- ")
                    .append(String.join("\n- ", c.openingsOrEmpty().stream().map(Opening::title).toList()));
        }
        return user.toString();
    }

    /**
     * The listed changes that belong to the newest exchange. The keeper also sees a few earlier exchanges, and listed their
     * rewards again (story 21: +4 and +16 counted twice, 73 where the story said 53), so a change whose quote is found only
     * in the earlier exchanges was counted already and is dropped. A quote found nowhere (the keeper's own words) is kept,
     * so a reward the reply forgot still counts.
     */
    /**
     * A penalty is part of the gain it cuts, never a gain of its own. A local play (2026-11-22) wrote "Local Qi disturbance:
     * −25% (106, rounding applied: +2 Qi Points)" after each training line, the memory step listed it as +2, and the count
     * ran 16 above the story's.
     */
    /** What earns Qi Points: a penalty line naming none of these is only the penalty. */
    private static final Pattern GAIN_WORDS = Pattern.compile("(?i)\\b(train\\w*|seclu\\w*|meditat\\w*|practi\\w*|cultivat\\w*|absorb\\w*|pill|stone|spin|reward)");

    static List<PowerChange> withoutPenaltyGains(Long storyId, List<PowerChange> changes) {
        List<PowerChange> kept = new ArrayList<>();
        for (PowerChange c : changes) {
            String text = (nonNull(c.why()) + " " + nonNull(c.quote())).toLowerCase(Locale.ROOT);
            // Only a line that is the penalty alone: a gain that names it is still the gain. Story 30 (2026-11-23) lost
            // "+6 Qi Points (Night of seclusion hampered by local spirit disturbance)", and the Epic spin went onto 0.
            boolean isGain = GAIN_WORDS.matcher(text).find();
            if (c.change() != null && c.change() > 0 && !isGain
                    && (text.contains("disturbance") || text.contains("−25%") || text.contains("-25%"))) {
                log.info("Story {}: dropped a penalty line counted as a gain: {} {} ({})", storyId, c.change(), c.counter(), c.why());
                continue;
            }
            kept.add(c);
        }
        return kept;
    }

    static List<PowerChange> newestOnly(Long storyId, List<PowerChange> changes, String newest, String earlier) {
        if (changes == null) return List.of();
        String inNewest = plainWords(newest);
        String inEarlier = plainWords(earlier);
        List<PowerChange> kept = new ArrayList<>();
        for (PowerChange c : changes) {
            if (c == null) continue;
            String quote = longestFragment(c.quote());
            // Padded so "8 qi points" doesn't match inside "18 qi points".
            String padded = " " + quote + " ";
            if (quote.length() >= 4 && !(" " + inNewest + " ").contains(padded) && (" " + inEarlier + " ").contains(padded)) {
                log.info("Story {}: dropped a change from an earlier exchange: {} {} ({}), quoting \"{}\"",
                        storyId, c.change(), c.counter(), c.why(), c.quote());
                continue;
            }
            kept.add(c);
        }
        return kept;
    }

    /** The longest piece of a quote cut with an ellipsis, in plain words. */
    private static String longestFragment(String quote) {
        if (blank(quote)) return "";
        String best = "";
        for (String piece : quote.split("\\.\\.\\.|…")) {
            String p = plainWords(piece);
            if (p.length() > best.length()) best = p;
        }
        return best;
    }

    /** Lower case letters and digits only, one space between words, so a quote matches whatever its punctuation. */
    private static String plainWords(String text) {
        if (text == null) return "";
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /** The power line's main balance: the words and number it starts with ("Qi Points 25", "Gold: 300"). */
    private static final Pattern MAIN_COUNT = Pattern.compile("^\\s*([A-Za-z][A-Za-z' ]*?)\\s*:?\\s*(-?\\d[\\d,]*)");

    /** What the next breakthrough or level costs, as the count says it ("breakthrough needs 100", "Level up: 300"). */
    private static final Pattern BREAKTHROUGH_NEEDS = Pattern.compile("(?i)(?:breakthrough|level up)[^;\\d]*?(\\d[\\d,]*)");

    /**
     * The power line's balances worked out in code: the last count plus the keeper's listed changes for each. The keeper
     * itself copied a wrong panel (story 20: 7 where 15 + 8 - 10 made 13) even when told to trust its own sum, but it lists
     * the changes well. The main balance is the line's first number; any other counter the line names ("Contribution 20")
     * is counted the same way when a change names it exactly. Requirements and missions stay as the keeper wrote them.
     */
    static StatusFields countPower(String before, StatusFields card, List<PowerChange> changes) {
        return countPower(before, card, changes, false);
    }

    /**
     * rose: the rank went up in this exchange. A breakthrough whose cost nobody listed still pays it: in tests the narrator
     * broke through and kept all 102 Qi Points at the 1st layer in 3 of 6 runs.
     */
    static StatusFields countPower(String before, StatusFields card, List<PowerChange> changes, boolean rose) {
        if (card == null || blank(before)) return card;
        Matcher was = MAIN_COUNT.matcher(before);
        if (!was.find()) return card;
        String label = was.group(1).trim();
        Map<String, Integer> sums = new LinkedHashMap<>();
        sums.put(label, number(was.group(2)));
        // The keeper also bends a breakthrough's cost to match a wrong panel (-16 where the count said it needed 10), so the
        // first breakthrough costs what the last count said it needs.
        Matcher needs = BREAKTHROUGH_NEEDS.matcher(before);
        Integer cost = needs.find() ? number(needs.group(1)) : null;
        String main = label.toLowerCase(Locale.ROOT);
        for (PowerChange c : changes == null ? List.<PowerChange>of() : changes) {
            if (c == null || c.change() == null || blank(c.counter())) continue;
            String named = c.counter().trim().toLowerCase(Locale.ROOT);
            String why = c.why() == null ? "" : c.why().toLowerCase(Locale.ROOT);
            if (why.contains("needs") || why.contains("requirement")) continue;
            if (named.equals(main) || named.contains(main) || main.contains(named)) {
                if (c.change() < 0 && (why.contains("breakthrough") || why.contains("level up"))) {
                    // A breakthrough that didn't happen costs nothing: a local play (2026-11-23) tried a second one with
                    // 113 of 200, the reply wrote "113 - 200 = -87 ... failed", and the count went to -87
                    // A rise pays what the count said it needs, or, when the count didn't say, what the keeper listed (a local
                    // play's power line had no requirement, and the 100 went unpaid)
                    if (rose && cost != null) {
                        sums.put(label, sums.get(label) - cost);
                        cost = null;
                    } else if (rose) {
                        sums.put(label, sums.get(label) + c.change());
                    }
                } else {
                    sums.put(label, sums.get(label) + c.change());
                }
                continue;
            }
            String other = c.counter().trim();
            Integer last = countOf(before, other);
            if (last == null) continue;
            sums.put(other, sums.getOrDefault(other, last) + c.change());
        }
        if (rose && cost != null && sums.get(label) >= cost) sums.put(label, sums.get(label) - cost);
        if (sums.get(label) < 0) sums.put(label, 0);
        String text = blank(card.power()) ? before.trim() : card.power();
        for (Map.Entry<String, Integer> e : sums.entrySet()) {
            Matcher now = countPattern(e.getKey()).matcher(text);
            if (now.find()) {
                text = text.substring(0, now.start()) + now.group(1) + now.group(2) + " " + e.getValue() + text.substring(now.end());
            } else if (e.getKey().equals(label)) {
                text = label + " " + e.getValue() + "; " + text;
            } else {
                text = text + "; " + e.getKey() + " " + e.getValue();
            }
        }
        return card.withPower(text);
    }

    /** A reply's statement of the next requirement ("Next breakthrough needs: 800", "Qi Need to Breakthrough: 800 Points"). */
    private static final Pattern NEXT_NEEDS = Pattern.compile(
            "(?i)(?:next breakthrough(?:\\s+needs)?|need(?:s|ed)?\\s+to\\s+break\\s*through|breakthrough needs)\\s*:?\\s*(\\d[\\d,]*)");

    /**
     * After a breakthrough the requirement must move on. Story 26 rose to the 3rd layer and the keeper kept "breakthrough
     * needs 400", which the code would have let it pay again; the /system panel after said 800. A requirement left as it
     * was takes the one the reply states, if it states one.
     */
    static StatusFields nextRequirement(Long storyId, String before, StatusFields card, String scene) {
        if (card == null || blank(card.power()) || blank(before)) return card;
        Matcher was = BREAKTHROUGH_NEEDS.matcher(before);
        Matcher now = BREAKTHROUGH_NEEDS.matcher(card.power());
        if (!was.find() || !now.find() || number(was.group(1)) != number(now.group(1))) return card;
        Integer stated = null;
        Matcher said = NEXT_NEEDS.matcher(scene == null ? "" : scene);
        while (said.find()) stated = number(said.group(1));
        if (stated == null || stated == number(now.group(1))) {
            log.info("Story {}: a breakthrough left the requirement at {}, and the reply states no new one", storyId, now.group(1));
            return card;
        }
        log.info("Story {}: requirement after the breakthrough set to {} (keeper kept {})", storyId, stated, now.group(1));
        String power = card.power();
        return card.withPower(power.substring(0, now.start(1)) + stated + power.substring(now.end(1)));
    }

    /** A counter's number on a power line ("Contribution 20", "Contribution: 20"). */
    private static Pattern countPattern(String label) {
        return Pattern.compile("(?i)(?<![A-Za-z])(" + Pattern.quote(label) + ")\\s*(:?)\\s*(-?\\d[\\d,]*|none\\b)");
    }

    /** A counter's last number; "none" is 0 (story 24 kept "Contribution none" after joining, so pay never counted). */
    private static Integer countOf(String line, String label) {
        Matcher m = countPattern(label).matcher(line == null ? "" : line);
        if (!m.find()) return null;
        return "none".equalsIgnoreCase(m.group(3)) ? 0 : number(m.group(3));
    }

    private static int number(String digits) {
        return Integer.parseInt(digits.replace(",", ""));
    }

    /** "12 practice days" in an art's entry. */
    private static final Pattern PRACTICE_DAYS = Pattern.compile("(?i)(\\d+)(\\s*practice days?)");

    /**
     * Each art's practice days worked out in code, as the balances are: the last count plus the keeper's listed changes
     * naming that art ("Azure Mist Swordplay practice days", +1). Mastery stages, ranks and the rest stay as the keeper wrote.
     */
    static StatusFields countPractice(List<String> before, StatusFields card, List<PowerChange> changes) {
        if (card == null || card.arts() == null || card.arts().isEmpty()) return card;
        List<String> out = new ArrayList<>();
        for (String art : card.arts()) {
            String name = artName(art);
            Integer last = null;
            for (String old : before == null ? List.<String>of() : before) {
                if (!artName(old).equalsIgnoreCase(name)) continue;
                Matcher m = PRACTICE_DAYS.matcher(old);
                if (m.find()) last = Integer.parseInt(m.group(1));
            }
            int added = 0;
            boolean named = false;
            for (PowerChange c : changes == null ? List.<PowerChange>of() : changes) {
                if (c == null || c.change() == null || blank(c.counter())) continue;
                String counter = c.counter().toLowerCase(Locale.ROOT).replaceAll("\\s*practice( days?)?\\s*$", "").trim();
                if (counter.isEmpty() || !(counter.equals(name.toLowerCase(Locale.ROOT)) || name.toLowerCase(Locale.ROOT).startsWith(counter))) {
                    continue;
                }
                added += c.change();
                named = true;
            }
            Matcher m = PRACTICE_DAYS.matcher(art);
            // Only an entry that keeps practice days gets them counted: not a cultivation method (story 23 gave its
            // breathing art "1 practice days")
            if (last == null && (!named || !PRACTICE_DAYS.matcher(art).find())) {
                out.add(art);
            } else {
                int days = (last == null ? (m.find() ? Integer.parseInt(m.group(1)) : 0) : last) + added;
                m = PRACTICE_DAYS.matcher(art);
                out.add(m.find() ? art.substring(0, m.start()) + days + m.group(2) + art.substring(m.end())
                        : art + ", " + days + " practice days");
            }
        }
        return card.withArts(out);
    }

    /** An art's name: its entry up to the first bracket or colon. */
    private static String artName(String art) {
        if (art == null) return "";
        int cut = art.length();
        for (char ch : new char[]{'(', ':', ','}) {
            int i = art.indexOf(ch);
            if (i > 0 && i < cut) cut = i;
        }
        return art.substring(0, cut).trim();
    }

    /** The date on a reply's System panel ("Date: Day 4, Month 3, Year 1"), the last one shown, or null. */
    // Also a reply's plain date line ("Day 5, Month 3, Year 1"): the full panel shows only when the player calls it
    private static final Pattern PANEL_DATE = Pattern.compile("(?i)(?:Date:\\s*)?\\bDay\\s*(\\d+),\\s*Month\\s*(\\d+)(?:,\\s*Year\\s*(\\d+))?");

    static String panelDate(String text) {
        if (text == null) return null;
        Matcher m = PANEL_DATE.matcher(text);
        String last = null;
        while (m.find()) last = "Day " + m.group(1) + ", Month " + m.group(2) + ", Year " + (m.group(3) == null ? "1" : m.group(3));
        return last;
    }

    /** A panel date as a day count (thirty-day months, twelve-month years), or null. */
    static Integer dayNumber(String date) {
        Matcher m = date == null ? null : PANEL_DATE.matcher("Date: " + date);
        if (m == null || !m.find()) return null;
        int year = m.group(3) == null ? 1 : Integer.parseInt(m.group(3));
        return (year - 1) * 360 + (Integer.parseInt(m.group(2)) - 1) * 30 + Integer.parseInt(m.group(1));
    }

    /** The places list grows and never forgets: the keeper's entries, then any earlier place it left out. */
    /** Arts and methods the keeper left out are still known; a body tempering stage is replaced by the next, so it isn't kept. */
    static List<String> keepArts(List<String> before, List<String> now) {
        if (before == null || before.isEmpty()) return now;
        List<String> out = new ArrayList<>(now == null ? List.of() : now);
        Set<String> named = new HashSet<>();
        for (String a : out) named.add(artName(a).toLowerCase(Locale.ROOT));
        for (String a : before) {
            if (a == null || a.toLowerCase(Locale.ROOT).contains("body tempering")) continue;
            if (named.add(artName(a).toLowerCase(Locale.ROOT))) out.add(a);
        }
        return out;
    }

    static List<String> keepPlaces(List<String> before, List<String> now) {
        if (before == null || before.isEmpty()) return now;
        List<String> out = new ArrayList<>(now == null ? List.of() : now);
        Set<String> named = new HashSet<>();
        for (String p : out) named.add(placeName(p));
        for (String p : before) if (named.add(placeName(p))) out.add(p);
        return out;
    }

    /** A place's name: its entry up to the first dash, bracket or colon, in lower case. */
    private static String placeName(String place) {
        if (place == null) return "";
        return place.split("\\s[—–-]\\s|\\(|:")[0].trim().toLowerCase(Locale.ROOT);
    }

    /** A real change of rank, not the same rank reworded ("Mortal" to "Mortal (Uninitiated)"). */
    static boolean rankRose(String was, String now) {
        if (blank(was) || blank(now)) return false;
        // A cultivation level rises only up the ladder. A local play (2026-11-22) had the memory step write the sect
        // standing ("Novice Outer Disciple") where "Mortal" had been, which counted as a breakthrough and gave a spin.
        Integer from = StorySpin.position(was), to = StorySpin.position(now);
        if (from != null || to != null) return from != null && to != null && to > from;
        String a = was.trim().toLowerCase(Locale.ROOT), b = now.trim().toLowerCase(Locale.ROOT);
        return !a.contains(b) && !b.contains(a);
    }

    /** A System panel's breakthrough line: "Breakthrough: late Foundation Establishment to early Golden Core". */
    private static final Pattern PANEL_BREAKTHROUGH = Pattern.compile(
            "(?im)^[\\s*_]*Breakthrough[\\s*_]*:[\\s*_]*(.+?)\\s+(?:to|->|→)\\s+(.+?)[\\s*_.!]*$");

    /**
     * The rank the reply's own breakthrough panel names, when the keeper left the old one: story 30's keeper kept "late
     * Foundation Establishment" after a panel said early Golden Core, so the next fight was played at the old level. Only
     * when the player asked to break through and the balance covered what it needed, as breakthroughNote allows.
     */
    static StatusFields withPanelBreakthrough(Long storyId, StatusFields card, String scene, String input, String powerBefore) {
        if (card == null || blank(scene) || input == null || !BREAKTHROUGH_ASKED.matcher(input).find() || blank(powerBefore)) return card;
        Matcher was = MAIN_COUNT.matcher(powerBefore);
        Matcher needs = BREAKTHROUGH_NEEDS.matcher(powerBefore);
        if (!was.find() || !needs.find() || number(was.group(2)) < number(needs.group(1))) return card;
        Matcher panel = PANEL_BREAKTHROUGH.matcher(scene);
        String to = null;
        while (panel.find()) to = panel.group(2).trim();
        if (to == null || StorySpin.position(to) == null || !rankRose(card.rank(), to)) return card;
        log.info("Story {}: rank taken from the reply's breakthrough panel: {} (keeper wrote {})", storyId, to, card.rank());
        return new StatusFields(card.money(), card.items(), card.injuries(), to, card.power(), card.arts(), card.places());
    }

    /** The player's message asks to break through. */
    private static final Pattern BREAKTHROUGH_ASKED = Pattern.compile(
            "(?i)\\b(break ?through|breakthrough|advance to the|cross the threshold|level up)");

    /**
     * When the power's balance has reached what the next breakthrough needs: only the player chooses to break through (they
     * picked this on 2026-11-21). Tested on the real preset, the narrator broke through on its own in 6 of 8 runs when a
     * mission or a seclusion passed 100, though the world said he must choose.
     */
    static String breakthroughNote(String power, String input) {
        return breakthroughNote(power, input, null, null);
    }

    /**
     * rank and arts: a breakthrough past what the learned methods carry cannot happen, whatever the balance (the world's
     * rule; story 30 broke through to Foundation Establishment and Golden Core with a Profound method that stops at the 9th
     * layer, 2026-11-23).
     */
    static String breakthroughNote(String power, String input, String rank, List<String> arts) {
        return breakthroughNote(power, input, rank, arts, null, null);
    }

    /**
     * roseOn and today: one breakthrough a day, as the world's rules say (drained for a day after); story 30 broke through
     * six times on Day 12, once with hunters ramming the door.
     */
    static String breakthroughNote(String power, String input, String rank, List<String> arts, String roseOn, String today) {
        return breakthroughNote(power, input, rank, arts, roseOn, today, null);
    }

    static String breakthroughNote(String power, String input, String rank, List<String> arts, String roseOn, String today,
                                   String premise) {
        if (blank(power)) return null;
        Matcher was = MAIN_COUNT.matcher(power);
        Matcher needs = BREAKTHROUGH_NEEDS.matcher(power);
        if (!was.find() || !needs.find()) return null;
        int have = number(was.group(2)), cost = number(needs.group(1));
        Integer at = StorySpin.position(rank), cap = methodCapFor(arts, premise);
        boolean beyond = at != null && cap != null && at + 1 > cap;
        String reach = cap == null ? null : levelAt(cap);
        if (beyond) {
            String why = cap == 0
                    ? "they have no cultivation method yet (a method still being studied doesn't count), and in this world no "
                    + "breakthrough can happen without one, whatever their Qi Points"
                    : "their learned cultivation method carries them no further than the " + reach
                    + " (a method still being studied doesn't count yet), so no breakthrough can happen, whatever their Qi Points, "
                    + "until they have learned one that reaches further (" + StorySpin.methodPast(Math.max(cap, at)) + ")";
            if (input != null && BREAKTHROUGH_ASKED.matcher(input).find()) {
                return "They want to break through, but " + why + ". It fails before it starts: no Qi Points are spent, the rank "
                        + "stays, and the System says so in one line (\"Breakthrough requires a cultivation method that reaches further.\").";
            }
            if (have < cost) return null;
            return "Their balance (" + have + ") has reached the " + cost + " the next breakthrough needs, but " + why
                    + ". A panel, when shown, says \"Breakthrough: needs a method that reaches further\" beside what it needs.";
        }
        Integer roseDay = dayNumber(roseOn), todayNum = dayNumber(today);
        if (roseDay != null && roseDay.equals(todayNum)) {
            if (input != null && BREAKTHROUGH_ASKED.matcher(input).find()) {
                return "They want to break through, but they already broke through today (" + roseOn + ") and are drained until "
                        + "tomorrow, as the world's rules say: no breakthrough today, whatever their Qi Points. It fails before it "
                        + "starts: no Qi Points are spent, the rank stays, and the System says so in one line (\"Breakthrough requires a "
                        + "day of recovery.\").";
            }
            return null;
        }
        if (input != null && BREAKTHROUGH_ASKED.matcher(input).find()) {
            if (have < cost) {
                return "They want to break through, but have " + have + " of the " + cost + " needed: it cannot happen yet, "
                        + "and the System says so in one line.";
            }
            return "They choose to break through now: it costs exactly " + cost + " (" + have + " - " + cost + " = "
                    + (have - cost) + "), takes hours of undisturbed meditation, and the next row of numbers applies at once. "
                    + "If it succeeds, its System block has a line \"Next breakthrough needs: N\", N as the world's rules set it. "
                    + "It needs a safe place: with enemies present or a fight under way it cannot be done (they strike before "
                    + "anything starts: no Qi Points spent, the rank stays, and the System says so in one line). Anyone present "
                    + "who cultivates feels it unmistakably, the surge of Qi pulling at the air, and reacts strongly. Afterwards "
                    + "they are drained for the rest of the day.";
        }
        if (have < cost) return null;
        return "Their balance (" + have + ") has reached the " + cost + " the next breakthrough needs, but only the player "
                + "chooses to break through: they do not break through in this reply, not in meditation, training or "
                + "seclusion, and the points keep gathering past " + cost + ". A panel, when shown, says \"Breakthrough available\" "
                + "beside what it needs.";
    }

    /** How far the methods already learned carry the hero, as a position; one still being studied doesn't count yet. */
    private static final Pattern SPIN_TOTAL = Pattern.compile("(?i)(Daily spins?:[^\\n]*?total:?\\s*)(\\d+)");

    /** The reply with its spin total set to the count, or null when it has none or it is right already. */
    static String spinTotalFixed(String reply, int total) {
        if (reply == null) return null;
        Matcher m = SPIN_TOTAL.matcher(reply);
        boolean wrong = false;
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            if (Integer.parseInt(m.group(2)) != total) wrong = true;
            m.appendReplacement(out, Matcher.quoteReplacement(m.group(1) + total));
        }
        m.appendTail(out);
        return wrong ? out.toString() : null;
    }

    /** A world that allows no breakthrough without a cultivation method (Echoes: "With no method at all: ×0.5, and no breakthrough"). */
    private static final Pattern NO_METHOD_NO_BREAKTHROUGH = Pattern.compile(
            "(?i)(no method at all|without a (cultivation )?method)[^\\n]{0,40}no breakthrough|no breakthrough[^\\n]{0,40}without a (cultivation )?method");
    private static final Pattern A_METHOD = Pattern.compile("(?i)\\b(cultivation method|breathing art|method|sutra|scripture|canon|manual)\\b");

    /**
     * How far the learned methods carry, where having none counts too: in a world with no breakthrough without a method,
     * no method at all reaches only Mortal (story 33, 2026-11-23: Mortal to the 1st layer with "Method: none", because
     * no method gave no limit to check).
     */
    static Integer methodCapFor(List<String> arts, String premise) {
        Integer cap = usableMethodCap(arts);
        if (cap != null || premise == null || !NO_METHOD_NO_BREAKTHROUGH.matcher(premise).find()) return cap;
        boolean any = arts != null && arts.stream().anyMatch(a -> a != null && !STUDYING.matcher(a).find() && A_METHOD.matcher(a).find()
                && !a.toLowerCase(Locale.ROOT).contains("body tempering"));
        return any ? null : 0;
    }

    static Integer usableMethodCap(List<String> arts) {
        if (arts == null) return null;
        return StorySpin.methodCap(arts.stream().filter(a -> a != null && !STUDYING.matcher(a).find()).toList());
    }

    /** A position on the ladder as a level: 9 is "9th layer of Qi Condensation", 12 "late Foundation Establishment". */
    static String levelAt(int position) {
        if (position <= 0) return "Mortal";
        if (position <= 9) return ordinal(position) + " layer of Qi Condensation";
        int realm = (position - 10) / 3, stage = (position - 10) % 3;
        if (realm >= REALMS.size() - 1) return "highest realm";
        return List.of("early", "middle", "late").get(stage) + " " + REALMS.get(realm + 1);
    }

    /**
     * A rise past what the learned methods carry is refused: the rank stays where it was (story 30's narrator broke
     * through to Golden Core with a Profound method). The note beside the message should stop the narrator first.
     */
    static StatusFields withinMethodReach(Long storyId, StatusFields was, StatusFields card) {
        return withinMethodReach(storyId, was, card, null);
    }

    static StatusFields withinMethodReach(Long storyId, StatusFields was, StatusFields card, String premise) {
        if (was == null || card == null) return card;
        Integer from = StorySpin.position(was.rank()), to = StorySpin.position(card.rank()), cap = methodCapFor(was.arts(), premise);
        if (from == null || to == null || cap == null || to <= from || to <= cap) return card;
        log.warn("Story {}: a rise to {} refused: the methods learned reach only the {}", storyId, card.rank(), levelAt(cap));
        return new StatusFields(card.money(), card.items(), card.injuries(), was.rank(), card.power(), card.arts(), card.places());
    }

    /** A second rise on the day of the last one is refused (drained for a day after, as the worlds' rules say). */
    static StatusFields oncePerDay(Long storyId, StatusFields was, StatusFields card, String roseOn, String today) {
        if (was == null || card == null) return card;
        Integer from = StorySpin.position(was.rank()), to = StorySpin.position(card.rank()), rose = dayNumber(roseOn);
        if (from == null || to == null || to <= from || rose == null || !rose.equals(dayNumber(today))) return card;
        log.warn("Story {}: a second breakthrough on {} refused ({} to {})", storyId, today, was.rank(), card.rank());
        return new StatusFields(card.money(), card.items(), card.injuries(), was.rank(), card.power(), card.arts(), card.places());
    }

    /** Words by which the player moves time on to a new day. */
    private static final Pattern NEW_DAY = Pattern.compile(
            "(?i)\\b(next|tomorrow|morning|dawn|wake|waking|woke|slept|go to sleep|fall asleep|sleep until|sleep through|"
                    + "seclu\\w*|days|weeks?|later|skip)\\b");

    /**
     * The day a training gain belongs to: the reply's own date, unless the reply ran on past midnight while the player
     * never moved time, in which case it is the day the session began. Story 24: "keep practising for three more hours,
     * well past midnight" gave the next day's training as well, though the world says a session counts for the day it began.
     */
    static String trainingDay(String started, String day, String input) {
        if (day == null) return started;
        if (started == null || started.equals(day) || (input != null && NEW_DAY.matcher(input).find())) return day;
        return started;
    }

    /** A change that is a day's training or practice, not seclusion, missions or stones. */
    static boolean isTraining(PowerChange c) {
        return isTraining(c, null);
    }

    /** The day's training rate in the count ("training 4/day"). */
    private static final Pattern TRAINING_RATE = Pattern.compile("(?i)\\btraining\\s*:?\\s*(\\d+)\\s*/\\s*day");

    /**
     * The same, knowing the count: a mission's reward isn't a day's training even when its choice was to train, and nor
     * is a gain to the main count larger than one day's rate. Story 26: "The Arena Challenge: aggressive training", +60
     * Qi Points, was dropped as a second training on the day, and the player stood at 349 of 400 while the story said 425.
     */
    static boolean isTraining(PowerChange c, String power) {
        if (c == null) return false;
        String text = (nonNull(c.why()) + " " + nonNull(c.quote()) + " " + nonNull(c.counter())).toLowerCase(Locale.ROOT);
        if (!(text.contains("train") || text.contains("practi")) || text.contains("seclu")) return false;
        if (text.contains("reward") || text.contains("mission")) return false;
        if (power != null && c.change() != null) {
            Matcher main = MAIN_COUNT.matcher(power);
            Matcher rate = TRAINING_RATE.matcher(power);
            if (main.find() && rate.find() && main.group(1).trim().equalsIgnoreCase(nonNull(c.counter()).trim())
                    && c.change() > number(rate.group(1))) {
                return false;
            }
        }
        return true;
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }

    /**
     * Training counts once a day: a training change on a day that already had one is dropped, and so is a second training
     * change for the same counter in one exchange (story 21 counted an evening and then a night session).
     */
    static List<PowerChange> trainingOncePerDay(Long storyId, List<PowerChange> changes, String trainedOn, String day) {
        return trainingOncePerDay(storyId, changes, trainedOn, null, day, null);
    }

    /**
     * The same, for a reply that ran from {@code started} to {@code day}: each day it covered that wasn't trained on yet
     * may have its own training. Story 26: a four-day time skip of work and meditation kept one day and dropped three.
     * {@code power} is the count before the reply, for telling a mission's reward from a day's training.
     */
    static List<PowerChange> trainingOncePerDay(Long storyId, List<PowerChange> changes, String trainedOn, String started,
                                                String day, String power) {
        if (changes == null) return List.of();
        int allowed = trainingDays(trainedOn, started, day);
        List<PowerChange> kept = new ArrayList<>();
        Map<String, Integer> trained = new HashMap<>();
        for (PowerChange c : changes) {
            if (isTraining(c, power)) {
                String counter = nonNull(c.counter()).trim().toLowerCase(Locale.ROOT);
                if (trained.merge(counter, 1, Integer::sum) > allowed) {
                    log.info("Story {}: dropped a second training gain on {}: {} {} ({})", storyId, day, c.change(), c.counter(), c.why());
                    continue;
                }
            }
            kept.add(c);
        }
        return kept;
    }

    /** How many days' training a reply from {@code started} to {@code day} may give, leaving out days already trained on. */
    static int trainingDays(String trainedOn, String started, String day) {
        Integer from = dayNumber(started), to = dayNumber(day), done = dayNumber(trainedOn);
        if (from == null || to == null || to <= from) return day != null && day.equals(trainedOn) ? 0 : 1;
        int first = done == null ? from : Math.max(from, done + 1);
        return Math.max(0, to - first + 1);
    }

    /** A numbered item line in a listing ("1. Basic Ironwood Dagger (x1) - 40 Qi Points"). */
    private static final Pattern LISTED_ITEM = Pattern.compile("^\\s*\\d+\\.\\s+\\S.*");

    /** The System shop's listing in a reply: a line naming the shop and the numbered items under it, or null. */
    static String shopListing(String scene) {
        if (scene == null) return null;
        String[] lines = scene.split("\n");
        String found = null;
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].toLowerCase(Locale.ROOT).contains("shop") || lines[i].length() > 80) continue;
            List<String> items = new ArrayList<>();
            int j = i + 1;
            while (j < lines.length && (LISTED_ITEM.matcher(lines[j]).matches() || (items.isEmpty() && lines[j].isBlank()))) {
                if (!lines[j].isBlank()) items.add(lines[j].trim());
                j++;
            }
            if (!items.isEmpty()) found = lines[i].trim() + "\n" + String.join("\n", items);
        }
        return found;
    }

    /**
     * The status a rewind restores. A snapshot from before the power count existed has none, so the current count stays
     * rather than vanishing; a snapshot with its own count brings that back. Arts are kept the same way.
     */
    static StatusFields keepPower(StatusFields was, StatusFields now) {
        if (was == null || now == null) return was;
        StatusFields out = was;
        if (blank(was.power()) && !blank(now.power())) out = out.withPower(now.power());
        if (was.arts() == null && now.arts() != null) out = out.withArts(now.arts());
        if (was.places() == null && now.places() != null) out = out.withPlaces(now.places());
        return out;
    }

    /**
     * A change to the character himself, never a thing he carries (story 34, 2026-11-23: a spin's "spiritual root one step
     * better (training and seclusion ×1.3)" was listed among the items; the root lives on the power line).
     */
    private static final Pattern NOT_AN_ITEM = Pattern.compile("(?i)spiritual root|\\broot one step|training and seclusion ×|\\bbody tempering\\b");

    static StatusFields cleanStatus(StatusFields s) {
        List<String> items = s.items() == null ? List.of() : s.items().stream().filter(x -> !blank(x) && !NOT_AN_ITEM.matcher(x).find())
                .map(String::trim).toList();
        List<String> injuries = s.injuries() == null ? List.of() : s.injuries().stream().filter(x -> !blank(x)).map(String::trim).toList();
        String rank = blank(s.rank()) || "none".equalsIgnoreCase(s.rank().trim()) ? null : s.rank().trim();
        String power = blank(s.power()) || "none".equalsIgnoreCase(s.power().trim()) ? null : s.power().trim();
        List<String> arts = s.arts() == null ? null : s.arts().stream().filter(x -> !blank(x) && !"none".equalsIgnoreCase(x.trim()))
                .map(String::trim).toList();
        List<String> places = s.places() == null ? null : s.places().stream().filter(x -> !blank(x) && !"none".equalsIgnoreCase(x.trim()))
                .map(String::trim).toList();
        return new StatusFields(blank(s.money()) ? "none" : s.money().trim(), items, injuries, rank, power, arts, places);
    }

    /**
     * The memory keeper and the suggester in one request. An unreadable or failed reply gets one more try, since losing it
     * loses both the memory and the suggestions; a used-up quota doesn't, as another try would fail the same way.
     */
    private MemoryUpdate keeperTwice(DtStory story, String role, String prompt, String user, Map<String, Object> schema, int tokens) {
        for (int attempt = 1; ; attempt++) {
            try {
                return gemini.json(story.getAiModel(), role, prompt, user, schema, MemoryUpdate.class, tokens);
            } catch (BusinessException e) {
                if (attempt >= 2 || e.getStatus() == HttpStatus.TOO_MANY_REQUESTS) throw e;
                log.warn("Story {}: memory and suggestions failed, trying once more: {}", story.getId(), e.getMessage());
            }
        }
    }

    // ----- The hidden director -----

    /**
     * The plot is planned after the player's first turn, so it shapes the story from the start; after that it is reviewed
     * about every 6 turns (a turn is two messages), so it keeps up when the story moves faster than planned.
     */
    private static final int ARC_FIRST_SEQ = 3;
    private static final int ARC_EVERY_SEQ = 12;
    // 4500 before each beat carried what it reveals (2026-11-23)
    private static final int DIRECTOR_TOKENS = 6000;

    /** Plans the first arc, or reviews the current one, when the hidden arc is on and one is due. A failure never matters. */
    private void planArc(Long storyId, int seq) {
        DtStory story = stories.findById(storyId).orElse(null);
        if (story == null || story.isAiOnly()) return;
        StoryExtras x = extrasOf(story);
        if (!x.hiddenArc()) return;
        String why = x.ledgerOrEmpty().directorDue();
        if (!directorRunsNow(x.arc(), x.arcSeq(), seq, why)) return;
        boolean hasCards = !characters.findByStoryIdOrderByIdAsc(storyId).isEmpty();
        List<StoryCast.Card> cardsBefore = hasCards ? cardsOf(storyId) : List.of();
        try {
            String motives = presetOf(story).map(Preset::motives).orElse(null);
            String secrets = secretsOf(story);
            StringBuilder user = new StringBuilder("# The world (creator's prompt)\n").append(premiseOf(story))
                    .append(blank(motives) ? "" : "\n\n# What the characters show of their secrets (the narrator knows only this)\n" + motives)
                    .append(blank(secrets) ? "" : "\n\n# Secrets behind the story (the creator's plan; only you know them)\n" + secrets)
                    .append("\n\n# The player's character\n").append(story.getAvatarName())
                    .append(blank(story.getAvatarProfile()) ? "" : ": " + story.getAvatarProfile())
                    .append("\n\n").append(memoryBlock(storyId, Reader.DIRECTOR))
                    .append("\n\n# Latest scenes\n").append(recentText(story, 8));
            if (x.arc() != null) {
                user.append("\n\n# Current secret arc (planned ").append((seq - (x.arcSeq() == null ? 0 : x.arcSeq())) / 2)
                        .append(" turns ago)\n").append(GameDefs.write(x.arc()))
                        .append("\n\nDecide: keep, advance, park or (only once it has ended) replace it, and return the whole arc.");
            } else {
                user.append("\n\nThere is no arc yet. Plan one (action \"new\").");
            }
            if (why != null) user.append("\n\nYou are called now because of ").append(why).append(".");
            String knownToday = later(lastPanelDate(messages.findByStoryIdOrderBySeqAsc(storyId)), x.ledgerOrEmpty().today());
            if (knownToday != null) user.append("\n\nToday is ").append(knownToday).append(".");
            user.append("\n\n").append(paceNote(x.ledgerOrEmpty(), knownToday));
            if (!blank(x.ledgerOrEmpty().role())) user.append("\n\nHis role now: ").append(x.ledgerOrEmpty().role()).append(".");
            List<String> known = x.ledgerOrEmpty().known();
            user.append("\n\nWhat the player knows so far of what is going on: ")
                    .append(known == null || known.isEmpty() ? "nothing yet" : String.join("; ", known));
            if (x.arc() != null && x.arc().ended()) {
                user.append("\n\nThe current plot has ended: every beat has happened and its answer was shown. Plan the next one (action \"replace\").");
            }
            user.append(worldEntriesNote(storyId));
            String deals = story.isAiOnly() ? dealsForDirector(x.ledgerOrEmpty(), null) : dealsForDirector(x.ledgerOrEmpty(), knownToday);
            if (deals != null) user.append("\n\n").append(deals);
            String loose = looseList(x.ledgerOrEmpty());
            if (loose != null) {
                user.append("\n\n# Unexplained to the player so far\n").append(loose).append("\nAnswer each: decide its cause now, "
                        + "fitting the plot, and have the coming beats' reveals or an event soon show it plainly (a witness, a confession, "
                        + "evidence found), never left hanging.");
            }
            List<String> openLeads = x.ledgerOrEmpty().leads();
            user.append("\n\nOpen leads now: ").append(openLeads == null || openLeads.isEmpty() ? "none yet" : String.join("; ", openLeads));
            if (hasCards) {
                String decide = StoryCast.toDecide(cardsOf(storyId));
                if (decide != null) user.append("\n\n").append(decide);
                String outgrown = outgrownNote(story.getAvatarName(), x.status() == null ? null : x.status().rank(), cardsOf(storyId), seq);
                if (outgrown != null) user.append("\n\n").append(outgrown);
            }
            String directorPrompt = StoryPrompts.DIRECTOR + (hasCards ? StoryPrompts.DIRECTOR_PEOPLE : "");
            DirectorReply reply = gemini.json(story.getAiModel(), "story-director", directorPrompt, user.toString(), ARC_SCHEMA,
                    DirectorReply.class, DIRECTOR_TOKENS);
            if (reply == null || reply.beats() == null || reply.beats().isEmpty()) return;
            // AI-only: the director's plot as it gave it, its own rules in its prompt; no code locking
            ArcPlan plan = story.isAiOnly()
                    ? started(reply.arc().withBeatFromOne(), reply.action() == null ? "keep" : reply.action(),
                            x.arc() == null || x.arc().startedSeq() == null || !x.arc().title().equals(reply.title()) ? seq : x.arc().startedSeq())
                    : lockedPlot(storyId, x.arc(), reply.arc().withBeatFromOne(), why, reply.parkedLead(), seq);
            // A break's cause must already be in the story: a want or secret on the person's card before this reply changed
            // anything, or someone stronger behind the plot
            java.util.function.Predicate<String> wantOnCard = by -> {
                StoryCast.Card c = StoryCast.find(cardsBefore, by);
                return c != null && (!blank(c.want) || !blank(c.secret));
            };
            boolean hand = !blank(plan.antagonist());
            // A plot left unfinished waits as a lead, so it can come back
            String parkedLead = x.arc() != null && !x.arc().ended() && "park".equals(plan.action()) ? cut(reply.parkedLead().trim(), 300) : null;
            if (parkedLead != null) log.info("Story {}: \"{}\" parked as a lead: {}", storyId, x.arc().title(), parkedLead);
            tx.executeWithoutResult(status -> stories.findById(storyId).ifPresent(s -> {
                if (hasCards) {
                    List<StoryCast.Card> cards = cardsOf(storyId);
                    List<StoryCast.Card> gone = StoryCast.applyDirector(storyId, cards, reply.strangers(), reply.spread(), reply.people());
                    saveCards(s, cards, gone);
                }
                saveWorld(s, seq, reply.world(), "director");
                StoryExtras now = extrasOf(s);
                s.setExtras(GameDefs.write(new StoryExtras(now.status(), now.contract(), now.contractsDone(), now.board(), now.boardSeq(),
                        now.hiddenArc(), plan, seq, withDealFates(storyId, withParkedLead(leadsFrom(now.ledgerOrEmpty().withDirectorDue(null),
                        reply.leads()), parkedLead), reply.dealFates(), knownToday, wantOnCard, hand, s.isAiOnly()))));
                stories.save(s);
            }));
            log.info("Story {}: hidden arc {} at seq {}{}: \"{}\", beat {}", storyId, plan.action(), seq,
                    why == null ? "" : " (" + why + ")", plan.title(), plan.currentBeat());
        } catch (RuntimeException e) {
            log.warn("Story {}: hidden arc not planned: {}", storyId, e.getMessage());
        }
    }

    /** The last few messages as plain text, the player's prefixed with their character's name. */
    private String recentText(DtStory story, int count) {
        List<DtStoryMessage> all = messages.findByStoryIdOrderBySeqAsc(story.getId());
        String[] pov = povTrack(all, story.getAvatarName());
        List<String> lines = new ArrayList<>();
        for (int i = Math.max(0, all.size() - count); i < all.size(); i++) {
            DtStoryMessage m = all.get(i);
            lines.add(PLAYER.equals(m.getRole()) ? playerLine(story.getAvatarName(), pov[i], m.getContent())
                    : (pov[i] == null ? "Narrator: " : "Narrator (from " + pov[i] + "'s point of view): ") + m.getContent());
        }
        return String.join("\n\n", lines);
    }

    // ----- The guild board -----

    private static final int BOARD_TOKENS = 1500;

    /**
     * /board: the guild's contracts, written from the story in one request. Shown as a panel; no narrator reply, no memory
     * change, and the player's last suggestions stay.
     */
    private StoryTurn boardTurn(DtStory story, String input, DtStoryMessage existingPlayer, Consumer<String> onDelta,
                                List<DtStoryMessage> all, int playerSeq, String snapshot) {
        StoryExtras x = extrasOf(story);
        StringBuilder user = new StringBuilder("# The world (creator's prompt)\n").append(premiseOf(story))
                .append("\n\n# The player's character\n").append(story.getAvatarName())
                .append("\n\n").append(memoryBlock(story.getId()))
                .append("\n\n# Latest scenes\n").append(recentText(story, 6));
        String arc = arcNotes(story);
        if (arc != null) user.append("\n\n").append(arc);
        Board board = gemini.json(story.getAiModel(), "story-board", StoryPrompts.BOARD, user.toString(), BOARD_SCHEMA, Board.class, BOARD_TOKENS);
        if (board == null) throw unavailableBoard();
        List<Contract> numbered = new ArrayList<>();
        if (board.available() && board.contracts() != null) {
            for (Contract c : board.contracts()) {
                if (c == null || blank(c.title())) continue;
                numbered.add(new Contract(numbered.size() + 1, c.title().trim(), c.rank(), c.reward(), c.danger(), c.client(), c.details()));
                if (numbered.size() == 5) break;
            }
        }
        Board shown = new Board(board.available() && !numbered.isEmpty(), board.place(), board.reason(), numbered);
        String text = boardPanel(shown);
        onDelta.accept(text);
        List<String> suggested = latestSuggestions(all);
        DtStoryMessage[] saved = new DtStoryMessage[2];
        tx.executeWithoutResult(status -> {
            DtStoryMessage player = existingPlayer != null ? existingPlayer : newMessage(story, playerSeq, PLAYER, STORY, input);
            player.setStateBefore(snapshot);
            saved[0] = messages.save(player);
            saved[1] = messages.save(narratorMessage(story, playerSeq + 1, STORY, text, suggested));
            stories.findById(story.getId()).ifPresent(s -> {
                StoryExtras now = extrasOf(s);
                s.setExtras(GameDefs.write(new StoryExtras(now.status(), now.contract(), now.contractsDone(), shown, playerSeq + 1,
                        now.hiddenArc(), now.arc(), now.arcSeq(), now.ledger())));
                stories.save(s);
            });
        });
        return new StoryTurn(List.of(toMessage(saved[0]), toMessage(saved[1])), suggested);
    }

    private static String boardPanel(Board board) {
        StringBuilder out = new StringBuilder(BAR).append("\nGUILD BOARD").append(blank(board.place()) ? "" : " — " + board.place().trim());
        if (!board.available()) {
            out.append("\n\n").append(blank(board.reason()) ? "There is no guild board here." : board.reason().trim());
        } else {
            for (Contract c : board.contracts()) {
                out.append("\n\n").append(c.number()).append(". **").append(c.title()).append("**")
                        .append("\nRank: ").append(c.rank()).append(" · Reward: ").append(c.reward()).append(" · Danger: ").append(c.danger())
                        .append("\nClient: ").append(c.client())
                        .append("\n").append(c.details());
            }
            out.append("\n\nType /take and a number to take a contract, such as /take 2.");
        }
        return out.append("\n").append(BAR).toString();
    }

    /** /take N: makes that contract from the last board active and sets the goal. */
    private Contract takeContract(DtStory story, String arg) {
        StoryExtras x = extrasOf(story);
        if (x.board() == null || !x.board().available() || x.board().contracts() == null || x.board().contracts().isEmpty()) {
            throw bad("Open the guild board first with /board, then take a contract with /take and its number.");
        }
        int n;
        try {
            n = Integer.parseInt(arg.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            throw bad("Add the contract's number, such as /take 2.");
        }
        Contract chosen = x.board().contracts().stream().filter(c -> c.number() != null && c.number() == n).findFirst()
                .orElseThrow(() -> bad("The board has no contract " + n + "."));
        tx.executeWithoutResult(status -> stories.findById(story.getId()).ifPresent(s -> {
            StoryExtras now = extrasOf(s);
            s.setExtras(GameDefs.write(new StoryExtras(now.status(), chosen, now.contractsDone(), now.board(), now.boardSeq(),
                    now.hiddenArc(), now.arc(), now.arcSeq(), now.ledger())));
            stories.save(s);
            saveGoal(s, "Complete the guild contract \"" + chosen.title() + "\" for " + chosen.client() + ".");
        }));
        // The narrator reads the extras from this entity too.
        story.setExtras(stories.findById(story.getId()).map(DtStory::getExtras).orElse(story.getExtras()));
        return chosen;
    }

    private static BusinessException unavailableBoard() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "The guild board couldn't be written. Try again.");
    }

    // ----- Extras: read and write -----

    /**
     * An AI-only story has no director, whatever its saved extras say (the player, 2026-11-24, after ooc.ai: "the director
     * is becoming more problem than the story itself"). Every director path (planning, beats for the narrator, the plot
     * event for the memory step, the settings switch) reads hiddenArc from here, so this one place turns them all off,
     * story 51's saved plan included. docs/games/story/08-no-director.md.
     */
    static StoryExtras directorOff(DtStory story, StoryExtras x) {
        if (story == null || !story.isAiOnly() || !x.hiddenArc()) return x;
        return new StoryExtras(x.status(), x.contract(), x.contractsDone(), x.board(), x.boardSeq(), false, x.arc(), x.arcSeq(), x.ledger());
    }

    private StoryExtras extrasOf(DtStory story) {
        if (story == null) return StoryExtras.empty();
        if (blank(story.getExtras())) return directorOff(story, StoryExtras.empty());
        try {
            StoryExtras x = GameDefs.read(story.getExtras(), StoryExtras.class);
            return directorOff(story, x == null ? StoryExtras.empty() : x);
        } catch (RuntimeException e) {
            log.warn("Story {}: unreadable extras, starting fresh: {}", story.getId(), e.getMessage());
            return StoryExtras.empty();
        }
    }

    private StoryStatus statusView(DtStory story) {
        StoryExtras x = extrasOf(story);
        StatusFields s = x.status();
        String rankLabel = presetOf(story).map(Preset::rankLabel).filter(l -> !blank(l)).orElse("Rank");
        return new StoryStatus(s == null ? null : s.money(), s == null || s.items() == null ? List.of() : s.items(),
                s == null || s.injuries() == null ? List.of() : s.injuries(), s == null ? null : s.rank(), x.contract(), x.contractsDone(),
                hasGuildBoard(story), rankLabel, s == null || s.arts() == null ? List.of() : s.arts(), s == null ? null : s.power(),
                x.ledgerOrEmpty().role());
    }

    /** The scene pictures a story can show: tag key → picture URL. */
    private static Map<String, String> imagesOf(DtStory story) {
        Map<String, String> out = new LinkedHashMap<>();
        StoryPresets.find(story.getPreset()).ifPresent(p -> p.images()
                .forEach(i -> out.put(i.key(), "/story-images/" + p.key() + "/" + i.file())));
        return out;
    }

    /** Long stories: the oldest long-term memories are merged into a few day-level summaries. */
    private void rollUp(Long storyId) {
        List<DtStoryMemory> longTerm = memories.findByStoryIdOrderBySeqAscIdAsc(storyId).stream().filter(m -> LONG.equals(m.getKind())).toList();
        if (longTerm.size() <= LONG_TERM_ROLL_UP_AT) return;
        List<DtStoryMemory> oldest = longTerm.subList(0, LONG_TERM_ROLL_UP_BATCH);
        StringBuilder text = new StringBuilder("Merge these story memories, in order, into 3 to 5 memories, one per day or stretch of the story. "
                + "Title each with the day and time of day (such as \"DAY 3 Dawn\") and write 4 sentences each.\n");
        for (DtStoryMemory m : oldest) text.append("\n- ").append(blank(m.getTitle()) ? "" : m.getTitle() + ": ").append(m.getEntry());
        MergedMemories merged = gemini.json(stories.findById(storyId).map(DtStory::getAiModel).orElse(null), "story-memory-merge", "You condense the memory of an interactive story.", text.toString(),
                MERGE_SCHEMA, MergedMemories.class, KEEPER_TOKENS);
        if (merged == null || merged.memories() == null || merged.memories().isEmpty()) return;
        List<Long> ids = oldest.stream().map(DtStoryMemory::getId).toList();
        int lastSeq = oldest.get(oldest.size() - 1).getSeq();
        tx.executeWithoutResult(status -> {
            DtStory story = stories.findById(storyId).orElse(null);
            if (story == null) return;
            memories.deleteAllById(ids);
            for (MergedMemory mm : merged.memories()) {
                if (mm == null || blank(mm.summary())) continue;
                DtStoryMemory m = new DtStoryMemory();
                m.setStory(story);
                m.setSeq(lastSeq);
                m.setKind(LONG);
                m.setTitle(blank(mm.title()) ? null : cut(mm.title().trim(), 150));
                m.setEntry(mm.summary().trim());
                memories.save(m);
            }
        });
        log.info("Story {}: rolled {} long-term memories into {}", storyId, ids.size(), merged.memories().size());
    }

    // ----- Memory storage -----

    /**
     * Adds or updates one relationship. The role in brackets doesn't matter, and neither does learning more of a name: "Yuki
     * (Healer)" and "Yuki Minase (Healer)" are the same person, and the entry keeps the fuller name.
     */
    private void saveRelationship(DtStory story, String name, String line) {
        String key = baseName(name);
        List<DtStoryEntry> all = entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), RELATIONSHIP);
        DtStoryEntry e = all.stream().filter(x -> baseName(x.getName()).equalsIgnoreCase(key)).findFirst()
                .or(() -> all.stream().filter(x -> sameCharacter(baseName(x.getName()), key)).findFirst())
                .orElseGet(() -> {
                    DtStoryEntry n = new DtStoryEntry();
                    n.setStory(story);
                    n.setKind(RELATIONSHIP);
                    n.setStatus("active");
                    return n;
                });
        String old = e.getName() == null ? null : baseName(e.getName());
        e.setName(old != null && old.length() > key.length() ? old + roleOf(name, e.getName()) : name);
        e.setBody(line);
        e.setKnown(line);
        entries.save(e);
    }

    /**
     * Someone listed by a description before their name was known ("Spear Woman (Leader)") is now named ("Kaede Shirogane"). The
     * old entry takes the new name, so saveRelationship updates it instead of adding a second one. If the named person already
     * has an entry too, the described one is the duplicate and goes.
     */
    private void renameRelationship(DtStory story, String formerly, String name) {
        String from = baseName(formerly);
        String to = baseName(name);
        if (from.isEmpty() || from.equalsIgnoreCase(to)) return;
        List<DtStoryEntry> all = entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), RELATIONSHIP);
        DtStoryEntry described = all.stream().filter(x -> baseName(x.getName()).equalsIgnoreCase(from)).findFirst().orElse(null);
        if (described == null) return;
        boolean namedExists = all.stream().anyMatch(x -> x != described
                && (baseName(x.getName()).equalsIgnoreCase(to) || sameCharacter(baseName(x.getName()), to)));
        log.info("Story {}: relationship \"{}\" is now \"{}\"{}", story.getId(), described.getName(), name,
                namedExists ? " (already listed, removing the duplicate)" : "");
        if (namedExists) {
            entries.delete(described);
        } else {
            described.setName(name);
            entries.save(described);
        }
        entries.flush();
    }

    /** "Yuki Minase (Healer)" → "Yuki Minase". */
    private static String baseName(String name) {
        return name.replaceAll("\\s*\\(.*\\)\\s*$", "").trim();
    }

    /** The " (Role)" part of name, or of fallback when name has none. */
    private static String roleOf(String name, String fallback) {
        String role = name.length() > baseName(name).length() ? name.substring(baseName(name).length()) : "";
        if (role.isBlank() && fallback != null) role = fallback.substring(baseName(fallback).length());
        return role.isBlank() ? "" : " " + role.trim();
    }

    /** One name is the other with more words, such as "Yuki" and "Yuki Minase", or "Ren" and "Captain Ren". */
    private static boolean sameCharacter(String a, String b) {
        List<String> x = List.of(a.toLowerCase(Locale.ROOT).split("\\s+"));
        List<String> y = List.of(b.toLowerCase(Locale.ROOT).split("\\s+"));
        if (x.isEmpty() || y.isEmpty() || x.get(0).isEmpty() || y.get(0).isEmpty()) return false;
        return x.size() <= y.size() ? y.containsAll(x) : x.containsAll(y);
    }

    /** Adds an open thread, or updates the one with the same name. */
    private void saveThread(DtStory story, String name, String line) {
        DtStoryEntry e = entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), THREAD).stream()
                .filter(x -> x.getName().equalsIgnoreCase(name)).findFirst().orElseGet(() -> {
                    DtStoryEntry n = new DtStoryEntry();
                    n.setStory(story);
                    n.setKind(THREAD);
                    n.setStatus("open");
                    return n;
                });
        e.setName(name);
        e.setBody(line);
        e.setKnown(line);
        entries.save(e);
    }

    /** A thread the story answered or ended leaves the list. */
    private void resolveThread(DtStory story, String name) {
        entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), THREAD).stream()
                .filter(x -> x.getName().equalsIgnoreCase(name)).forEach(e -> {
                    log.info("Story {}: thread \"{}\" resolved", story.getId(), e.getName());
                    entries.delete(e);
                });
    }

    private void saveGoal(DtStory story, String goal) {
        DtStoryEntry e = entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), GOAL).stream().findFirst().orElseGet(() -> {
            DtStoryEntry n = new DtStoryEntry();
            n.setStory(story);
            n.setKind(GOAL);
            n.setName("Goal");
            n.setStatus("active");
            return n;
        });
        e.setBody(goal);
        e.setKnown(goal);
        entries.save(e);
    }

    private String goalOf(Long storyId) {
        return entries.findByStoryIdAndKindOrderByIdAsc(storyId, GOAL).stream().map(DtStoryEntry::getBody).findFirst().orElse(null);
    }

    private MemorySnapshot snapshot(Long storyId) {
        List<Long> temporaryIds = memories.findByStoryIdOrderBySeqAscIdAsc(storyId).stream()
                .filter(m -> TEMP.equals(m.getKind())).map(DtStoryMemory::getId).toList();
        List<RelationshipSnap> rels = entries.findByStoryIdAndKindOrderByIdAsc(storyId, RELATIONSHIP).stream()
                .map(e -> new RelationshipSnap(e.getName(), e.getBody())).toList();
        List<RelationshipSnap> threads = entries.findByStoryIdAndKindOrderByIdAsc(storyId, THREAD).stream()
                .map(e -> new RelationshipSnap(e.getName(), e.getBody())).toList();
        List<RelationshipSnap> cards = characters.findByStoryIdOrderByIdAsc(storyId).stream()
                .map(e -> new RelationshipSnap(e.getName(), e.getCard())).toList();
        return new MemorySnapshot(temporaryIds, rels, goalOf(storyId), stories.findById(storyId).map(DtStory::getExtras).orElse(null),
                threads, cards);
    }

    /** Puts the Temporary batch, relationships and goal back the way they were before a turn. */
    private void restore(DtStory story, MemorySnapshot snap) {
        if (snap == null) return;
        Long storyId = story.getId();
        List<Long> keep = snap.temporaryIds() == null ? List.of() : snap.temporaryIds();
        for (DtStoryMemory m : memories.findByStoryIdOrderBySeqAscIdAsc(storyId)) {
            boolean wasTemporary = keep.contains(m.getId());
            if (wasTemporary && !TEMP.equals(m.getKind())) {
                m.setKind(TEMP);
                memories.save(m);
            } else if (!wasTemporary && TEMP.equals(m.getKind())) {
                memories.delete(m);
            }
        }
        entries.findByStoryIdAndKindOrderByIdAsc(storyId, RELATIONSHIP).forEach(entries::delete);
        entries.flush();
        if (snap.relationships() != null) for (RelationshipSnap r : snap.relationships()) saveRelationship(story, r.name(), r.line());
        entries.findByStoryIdAndKindOrderByIdAsc(storyId, GOAL).forEach(entries::delete);
        entries.flush();
        if (snap.goal() != null) saveGoal(story, snap.goal());
        // Snapshots from before threads existed have none; the threads then stay as they are.
        if (snap.threads() != null) {
            entries.findByStoryIdAndKindOrderByIdAsc(storyId, THREAD).forEach(entries::delete);
            entries.flush();
            for (RelationshipSnap t : snap.threads()) saveThread(story, t.name(), t.line());
        }
        // The people as they were: what an undone turn taught them is undone with it. Older snapshots keep today's cards.
        if (snap.cards() != null) {
            characters.findByStoryIdOrderByIdAsc(storyId).forEach(characters::delete);
            characters.flush();
            putCards(story, snap.cards());
        }
        if (snap.extras() != null) {
            // Everything goes back except the player's own switch for the hidden arc.
            DtStory current = stories.findById(storyId).orElse(story);
            boolean hiddenArc = extrasOf(current).hiddenArc();
            StoryExtras read = GameDefs.read(snap.extras(), StoryExtras.class);
            StoryExtras was = read == null ? StoryExtras.empty() : read;
            String restored = GameDefs.write(new StoryExtras(keepPower(was.status(), extrasOf(current).status()), was.contract(), was.contractsDone(), was.board(), was.boardSeq(),
                    hiddenArc, was.arc(), was.arcSeq(), was.ledger()));
            current.setExtras(restored);
            stories.save(current);
            story.setExtras(restored);
        }
    }

    private StoryRecords recordsView(Long storyId) {
        List<DtStoryMemory> all = memories.findByStoryIdOrderBySeqAscIdAsc(storyId);
        List<MemoryItem> longTerm = new ArrayList<>(all.stream().filter(m -> LONG.equals(m.getKind()))
                .map(m -> new MemoryItem(m.getId(), m.getSeq(), m.getTitle(), m.getEntry())).toList());
        // Newest first, as ooc.ai lists them.
        java.util.Collections.reverse(longTerm);
        List<MemoryItem> temporary = all.stream().filter(m -> TEMP.equals(m.getKind()))
                .map(m -> new MemoryItem(m.getId(), m.getSeq(), m.getTitle(), m.getEntry())).toList();
        List<RelationshipItem> rels = entries.findByStoryIdAndKindOrderByIdAsc(storyId, RELATIONSHIP).stream()
                .map(e -> new RelationshipItem(e.getId(), e.getName(), e.getBody())).toList();
        List<ThreadItem> threads = entries.findByStoryIdAndKindOrderByIdAsc(storyId, THREAD).stream()
                .map(e -> new ThreadItem(e.getId(), e.getName(), e.getBody())).toList();
        return new StoryRecords(longTerm, temporary, rels, goalOf(storyId), threads);
    }

    // ----- JSON schemas for Gemini -----

    private static final Map<String, Object> SUGGESTIONS_SCHEMA = obj(Map.of(
            "suggestions", Map.of("type", "array", "items", Map.of("type", "string"))), List.of("suggestions"));

    /** What makes someone feel alive (StoryDtos.PersonLife). Defined before the schemas that use it. */
    private static final Map<String, Object> LIFE = obj(ordered(
            "sex", Map.of("type", "string"), "age", Map.of("type", "string"), "origin", Map.of("type", "string"),
            "voice", Map.of("type", "string"),
            "habits", Map.of("type", "array", "items", Map.of("type", "string")),
            "interests", Map.of("type", "array", "items", Map.of("type", "string")),
            "likes", Map.of("type", "array", "items", Map.of("type", "string")),
            "dislikes", Map.of("type", "array", "items", Map.of("type", "string")),
            "why", Map.of("type", "string")),
            List.of());

    /** World entries the memory step or the director adds (docs/games/story/04-world-codex.md). */
    private static final Map<String, Object> WORLD_ENTRIES = Map.of("type", "array", "items", obj(ordered(
            "entry", Map.of("type", "string"), "kind", Map.of("type", "string"),
            "tags", Map.of("type", "array", "items", Map.of("type", "string")), "text", Map.of("type", "string")),
            List.of("entry", "kind", "tags", "text")));

    /** The one-time tagging of the world's sections. */
    private static final Map<String, Object> CODEX_LABEL_SCHEMA = obj(ordered(
            "sections", Map.of("type", "array", "items", obj(ordered(
                    "index", Map.of("type", "integer"), "core", Map.of("type", "boolean"),
                    "tags", Map.of("type", "array", "items", Map.of("type", "string"))),
                    List.of("index", "core", "tags")))),
            List.of("sections"));

    private static final Map<String, Object> MEMORY_SCHEMA_PROPERTIES = ordered(
            "newTemporary", Map.of("type", "array", "items", obj(ordered(
                    "title", Map.of("type", "string"),
                    "summary", Map.of("type", "string")), List.of("title", "summary"))),
            "relationships", Map.of("type", "array", "items", obj(ordered(
                    "name", Map.of("type", "string"),
                    "line", Map.of("type", "string"),
                    "formerly", Map.of("type", "string")), List.of("name", "line"))),
            "threads", Map.of("type", "array", "items", obj(ordered(
                    "name", Map.of("type", "string"),
                    "line", Map.of("type", "string"),
                    "resolved", Map.of("type", "boolean")), List.of("name", "line", "resolved"))),
            "goal", Map.of("type", "string"),
            "powerChanges", Map.of("type", "array", "items", obj(ordered(
                    "quote", Map.of("type", "string"),
                    "counter", Map.of("type", "string"),
                    "change", Map.of("type", "integer"),
                    "why", Map.of("type", "string")), List.of("quote", "counter", "change", "why"))),
            "status", obj(ordered(
                    "money", Map.of("type", "string"),
                    "items", Map.of("type", "array", "items", Map.of("type", "string")),
                    "injuries", Map.of("type", "array", "items", Map.of("type", "string")),
                    "rank", Map.of("type", "string"),
                    "power", Map.of("type", "string"),
                    "arts", Map.of("type", "array", "items", Map.of("type", "string")),
                    "places", Map.of("type", "array", "items", Map.of("type", "string"))),
                    List.of("money", "items", "injuries", "rank", "power", "arts", "places")),
            "contractDone", Map.of("type", "boolean"),
            "people", Map.of("type", "array", "items", obj(ordered(
                    "card", Map.of("type", "string"),
                    "label", Map.of("type", "string"),
                    "name", Map.of("type", "string"),
                    "nameHeard", Map.of("type", "boolean"),
                    "role", Map.of("type", "string"),
                    "looks", Map.of("type", "string"),
                    "level", Map.of("type", "string"),
                    "mood", Map.of("type", "string"),
                    "callsPlayer", Map.of("type", "string"),
                    "theory", Map.of("type", "string"),
                    "feeling", Map.of("type", "string"),
                    "seen", Map.of("type", "string"),
                    "whereabouts", Map.of("type", "string"),
                    "died", Map.of("type", "boolean"),
                    "learned", Map.of("type", "array", "items", obj(ordered(
                            "fact", Map.of("type", "string"), "how", Map.of("type", "string")), List.of("fact", "how"))),
                    "bonds", Map.of("type", "array", "items", obj(ordered(
                            "with", Map.of("type", "string"), "bond", Map.of("type", "string"), "why", Map.of("type", "string")),
                            List.of("with", "bond", "why"))),
                    "arts", Map.of("type", "array", "items", Map.of("type", "string")), "life", LIFE,
                    "personality", Map.of("type", "string"), "want", Map.of("type", "string"),
                    "nature", Map.of("type", "string"), "natureWhy", Map.of("type", "string"),
                    "knownToHero", Map.of("type", "boolean")),
                    List.of("card", "label", "nameHeard", "feeling", "learned"))),
            "movedPlace", Map.of("type", "boolean"),
            "beatHappened", Map.of("type", "boolean"),
            "upset", Map.of("type", "string"),
            "today", Map.of("type", "string"),
            "safeUntil", Map.of("type", "string"),
            "safeWhy", Map.of("type", "string"),
            "deals", Map.of("type", "array", "items", obj(ordered(
                    "by", Map.of("type", "string"), "terms", Map.of("type", "string"), "due", Map.of("type", "string"),
                    "lasting", Map.of("type", "boolean")),
                    List.of("by", "terms", "due", "lasting"))),
            "dealsEnded", Map.of("type", "array", "items", obj(ordered(
                    "number", Map.of("type", "integer"), "outcome", Map.of("type", "string", "enum", List.of("kept", "broken")),
                    "how", Map.of("type", "string"), "failed", Map.of("type", "string", "enum", List.of("none", "them", "player"))),
                    List.of("number", "outcome", "how", "failed"))),
            "world", WORLD_ENTRIES,
            "dealEvents", Map.of("type", "array", "items", obj(ordered(
                    "number", Map.of("type", "integer"), "kind", Map.of("type", "string", "enum", List.of("strain", "mend")),
                    "what", Map.of("type", "string")), List.of("number", "kind", "what"))),
            "unexplained", Map.of("type", "array", "items", Map.of("type", "string")),
            "explained", Map.of("type", "array", "items", Map.of("type", "integer")),
            "records", Map.of("type", "array", "items", obj(ordered(
                    "summary", Map.of("type", "string"),
                    "people", Map.of("type", "array", "items", Map.of("type", "string")),
                    "places", Map.of("type", "array", "items", Map.of("type", "string")),
                    "things", Map.of("type", "array", "items", Map.of("type", "string")),
                    "words", Map.of("type", "array", "items", Map.of("type", "string")),
                    "kind", Map.of("type", "string"),
                    "importance", Map.of("type", "integer")),
                    List.of("summary", "people", "places", "things", "words", "kind", "importance"))),
            "plotKnown", Map.of("type", "array", "items", Map.of("type", "string")),
            "role", Map.of("type", "string"),
            "away", Map.of("type", "array", "items", obj(ordered(
                    "card", Map.of("type", "string"), "did", Map.of("type", "string")), List.of("card", "did"))),
            "chapter", obj(ordered(
                    "heard", Map.of("type", "array", "items", Map.of("type", "string")), "took", Map.of("type", "string"),
                    "worked", Map.of("type", "boolean"), "actDone", Map.of("type", "boolean"), "dropped", Map.of("type", "boolean")),
                    List.of("heard", "took", "worked", "actDone", "dropped")));

    private static final Map<String, Object> MEMORY_SCHEMA = obj(MEMORY_SCHEMA_PROPERTIES,
            List.of("newTemporary", "relationships", "threads", "goal", "powerChanges", "status", "contractDone", "people",
                    "movedPlace", "beatHappened", "upset", "today", "safeUntil", "safeWhy", "deals", "dealsEnded", "dealEvents", "unexplained",
                    "explained", "records", "world", "plotKnown", "role"));

    private static final Map<String, Object> BOND_SCHEMA = obj(ordered(
            "with", Map.of("type", "string"), "bond", Map.of("type", "string"), "why", Map.of("type", "string")),
            List.of("with", "bond", "why"));

    private static final Map<String, Object> SEED_SCHEMA = obj(ordered(
            "people", Map.of("type", "array", "items", obj(ordered(
                    "name", Map.of("type", "string"),
                    "role", Map.of("type", "string"),
                    "level", Map.of("type", "string"),
                    "monthsPerLayer", Map.of("type", "integer"),
                    "pace", Map.of("type", "string"),
                    "looks", Map.of("type", "string"),
                    "personality", Map.of("type", "string"),
                    "voice", Map.of("type", "string"),
                    "want", Map.of("type", "string"),
                    "bonds", Map.of("type", "array", "items", BOND_SCHEMA),
                    "arts", Map.of("type", "array", "items", Map.of("type", "string")), "life", LIFE,
                    "personality", Map.of("type", "string"), "want", Map.of("type", "string"),
                    "knownToHero", Map.of("type", "boolean"), "beauty", Map.of("type", "boolean"),
                    "family", Map.of("type", "boolean"), "dead", Map.of("type", "boolean")),
                    List.of("name", "role", "level", "monthsPerLayer", "pace", "looks", "personality", "voice", "want", "bonds", "arts", "life",
                            "knownToHero", "beauty", "family", "dead")))),
            List.of("people"));

    /** The memory, then the suggestions, so the suggestions are written knowing the updated memory. */
    private static final Map<String, Object> MEMORY_WITH_SUGGESTIONS_SCHEMA = obj(ordered(
            "newTemporary", MEMORY_SCHEMA_PROPERTIES.get("newTemporary"),
            "relationships", MEMORY_SCHEMA_PROPERTIES.get("relationships"),
            "threads", MEMORY_SCHEMA_PROPERTIES.get("threads"),
            "goal", MEMORY_SCHEMA_PROPERTIES.get("goal"),
            "powerChanges", MEMORY_SCHEMA_PROPERTIES.get("powerChanges"),
            "status", MEMORY_SCHEMA_PROPERTIES.get("status"),
            "contractDone", MEMORY_SCHEMA_PROPERTIES.get("contractDone"),
            "people", MEMORY_SCHEMA_PROPERTIES.get("people"),
            "movedPlace", MEMORY_SCHEMA_PROPERTIES.get("movedPlace"),
            "beatHappened", MEMORY_SCHEMA_PROPERTIES.get("beatHappened"),
            "upset", MEMORY_SCHEMA_PROPERTIES.get("upset"),
            "today", MEMORY_SCHEMA_PROPERTIES.get("today"),
            "safeUntil", MEMORY_SCHEMA_PROPERTIES.get("safeUntil"),
            "safeWhy", MEMORY_SCHEMA_PROPERTIES.get("safeWhy"),
            "deals", MEMORY_SCHEMA_PROPERTIES.get("deals"),
            "dealsEnded", MEMORY_SCHEMA_PROPERTIES.get("dealsEnded"),
            "dealEvents", MEMORY_SCHEMA_PROPERTIES.get("dealEvents"),
            "unexplained", MEMORY_SCHEMA_PROPERTIES.get("unexplained"),
            "explained", MEMORY_SCHEMA_PROPERTIES.get("explained"),
            "records", MEMORY_SCHEMA_PROPERTIES.get("records"),
            "world", MEMORY_SCHEMA_PROPERTIES.get("world"),
            "plotKnown", MEMORY_SCHEMA_PROPERTIES.get("plotKnown"),
            "role", MEMORY_SCHEMA_PROPERTIES.get("role"),
            "away", MEMORY_SCHEMA_PROPERTIES.get("away"),
            "chapter", MEMORY_SCHEMA_PROPERTIES.get("chapter"),
            "suggestions", Map.of("type", "array", "items", Map.of("type", "string"))),
            List.of("newTemporary", "relationships", "threads", "goal", "powerChanges", "status", "contractDone", "people",
                    "movedPlace", "beatHappened", "upset", "today", "safeUntil", "safeWhy", "deals", "dealsEnded", "dealEvents", "unexplained",
                    "explained", "records", "world", "plotKnown", "role", "suggestions"));

    /** An AI-only story's memory step must say what the exchange did with the chapters. */
    private static final Map<String, Object> MEMORY_SCHEMA_AI = requiring(MEMORY_SCHEMA, "chapter");
    private static final Map<String, Object> MEMORY_WITH_SUGGESTIONS_SCHEMA_AI = requiring(MEMORY_WITH_SUGGESTIONS_SCHEMA, "chapter");

    /** What a Cultivation Life exchange did, for the code to count (docs/games/cultivation/01-design.md). */
    private static final Map<String, Object> TEXT = Map.of("type", "string");
    private static final Map<String, Object> THING = obj(ordered("name", TEXT, "kind", TEXT, "grade", TEXT,
            "count", Map.of("type", "integer"), "slot", TEXT, "source", Map.of("type", "string", "enum", CultivationEffects.SOURCES),
            "from", TEXT), List.of("name", "kind", "grade", "count"));
    private static final Map<String, Object> ART_HOURS = obj(ordered("art", TEXT, "hours", Map.of("type", "number"),
            "type", TEXT, "element", TEXT, "grade", TEXT), List.of("art", "hours"));
    private static final Map<String, Object> CULT_PROPERTY = obj(ordered(
            "clock", TEXT,
            "cultivated", Map.of("type", "number"),
            "practice", Map.of("type", "array", "items", ART_HOURS),
            "study", Map.of("type", "array", "items", ART_HOURS),
            "fight", obj(ordered("happened", Map.of("type", "boolean"), "against", Map.of("type", "array", "items", TEXT),
                    "realmOfUnnamed", TEXT, "result", TEXT, "fate", TEXT, "artsUsed", Map.of("type", "array", "items", TEXT)),
                    List.of("happened")),
            "learned", Map.of("type", "array", "items", obj(ordered("name", TEXT, "type", TEXT, "element", TEXT,
                    "grade", TEXT), List.of("name", "type", "grade"))),
            "gained", Map.of("type", "array", "items", THING),
            "used", Map.of("type", "array", "items", THING),
            "lost", Map.of("type", "array", "items", THING),
            "money", obj(ordered("copper", Map.of("type", "integer"), "silver", Map.of("type", "integer"), "gold", Map.of("type", "integer"),
                    "low", Map.of("type", "integer"), "mid", Map.of("type", "integer"), "high", Map.of("type", "integer"),
                    "top", Map.of("type", "integer")), List.of()),
            "equipped", Map.of("type", "array", "items", THING),
            "people", Map.of("type", "array", "items", obj(ordered("name", TEXT, "realm", TEXT, "root", TEXT,
                    "arts", Map.of("type", "array", "items", TEXT), "weapon", TEXT, "closeness", Map.of("type", "integer")), List.of("name", "realm"))),
            "effects", Map.of("type", "array", "items", obj(ordered(
                    "type", Map.of("type", "string", "enum", CultivationEffects.TYPES),
                    "source", Map.of("type", "string", "enum", CultivationEffects.SOURCES),
                    "from", TEXT, "what", TEXT, "kind", TEXT, "grade", TEXT, "count", Map.of("type", "integer"),
                    "direction", Map.of("type", "string", "enum", List.of("gain", "lose")),
                    "amount", Map.of("type", "number"),
                    "coins", obj(ordered("copper", Map.of("type", "integer"), "silver", Map.of("type", "integer"), "gold", Map.of("type", "integer"),
                            "low", Map.of("type", "integer"), "mid", Map.of("type", "integer"), "high", Map.of("type", "integer"),
                            "top", Map.of("type", "integer")), List.of()),
                    "mods", Map.of("type", "array", "items", obj(ordered("stat", Map.of("type", "string", "enum",
                            List.of("bp", "speed", "heal", "block:cultivate", "block:craft", "block:fight", "conceal", "sense")),
                            "value", Map.of("type", "number")), List.of("stat", "value"))),
                    "days", Map.of("type", "integer"), "cure", TEXT, "reason", TEXT, "holding", TEXT, "tier", Map.of("type", "integer"),
                    "element", Map.of("type", "string", "enum", CultivationRules.ELEMENTS)),
                    List.of("type", "source", "what", "direction"))),
            "invited", Map.of("type", "array", "items", obj(ordered("name", TEXT, "as", TEXT, "accepted", Map.of("type", "boolean"),
                    "ownerAgreed", Map.of("type", "boolean")), List.of("name", "as", "accepted"))),
            "at", obj(ordered("place", TEXT, "host", TEXT, "region", TEXT, "hidden", Map.of("type", "boolean")), List.of("place", "host", "region"))),
            List.of("clock", "cultivated", "practice", "study", "fight", "learned", "gained", "used", "lost", "money", "equipped", "people",
                    "invited", "at", "effects"));
    private static final Map<String, Object> MEMORY_SCHEMA_CULT = adding(MEMORY_SCHEMA_AI, "cultivation", CULT_PROPERTY);
    private static final Map<String, Object> MEMORY_WITH_SUGGESTIONS_SCHEMA_CULT = adding(MEMORY_WITH_SUGGESTIONS_SCHEMA_AI, "cultivation", CULT_PROPERTY);
    private static final int CULT_TOKENS = 800;

    /**
     * Cultivation Life v2 (build plan, phase 2): the numbers report without things, money, homes and sects, and the changes
     * list in the blocks' words beside it.
     */
    static final Map<String, Object> CULT_PROPERTY_V2 = cultV2();
    static final Map<String, Object> MEMORY_SCHEMA_V2 = adding(adding(MEMORY_SCHEMA_AI, "cultivation", CULT_PROPERTY_V2),
            "changes", com.cerouno.mythrift.games.ng.world.ChangeForm.listSchema());
    static final Map<String, Object> MEMORY_WITH_SUGGESTIONS_SCHEMA_V2 = adding(adding(MEMORY_WITH_SUGGESTIONS_SCHEMA_AI, "cultivation",
            CULT_PROPERTY_V2), "changes", com.cerouno.mythrift.games.ng.world.ChangeForm.listSchema());

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cultV2() {
        List<String> V2_DROPPED = List.of("gained", "used", "lost", "money");
        List<String> V2_EFFECTS_DROPPED = List.of("item", "money", "home", "sect", "fact");
        Map<String, Object> props = new LinkedHashMap<>((Map<String, Object>) CULT_PROPERTY.get("properties"));
        V2_DROPPED.forEach(props::remove);
        Map<String, Object> effects = (Map<String, Object>) props.get("effects");
        Map<String, Object> item = (Map<String, Object>) effects.get("items");
        Map<String, Object> itemProps = new LinkedHashMap<>((Map<String, Object>) item.get("properties"));
        List<String> types = CultivationEffects.TYPES.stream().filter(t -> !V2_EFFECTS_DROPPED.contains(t)).toList();
        itemProps.put("type", Map.of("type", "string", "enum", types));
        props.put("effects", Map.of("type", "array", "items", obj(itemProps, (List<String>) item.get("required"))));
        List<String> required = new ArrayList<>((List<String>) CULT_PROPERTY.get("required"));
        required.removeAll(V2_DROPPED);
        return obj(props, required);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> adding(Map<String, Object> schema, String field, Map<String, Object> property) {
        Map<String, Object> props = new LinkedHashMap<>((Map<String, Object>) schema.get("properties"));
        props.put(field, property);
        List<String> required = new ArrayList<>((List<String>) schema.get("required"));
        required.add(field);
        return obj(props, required);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> requiring(Map<String, Object> schema, String field) {
        List<String> required = new ArrayList<>((List<String>) schema.get("required"));
        required.add(field);
        return obj((Map<String, Object>) schema.get("properties"), required);
    }

    private static final Map<String, Object> STRING = Map.of("type", "string");
    private static final Map<String, Object> STRINGS = Map.of("type", "array", "items", Map.of("type", "string"));

    /** /askai: the answer, and the corrections when the player asked for a fix. */
    private static final Map<String, Object> ASKAI_SCHEMA = obj(ordered(
            "answer", STRING,
            "fixes", obj(ordered(
                    "money", STRING, "power", STRING, "rank", STRING,
                    "itemsAdd", STRINGS, "itemsRemove", STRINGS, "artsAdd", STRINGS, "artsRemove", STRINGS,
                    "injuriesAdd", STRINGS, "injuriesRemove", STRINGS, "goal", STRING, "role", STRING,
                    "people", Map.of("type", "array", "items", obj(ordered(
                            "name", STRING, "feeling", STRING, "mood", STRING, "knowsAdd", STRINGS, "knowsRemove", STRINGS),
                            List.of("name"))),
                    "retractRecords", Map.of("type", "array", "items", Map.of("type", "integer")),
                    "addRecords", MEMORY_SCHEMA_PROPERTIES.get("records"),
                    "dealsEnded", MEMORY_SCHEMA_PROPERTIES.get("dealsEnded")),
                    List.of()),
            "rewriteLastReply", Map.of("type", "boolean"),
            "rewriteHow", STRING),
            List.of("answer", "fixes", "rewriteLastReply"));

    private static final Map<String, Object> ARC_SCHEMA = obj(ordered(
            "action", Map.of("type", "string", "enum", List.of("new", "keep", "advance", "replace", "park")),
            "title", STRING,
            "secretTruth", STRING,
            "antagonist", STRING,
            "notYetMet", Map.of("type", "array", "items", STRING),
            "beats", Map.of("type", "array", "items", obj(ordered(
                    "when", STRING, "clueFirst", STRING, "whatHappens", STRING, "ifPlayer", STRING, "reveals", STRING),
                    List.of("when", "clueFirst", "whatHappens", "ifPlayer", "reveals"))),
            "currentBeat", Map.of("type", "integer"),
            "twist", STRING,
            "offscreen", STRING,
            "cutaway", STRING,
            "mayReveal", STRING,
            "strangers", Map.of("type", "array", "items", obj(ordered(
                    "label", STRING, "is", STRING, "why", STRING, "purpose", STRING, "name", STRING, "role", STRING,
                    "level", STRING, "looks", STRING, "personality", STRING, "want", STRING,
                    "arts", Map.of("type", "array", "items", STRING), "life", LIFE),
                    List.of("label", "is", "why", "purpose"))),
            "spread", Map.of("type", "array", "items", obj(ordered(
                    "from", STRING, "to", STRING, "fact", STRING, "how", STRING), List.of("from", "to", "fact", "how"))),
            "people", Map.of("type", "array", "items", obj(ordered(
                    "card", STRING, "purpose", STRING, "offscreen", STRING, "level", STRING, "why", STRING, "want", STRING,
                    "fear", STRING, "secret", STRING, "tier", STRING, "bonds", Map.of("type", "array", "items", BOND_SCHEMA),
                    "arts", Map.of("type", "array", "items", STRING), "life", LIFE),
                    List.of("card"))),
            "leads", Map.of("type", "array", "items", STRING),
            "parkedLead", STRING,
            "world", WORLD_ENTRIES,
            "dealFates", Map.of("type", "array", "items", obj(ordered(
                    "number", Map.of("type", "integer"), "fate", Map.of("type", "string", "enum", List.of("keep", "break")),
                    "cause", Map.of("type", "string", "enum", List.of("none", "want", "hand", "player", "offer")),
                    "why", STRING, "sign", STRING, "breaks", STRING), List.of("number", "fate", "cause", "why", "sign", "breaks")))),
            List.of("action", "title", "secretTruth", "antagonist", "notYetMet", "beats", "currentBeat", "twist", "offscreen", "cutaway",
                    "mayReveal", "strangers", "spread", "people", "leads", "parkedLead", "dealFates", "world"));

    private static final Map<String, Object> BOARD_SCHEMA = obj(ordered(
            "available", Map.of("type", "boolean"),
            "place", STRING,
            "reason", STRING,
            "contracts", Map.of("type", "array", "items", obj(ordered(
                    "title", STRING, "rank", STRING, "reward", STRING, "danger", STRING, "client", STRING, "details", STRING),
                    List.of("title", "rank", "reward", "danger", "client", "details")))),
            List.of("available", "place", "reason", "contracts"));

    private static final Map<String, Object> MERGE_SCHEMA = obj(Map.of(
            "memories", Map.of("type", "array", "items", obj(ordered(
                    "title", Map.of("type", "string"),
                    "summary", Map.of("type", "string")), List.of("title", "summary")))), List.of("memories"));

    private static Map<String, Object> obj(Map<String, Object> properties, List<String> required) {
        return Map.of("type", "object", "properties", properties, "required", required);
    }

    private static Map<String, Object> ordered(Object... keyValues) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) out.put((String) keyValues[i], keyValues[i + 1]);
        return out;
    }

    // ----- Helpers -----

    private DtStoryMessage narratorMessage(DtStory story, int seq, String kind, String text, List<String> suggestions) {
        DtStoryMessage reply = newMessage(story, seq, NARRATOR, kind, text);
        reply.setSuggestions(GameDefs.write(suggestions));
        return reply;
    }

    private static DtStoryMessage newMessage(DtStory story, int seq, String role, String kind, String content) {
        DtStoryMessage m = new DtStoryMessage();
        m.setStory(story);
        m.setSeq(seq);
        m.setRole(role);
        m.setKind(kind);
        m.setContent(content);
        return m;
    }

    private static StoryMessage toMessage(DtStoryMessage m) {
        return new StoryMessage(m.getId(), m.getSeq(), m.getRole(), m.getKind(), m.getContent(), m.isCutOff(),
                DateTimeHelper.toCurrentTimeZone(m.getCreatedAt()), null, null);
    }

    /** The messages with the newest picture and clip of each reply that has one. */
    private List<StoryMessage> withPictures(List<StoryMessage> shown, Long storyId) {
        Map<Long, Long> pictured = new HashMap<>();
        for (Object[] row : images.latestByMessage(storyId)) pictured.put((Long) row[0], (Long) row[1]);
        Map<Long, Long> animated = new HashMap<>();
        for (Object[] row : videos.latestByMessage(storyId)) animated.put((Long) row[0], (Long) row[1]);
        if (pictured.isEmpty() && animated.isEmpty()) return shown;
        return shown.stream().map(m -> new StoryMessage(m.messageId(), m.seq(), m.role(), m.kind(), m.content(), m.cutOff(),
                m.createdAt(), pictured.get(m.messageId()), animated.get(m.messageId()))).toList();
    }

    private static List<String> latestSuggestions(List<DtStoryMessage> all) {
        for (int i = all.size() - 1; i >= 0; i--) {
            if (NARRATOR.equals(all.get(i).getRole())) return readSuggestions(all.get(i));
        }
        return List.of();
    }

    private static List<String> readSuggestions(DtStoryMessage m) {
        if (blank(m.getSuggestions())) return List.of();
        String[] read = GameDefs.read(m.getSuggestions(), String[].class);
        return read == null ? List.of() : List.of(read);
    }

    private static int nextSeq(List<DtStoryMessage> all) {
        return all.isEmpty() ? 1 : all.get(all.size() - 1).getSeq() + 1;
    }

    private StorySettings settingsOf(DtStory story) {
        return new StorySettings(story.getWritingStyle(), StoryPrompts.normalLength(story.getReplyLength()), story.getWorldNotes(),
                gemini.normalModel(story.getAiModel()), GeminiClient.MODELS.entrySet().stream().map(e -> new ModelOption(e.getKey(), e.getValue())).toList(),
                extrasOf(story).hiddenArc());
    }

    private DtStory load(Long storyId) {
        if (storyId == null) throw bad("Which story is this for?");
        return stories.findById(storyId).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That story doesn't exist."));
    }

    private void lock(Long storyId) {
        if (!busy.add(storyId)) throw new BusinessException(HttpStatus.CONFLICT, "The narrator is still writing. Wait for the reply first.");
    }

    private void deleteAll(Long storyId) {
        chats.deleteByStoryId(storyId);
        thoughts.deleteByStoryId(storyId);
        entries.deleteByStoryId(storyId);
        memories.deleteByStoryId(storyId);
        archive.deleteByStoryId(storyId);
        codex.deleteByStoryId(storyId);
        characters.deleteByStoryId(storyId);
        messages.deleteByStoryId(storyId);
        stories.deleteById(storyId);
    }

    private static DtStoryMemory owned(DtStoryMemory m, Long storyId) {
        if (m == null || !m.getStory().getId().equals(storyId)) throw notFound();
        return m;
    }

    private static Long idOf(RecordEditRequest request) {
        if (request.id() == null) throw bad("Which one?");
        return request.id();
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "That memory doesn't exist.");
    }

    private static String required(String value, String missing, int max, String what) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) throw bad(missing);
        if (v.length() > max) throw bad(what + " must be " + max + " characters or fewer.");
        return v;
    }

    private static String optional(String value, int max, String what) {
        String v = value == null ? "" : value.trim();
        if (v.length() > max) throw bad(what + " must be " + max + " characters or fewer.");
        return v.isEmpty() ? null : v;
    }

    private static String choice(String value, List<String> allowed, String fallback, String what) {
        if (blank(value)) return fallback;
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (!allowed.contains(v)) throw bad("Unknown " + what + ". Choose one of: " + String.join(", ", allowed) + ".");
        return v;
    }

    private static BusinessException bad(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
