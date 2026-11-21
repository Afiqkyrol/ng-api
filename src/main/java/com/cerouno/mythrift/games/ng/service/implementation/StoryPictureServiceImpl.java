package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GalleryPicture;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPicture;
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
    private static final int PICTURE_TOKENS = 1500;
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

    /** The prompts for the image model; mature only for an explicit picture of adults. */
    record Prompts(String positive, String negative, boolean mature) {
    }

    private final DtStoryRepository stories;
    private final DtStoryMessageRepository messages;
    private final DtStoryEntryRepository entries;
    private final DtStoryImageRepository images;
    private final StoryPresetStore presetStore;
    private final GeminiClient gemini;
    private final AiUsageTracker usageTracker;
    private final SceneImages drawer;
    private final TransactionTemplate tx;

    public StoryPictureServiceImpl(DtStoryRepository stories, DtStoryMessageRepository messages, DtStoryEntryRepository entries,
                                   DtStoryImageRepository images, StoryPresetStore presetStore, GeminiClient gemini,
                                   AiUsageTracker usageTracker, SceneImages drawer, PlatformTransactionManager transactionManager) {
        this.stories = stories;
        this.messages = messages;
        this.entries = entries;
        this.images = images;
        this.presetStore = presetStore;
        this.gemini = gemini;
        this.usageTracker = usageTracker;
        this.drawer = drawer;
        this.tx = new TransactionTemplate(transactionManager);
        log.info("Story pictures drawn by: {}", drawer.name());
    }

    @Override
    public StoryPicture picture(PictureRequest request) {
        if (request == null || request.storyId() == null || request.messageId() == null) throw bad("Which reply is this for?");
        DtStory story = stories.findById(request.storyId()).orElseThrow(StoryPictureServiceImpl::notFound);
        DtStoryMessage reply = messages.findById(request.messageId())
                .filter(m -> m.getStory().getId().equals(story.getId()))
                .orElseThrow(StoryPictureServiceImpl::notFound);
        if (!NARRATOR.equals(reply.getRole()) || !STORY.equals(reply.getKind())) throw bad("Only a scene of the story can be pictured.");

        Map<String, String> looks = looksOf(story.getId());
        ScenePlan written;
        usageTracker.start();
        try {
            written = gemini.json(gemini.defaultModel(), "story-picture", StoryPrompts.SCENE_PICTURE,
                    brief(story, looks, earlier(story.getId(), reply), reply.getContent()), SCHEMA, ScenePlan.class, PICTURE_TOKENS);
        } finally {
            usageTracker.finish(null, null);
        }
        if (written == null) throw new BusinessException(HttpStatus.BAD_GATEWAY, "The scene couldn't be pictured. Try again.");
        ScenePlan plan = withoutPlayer(written, story.getAvatarName());

        Prompts prompts = compose(plan, looks, story.getAvatarSex());
        log.info("Picturing story {} reply {} ({}): {} | negative: {}", story.getId(), reply.getId(),
                prompts.mature() ? "explicit" : "safe", prompts.positive(), prompts.negative());
        Picture drawn = drawer.draw(prompts.positive(), prompts.negative(), prompts.mature());
        Long[] saved = new Long[1];
        tx.executeWithoutResult(status -> {
            saveNewLooks(story, plan, looks);
            images.deleteByMessageId(reply.getId());
            DtStoryImage image = new DtStoryImage();
            image.setStoryId(story.getId());
            image.setMessageId(reply.getId());
            image.setPrompt(prompts.positive() + "\n\nNegative: " + prompts.negative());
            image.setContentType(drawn.contentType());
            image.setData(drawn.data());
            image.setSourceUrl(drawn.sourceUrl());
            saved[0] = images.save(image).getId();
        });
        return new StoryPicture(reply.getId(), saved[0]);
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
        List<Object[]> rows = images.galleryRows();
        Set<Long> storyIds = new LinkedHashSet<>();
        for (Object[] row : rows) storyIds.add((Long) row[1]);
        Map<Long, String> titles = new HashMap<>();
        for (DtStory s : stories.findAllById(storyIds)) {
            titles.put(s.getId(), !blank(s.getTitle()) ? s.getTitle() : s.getAvatarName() + "'s story");
        }
        List<GalleryPicture> out = new ArrayList<>();
        for (Object[] row : rows) {
            Long storyId = (Long) row[1];
            out.add(new GalleryPicture((Long) row[0], storyId, titles.getOrDefault(storyId, "A story"), (Long) row[2],
                    Boolean.TRUE.equals(row[4]), DateTimeHelper.toCurrentTimeZone((LocalDateTime) row[3])));
        }
        return out;
    }

    /** What the look keeper returns: anyone new in the scene, with a detailed look. */
    record LookList(List<SeenLook> people) {
    }

    record SeenLook(String name, String sex, Boolean adult, String look) {
    }

    static final Map<String, Object> LOOK_SCHEMA = obj(ordered(
            "people", Map.of("type", "array", "items", obj(ordered(
                    "name", STRING,
                    "sex", Map.of("type", "string", "enum", List.of("female", "male")),
                    "adult", Map.of("type", "boolean"),
                    "look", STRING), List.of("name", "sex", "adult", "look")))),
            List.of("people"));
    private static final int LOOK_TOKENS = 1500;

    @Override
    public void recordLooks(Long storyId, String scene) {
        if (storyId == null || blank(scene)) return;
        DtStory story = stories.findById(storyId).orElse(null);
        if (story == null) return;
        Map<String, String> looks = looksOf(storyId);
        // The world and cast too: a scene rarely says how old someone is, and without the premise the keeper drew the
        // twelve-year-old kitchen girl of story 9 as a young woman (2026-11-20)
        String world = presetStore.find(story.getPreset()).map(Preset::creatorPrompt).orElse(story.getPremise());
        StringBuilder user = new StringBuilder("# The world and its people (for who is who, and how old they are)\n")
                .append(cut(world, WORLD_CHARS));
        user.append("\n\n# The player's character (never record them)\n").append(story.getAvatarName());
        user.append("\n\n# Looks already set (don't record these again)\n");
        if (looks.isEmpty()) user.append("(none yet)");
        else looks.keySet().forEach(name -> user.append("- ").append(name).append('\n'));
        user.append("\n\n# The scene\n").append(StoryServiceImpl.withoutMeanwhile(scene));
        LookList found = gemini.json(story.getAiModel(), "story-looks", StoryPrompts.LOOK_KEEPER, user.toString(), LOOK_SCHEMA,
                LookList.class, LOOK_TOKENS);
        if (found == null || found.people() == null || found.people().isEmpty()) return;
        String player = story.getAvatarName() == null ? "" : story.getAvatarName().trim();
        tx.executeWithoutResult(status -> {
            Map<String, String> current = looksOf(storyId);
            for (SeenLook s : found.people()) {
                if (s == null || blank(s.name()) || s.name().trim().equalsIgnoreCase(player) || savedLook(current, s.name()) != null) {
                    continue;
                }
                String look = bodyOnly(s.look());
                if (Boolean.FALSE.equals(s.adult())) look = childLook(look);
                if (look.isBlank()) continue;
                DtStoryEntry e = new DtStoryEntry();
                e.setStory(story);
                e.setKind(LOOK);
                e.setName(cut(s.name().trim(), 200));
                e.setBody(look);
                e.setKnown(look);
                e.setStatus("set");
                entries.save(e);
                current.put(e.getName(), look);
                log.info("Story {}: look recorded for {}: {}", storyId, e.getName(), look);
            }
        });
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

    /** What the tag writer reads: the world, the player's character, the looks already set, and the scene. */
    private String brief(DtStory story, Map<String, String> looks, String earlier, String scene) {
        String world = presetStore.find(story.getPreset()).map(Preset::creatorPrompt).orElse(story.getPremise());
        StringBuilder out = new StringBuilder("# The world\n").append(cut(world, WORLD_CHARS));
        out.append("\n\n# The player's character\nName: ").append(story.getAvatarName());
        if (!blank(story.getAvatarSex())) out.append("\nSex: ").append(story.getAvatarSex());
        if (!blank(story.getAvatarProfile())) out.append("\nNotes: ").append(story.getAvatarProfile());
        out.append("\n\n# Looks already set\n");
        if (looks.isEmpty()) out.append("(none yet)");
        else looks.forEach((name, look) -> out.append("- ").append(name).append(": ").append(look).append('\n'));
        if (!earlier.isBlank()) {
            out.append("\n\n# Just before (only for what still holds: who is undressed, hurt, holding what, where they are)\n")
                    .append(earlier);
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

    /** playerSex: the player's character's sex, for their own part of a sex act seen through their eyes. */
    static Prompts compose(ScenePlan plan, Map<String, String> looks, String playerSex) {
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
        // The player's character isn't drawn, but in a sex scene through their eyes their part of it is: without it
        // the model sees one woman alone and picks a pose itself (it drew doggystyle for missionary on 2026-11-20)
        boolean playerFemale = "female".equalsIgnoreCase(playerSex);
        long womenInPicture = women + (playerInAct && playerFemale ? 1 : 0);
        long menInPicture = men + (playerInAct && !playerFemale ? 1 : 0);
        if (womenInPicture > 0) positive.add(womenInPicture == 1 ? "1girl" : womenInPicture + "girls");
        if (menInPicture > 0) positive.add(menInPicture == 1 ? "1boy" : menInPicture + "boys");
        if (playerInAct) positive.add(playerFemale ? PLAYER_IN_ACT_FEMALE : PLAYER_IN_ACT_MALE);
        // Prefect leans to drawing girls; with only men shown it needs telling
        if (men > 0 && women == 0) positive.add("male focus");
        if (people.isEmpty()) positive.add("no humans, scenery");
        // Strictly the player's own eyes (the player asked on 2026-11-20), whatever framing the tag writer chose
        positive.add(POV);
        boolean adultsOnly = !people.isEmpty() && allAdults;
        if (adultsOnly) positive.add("adult");
        if (explicit) positive.add("nsfw, mature");
        if (explicit && menInPicture > 0) positive.add(GROWN_MAN);
        for (Person p : people) {
            String saved = savedLook(looks, p.name());
            String look = bodyOnly(saved != null ? saved : p.look());
            // In an explicit picture what is bare and what is happening come first, so they outweigh the look
            if (explicit) {
                positive.add(nonBlank(p.clothing()));
                positive.add(nonBlank(p.action()));
                positive.add(look);
            } else {
                positive.add(look);
                positive.add(nonBlank(p.clothing()));
                positive.add(nonBlank(p.action()));
            }
        }
        if (!people.isEmpty()) positive.add(SKIN);
        positive.add(firstPersonOnly(plan.scene()));
        if (!explicit) positive.add("sfw");

        String positiveText = normalized(tags(String.join(", ", positive)));
        StringBuilder negative = new StringBuilder(NEGATIVE + ", " + (explicit ? NOT_CENSORED : NOT_EXPLICIT)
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
        return new Prompts(positiveText, tags(negative.toString()), explicit);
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
    static final String PLAYER_IN_ACT_MALE = "faceless male, penis, sex";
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

    /** Every picture is seen through the player's character's own eyes. */
    static final String POV = "pov, first-person view";
    /** Framing tags that put the camera outside the player's character. */
    private static final Set<String> THIRD_PERSON = Set.of("invisible man", "invisible woman", "from side", "side view",
            "wide shot", "third-person view", "third person", "full body shot");

    /** The scene's tags without any that would move the camera out of the player's eyes. */
    static String firstPersonOnly(String scene) {
        if (blank(scene)) return "";
        List<String> kept = new ArrayList<>();
        for (String t : tags(scene).split(", ")) if (!t.isEmpty() && !THIRD_PERSON.contains(t)) kept.add(t);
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

    private Map<String, String> looksOf(Long storyId) {
        Map<String, String> out = new LinkedHashMap<>();
        for (DtStoryEntry e : entries.findByStoryIdAndKindOrderByIdAsc(storyId, LOOK)) out.put(e.getName(), e.getBody());
        return out;
    }

    /** The first look someone is pictured with becomes theirs for every later picture. */
    private void saveNewLooks(DtStory story, ScenePlan plan, Map<String, String> looks) {
        if (plan.people() == null) return;
        for (Person p : plan.people()) {
            if (p == null || blank(p.name()) || blank(p.look()) || savedLook(looks, p.name()) != null) continue;
            DtStoryEntry e = new DtStoryEntry();
            e.setStory(story);
            e.setKind(LOOK);
            e.setName(cut(p.name().trim(), 200));
            String look = bodyOnly(p.look());
            if (look.isBlank()) continue;
            e.setBody(look);
            e.setKnown(look);
            e.setStatus("set");
            entries.save(e);
            looks.put(e.getName(), look);
        }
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
