package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GalleryPicture;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MenuMoment;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.MenuPerson;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureMenu;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PortraitRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPicture;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPortrait;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.entity.DtStoryCharacter;
import com.cerouno.mythrift.games.ng.entity.DtStoryLook;
import com.cerouno.mythrift.games.ng.entity.DtStoryPortrait;
import com.cerouno.mythrift.games.ng.repository.DtStoryCharacterRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryLookRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryPortraitRepository;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.SceneImages;
import com.cerouno.mythrift.games.ng.engine.SceneImages.Picture;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Preset;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.entity.DtStory;
import com.cerouno.mythrift.games.ng.entity.DtStoryEntry;
import com.cerouno.mythrift.games.ng.entity.DtStoryImage;
import com.cerouno.mythrift.games.ng.entity.DtStoryMessage;
import com.cerouno.mythrift.games.ng.repository.DtStoryEntryRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryImageRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryMessageRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryVideoRepository;
import com.cerouno.mythrift.games.ng.service.StoryPictureService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pictures of story scenes. Flash-Lite turns the reply into anime-model tags; each person keeps the look tags they got the
 * first time they were pictured (saved as "look" entries), so they stay recognisable; SceneImages draws the picture.
 */
@Service
public class StoryPictureServiceImpl implements StoryPictureService {

    private static final Logger log = LoggerFactory.getLogger(StoryPictureServiceImpl.class);

    static final String LOOK = "look";
    private static final String NARRATOR = "narrator";
    private static final String STORY = "story";
    private static final int MAX_PEOPLE = 3;
    private static final int WORLD_CHARS = 6000;
    /** The player's line and the reply before it, with one more for a state set two turns back. */
    private static final int EARLIER_MESSAGES = 3;
    private static final int EARLIER_CHARS = 2500;

    static final String QUALITY = "masterpiece, best quality, amazing quality, very aesthetic, absurdres";
    static final String NEGATIVE = "lowres, worst quality, bad quality, bad anatomy, bad hands, extra fingers, missing fingers, "
            + "extra limbs, deformed, text, watermark, signature, logo, jpeg artifacts, blurry, shiny skin, oily skin, glossy skin";
    /** Prefect draws skin wet and glossy unless told otherwise; the player picked the toned-down look on 2026-11-19. */
    static final String SKIN = "matte skin, soft skin";
    /** Kept out of every picture that isn't explicit. Prefect leans revealing, so see-through clothes are kept out too. */
    static final String NOT_EXPLICIT = "nsfw, nude, nipples, pussy, penis, sex, cum, see-through";
    /**
     * Kept out of every picture whose people are all adults, so nobody in it looks like a child. Prefect draws a huddled
     * or hurt man small and girlish without it (seen 2026-11-19).
     */
    static final String NOT_CHILDLIKE = "child, loli, shota, toddler, underage, young child, aged down, kid";
    /**
     * Kept out of every explicit picture with a man in it. Prefect drew a "young man" with a "tall woman" small and
     * boyish (seen 2026-11-20), its tall-woman-and-boy habit; a man in a sex scene must read as grown.
     */
    static final String NOT_BOYISH = "young boy, male child, petite male, onee-shota, size difference, height difference";
    /** Added to every explicit picture with a man in it, for the same reason. */
    static final String GROWN_MAN = "mature male, adult male, broad shoulders";
    /** Kept out of every explicit picture. */
    static final String NOT_CENSORED = "censored, mosaic censoring, bar censor";

    private static final Map<String, Object> STRING = Map.of("type", "string");
    static final Map<String, Object> SCHEMA = obj(ordered(
            "people", Map.of("type", "array", "items", obj(ordered(
                    "name", STRING,
                    "sex", Map.of("type", "string", "enum", List.of("female", "male")),
                    "adult", Map.of("type", "boolean"),
                    "look", STRING,
                    "clothing", STRING,
                    "action", STRING), List.of("name", "sex", "adult", "look", "clothing", "action"))),
            "focus", STRING,
            "scene", STRING,
            "explicit", Map.of("type", "boolean")),
            List.of("people", "focus", "scene", "explicit"));

    /** What Flash-Lite plans to picture; focus names the one person the moment is about. */
    record ScenePlan(List<Person> people, String scene, Boolean explicit, String focus) {
        ScenePlan(List<Person> people, String scene, Boolean explicit) {
            this(people, scene, explicit, null);
        }
    }

    /** look is the body only, kept for later pictures; clothing is what they wear (or don't) in this picture. */
    record Person(String name, String sex, Boolean adult, String look, String clothing, String action) {
    }

    /**
     * The prompts for the image model; mature only for an explicit picture of adults. allowMature: the request takes back
     * whatever the picture is rated. The player chose (2026-11-25) to send a safe picture of adults that way too: one in
     * five came back rated R (a robe drawn open) and was withheld, though paid for. A picture with a child in it never is.
     */
    record Prompts(String positive, String negative, boolean mature, boolean allowMature) {
        Prompts(String positive, String negative, boolean mature) {
            this(positive, negative, mature, mature);
        }
    }

    /**
     * Tags that draw a living person dead (the player, 2026-11-25: Lin Yue came out "pale like a corpse, no blood", her face
     * bland): "pale skin" is paper white, "black eyes" solid black with no iris. Swapped for what was meant, unless the person
     * truly is unnatural (a reflection, a silver-skinned spirit).
     */
    static final Map<String, String> LIFELIKE = Map.of("pale skin", "fair skin", "black eyes", "dark brown eyes",
            "flushed face", "blush", "flushed", "blush");
    private static final Pattern UNNATURAL = Pattern.compile("monochrom|silver skin|silvered skin|porcelain|ghost|undead|corpse|"
            + "vampire|reflection|obsidian eyes|void eyes|empty eyes|hollow eyes|glowing eyes|no pulse|grey skin|gray skin");

    /** A person's tags with the lifeless ones swapped, unless their own look says they are unnatural. */
    static String lifelike(String tagList, String look) {
        if (blank(tagList) || UNNATURAL.matcher(nonBlank(look).toLowerCase(Locale.ROOT)).find()) return nonBlank(tagList);
        List<String> out = new ArrayList<>();
        for (String t : tags(tagList).split(", ")) out.add(LIFELIKE.getOrDefault(t, t));
        return tags(String.join(", ", out));
    }

    /** In every picture of a person, so the eyes have irises and light. */
    static final String DETAILED_EYES = "detailed eyes";

    /** In a safe picture, so the model draws it modest (it draws a curvy woman's robe open unless told). */
    static final String MODEST = "modest clothing";
    static final String NOT_REVEALING = "cleavage, revealing clothes, open clothes, bare shoulders, underboob, sideboob, midriff";

    private final DtStoryRepository stories;
    private final DtStoryMessageRepository messages;
    private final DtStoryEntryRepository entries;
    private final DtStoryImageRepository images;
    private final DtStoryLookRepository looks;
    private final DtStoryPortraitRepository portraits;
    private final DtStoryVideoRepository videos;
    private final DtStoryCharacterRepository characters;
    private final StoryPresetStore presetStore;
    private final GeminiClient gemini;
    private final AiUsageTracker usageTracker;
    private final SceneImages drawer;
    private final TransactionTemplate tx;
    /** Character LoRAs for women's faces in new games (2026-11-26). */
    private final StoryLoraPool faces;
    /** Tested explicit positions and their variants (2026-11-26). */
    private final StoryPoseCatalog poses;

    public StoryPictureServiceImpl(DtStoryRepository stories, DtStoryMessageRepository messages, DtStoryEntryRepository entries,
                                   DtStoryImageRepository images, DtStoryLookRepository looks, DtStoryPortraitRepository portraits,
                                   DtStoryVideoRepository videos,
                                   DtStoryCharacterRepository characters, StoryPresetStore presetStore, GeminiClient gemini,
                                   AiUsageTracker usageTracker, SceneImages drawer, PlatformTransactionManager transactionManager) {
        this(stories, messages, entries, images, looks, portraits, videos, characters, presetStore, gemini, usageTracker, drawer,
                transactionManager, new StoryLoraPool(List.of()), new StoryPoseCatalog(List.of()));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public StoryPictureServiceImpl(DtStoryRepository stories, DtStoryMessageRepository messages, DtStoryEntryRepository entries,
                                   DtStoryImageRepository images, DtStoryLookRepository looks, DtStoryPortraitRepository portraits,
                                   DtStoryVideoRepository videos,
                                   DtStoryCharacterRepository characters, StoryPresetStore presetStore, GeminiClient gemini,
                                   AiUsageTracker usageTracker, SceneImages drawer, PlatformTransactionManager transactionManager,
                                   StoryLoraPool faces, StoryPoseCatalog poses) {
        this.faces = faces;
        this.poses = poses;
        this.stories = stories;
        this.messages = messages;
        this.entries = entries;
        this.images = images;
        this.looks = looks;
        this.portraits = portraits;
        this.videos = videos;
        this.characters = characters;
        this.presetStore = presetStore;
        this.gemini = gemini;
        this.usageTracker = usageTracker;
        this.drawer = drawer;
        this.tx = new TransactionTemplate(transactionManager);
        log.info("Story pictures drawn by: {}", drawer.name());
    }

    // ----- The picture menu (the player, 2026-11-25) -----
    // One quick call per reply lists who is in it and the moments worth a picture of each; the player picks one person
    // and one moment (or Auto), and each picture shows that one person, with the player's character only as their own
    // eyes see it. The menu is kept for the reply's current text, so opening it again costs nothing.

    record MenuPlan(List<MenuPersonPlan> people, String scenery, String autoName, Integer autoMoment) {
    }

    record MenuPersonPlan(String name, String sex, Boolean adult, List<MomentPlan> moments) {
    }

    /** pose, hold: the catalog's position and variant for an explicit moment (StoryPoseCatalog), or null. */
    record MomentPlan(String label, Boolean withPlayer, String clothing, Boolean undressed, String action, String scene,
                      Boolean explicit, String pose, String hold, String heat, String face) {
        MomentPlan(String label, Boolean withPlayer, String clothing, Boolean undressed, String action, String scene,
                   Boolean explicit) {
            this(label, withPlayer, clothing, undressed, action, scene, explicit, null, null, null, null);
        }

        MomentPlan(String label, Boolean withPlayer, String clothing, Boolean undressed, String action, String scene,
                   Boolean explicit, String pose, String hold) {
            this(label, withPlayer, clothing, undressed, action, scene, explicit, pose, hold, null, null);
        }

        MomentPlan(String label, Boolean withPlayer, String clothing, Boolean undressed, String action, String scene,
                   Boolean explicit, String pose, String hold, String heat) {
            this(label, withPlayer, clothing, undressed, action, scene, explicit, pose, hold, heat, null);
        }
    }

    static final Map<String, Object> MENU_SCHEMA = obj(ordered(
            "people", Map.of("type", "array", "items", obj(ordered(
                    "name", STRING,
                    "sex", Map.of("type", "string", "enum", List.of("female", "male")),
                    "adult", Map.of("type", "boolean"),
                    "moments", Map.of("type", "array", "items", obj(ordered(
                            "label", STRING,
                            "withPlayer", Map.of("type", "boolean"),
                            "clothing", STRING,
                            "undressed", Map.of("type", "boolean"),
                            "action", STRING,
                            "scene", STRING,
                            "explicit", Map.of("type", "boolean"),
                            "pose", STRING,
                            "hold", STRING,
                            "heat", Map.of("type", "string", "enum", List.of("aroused", "moaning", "ecstasy")),
                            "face", Map.of("type", "string", "enum", List.of("shy", "tender", "playful", "bold", "dominant"))),
                            List.of("label", "withPlayer", "clothing", "undressed", "action", "scene", "explicit")))),
                    List.of("name", "sex", "adult", "moments"))),
            "scenery", STRING,
            "autoName", STRING,
            "autoMoment", Map.of("type", "integer")),
            List.of("people", "scenery", "autoName", "autoMoment"));
    private static final int MENU_TOKENS = 4000;
    private static final int MENU_PEOPLE = 6;
    private static final int MENU_MOMENTS = 4;
    private static final int MENUS_KEPT = 300;

    private record KeptMenu(int textHash, MenuPlan plan) {
    }

    private final Map<Long, KeptMenu> menus = java.util.Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, KeptMenu> eldest) {
            return size() > MENUS_KEPT;
        }
    });

    @Override
    public PictureMenu menu(Long storyId, Long messageId) {
        DtStory story = stories.findById(storyId == null ? -1L : storyId).orElseThrow(StoryPictureServiceImpl::notFound);
        DtStoryMessage reply = replyOf(story, messageId);
        MenuPlan plan = menuPlan(story, reply);
        List<MenuPerson> people = new ArrayList<>();
        for (MenuPersonPlan p : plan.people()) {
            List<MenuMoment> moments = new ArrayList<>();
            for (int i = 0; i < p.moments().size(); i++) {
                MomentPlan m = p.moments().get(i);
                moments.add(new MenuMoment(i + 1, nonBlank(m.label()), Boolean.TRUE.equals(m.withPlayer()),
                        Boolean.TRUE.equals(m.explicit()) && !Boolean.FALSE.equals(p.adult())));
            }
            people.add(new MenuPerson(p.name(), moments));
        }
        String auto = autoPerson(plan) == null ? null : autoPerson(plan).name();
        return new PictureMenu(reply.getId(), people, auto, autoMoment(plan));
    }

    @Override
    public StoryPicture picture(PictureRequest request) {
        if (request == null || request.storyId() == null || request.messageId() == null) throw bad("Which reply is this for?");
        DtStory story = stories.findById(request.storyId()).orElseThrow(StoryPictureServiceImpl::notFound);
        DtStoryMessage reply = replyOf(story, request.messageId());
        MenuPlan plan = menuPlan(story, reply);

        MenuPersonPlan who = blank(request.person()) ? autoPerson(plan) : plan.people().stream()
                .filter(p -> p.name().equalsIgnoreCase(request.person().trim())).findFirst()
                .orElseThrow(() -> bad("That person isn't in this scene's pictures. Open the menu again."));
        Prompts prompts;
        String sex = sexOf(story, who);
        StoryLoraPool.Entry face = who == null ? null : faceOf(lookFor(lookRows(story), cardsOf(story.getId()), who.name()));
        if (who == null) {
            // Nobody to show: the place itself
            prompts = compose(new ScenePlan(List.of(), nonBlank(plan.scenery()), false), Map.of(), story.getAvatarSex());
        } else {
            int number = request.moment() != null ? request.moment() : (blank(request.person()) ? autoMoment(plan) : 1);
            if (number < 1 || number > who.moments().size()) throw bad("That moment isn't on the menu. Open the menu again.");
            prompts = withFace(promptsFor(story, who, dressedFor(who.moments().get(number - 1), storyLoras(story), sex)), face);
        }
        log.info("Picturing story {} reply {} ({}, {}): {} | negative: {}", story.getId(), reply.getId(),
                prompts.mature() ? "explicit" : "safe", who == null ? "scenery" : who.name(), prompts.positive(), prompts.negative());
        Picture drawn = drawer.draw(prompts.positive(), prompts.negative(), prompts.allowMature(), lorasWith(story, sex, face));
        Long[] saved = new Long[1];
        tx.executeWithoutResult(status -> {
            images.deleteByMessageId(reply.getId());
            DtStoryImage image = new DtStoryImage();
            image.setStoryId(story.getId());
            image.setMessageId(reply.getId());
            image.setPerson(who == null ? null : cut(who.name(), 200));
            image.setPrompt(prompts.positive() + "\n\nNegative: " + prompts.negative());
            image.setContentType(drawn.contentType());
            image.setData(drawn.data());
            image.setSourceUrl(drawn.sourceUrl());
            saved[0] = images.save(image).getId();
        });
        return new StoryPicture(reply.getId(), saved[0]);
    }

    /**
     * A picture of a line said in his space (the player, 30 Nov): planned from the line and the lines before it as the scene,
     * the speaker drawn when the plan has them; kept with the chat line.
     */
    @Override
    public StoryPicture chatPicture(Long storyId, Long chatId, int seq, String scene, String speaker) {
        if (storyId == null || chatId == null) throw bad("Which line is this for?");
        DtStory story = stories.findById(storyId).orElseThrow(StoryPictureServiceImpl::notFound);
        DtStoryMessage line = new DtStoryMessage();
        line.setId(-chatId);
        line.setStory(story);
        line.setSeq(seq + 1);
        line.setRole(NARRATOR);
        line.setKind(STORY);
        line.setContent(scene);
        MenuPlan plan = menuPlan(story, line);
        MenuPersonPlan who = plan.people().stream().filter(p -> speaker != null && p.name().equalsIgnoreCase(speaker.trim())).findFirst()
                .orElse(autoPerson(plan));
        String sex = sexOf(story, who);
        StoryLoraPool.Entry face = who == null ? null : faceOf(lookFor(lookRows(story), cardsOf(story.getId()), who.name()));
        Prompts prompts;
        if (who == null) {
            prompts = compose(new ScenePlan(List.of(), nonBlank(plan.scenery()), false), Map.of(), story.getAvatarSex());
        } else {
            int number = speaker != null && who.name().equalsIgnoreCase(speaker.trim()) ? 1 : autoMoment(plan);
            number = Math.max(1, Math.min(who.moments().size(), number));
            prompts = withFace(promptsFor(story, who, dressedFor(who.moments().get(number - 1), storyLoras(story), sex)), face);
        }
        log.info("Picturing story {} chat line {} ({}, {}): {}", story.getId(), chatId, prompts.mature() ? "explicit" : "safe",
                who == null ? "scenery" : who.name(), prompts.positive());
        Picture drawn = drawer.draw(prompts.positive(), prompts.negative(), prompts.allowMature(), lorasWith(story, sex, face));
        Long[] saved = new Long[1];
        tx.executeWithoutResult(status -> {
            images.deleteByChatId(chatId);
            DtStoryImage image = new DtStoryImage();
            image.setStoryId(story.getId());
            image.setChatId(chatId);
            image.setPerson(who == null ? null : cut(who.name(), 200));
            image.setPrompt(prompts.positive() + "\n\nNegative: " + prompts.negative());
            image.setContentType(drawn.contentType());
            image.setData(drawn.data());
            image.setSourceUrl(drawn.sourceUrl());
            saved[0] = images.save(image).getId();
        });
        return new StoryPicture(null, saved[0]);
    }

    @Override
    public Picture image(Long imageId) {
        if (imageId == null) throw notFound();
        return tx.execute(status -> images.findById(imageId)
                .map(i -> new Picture(i.getContentType(), i.getData()))
                .orElseThrow(StoryPictureServiceImpl::notFound));
    }

    @Override
    public List<GalleryPicture> gallery() {
        // Pictures, clips and portraits (the player, 2026-11-26), each with who it shows, for the gallery's filters
        List<Object[]> pictureRows = images.galleryRows();
        List<Object[]> clipRows = videos.galleryRows();
        List<Object[]> portraitRows = portraits.galleryRows();
        Set<Long> storyIds = new LinkedHashSet<>();
        for (Object[] row : pictureRows) storyIds.add((Long) row[1]);
        for (Object[] row : clipRows) storyIds.add((Long) row[1]);
        for (Object[] row : portraitRows) storyIds.add((Long) row[1]);
        Map<Long, String> titles = new HashMap<>();
        for (DtStory s : stories.findAllById(storyIds)) {
            titles.put(s.getId(), !blank(s.getTitle()) ? s.getTitle() : s.getAvatarName() + "'s story");
        }
        Map<Long, List<DtStoryLook>> looksOf = new HashMap<>();
        Map<Long, String> lookNames = new HashMap<>();
        for (DtStoryLook l : looks.findAll()) {
            looksOf.computeIfAbsent(l.getStoryId(), k -> new ArrayList<>()).add(l);
            lookNames.put(l.getId(), l.getName());
        }

        List<GalleryPicture> out = new ArrayList<>();
        Map<Long, String> personOfImage = new HashMap<>();
        for (Object[] row : pictureRows) {
            Long id = (Long) row[0], storyId = (Long) row[1];
            String person = !blank((String) row[5]) ? (String) row[5]
                    : personIn((String) row[6], looksOf.getOrDefault(storyId, List.of()));
            personOfImage.put(id, person);
            out.add(new GalleryPicture("picture", id, id, storyId, titles.getOrDefault(storyId, "A story"), (Long) row[2],
                    person, Boolean.TRUE.equals(row[4]), DateTimeHelper.toCurrentTimeZone((LocalDateTime) row[3])));
        }
        for (Object[] row : clipRows) {
            Long storyId = (Long) row[1], imageId = (Long) row[3];
            boolean pictureKept = imageId != null && personOfImage.containsKey(imageId);
            out.add(new GalleryPicture("clip", (Long) row[0], pictureKept ? imageId : null, storyId,
                    titles.getOrDefault(storyId, "A story"), (Long) row[2], pictureKept ? personOfImage.get(imageId) : null,
                    Boolean.TRUE.equals(row[5]), DateTimeHelper.toCurrentTimeZone((LocalDateTime) row[4])));
        }
        for (Object[] row : portraitRows) {
            Long storyId = (Long) row[1];
            out.add(new GalleryPicture("portrait", (Long) row[0], null, storyId, titles.getOrDefault(storyId, "A story"), null,
                    lookNames.get((Long) row[2]), false, DateTimeHelper.toCurrentTimeZone((LocalDateTime) row[3])));
        }
        out.sort(java.util.Comparator.comparing(GalleryPicture::createdAt, java.util.Comparator.nullsLast(
                java.util.Comparator.reverseOrder())));
        return out;
    }

    /**
     * Who an older picture shows (drawn before pictures kept the name): the person whose body tags it carries most, when
     * most of them are there. Their tags go in as written, but for the lifelike swaps ("pale skin" drawn as "fair skin").
     */
    static String personIn(String prompt, List<DtStoryLook> storyLooks) {
        if (blank(prompt) || storyLooks.isEmpty()) return null;
        Set<String> drawn = new java.util.HashSet<>(List.of(tags(prompt.split("\n\nNegative:")[0]).split(", ")));
        String best = null;
        double bestShare = 0;
        for (DtStoryLook l : storyLooks) {
            String[] body = tags(nonBlank(l.getBody())).split(", ");
            if (body.length < 3) continue;
            int found = 0;
            for (String t : body) if (drawn.contains(t) || drawn.contains(LIFELIKE.getOrDefault(t, t))) found++;
            double share = (double) found / body.length;
            if (found >= 3 && share >= 0.6 && share > bestShare) {
                best = l.getName();
                bestShare = share;
            }
        }
        return best;
    }

    // ----- Picture tags (the player, 2026-11-25) -----
    // body: fixed, in every picture; intimate: fixed, only where that part of them is bare; outfit: what they wear now,
    // changed by the story; firstOutfit: what they were first seen in, for their portrait. Set for everyone on a card,
    // even before their first picture, and for anyone new in a scene.

    record LookList(List<SeenLook> people) {
    }

    record SeenLook(String name, String sex, Boolean adult, String body, String intimate, String outfit) {
    }

    static final Map<String, Object> LOOK_SCHEMA = obj(ordered(
            "people", Map.of("type", "array", "items", obj(ordered(
                    "name", STRING,
                    "sex", Map.of("type", "string", "enum", List.of("female", "male")),
                    "adult", Map.of("type", "boolean"),
                    "body", STRING,
                    "intimate", STRING,
                    "outfit", STRING), List.of("name", "sex", "adult", "body", "intimate", "outfit")))),
            List.of("people"));
    private static final int LOOK_TOKENS = 3000;
    /** People set in one call, so the reply stays well inside its room. */
    private static final int LOOKS_PER_CALL = 8;

    @Override
    public void recordLooks(Long storyId, String scene) {
        if (storyId == null) return;
        DtStory story = stories.findById(storyId).orElse(null);
        if (story == null) return;
        String player = story.getAvatarName() == null ? "" : story.getAvatarName().trim();
        List<DtStoryLook> rows = lookRows(story);
        List<StoryCast.Card> cards = cardsOf(storyId);
        List<StoryCast.Card> toSet = cards.stream()
                .filter(c -> !blank(nameOf(c)) && !isPlayer(nameOf(c), player) && lookFor(rows, cards, c) == null)
                .sorted(java.util.Comparator.comparingInt((StoryCast.Card c) -> c.scenes == null ? 0 : c.scenes).reversed())
                .limit(LOOKS_PER_CALL).toList();
        if (toSet.isEmpty() && blank(scene)) return;
        log.info("Story {}: picture tags: {} to set ({}), {} sheets", storyId, toSet.size(),
                String.join(", ", toSet.stream().map(StoryPictureServiceImpl::nameOf).toList()), rows.size());
        // The world and cast too: a scene rarely says how old someone is, and without the premise the keeper drew the
        // twelve-year-old kitchen girl of story 9 as a young woman (2026-11-20)
        String world = presetStore.find(story.getPreset()).map(Preset::creatorPrompt).orElse(story.getPremise());
        StringBuilder user = new StringBuilder("# The world and its people (for who is who, and how old they are)\n")
                .append(cut(world, WORLD_CHARS));
        user.append("\n\n# The player's character (never record them)\n").append(player);
        user.append("\n\n# People to set (no sheet yet)\n");
        if (toSet.isEmpty()) user.append("(none)");
        for (StoryCast.Card c : toSet) user.append("- ").append(cardLine(c)).append('\n');
        user.append("\n\n# Sheets already set (only their outfit may change)\n");
        if (rows.isEmpty()) user.append("(none yet)");
        for (DtStoryLook r : rows) {
            user.append("- ").append(r.getName()).append(": outfit ").append(blank(r.getOutfit()) ? "(not set yet: give it)" : r.getOutfit())
                    .append(blank(r.getFirstOutfit()) ? "" : "; usual outfit " + r.getFirstOutfit())
                    // Looks kept the old way had body tags only (before 2026-11-25)
                    .append(r.isAdult() && blank(r.getIntimate()) ? "; intimate not set yet: give it (body " + r.getBody() + ")" : "")
                    .append('\n');
        }
        user.append("\n\n# The scene\n").append(blank(scene) ? "(none)" : StoryServiceImpl.withoutMeanwhile(scene));
        LookList found = gemini.json(story.getAiModel(), "story-looks", StoryPrompts.LOOK_TAGS, user.toString(), LOOK_SCHEMA,
                LookList.class, LOOK_TOKENS);
        if (found == null || found.people() == null || found.people().isEmpty()) return;
        tx.executeWithoutResult(status -> {
            List<DtStoryLook> current = new ArrayList<>(looks.findByStoryIdOrderByIdAsc(storyId));
            // the faces the narrator was offered for new women this reply (LoRA first, the player, 2 Dec)
            List<StoryLoraPool.Entry> offered = new ArrayList<>(offeredFaces(story, current).stream().map(StoryLoraPool.Reserved::face).toList());
            for (SeenLook s : found.people()) {
                if (s == null || blank(s.name()) || isPlayer(s.name(), player)) continue;
                StoryCast.Card card = cardNamed(cards, s.name());
                DtStoryLook row = card != null ? lookFor(current, cards, card) : lookNamed(current, s.name());
                String outfit = outfitTags(s.outfit());
                if (row != null) {
                    // Body and intimate never change once set; only what they wear does. A look kept the old way gets its
                    // intimate tags once.
                    String intimate = tags(nonBlank(s.intimate()));
                    if (row.isAdult() && blank(row.getIntimate()) && !intimate.isBlank()) {
                        row.setIntimate(intimate);
                        looks.save(row);
                    }
                    if (!outfit.isBlank() && !outfit.equals(row.getOutfit())) {
                        row.setOutfit(outfit);
                        if (blank(row.getFirstOutfit())) row.setFirstOutfit(outfit);
                        looks.save(row);
                        log.info("Story {}: outfit now for {}: {}", storyId, row.getName(), outfit);
                    }
                    continue;
                }
                boolean adult = !Boolean.FALSE.equals(s.adult()) && (card == null || !childAge(card.age));
                String body = bodyOnly(s.body());
                if (!adult) body = childLook(body);
                if (body.isBlank()) continue;
                DtStoryLook made = new DtStoryLook();
                made.setStoryId(storyId);
                made.setCharacterId(card == null ? null : card.id);
                made.setName(cut(card != null ? nameOf(card) : s.name().trim(), 200));
                made.setSex(card != null ? sexOf(card.sex, s.sex()) : s.sex());
                made.setAdult(adult);
                made.setBody(body);
                made.setIntimate(adult ? blankToNull(tags(nonBlank(s.intimate()))) : null);
                made.setOutfit(blankToNull(outfit));
                made.setFirstOutfit(blankToNull(outfit));
                StoryLoraPool.Entry face = faceFor(story, card, made, current, offered);
                if (face != null) {
                    offered.removeIf(o -> o.name().equals(face.name()));
                    // Her permanent look is the LoRA's own, so the tags never fight it; her card says the same for the story
                    made.setLoraName(face.name());
                    made.setBody(bodyOnly(face.looks()));
                    if (card != null) cardLooks(card, face);
                    log.info("Story {}: {} takes the face of {}{}", storyId, made.getName(), face.name(), face.beauty() ? " (a beauty)" : "");
                }
                current.add(looks.save(made));
                log.info("Story {}: look set for {}: {} | intimate: {} | outfit: {}", storyId, made.getName(), body,
                        made.getIntimate(), outfit);
            }
        });
    }

    /** The menu for a reply's current text: kept, or made now. */
    private MenuPlan menuPlan(DtStory story, DtStoryMessage reply) {
        int hash = Objects.hashCode(reply.getContent());
        KeptMenu kept = menus.get(reply.getId());
        if (kept != null && kept.textHash() == hash) return kept.plan();
        List<DtStoryLook> rows = lookRows(story);
        MenuPlan written;
        usageTracker.start();
        try {
            String menuPrompt = poses.poses().isEmpty() ? StoryPrompts.PICTURE_MENU
                    : StoryPrompts.PICTURE_MENU + "\n\n" + StoryPrompts.PICTURE_POSES + "\n" + poses.menuList();
            written = gemini.json(gemini.defaultModel(), "story-picture", menuPrompt,
                    brief(story, rows, earlier(story.getId(), reply), playerAsked(story.getId(), reply), reply.getContent()),
                    MENU_SCHEMA, MenuPlan.class, MENU_TOKENS);
        } finally {
            usageTracker.finish(null, null);
        }
        if (written == null) throw new BusinessException(HttpStatus.BAD_GATEWAY, "The scene couldn't be pictured. Try again.");
        MenuPlan plan = cleanMenu(written, story.getAvatarName());
        menus.put(reply.getId(), new KeptMenu(hash, plan));
        return plan;
    }

    /** The menu without the player's character, empty people or moments, and within its limits. */
    static MenuPlan cleanMenu(MenuPlan plan, String avatarName) {
        String player = avatarName == null ? "" : avatarName.trim();
        List<MenuPersonPlan> people = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        for (MenuPersonPlan p : plan.people() == null ? List.<MenuPersonPlan>of() : plan.people()) {
            if (p == null || blank(p.name()) || isPlayer(p.name(), player) || !seen.add(p.name().trim().toLowerCase(Locale.ROOT))) continue;
            List<MomentPlan> moments = p.moments() == null ? List.of() : p.moments().stream().filter(Objects::nonNull)
                    .filter(m -> !blank(m.label()) && !blank(m.action())).limit(MENU_MOMENTS).toList();
            if (moments.isEmpty()) continue;
            people.add(new MenuPersonPlan(p.name().trim(), p.sex(), p.adult(), moments));
            if (people.size() == MENU_PEOPLE) break;
        }
        return new MenuPlan(people, plan.scenery(), plan.autoName(), plan.autoMoment());
    }

    /** The menu's best picture: its auto pick, or the first person. Null when nobody is in the scene. */
    static MenuPersonPlan autoPerson(MenuPlan plan) {
        if (plan.people().isEmpty()) return null;
        return plan.people().stream().filter(p -> plan.autoName() != null && p.name().equalsIgnoreCase(plan.autoName().trim()))
                .findFirst().orElse(plan.people().get(0));
    }

    static int autoMoment(MenuPlan plan) {
        MenuPersonPlan p = autoPerson(plan);
        if (p == null) return 1;
        boolean named = plan.autoName() != null && p.name().equalsIgnoreCase(plan.autoName().trim());
        int n = named && plan.autoMoment() != null ? plan.autoMoment() : 1;
        return n < 1 || n > p.moments().size() ? 1 : n;
    }

    /**
     * One person in one moment: their fixed body, their intimate tags only when that part of them is bare in an explicit
     * moment, what they wear in it, and the moment's pose and place.
     */
    private Prompts promptsFor(DtStory story, MenuPersonPlan who, MomentPlan moment) {
        DtStoryLook look = lookFor(lookRows(story), cardsOf(story.getId()), who.name());
        boolean adult = !Boolean.FALSE.equals(who.adult()) && (look == null || look.isAdult());
        boolean explicit = Boolean.TRUE.equals(moment.explicit()) && adult;
        Prompts composed = withNever(composeFor(who.name(), look == null ? who.sex() : nonBlank(look.getSex(), who.sex()), adult,
                look == null ? null : look.getBody(), look == null ? null : look.getIntimate(), moment, explicit, story.getAvatarSex()),
                look == null ? null : look.getNeverTags());
        StoryPoseCatalog.Pose pose = explicit ? poses.pose(moment.pose()) : null;
        if (!explicit) return withPoseSense(composed);
        String heat = heatOf(moment.heat(), pose);
        String face = faceOf(moment.face());
        if (pose == null) return withHeat(withPoseSense(composed), heat, face, false);
        log.info("Story {}: {} in {} ({}), {}{}", story.getId(), who.name(), pose.id(), pose.variant(moment.hold()).id(), heat,
                face == null ? "" : ", " + face);
        return withHeat(withCatalogPose(composed, pose, pose.variant(moment.hold()), VIEW_TURN.getAndIncrement(),
                poses.positionWords()), heat, face, false);
    }

    /**
     * Her face in an explicit picture, by how hot the moment is (the player, 2026-11-27: "most of the picture have face too
     * bland"; tested on Prefect and Diving Real-Asian). Weighted, and placed right after the quality tags so they come
     * just after her LoRA trigger and beat the character's usual calm face.
     */
    static final Map<String, String> HEAT = Map.of(
            "aroused", "(blush:1.2), half-closed eyes, (open mouth:1.2), heavy breathing, sweat",
            "moaning", "(moaning:1.3), open mouth, (blush:1.3), teary eyes, furrowed brow, drooling, sweat",
            "ecstasy", "(ahegao:1.2), rolling eyes, tongue out, drooling, (heart-shaped pupils:1.1), trembling, (blush:1.3), sweat");
    /**
     * How she shows it, from her manner and mood (the player, 2026-11-27: a shy woman and a bold one got the same face).
     * Added beside the heat level, a little lighter, so the level still leads.
     */
    static final Map<String, String> FACES = Map.of(
            "shy", "(embarrassed:1.1), shy, looking away, nervous",
            "tender", "loving gaze, (soft expression:1.1), affectionate",
            "playful", "(teasing:1.1), playful, naughty face",
            "bold", "(seductive:1.1), confident, lustful eyes, looking at viewer",
            "dominant", "(smug:1.1), dominant, half-lidded eyes, looking down");

    /** The menu's face style, or null when it gave none or one we don't draw. */
    static String faceOf(String chosen) {
        if (chosen == null) return null;
        String f = chosen.trim().toLowerCase(Locale.ROOT);
        return FACES.containsKey(f) ? f : null;
    }

    /** The menu writer's own face tags, taken out so the level alone sets her face. */
    private static final Set<String> FACE_WORDS = Set.of("closed mouth", "parted lips", "light smile", "smile", "gentle smile",
            "calm", "expressionless", "eyes closed", "closed eyes", "half-closed eyes", "open mouth", "blush", "flush",
            "flushed", "moaning", "teary eyes", "tears", "drooling", "saliva", "tongue out", "ahegao", "rolling eyes",
            "heavy breathing", "furrowed brow", "trembling", "sweat", "heart-shaped pupils", "seductive smile", "smirk");

    /** The level the menu chose, or one that fits the position: aroused for foreplay and afterglow, moaning otherwise. */
    static String heatOf(String chosen, StoryPoseCatalog.Pose pose) {
        if (chosen != null && HEAT.containsKey(chosen.trim().toLowerCase(Locale.ROOT))) return chosen.trim().toLowerCase(Locale.ROOT);
        return pose != null && (pose.id().equals("foreplay") || pose.id().equals("after")) ? "aroused" : "moaning";
    }

    /**
     * Her face at this level. realistic: a photographic base, where floating hearts and effect marks look out of place
     * (tested 2026-11-27), so those are kept out; on the anime base only ecstasy has hearts.
     */
    static Prompts withHeat(Prompts prompts, String heat, boolean realistic) {
        return withHeat(prompts, heat, null, realistic);
    }

    /** The same, with her face style (shy, tender, playful, bold, dominant) after the level. */
    static Prompts withHeat(Prompts prompts, String heat, String face, boolean realistic) {
        String level = HEAT.get(heat);
        if (level == null) return prompts;
        if (face != null && FACES.containsKey(face)) level = level + ", " + FACES.get(face);
        if (realistic) level = level.replace(", (heart-shaped pupils:1.1)", "");
        List<String> pos = new ArrayList<>();
        for (String t : prompts.positive().split(",\\s*")) {
            String w = StoryPoseCatalog.bare(t);
            if (!w.isEmpty() && !FACE_WORDS.contains(w)) pos.add(t.trim());
        }
        String p = String.join(", ", pos);
        p = p.startsWith(QUALITY) ? QUALITY + ", " + level + p.substring(QUALITY.length()) : level + ", " + p;
        boolean noHearts = realistic || !heat.equals("ecstasy");
        String negative = prompts.negative() + (noHearts ? ", heart, spoken heart, heart-shaped pupils" : "")
                + (realistic ? ", motion lines, emphasis lines, speech bubble" : "");
        return new Prompts(tags(p), tags(negative), prompts.mature(), prompts.allowMature());
    }

    /** Tags a person may have written for their own pose, kept out when the catalog's position replaces them. */
    private static final Set<String> SEX_WORDS = Set.of("sex", "penis", "vaginal", "pussy", "nipples", "hetero", "faceless male");

    /**
     * The catalog's tested position in place of the menu writer's: its base, the variant's tags and a view (turn picks it),
     * the player's head out of frame where that worked, or the player's own eyes for a pov variant (the player, 2026-11-26:
     * face to face with both hands on her breasts drew her leg up from outside, and right through his eyes).
     */
    static Prompts withCatalogPose(Prompts prompts, StoryPoseCatalog.Pose pose, StoryPoseCatalog.Variant variant, int turn,
                                   Set<String> positionWords) {
        List<String> pos = new ArrayList<>();
        for (String t : prompts.positive().split(",\\s*")) {
            String w = StoryPoseCatalog.bare(t);
            if (w.isEmpty() || positionWords.contains(w) || FRAMING.contains(w) || POSITION_NAMES.contains(w)) continue;
            if (variant.pov() && w.equals("faceless male")) continue;
            if (!blank(pose.sex()) && SEX_WORDS.contains(w) && !w.equals("hetero") && !w.equals("faceless male")) continue;
            pos.add(t.trim());
        }
        List<String> add = new ArrayList<>();
        if (!blank(pose.sex())) add.add(pose.sex());
        add.add(pose.base());
        if (!blank(variant.tags())) add.add(variant.tags());
        if (variant.pov()) add.add("(pov:1.2), first-person view, pov hands");
        else if (!pose.views().isEmpty()) add.add(pose.views().get(Math.floorMod(turn, pose.views().size())));
        boolean outOfFrame = !variant.pov() && "outOfFrame".equals(pose.face());
        // Every catalog position has the player in it: the menu's own tags may not have said so (story 60, 2026-11-27: a
        // paizuri and a spooning picture went out as "1girl" alone)
        if (!pos.contains("1boy")) {
            int girl = pos.indexOf("1girl");
            pos.add(girl < 0 ? 0 : girl + 1, variant.pov() ? "1boy, hetero" : "1boy, faceless male, hetero, " + GROWN_MAN);
        }
        if (outOfFrame) add.add("(head out of frame:1.3)");
        int at = Math.max(pos.indexOf("broad shoulders"), Math.max(pos.indexOf("mature"), pos.indexOf("nsfw")));
        pos.addAll(at < 0 ? pos.size() : at + 1, add);
        String negative = prompts.negative() + ", " + pose.neg()
                + (outOfFrame ? ", male face, man's face, beard, facial hair, mustache" : "")
                + (variant.pov() ? ", male face, from side" : ", pov, first-person view");
        return new Prompts(tags(String.join(", ", pos)), tags(negative), prompts.mature(), prompts.allowMature());
    }

    /** Position names the menu writer may use, taken out when the catalog's position replaces them. */
    private static final Set<String> POSITION_NAMES = Set.of("doggystyle", "sex from behind", "missionary", "cowgirl position",
            "reverse cowgirl position", "mating press", "standing sex", "spooning", "prone bone", "girl on top", "straddling",
            "fellatio", "paizuri", "handjob", "cunnilingus", "69", "lying on back", "lying on stomach", "standing", "kneeling");

    /**
     * Doggystyle on a bed, seen from outside (the player, 2026-11-26, from Civitai tests on the same seed): side, from
     * above with his hand on her hip, and from the front with her looking at the viewer. Each picture takes the next.
     */
    static final List<String> DOGGY_VIEWS = List.of(
            "(on all fours:1.3), from side, full body, arched back, hanging breasts",
            "(on all fours:1.3), from above, arched back, grabbing another's hip",
            "(on all fours:1.3), from front, looking at viewer, hanging breasts, man behind her");
    /** Standing doggystyle: the four of the five tested views that came out right (the leg lift didn't). */
    static final List<String> STANDING_DOGGY_VIEWS = List.of(
            "bent over, from side, full body, hands on own knees, arched back, hanging breasts",
            "bent over, hands on table, from side, arched back, hanging breasts, grabbing another's hip",
            "bent over, hands on wall, against wall, from side, arched back",
            "bent over, from front, looking at viewer, hanging breasts, hands on own knees, man behind her");
    /** Framing the tag writer may have chosen, replaced by the view a doggystyle picture takes. */
    private static final Set<String> FRAMING = Set.of("from behind", "from above", "from below", "from side", "from front",
            "side view", "close-up", "cowboy shot", "upper body", "full body", "looking at viewer", "looking back", "medium shot",
            "on all fours", "bent over", "ass focus", "pov crotch", "pov hands", "looking down");
    private static final java.util.concurrent.atomic.AtomicInteger VIEW_TURN = new java.util.concurrent.atomic.AtomicInteger();

    static Prompts withPoseSense(Prompts prompts) {
        return withPoseSense(prompts, VIEW_TURN.getAndIncrement());
    }

    /** Tags that fight the pose, and the view a doggystyle picture takes (turn picks it). */
    static Prompts withPoseSense(Prompts prompts, int turn) {
        List<String> pos = new ArrayList<>(java.util.Arrays.stream(prompts.positive().split(",\s*")).map(String::trim)
                .filter(t -> !t.isEmpty()).toList());
        Set<String> lower = new LinkedHashSet<>(pos.stream().map(t -> t.toLowerCase(Locale.ROOT)).toList());
        String negative = prompts.negative();
        // The framing tag is "cowboy shot"; the menu writer once wrote "cowgirl shot", which reads as a sex position
        pos.replaceAll(t -> t.equalsIgnoreCase("cowgirl shot") ? "cowboy shot" : t);
        if (lower.contains("doggystyle")) {
            boolean standing = lower.contains("standing") || lower.contains("standing sex");
            List<String> views = standing ? STANDING_DOGGY_VIEWS : DOGGY_VIEWS;
            String view = views.get(Math.floorMod(turn, views.size()));
            pos.removeIf(t -> FRAMING.contains(t.toLowerCase(Locale.ROOT)));
            int at = pos.indexOf("doggystyle");
            pos.set(at, standing ? "(standing sex:1.2), (doggystyle:1.1), standing, sex from behind, " + view
                    : "(doggystyle:1.2), sex from behind, " + view);
            pos.removeIf(t -> t.equalsIgnoreCase("standing sex") || t.equalsIgnoreCase("standing") || t.equalsIgnoreCase("sex from behind"));
            // Without these she came out upright like reverse cowgirl, or kneeling on the bed when standing
            negative = tags(negative + ", reverse cowgirl position, girl on top, straddling, pov, first-person view"
                    + (standing ? ", on all fours, kneeling, lying" : ", upright, sitting"));
        }
        return new Prompts(tags(String.join(", ", pos)), negative, prompts.mature(), prompts.allowMature());
    }


    /**
     * A character LoRA for a new woman in a game that gives them out, or null. Never one another person in the story has,
     * nor a look-alike of one; the story's exceptionally beautiful woman takes one of the player's beauties.
     */
    /** The faces kept free for the next new women of this story (none where the story gives no faces). */
    private List<StoryLoraPool.Reserved> offeredFaces(DtStory story, List<DtStoryLook> current) {
        if (!story.isLoraFaces()) return List.of();
        List<String> used = current.stream().map(DtStoryLook::getLoraName).filter(Objects::nonNull).toList();
        boolean nonHumanOk = story.getPreset() != null && presetStore.extras(story.getPreset()).loraNonHuman();
        return faces.reserve(story.getId(), nonHumanOk, used);
    }

    @Override
    public String newFacesNote(Long storyId) {
        DtStory story = storyId == null ? null : stories.findById(storyId).orElse(null);
        if (story == null || !story.isLoraFaces()) return null;
        List<StoryLoraPool.Reserved> offered = offeredFaces(story, looks.findByStoryIdOrderByIdAsc(storyId));
        if (offered.isEmpty()) return null;
        List<String> lines = new ArrayList<>();
        char letter = 'A';
        for (StoryLoraPool.Reserved r : offered) lines.add((letter++) + " (" + r.kind() + "): " + StoryLoraPool.plain(r.face()));
        return "NEW WOMEN'S LOOKS: if a grown woman the story hasn't shown before appears in this reply (not his own family), "
                + "give her one of these looks, as written, each to one woman only; her age and beauty follow the one you give: "
                + String.join("; ", lines) + ". Anyone else is described as you see fit.";
    }

    private StoryLoraPool.Entry faceFor(DtStory story, StoryCast.Card card, DtStoryLook made, List<DtStoryLook> current,
                                        List<StoryLoraPool.Entry> offered) {
        if (!story.isLoraFaces() || made.getLoraName() != null) return null;
        // The hero's own family keep their own faces (the player, 2026-11-26)
        if (card != null && Boolean.TRUE.equals(card.family)) return null;
        if (!StoryLoraPool.takesFace(made.getSex(), made.isAdult(), card == null ? null : card.age, card == null ? null : card.looks)) return null;
        List<String> used = current.stream().map(DtStoryLook::getLoraName).filter(Objects::nonNull).toList();
        boolean nonHumanOk = story.getPreset() != null && presetStore.extras(story.getPreset()).loraNonHuman();
        // Her age band picks the LoRA's band: thirties or twenties (the player, 2026-11-27)
        boolean thirties = StoryLoraPool.inThirties(card == null ? null : card.age);
        // Her face keeps to the looks the story already gave her (phase 6, the player, 2 Dec): no face with her hair, none
        String said = String.join(", ", java.util.stream.Stream.of(made.getBody(), card == null ? null : card.looks).filter(Objects::nonNull).toList());
        // LoRA first: the face the narrator was offered and gave her
        StoryLoraPool.Entry given = StoryLoraPool.matchReserved(offered.stream().filter(o -> !used.contains(o.name())).toList(), said);
        if (given != null) {
            log.info("Story {}: {} was written with the offered face of {}", story.getId(), made.getName(), given.name());
            return given;
        }
        StoryLoraPool.Entry face = faces.pick(card != null && Boolean.TRUE.equals(card.beauty), thirties, nonHumanOk, used, said);
        if (face == null) log.info("Story {}: no free face keeps the looks the story gave {} ({}): she keeps her own", story.getId(), made.getName(), said);
        return face;
    }

    /** Her card's looks follow her LoRA, so the narrator describes the face the pictures show. */
    private void cardLooks(StoryCast.Card card, StoryLoraPool.Entry face) {
        if (card.id == null) return;
        characters.findById(card.id).ifPresent(row -> {
            StoryCast.Card saved = GameDefs.read(row.getCard(), StoryCast.Card.class);
            if (saved == null) return;
            saved.looks = face.looks();
            row.setCard(GameDefs.write(saved));
            characters.save(row);
        });
    }

    /** The LoRA a person's look carries, or null. */
    private StoryLoraPool.Entry faceOf(DtStoryLook look) {
        return look == null || look.getLoraName() == null ? null : faces.named(look.getLoraName());
    }

    /** The story's LoRAs for this sex, plus the person's own face LoRA. */
    private Map<String, Double> lorasWith(DtStory story, String sex, StoryLoraPool.Entry face) {
        Map<String, Double> out = new LinkedHashMap<>(loraWeights(lorasFor(storyLoras(story), sex)));
        if (face != null) out.put(face.air(), face.weight());
        return out;
    }

    /** The face LoRA's trigger word right after the quality tags, where a LoRA's trigger is read best. */
    static Prompts withFace(Prompts prompts, StoryLoraPool.Entry face) {
        if (face == null || blank(face.trigger())) return prompts;
        String p = prompts.positive();
        String positive = p.startsWith(QUALITY) ? QUALITY + ", " + face.trigger() + p.substring(QUALITY.length()) : face.trigger() + ", " + p;
        return new Prompts(positive, prompts.negative(), prompts.mature(), prompts.allowMature());
    }

    /**
     * The player's own negative tags for a person (2026-11-26): added to the negative, and taken out of the positive so a
     * tag the player never wants (earrings in the outfit, say) isn't asked for and kept out at once.
     */
    static Prompts withNever(Prompts prompts, String never) {
        String n = tags(nonBlank(never));
        if (n.isBlank()) return prompts;
        Set<String> out = new LinkedHashSet<>(List.of(n.toLowerCase(Locale.ROOT).split(", ")));
        String positive = String.join(", ", java.util.Arrays.stream(prompts.positive().split(",\\s*"))
                .filter(t -> !out.contains(t.trim().toLowerCase(Locale.ROOT))).toList());
        return new Prompts(positive, tags(prompts.negative() + ", " + n), prompts.mature(), prompts.allowMature());
    }

    static Prompts composeFor(String name, String sex, boolean adult, String body, String intimate, MomentPlan moment,
                              boolean explicit, String playerSex) {
        return composeFor(name, sex, adult, body, intimate, moment, explicit, playerSex, null);
    }

    static Prompts composeFor(String name, String sex, boolean adult, String body, String intimate, MomentPlan moment,
                              boolean explicit, String playerSex, String playerLook) {
        String look = nonBlank(body);
        if (explicit && Boolean.TRUE.equals(moment.undressed()) && !blank(intimate)) look = look + ", " + intimate;
        Person person = new Person(name, sex, adult, look, nonBlank(moment.clothing()), nonBlank(moment.action()));
        return compose(new ScenePlan(List.of(person), nonBlank(moment.scene()), explicit, name),
                blank(look) ? Map.of() : Map.of(name, look), playerSex, playerLook);
    }

    // ----- A story's own LoRAs (the player, 2026-11-25: Tang Dynasty Hanfu for the xianxia stories) -----

    private List<StoryPresetStore.PictureLora> storyLoras(DtStory story) {
        return story.getPreset() == null ? List.of() : presetStore.extras(story.getPreset()).pictureLoras();
    }

    static Map<String, Double> loraWeights(List<StoryPresetStore.PictureLora> loras) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (StoryPresetStore.PictureLora l : loras) out.put(l.air(), l.weight());
        return out;
    }

    static String triggers(List<StoryPresetStore.PictureLora> loras) {
        return tags(String.join(", ", loras.stream().map(StoryPresetStore.PictureLora::trigger).filter(t -> !blank(t)).toList()));
    }

    /** The story's LoRAs that draw a person of this sex (null: a picture of a place, only LoRAs for anyone). */
    static List<StoryPresetStore.PictureLora> lorasFor(List<StoryPresetStore.PictureLora> loras, String sex) {
        return loras.stream().filter(l -> l.fits(sex)).toList();
    }

    /** The clothes words for a person: the triggers of the LoRAs drawing them, the stand-in words of those that don't. */
    static String clothesWords(List<StoryPresetStore.PictureLora> loras, String sex) {
        List<String> words = new ArrayList<>();
        for (StoryPresetStore.PictureLora l : loras) words.add(nonBlank(l.fits(sex) ? l.trigger() : l.otherTrigger()));
        return tags(String.join(", ", words));
    }

    /** A person's sex as their picture tags or the menu have it. */
    private String sexOf(DtStory story, MenuPersonPlan who) {
        if (who == null) return null;
        DtStoryLook look = lookFor(lookRows(story), cardsOf(story.getId()), who.name());
        return look == null || blank(look.getSex()) ? who.sex() : look.getSex();
    }

    private static final Pattern UNDRESSED = Pattern.compile("^(completely nude|nude|naked|fully nude)$");

    /** A moment with the story's clothes words added, unless the person wears nothing at all in it. */
    static MomentPlan dressedFor(MomentPlan m, List<StoryPresetStore.PictureLora> loras) {
        return dressedFor(m, loras, null, true);
    }

    static MomentPlan dressedFor(MomentPlan m, List<StoryPresetStore.PictureLora> loras, String sex) {
        return dressedFor(m, loras, sex, false);
    }

    private static MomentPlan dressedFor(MomentPlan m, List<StoryPresetStore.PictureLora> loras, String sex, boolean anyone) {
        String words = anyone ? triggers(loras) : clothesWords(loras, sex);
        String clothing = nonBlank(m.clothing()).trim().toLowerCase(Locale.ROOT);
        if (words.isBlank() || clothing.isBlank() || UNDRESSED.matcher(clothing).matches()) return m;
        return new MomentPlan(m.label(), m.withPlayer(), m.clothing() + ", " + words, m.undressed(), m.action(), m.scene(), m.explicit(),
                m.pose(), m.hold(), m.heat());
    }

    // ----- Portraits (the player, 2026-11-25) -----

    /** A portrait: facing the viewer, upper body, plain background; always a safe picture. */
    static final String PORTRAIT = "solo, portrait, upper body, looking at viewer, light smile, closed mouth, simple background";

    @Override
    public StoryPortrait portrait(PortraitRequest request) {
        if (request == null || request.storyId() == null || request.lookId() == null) throw bad("Whose portrait is this?");
        DtStory story = stories.findById(request.storyId()).orElseThrow(StoryPictureServiceImpl::notFound);
        DtStoryLook look = looks.findById(request.lookId()).filter(l -> l.getStoryId().equals(story.getId()))
                .orElseThrow(() -> bad("That person has no picture tags yet."));
        Prompts prompts = withFace(portraitPrompts(look, clothesWords(storyLoras(story), look.getSex())), faceOf(look));
        log.info("Portrait for story {} {}: {} | negative: {}", story.getId(), look.getName(), prompts.positive(), prompts.negative());
        Picture drawn = drawer.draw(prompts.positive(), prompts.negative(), prompts.allowMature(),
                lorasWith(story, look.getSex(), faceOf(look)));
        Long[] saved = new Long[1];
        tx.executeWithoutResult(status -> {
            portraits.deleteByLookId(look.getId());
            DtStoryPortrait p = new DtStoryPortrait();
            p.setStoryId(story.getId());
            p.setLookId(look.getId());
            p.setPrompt(prompts.positive() + "\n\nNegative: " + prompts.negative());
            p.setContentType(drawn.contentType());
            p.setData(drawn.data());
            saved[0] = portraits.save(p).getId();
        });
        return new StoryPortrait(look.getId(), saved[0]);
    }

    /** Their fixed body and the outfit they were first seen in, never their intimate tags. */
    static Prompts portraitPrompts(DtStoryLook look) {
        return portraitPrompts(look, "");
    }

    /** trigger: the story's LoRA words for clothes, worn in the portrait. */
    static Prompts portraitPrompts(DtStoryLook look, String trigger) {
        boolean female = "female".equalsIgnoreCase(look.getSex());
        List<String> positive = new ArrayList<>(List.of(QUALITY, female ? "1girl" : "1boy"));
        if (!female) positive.add("male focus");
        if (look.isAdult()) positive.add("adult");
        positive.add(lifelike(bodyOnly(look.getBody()), look.getBody()));
        positive.add(DETAILED_EYES);
        // Someone whose outfit isn't known yet is still drawn dressed: without one, Lei Jing's portrait came out
        // bare-shouldered (local test, 2026-11-25)
        String outfit = nonBlank(look.getFirstOutfit(), look.getOutfit());
        positive.add(blank(outfit) || outfit.contains("nude") ? "fully clothed, hanfu" : outfit);
        positive.add(nonBlank(trigger));
        positive.add(PORTRAIT);
        positive.add(SKIN);
        positive.add(MODEST);
        positive.add("sfw");
        String teeth = teethNegative(look.getBody());
        String negative = NEGATIVE + (teeth.isEmpty() ? "" : ", " + teeth) + ", " + NOT_EXPLICIT + ", " + NOT_REVEALING
                + (look.isAdult() ? ", " + NOT_CHILDLIKE : "");
        return withNever(new Prompts(tags(String.join(", ", positive)), tags(negative), false, look.isAdult()), look.getNeverTags());
    }

    @Override
    public Picture portraitImage(Long portraitId) {
        if (portraitId == null) throw notFound();
        return tx.execute(status -> portraits.findById(portraitId)
                .map(p -> new Picture(p.getContentType(), p.getData()))
                .orElseThrow(StoryPictureServiceImpl::notFound));
    }

    // ----- Looks and cards -----

    private DtStoryMessage replyOf(DtStory story, Long messageId) {
        DtStoryMessage reply = messages.findById(messageId == null ? -1L : messageId)
                .filter(m -> m.getStory().getId().equals(story.getId()))
                .orElseThrow(StoryPictureServiceImpl::notFound);
        if (!NARRATOR.equals(reply.getRole()) || !STORY.equals(reply.getKind())) throw bad("Only a scene of the story can be pictured.");
        return reply;
    }

    /**
     * A story's looks. Looks saved the old way (one "look" entry of body tags per name, before 2026-11-25) become rows the
     * first time they are read, so nobody already pictured changes face.
     */
    private List<DtStoryLook> lookRows(DtStory story) {
        List<DtStoryLook> rows = new ArrayList<>(looks.findByStoryIdOrderByIdAsc(story.getId()));
        List<DtStoryEntry> old = entries.findByStoryIdAndKindOrderByIdAsc(story.getId(), LOOK).stream()
                .filter(e -> lookNamed(rows, e.getName()) == null && !blank(e.getBody())).toList();
        if (old.isEmpty()) return rows;
        List<StoryCast.Card> cards = cardsOf(story.getId());
        tx.executeWithoutResult(status -> {
            for (DtStoryEntry e : old) {
                StoryCast.Card card = cardNamed(cards, e.getName());
                DtStoryLook r = new DtStoryLook();
                r.setStoryId(story.getId());
                r.setCharacterId(card == null ? null : card.id);
                r.setName(cut(e.getName(), 200));
                r.setSex(card == null ? null : sexOf(card.sex, null));
                r.setAdult(!isChildLook(e.getBody()));
                r.setBody(bodyOnly(e.getBody()));
                rows.add(looks.save(r));
            }
        });
        return rows;
    }

    private List<StoryCast.Card> cardsOf(Long storyId) {
        List<StoryCast.Card> out = new ArrayList<>();
        for (DtStoryCharacter e : characters.findByStoryIdOrderByIdAsc(storyId)) {
            StoryCast.Card c = GameDefs.read(e.getCard(), StoryCast.Card.class);
            if (c == null) continue;
            c.id = e.getId();
            out.add(c);
        }
        return out;
    }

    /** A card's look: by its row, or by its name or label. */
    static DtStoryLook lookFor(List<DtStoryLook> rows, List<StoryCast.Card> cards, StoryCast.Card c) {
        for (DtStoryLook r : rows) if (c.id != null && c.id.equals(r.getCharacterId())) return r;
        DtStoryLook byName = lookNamed(rows, c.name);
        return byName != null ? byName : lookNamed(rows, c.label);
    }

    /** Someone's look by the name a scene calls them: their row, or their card's. */
    static DtStoryLook lookFor(List<DtStoryLook> rows, List<StoryCast.Card> cards, String name) {
        DtStoryLook r = lookNamed(rows, name);
        if (r != null) return r;
        StoryCast.Card c = cardNamed(cards, name);
        return c == null ? null : lookFor(rows, cards, c);
    }

    static DtStoryLook lookNamed(List<DtStoryLook> rows, String name) {
        if (blank(name)) return null;
        return rows.stream().filter(r -> r.getName().equalsIgnoreCase(name.trim())).findFirst().orElse(null);
    }

    static StoryCast.Card cardNamed(List<StoryCast.Card> cards, String name) {
        if (blank(name)) return null;
        String key = name.trim();
        return cards.stream().filter(c -> (c.name != null && c.name.trim().equalsIgnoreCase(key))
                || (c.label != null && c.label.trim().equalsIgnoreCase(key))).findFirst().orElse(null);
    }

    private static String nameOf(StoryCast.Card c) {
        return !blank(c.name) ? c.name.trim() : nonBlank(c.label).trim();
    }

    private static String cardLine(StoryCast.Card c) {
        StringBuilder out = new StringBuilder(nameOf(c));
        if (!blank(c.label) && !blank(c.name)) out.append(" (called \"").append(c.label).append("\")");
        String[][] parts = {{"sex", c.sex}, {"age", c.age}, {"role", c.role}, {"level", c.level}, {"looks", c.looks},
                {"origin", c.origin}};
        for (String[] part : parts) if (!blank(part[1])) out.append("; ").append(part[0]).append(": ").append(part[1].trim());
        return out.toString();
    }

    private static boolean isPlayer(String name, String player) {
        if (blank(name)) return false;
        String n = name.trim().toLowerCase(Locale.ROOT);
        return n.equals(player.toLowerCase(Locale.ROOT)) || n.equals("you") || n.equals("player") || n.startsWith("the player");
    }

    private static final Pattern LEADING_AGE = Pattern.compile("^\\s*(\\d{1,2})\\b");
    private static final Pattern CHILD_WORDS = Pattern.compile("(?i)\\b(child|kid|girl of|boy of|young teen|toddler)\\b");

    /** A card's age that says they are under eighteen. */
    static boolean childAge(String age) {
        if (blank(age)) return false;
        java.util.regex.Matcher m = LEADING_AGE.matcher(age);
        if (m.find()) return Integer.parseInt(m.group(1)) < 18;
        return CHILD_WORDS.matcher(age).find();
    }

    private static String sexOf(String cardSex, String said) {
        String s = nonBlank(cardSex).trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("f") || s.startsWith("w")) return "female";
        if (s.startsWith("m")) return "male";
        return said;
    }

    /** An outfit's tags: clothes and hairstyle, no numbers or long phrases. */
    static String outfitTags(String outfit) {
        if (blank(outfit)) return "";
        List<String> kept = new ArrayList<>();
        for (String t : tags(outfit).split(", ")) {
            if (t.isEmpty() || t.matches(".*\\d.*") || t.split(" ").length > 4) continue;
            kept.add(t);
        }
        return String.join(", ", kept);
    }

    /**
     * Prefect draws an open mouth with fangs or a jagged shark's mouth (the player, 2026-11-25), so they are kept out of
     * every picture, unless the person's own body has them.
     */
    static final String TEETH = "sharp teeth, fangs, fang, skin fang, shark teeth";

    static String teethNegative(String body) {
        String b = nonBlank(body).toLowerCase(Locale.ROOT);
        String marks = marksNegative(b);
        String teeth = b.contains("fang") || b.contains("sharp teeth") ? "" : TEETH;
        return teeth.isEmpty() ? marks : marks.isEmpty() ? teeth : teeth + ", " + marks;
    }

    /**
     * Prefect adds piercings and tattoos nobody asked for (the player, 2026-11-26), so they are kept out of every picture,
     * each kind unless the person's own tags have one. Earrings are jewellery, not kept out.
     */
    static final String PIERCINGS = "piercing, navel piercing, nipple piercing, nose piercing, lip piercing, tongue piercing, "
            + "eyebrow piercing, body piercing";
    static final String TATTOOS = "tattoo, tattoos, body markings, womb tattoo, pubic tattoo, arm tattoo, back tattoo";

    /**
     * What is kept out of this person's pictures because of who they are (teeth, piercings, tattoos they don't have),
     * for the panel (the player, 2026-11-26); every picture also has NEGATIVE and the safety tags.
     */
    static String personNegative(DtStoryLook look) {
        return teethNegative(nonBlank(look.getBody()) + ", " + nonBlank(look.getIntimate()));
    }

    static String marksNegative(String looks) {
        String l = nonBlank(looks).toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        if (!l.contains("piercing")) out.add(PIERCINGS);
        if (!l.contains("tattoo")) out.add(TATTOOS);
        return String.join(", ", out);
    }

    private static String blankToNull(String s) {
        return blank(s) ? null : s;
    }

    private static String nonBlank(String s, String otherwise) {
        return blank(s) ? nonBlank(otherwise) : s;
    }

    /**
     * The few messages before the pictured reply (the player's line and the reply before it), so a state set earlier
     * carries over: someone who undressed last turn is still undressed, though this reply doesn't say so again.
     */
    private String earlier(Long storyId, DtStoryMessage reply) {
        List<DtStoryMessage> before = messages.findByStoryIdOrderBySeqAsc(storyId).stream()
                .filter(m -> m.getSeq() < reply.getSeq()).toList();
        StringBuilder out = new StringBuilder();
        for (DtStoryMessage m : before.subList(Math.max(0, before.size() - EARLIER_MESSAGES), before.size())) {
            boolean player = !NARRATOR.equals(m.getRole());
            String text = player ? m.getContent() : StoryServiceImpl.withoutMeanwhile(m.getContent());
            out.append(player ? "Player: " : "Narrator: ").append(cut(nonBlank(text), EARLIER_CHARS)).append("\n\n");
        }
        return out.toString().trim();
    }

    /**
     * The player's message this reply answers, or null. The System's Last Offer (2026-11-26): the narrator wrote the
     * player's doggy-with-her-arm-pulled-back exactly, but the menu, reading that message only as "just before", offered
     * a generic doggystyle with her looking at the viewer and left the arm out.
     */
    private String playerAsked(Long storyId, DtStoryMessage reply) {
        return messages.findByStoryIdOrderBySeqAsc(storyId).stream()
                .filter(m -> m.getSeq() < reply.getSeq())
                .reduce((a, b) -> b)
                .filter(m -> !NARRATOR.equals(m.getRole()))
                .map(DtStoryMessage::getContent).filter(t -> !blank(t)).orElse(null);
    }

    private String brief(DtStory story, List<DtStoryLook> rows, String earlier, String asked, String scene) {
        String world = presetStore.find(story.getPreset()).map(Preset::creatorPrompt).orElse(story.getPremise());
        Map<String, String> natures = new LinkedHashMap<>();
        List<StoryCast.Card> cards = cardsOf(story.getId());
        for (DtStoryLook r : rows) {
            StoryCast.Card c = StoryCast.find(cards, r.getName());
            if (c == null) continue;
            String n = nature(c.personality, c.mood);
            if (n != null) natures.put(r.getName(), n);
        }
        return brief(story, rows, earlier, asked, scene, world, natures);
    }

    /** Her manner and mood now, for the sheet the menu writer reads; null when the card has neither. */
    static String nature(String personality, String mood) {
        List<String> parts = new ArrayList<>();
        if (!blank(personality)) parts.add("manner " + cut(personality.trim(), 200));
        if (!blank(mood)) parts.add("mood now " + cut(mood.trim(), 100));
        return parts.isEmpty() ? null : String.join("; ", parts);
    }

    /** What the menu writer reads: the world, the player's character, each person's sheet, what the player asked, the scene. */
    static String brief(DtStory story, List<DtStoryLook> rows, String earlier, String asked, String scene, String world) {
        return brief(story, rows, earlier, asked, scene, world, Map.of());
    }

    /** natures: each person's manner and mood now by name, so her face in a picture is hers. */
    static String brief(DtStory story, List<DtStoryLook> rows, String earlier, String asked, String scene, String world,
                        Map<String, String> natures) {
        StringBuilder out = new StringBuilder("# The world\n").append(cut(world, WORLD_CHARS));
        out.append("\n\n# The player's character\nName: ").append(story.getAvatarName());
        if (!blank(story.getAvatarSex())) out.append("\nSex: ").append(story.getAvatarSex());
        if (!blank(story.getAvatarProfile())) out.append("\nNotes: ").append(story.getAvatarProfile());
        out.append("\n\n# People's sheets\n");
        if (rows.isEmpty()) out.append("(none yet)");
        for (DtStoryLook r : rows) {
            out.append("- ").append(r.getName()).append(r.isAdult() ? "" : " (a child)").append(": body ").append(r.getBody())
                    .append("; outfit now ").append(blank(r.getOutfit()) ? "(not set)" : r.getOutfit())
                    .append(natures.containsKey(r.getName()) ? "; " + natures.get(r.getName()) : "").append('\n');
        }
        if (!earlier.isBlank()) {
            out.append("\n\n# Just before (only for what still holds: who is undressed, hurt, holding what, where they are)\n")
                    .append(earlier);
        }
        if (!blank(asked)) {
            out.append("\n\n# What the player asked for (the scene answers it: picture it as they meant it, where the scene agrees)\n")
                    .append(cut(asked, EARLIER_CHARS));
        }
        out.append("\n\n# The scene\n").append(StoryServiceImpl.withoutMeanwhile(scene));
        return out.toString();
    }

    /**
     * The image model's prompts. Anyone already pictured keeps their saved look. A picture is explicit only when the plan
     * says so and everyone in it is an adult; an explicit one also keeps anything childlike out.
     */
    static Prompts compose(ScenePlan plan, Map<String, String> looks) {
        return compose(plan, looks, null);
    }

    static Prompts compose(ScenePlan plan, Map<String, String> looks, String playerSex) {
        return compose(plan, looks, playerSex, null);
    }

    /**
     * playerSex: the player's character's sex, for their part of a sex act. playerLook: their own body tags, so in a sex act
     * they are drawn as themselves.
     */
    static Prompts compose(ScenePlan plan, Map<String, String> looks, String playerSex, String playerLook) {
        List<Person> people = plan.people() == null ? List.of()
                : plan.people().stream().filter(Objects::nonNull).filter(p -> !blank(p.look()) || !blank(p.action()))
                .limit(MAX_PEOPLE).toList();
        // Someone recorded as a child stays one, whatever the tag writer says about this scene
        boolean allAdults = people.stream().allMatch(p -> !Boolean.FALSE.equals(p.adult()) && !isChildLook(savedLook(looks, p.name())));
        boolean explicit = Boolean.TRUE.equals(plan.explicit()) && allAdults && !people.isEmpty();
        // Decided on everyone in the moment, so a child anywhere in it keeps the picture safe
        people = onlyTheFocus(people, plan.focus());

        // What is happening, in the image model's own words, to see whether the player's character is part of it
        StringBuilder acts = new StringBuilder(nonBlank(plan.scene()));
        for (Person p : people) acts.append(", ").append(nonBlank(p.action())).append(", ").append(nonBlank(p.clothing()));
        Set<String> actTags = Set.of(normalized(tags(acts.toString())).split(", "));
        boolean playerInAct = explicit && actTags.stream().anyMatch(SEX_ACTS::contains);

        List<String> positive = new ArrayList<>(List.of(QUALITY));
        long women = people.stream().filter(p -> "female".equalsIgnoreCase(p.sex())).count();
        long men = people.size() - women;
        // In a sex scene the player's character is in the picture: without them the model sees one woman alone and picks a
        // pose itself (it drew doggystyle for missionary on 2026-11-20)
        boolean playerFemale = "female".equalsIgnoreCase(playerSex);
        long womenInPicture = women + (playerInAct && playerFemale ? 1 : 0);
        long menInPicture = men + (playerInAct && !playerFemale ? 1 : 0);
        if (womenInPicture > 0) positive.add(womenInPicture == 1 ? "1girl" : womenInPicture + "girls");
        if (menInPicture > 0) positive.add(menInPicture == 1 ? "1boy" : menInPicture + "boys");
        String playerBody = playerInAct ? bodyOnly(nonBlank(playerLook)) : "";
        if (playerInAct) positive.add(playerFemale ? PLAYER_IN_ACT_FEMALE : PLAYER_IN_ACT_MALE);
        // Prefect leans to drawing girls; with only men shown it needs telling
        if (men > 0 && women == 0) positive.add("male focus");
        if (people.isEmpty()) positive.add("no humans, scenery");
        boolean adultsOnly = !people.isEmpty() && allAdults;
        if (adultsOnly) positive.add("adult");
        if (explicit) positive.add("nsfw, mature");
        // A grown man, so nobody comes out boyish; the player's own look says how old he looks when there is one
        if (explicit && menInPicture > 0) positive.add(playerBody.isBlank() || men > 0 ? GROWN_MAN : "adult male");
        for (Person p : people) {
            String saved = savedLook(looks, p.name());
            String raw = bodyOnly(saved != null ? saved : p.look());
            String look = lifelike(raw, raw);
            String action = lifelike(nonBlank(p.action()), raw);
            // In an explicit picture what is bare and what is happening come first, so they outweigh the look
            if (explicit) {
                positive.add(nonBlank(p.clothing()));
                positive.add(action);
                positive.add(look);
            } else {
                positive.add(look);
                positive.add(nonBlank(p.clothing()));
                positive.add(action);
            }
        }
        // The player's look after hers, so the picture is about her and he is still himself
        if (!playerBody.isBlank()) positive.add(playerBody);
        if (!people.isEmpty()) positive.add(DETAILED_EYES + ", " + SKIN);
        positive.add(plan.scene());
        boolean modest = !explicit && !people.isEmpty();
        if (modest) positive.add(MODEST);
        if (!explicit) positive.add("sfw");

        // Seen from outside now (the player, 2026-11-26), not through the player's character's eyes
        String positiveText = withoutPov(normalized(tags(String.join(", ", positive))));
        String allLooks = String.join(", ", people.stream().map(p -> nonBlank(savedLook(looks, p.name())) + ", " + nonBlank(p.look())).toList());
        String teeth = teethNegative(allLooks);
        StringBuilder negative = new StringBuilder(NEGATIVE + (teeth.isEmpty() ? "" : ", " + teeth) + ", " + (explicit ? NOT_CENSORED : NOT_EXPLICIT)
                + (modest ? ", " + NOT_REVEALING : "")
                + (adultsOnly ? ", " + NOT_CHILDLIKE : "") + (explicit && menInPicture > 0 ? ", " + NOT_BOYISH : ""));
        if (explicit) positiveText = riderPosture(positiveText);
        // Keep the other positions out, so the one asked for isn't swapped for a more common one
        if (explicit) {
            Set<String> asked = Set.of(positiveText.split(", "));
            POSITION_CONFLICTS.forEach((position, others) -> {
                if (asked.contains(position)) negative.append(", ").append(others);
            });
            if (asked.contains("upright straddle")) negative.append(", ").append(NOT_LEANING);
        }
        // A child anywhere in the moment keeps the request strict, whatever it shows
        return new Prompts(positiveText, tags(negative.toString()), explicit, explicit || allAdults);
    }

    /**
     * Only the person the moment is about. The image model can't tell whose tags are whose in one list: asked for a scarred
     * knight with a greatsword and a gentle, terrified woman, it drew one calm woman in his armour holding his sword
     * (story 1, 2026-11-21). An explicit one too: three women with three positions in one list came out a tangle of two
     * bodies with four legs (story 1, the same day), which its clip turned into chaos. Prefect draws one partner with the
     * player's own part through their eyes well.
     */
    static List<Person> onlyTheFocus(List<Person> people, String focus) {
        if (people.size() < 2) return people;
        String wanted = focus == null ? "" : focus.trim().toLowerCase(Locale.ROOT);
        return List.of(people.stream()
                .filter(p -> p.name() != null && p.name().trim().equalsIgnoreCase(wanted)).findFirst()
                .orElse(people.get(0)));
    }

    /**
     * A rider sitting straight up, in the tag the model knows. Asked for "cowgirl with her back straight", the tag writer
     * wrote "upright posture", which the model ignored: it drew her leaning forward over the camera (2026-11-21).
     */
    static String riderPosture(String tagList) {
        List<String> in = List.of(tagList.split(", "));
        boolean riding = in.contains("cowgirl position") || in.contains("reverse cowgirl position");
        if (!riding || in.contains("leaning forward")) return tagList;
        boolean upright = in.stream().anyMatch(UPRIGHT_WORDS::contains);
        if (!upright) return tagList;
        List<String> out = new ArrayList<>();
        for (String t : in) {
            if (UPRIGHT_WORDS.contains(t)) {
                if (!out.contains("upright straddle")) out.add("upright straddle");
            } else {
                out.add(t);
            }
        }
        // Tested 2026-11-21: "upright straddle" alone still drew her arms reaching forward; with her hands on her thighs
        // and the camera low, as the man lying under her sees it, she sat straight up.
        if (!out.contains("from below")) out.add(out.indexOf("upright straddle") + 1, "from below");
        if (out.stream().noneMatch(t -> t.startsWith("hands ") || t.startsWith("hand on") || t.startsWith("arms "))) {
            out.add(out.indexOf("from below") + 1, "hands on own thighs");
        }
        return tags(String.join(", ", out));
    }

    /** How the tag writer says a rider sits straight up. */
    private static final Set<String> UPRIGHT_WORDS = Set.of("upright", "upright posture", "upright position", "straight back",
            "back straight", "sitting upright", "sitting up straight", "straight spine", "spine straight", "upright straddle");
    /** What the model drifts to when a rider should sit straight up. */
    static final String NOT_LEANING = "leaning forward, bent over, hands on bed, top-down bottom-up";

    /**
     * The picture is what the player's character sees, so they are never drawn (the player asked on 2026-11-20); the tag
     * writer is told so, and anyone it still lists under the player's name, or as "you" or "the player", is dropped here.
     */
    static ScenePlan withoutPlayer(ScenePlan plan, String avatarName) {
        if (plan.people() == null) return plan;
        String player = avatarName == null ? "" : avatarName.trim().toLowerCase(Locale.ROOT);
        List<Person> others = plan.people().stream().filter(Objects::nonNull).filter(p -> {
            String name = p.name() == null ? "" : p.name().trim().toLowerCase(Locale.ROOT);
            return !(name.equals(player) || name.equals("you") || name.equals("player") || name.startsWith("the player"));
        }).toList();
        return new ScenePlan(others, plan.scene(), plan.explicit(), plan.focus());
    }

    /** The player's character's own part of a sex act, as their eyes see it. */
    static final String PLAYER_IN_ACT_MALE = "faceless male, hetero, penis, sex";
    static final String PLAYER_IN_ACT_FEMALE = "faceless female, sex";
    /** Tags that mean a sex act is happening (after normalizing), so the player's character is part of it. */
    private static final Set<String> SEX_ACTS = Set.of("sex", "vaginal", "anal", "missionary", "doggystyle", "sex from behind",
            "cowgirl position", "reverse cowgirl position", "mating press", "standing sex", "spooning", "fellatio",
            "paizuri", "handjob", "pov crotch", "penis", "cunnilingus");
    /** The tag writer's words for an act, in the Danbooru tags the image model was trained on. */
    private static final Map<String, String> TAG_NAMES = Map.ofEntries(
            Map.entry("missionary position", "missionary"), Map.entry("doggy style", "doggystyle"),
            Map.entry("doggy position", "doggystyle"), Map.entry("doggy", "doggystyle"),
            Map.entry("cowgirl", "cowgirl position"), Map.entry("reverse cowgirl", "reverse cowgirl position"),
            Map.entry("sexual intercourse", "sex"), Map.entry("intercourse", "sex"), Map.entry("having sex", "sex"),
            Map.entry("blowjob", "fellatio"), Map.entry("titjob", "paizuri"), Map.entry("titfuck", "paizuri"),
            Map.entry("dick", "penis"), Map.entry("cock", "penis"), Map.entry("vagina", "pussy"),
            Map.entry("vaginal sex", "vaginal"), Map.entry("anal sex", "anal"));
    /** Soft words that only dilute an explicit prompt. */
    private static final Set<String> FILLER = Set.of("skin exposed", "intimate", "intimate mood", "passionate mood",
            "intimacy", "explicit");
    /** For each position, the ones the model swaps in when it drifts. */
    private static final Map<String, String> POSITION_CONFLICTS = Map.of(
            "missionary", "doggystyle, sex from behind, all fours, from behind, top-down bottom-up",
            "doggystyle", "missionary, lying on back, mating press",
            "cowgirl position", "missionary, doggystyle, lying on back, all fours",
            "reverse cowgirl position", "missionary, doggystyle, lying on back, all fours");

    /** The tags with act names in Danbooru's spelling and filler words dropped. */
    static String normalized(String tagList) {
        List<String> out = new ArrayList<>();
        for (String t : tagList.split(", ")) {
            if (t.isEmpty() || FILLER.contains(t)) continue;
            out.add(TAG_NAMES.getOrDefault(t, t));
        }
        return tags(String.join(", ", out));
    }

    /** Tags that put the camera in the player's character's eyes, which pictures no longer do (2026-11-26). */
    private static final Set<String> POV_TAGS = Set.of("pov", "first-person view", "pov crotch", "pov hands", "pov hand",
            "invisible man", "invisible woman", "male pov", "female pov");

    /** The tags without any that put the camera in the player's character's eyes. */
    static String withoutPov(String tagList) {
        if (blank(tagList)) return "";
        List<String> kept = new ArrayList<>();
        for (String t : tags(tagList).split(", ")) if (!t.isEmpty() && !POV_TAGS.contains(t.toLowerCase(Locale.ROOT))) kept.add(t);
        return String.join(", ", kept);
    }

    /** Clothes belong to one picture, not to someone's look; older saved looks still carry them. */
    private static final Pattern CLOTHING = Pattern.compile("\\b(clothes|clothing|outfit|wearing|robes?|dress|shirt|t-shirt|"
            + "blouse|skirt|pants|trousers|shorts|jacket|coat|cloak|cape|hanfu|kimono|yukata|uniform|armou?r|apron|rags|gown|"
            + "tunic|vest|hoodie|sweater|cardigan|boots|shoes|sandals|scarf|belt|sash|gloves|bra|panties|lingerie|bikini|"
            + "swimsuit|leotard|bodysuit|garments?|attire|cheongsam|qipao)\\b");
    /** Ages in years and heights the image model can't draw, like "25 years old" or "6 foot 0". */
    private static final Pattern MEASURE = Pattern.compile("\\d.*\\b(years?|yrs?|y/o|foot|feet|ft|cm|kg|lbs?|inch(es)?)\\b|\\d+\\s*'");

    /** A look without clothes, numbers or long phrases: what the body and face look like. */
    static String bodyOnly(String look) {
        if (blank(look)) return "";
        List<String> kept = new ArrayList<>();
        for (String t : tags(look).split(", ")) {
            if (t.isEmpty() || CLOTHING.matcher(t).find() || MEASURE.matcher(t).find() || t.split(" ").length > 4) continue;
            kept.add(t);
        }
        return String.join(", ", kept);
    }

    /** Tags that only fit an adult body or age; never part of a child's look. */
    private static final Pattern ADULT_BODY = Pattern.compile(
            "breast|bust|hips|curv|voluptuous|cleavage|thigh|figure|mature|adult|woman|\\bman\\b|stubble|beard|muscular|sexy");

    /** A child's look: "child" first, nothing that belongs to an adult body. */
    static String childLook(String look) {
        List<String> kept = new ArrayList<>(List.of("child"));
        for (String t : tags(nonBlank(look)).split(", ")) {
            if (!t.isEmpty() && !t.equals("child") && !ADULT_BODY.matcher(t).find()) kept.add(t);
        }
        return String.join(", ", kept);
    }

    /** Whether a saved look is a child's. */
    static boolean isChildLook(String look) {
        return look != null && Set.of(tags(look).split(", ")).contains("child");
    }

    /** Lower-case tags, each once, in order. */
    static String tags(String text) {
        Set<String> out = new LinkedHashSet<>();
        for (String t : text.split(",")) {
            String tag = t.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            if (!tag.isEmpty()) out.add(tag);
        }
        return String.join(", ", out);
    }

    private static String savedLook(Map<String, String> looks, String name) {
        if (blank(name)) return null;
        return looks.entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase(name.trim())).map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }


    private static String nonBlank(String s) {
        return s == null ? "" : s;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static BusinessException bad(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "That scene doesn't exist.");
    }

    private static Map<String, Object> obj(Map<String, Object> properties, List<String> required) {
        return Map.of("type", "object", "properties", properties, "required", required);
    }

    private static Map<String, Object> ordered(Object... keyValues) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) out.put((String) keyValues[i], keyValues[i + 1]);
        return out;
    }
}
