package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AnimateRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryAnimation;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.SceneVideos;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Clip;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Still;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import com.cerouno.mythrift.games.ng.entity.DtStory;
import com.cerouno.mythrift.games.ng.entity.DtStoryImage;
import com.cerouno.mythrift.games.ng.entity.DtStoryMessage;
import com.cerouno.mythrift.games.ng.entity.DtStoryVideo;
import com.cerouno.mythrift.games.ng.repository.DtStoryImageRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryMessageRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryRepository;
import com.cerouno.mythrift.games.ng.repository.DtStoryVideoRepository;
import com.cerouno.mythrift.games.ng.service.StoryVideoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Animates a reply's scene picture into a short clip: Gemini writes the motion from the picture's tags and the scene, and
 * SceneVideos makes the clip. It runs in the background, since a clip takes minutes; the page asks status until it is
 * done.
 */
@Service
public class StoryVideoServiceImpl implements StoryVideoService {

    private static final Logger log = LoggerFactory.getLogger(StoryVideoServiceImpl.class);

    private static final String NARRATOR = "narrator";
    private static final String STORY = "story";
    private static final int MOTION_TOKENS = 600;
    private static final int SCENE_CHARS = 4000;

    /** Kept out of every clip. */
    static final String NEGATIVE = "blurry, distorted, deformed, extra limbs, extra fingers, morphing, melting, smeared, liquid, "
            + "photorealistic, style change, camera shake, flickering, static image, "
            + "text, watermark, child, loli, shota, underage, zoom in, zoom out, camera movement, camera pan, scene change, cut, "
            + "transition, new person";
    /**
     * Said with every clip (the player, 2026-11-26: "all chaos"): story 56's oral clip zoomed in and out until her face left
     * the frame, so the camera and framing are held still in words, not only in the negative.
     */
    static final String STILL_CAMERA = " The camera stays perfectly still with the same framing the whole time: no zoom, no pan, "
            + "no cut. Smooth natural motion.";
    /**
     * Said with every sex clip on H3, as in the tests the player passed (2026-11-26): without it the strokes sped up and
     * slowed unevenly in the first seconds, and the breasts bounced so hard it looked like pounding.
     */
    static final String STEADY_PACE = " The pace is slow, gentle and even, about one stroke per second, from the very first "
            + "moment and never speeding up.";
    static final String GENTLE_SWAY = " Her breasts sway gently with each stroke.";
    /** Also kept out of a clip of a safe picture. */
    static final String NOT_EXPLICIT = "nudity, nude, nsfw, sex";

    /** What Gemini returns: the clip's motion, and what the picture shows (pov missionary, other sex, or no sex). */
    record Motion(String motion, String act) {
    }

    private static final Map<String, Object> MOTION_SCHEMA = Map.of("type", "object",
            "properties", Map.of("act", Map.of("type", "string", "enum",
                            List.of("pov missionary", "cowgirl", "doggy style", "oral", "other sex", "no sex")),
                    "motion", Map.of("type", "string")),
            "required", List.of("act", "motion"));

    /**
     * The prompt of the clip the player picked (2026-11-20, "pov-720-48fps"), in the POV missionary LoRA author's own
     * wording, with the breasts' size from the picture.
     */
    static String povMissionaryPrompt(String imagePrompt) {
        return "A woman lies on her back with her legs spread having sex with a man. A man is thrusting his penis back and forth "
                + "inside her vagina at the bottom of the screen. Movement is steady with bouncing breasts. Her breasts are "
                + breastSize(imagePrompt) + ".";
    }

    private static final java.util.regex.Pattern ON_BACK = java.util.regex.Pattern.compile(
            "\\b(lying on back|on back|spread legs|legs up|spreading legs)\\b");
    private static final java.util.regex.Pattern OTHER_POSE = java.util.regex.Pattern.compile(
            "\\b(cowgirl|straddling|girl on top|doggystyle|from behind|all fours|fellatio|paizuri|kneeling|standing sex|spooning)\\b");
    /** Riding him face to face; reverse cowgirl is another pose the cowgirl trigger would turn around. */
    private static final java.util.regex.Pattern COWGIRL = java.util.regex.Pattern.compile(
            "(?<!reverse )\\b(cowgirl position|cowgirl|girl on top|straddling)\\b");
    private static final java.util.regex.Pattern DOGGY = java.util.regex.Pattern.compile(
            "\\b(doggystyle|doggy style|sex from behind|from behind|all fours|prone bone)\\b");
    private static final java.util.regex.Pattern ORAL = java.util.regex.Pattern.compile(
            "\\b(fellatio|blowjob|oral|deepthroat|irrumatio)\\b");

    private static String positiveTags(String imagePrompt) {
        return imagePrompt.split("\n\nNegative:")[0].toLowerCase(java.util.Locale.ROOT);
    }

    /** A picture of her on her back, legs spread, taken in missionary through the player's eyes. */
    static boolean povMissionaryPicture(String imagePrompt) {
        String tags = positiveTags(imagePrompt);
        return tags.contains("missionary") && ON_BACK.matcher(tags).find() && !OTHER_POSE.matcher(tags).find();
    }

    /**
     * The one pose a picture's own tags show, or null when they show none or several: each pose's trigger word forces
     * that pose, so on a picture of another it would turn the clip into a different picture (story 56, clip 7).
     */
    static SceneVideos.Act poseOf(String imagePrompt) {
        String tags = positiveTags(imagePrompt);
        List<SceneVideos.Act> shown = new java.util.ArrayList<>();
        if (povMissionaryPicture(imagePrompt)) shown.add(SceneVideos.Act.POV_MISSIONARY);
        if (COWGIRL.matcher(tags).find()) shown.add(SceneVideos.Act.COWGIRL);
        if (DOGGY.matcher(tags).find()) shown.add(SceneVideos.Act.DOGGY);
        if (ORAL.matcher(tags).find()) shown.add(SceneVideos.Act.ORAL);
        return shown.size() == 1 ? shown.get(0) : null;
    }

    static String breastSize(String imagePrompt) {
        String tags = imagePrompt == null ? "" : imagePrompt.toLowerCase(java.util.Locale.ROOT);
        if (tags.matches("(?s).*\\b(huge|large|big|gigantic) breasts\\b.*")) return "large";
        if (tags.matches("(?s).*\\b(small breasts|flat chest)\\b.*")) return "small";
        return "medium sized";
    }

    /** Act from Gemini's answer; unknown means sex on an explicit picture and none on a safe one. */
    /** "1girl", "3girls", "2boys" and the like among a picture's tags. */
    private static final java.util.regex.Pattern COUNT_TAG = java.util.regex.Pattern.compile("^(\\d+)(girls?|boys?)$");

    /**
     * How many people a picture shows besides the player's character, from its own tags ("faceless male" is the player's
     * part in sex). A clip of more than one: three women in three positions became chaos, the bodies drifting into each
     * other (story 1, 2026-11-21, 365 Buzz), as Wan and its motion LoRAs move one body with the player's.
     */
    static int othersIn(String imagePrompt) {
        if (imagePrompt == null) return 0;
        String positive = imagePrompt.split("\n\nNegative:")[0];
        int people = 0;
        boolean player = false;
        for (String t : positive.split(",")) {
            String tag = t.trim().toLowerCase(java.util.Locale.ROOT);
            java.util.regex.Matcher m = COUNT_TAG.matcher(tag);
            if (m.matches()) people += Integer.parseInt(m.group(1));
            if (tag.equals("faceless male") || tag.equals("faceless female")) player = true;
        }
        return Math.max(0, people - (player ? 1 : 0));
    }

    static SceneVideos.Act actOf(String act, boolean mature) {
        return actOf(act, mature, null);
    }

    private static final Map<String, SceneVideos.Act> POSES = Map.of("pov missionary", SceneVideos.Act.POV_MISSIONARY,
            "cowgirl", SceneVideos.Act.COWGIRL, "doggy style", SceneVideos.Act.DOGGY, "oral", SceneVideos.Act.ORAL);

    /**
     * A pose's LoRA only when Gemini names it and the picture's own tags show that pose and no other: the POV missionary
     * LoRA forced onto a close-up of her leaning over him (story 56, clip 7) turned the clip halfway into a different
     * picture.
     */
    static SceneVideos.Act actOf(String act, boolean mature, String imagePrompt) {
        if (!mature) return SceneVideos.Act.NO_SEX;
        SceneVideos.Act pose = act == null ? null : POSES.get(act);
        if (pose != null) return imagePrompt == null || poseOf(imagePrompt) == pose ? pose : SceneVideos.Act.OTHER_SEX;
        if ("no sex".equals(act)) return SceneVideos.Act.NO_SEX;
        return SceneVideos.Act.OTHER_SEX;
    }

    /**
     * The clip's prompt: on Wan, a POV missionary clip in the LoRA author's wording; otherwise the written motion, with
     * the steady pace on sex (and the gentle sway where bodies rock), and the camera held still.
     */
    static String promptOf(String motion, SceneVideos.Act act, String imagePrompt, boolean loraAuthorsWording) {
        if (loraAuthorsWording) {
            return (act == SceneVideos.Act.POV_MISSIONARY ? povMissionaryPrompt(imagePrompt) : motion) + STILL_CAMERA;
        }
        if (act == SceneVideos.Act.NO_SEX) return motion + STILL_CAMERA;
        return motion + STEADY_PACE + (act == SceneVideos.Act.ORAL ? "" : GENTLE_SWAY) + STILL_CAMERA;
    }

    private final DtStoryRepository stories;
    private final DtStoryMessageRepository messages;
    private final DtStoryImageRepository images;
    private final DtStoryVideoRepository videos;
    private final GeminiClient gemini;
    private final AiUsageTracker usageTracker;
    private final SceneVideos animator;
    private final TransactionTemplate tx;
    /** Clips in the making or just finished, by reply; a restart forgets them (the saved clips stay). */
    private final Map<Long, StoryAnimation> progress = new ConcurrentHashMap<>();
    private final ExecutorService workers = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "story-video");
        t.setDaemon(true);
        return t;
    });

    public StoryVideoServiceImpl(DtStoryRepository stories, DtStoryMessageRepository messages, DtStoryImageRepository images,
                                 DtStoryVideoRepository videos, GeminiClient gemini, AiUsageTracker usageTracker,
                                 SceneVideos animator, PlatformTransactionManager transactionManager) {
        this.stories = stories;
        this.messages = messages;
        this.images = images;
        this.videos = videos;
        this.gemini = gemini;
        this.usageTracker = usageTracker;
        this.animator = animator;
        this.tx = new TransactionTemplate(transactionManager);
        log.info("Story clips made by: {}", animator.name());
    }

    @Override
    public StoryAnimation animate(AnimateRequest request) {
        if (request == null || request.storyId() == null || request.messageId() == null) throw bad("Which reply is this for?");
        DtStory story = stories.findById(request.storyId()).orElseThrow(StoryVideoServiceImpl::notFound);
        DtStoryMessage reply = messages.findById(request.messageId())
                .filter(m -> m.getStory().getId().equals(story.getId()))
                .orElseThrow(StoryVideoServiceImpl::notFound);
        if (!NARRATOR.equals(reply.getRole()) || !STORY.equals(reply.getKind())) throw bad("Only a scene of the story can be animated.");
        Long imageId = latestImageOf(story.getId(), reply.getId());
        if (imageId == null) throw bad("Picture this scene first, then animate it.");
        String imagePrompt = tx.execute(status -> images.findById(imageId).map(DtStoryImage::getPrompt).orElse(""));
        // Wan 2.1 turned a picture of three women into chaos (story 1, 2026-11-21), so such pictures were refused; on H3 the
        // player wants them animated anyway (2026-11-26), so it is only noted
        if (othersIn(imagePrompt) > 1) {
            log.info("Story {} reply {}: animating a picture of {} people besides the player", story.getId(), reply.getId(),
                    othersIn(imagePrompt));
        }

        StoryAnimation working = new StoryAnimation(reply.getId(), "working", null, null);
        StoryAnimation before = progress.putIfAbsent(reply.getId(), working);
        if (before != null && "working".equals(before.state())) return before;
        progress.put(reply.getId(), working);
        int seconds = request.seconds() != null && request.seconds() == 3 ? 3 : 5;
        workers.submit(() -> make(story, reply.getId(), null, reply.getContent(), imageId, seconds, reply.getId()));
        return working;
    }

    @Override
    public StoryAnimation status(Long storyId, Long messageId) {
        if (messageId == null) throw bad("Which reply is this for?");
        StoryAnimation known = progress.get(messageId);
        if (known != null) return known;
        Long saved = videos.latestByMessage(storyId).stream().filter(r -> messageId.equals(r[0])).map(r -> (Long) r[1])
                .findFirst().orElse(null);
        return new StoryAnimation(messageId, saved == null ? "none" : "done", saved, null);
    }

    @Override
    public Clip clip(Long videoId) {
        if (videoId == null) throw notFound();
        return tx.execute(status -> videos.findById(videoId).map(v -> new Clip(v.getContentType(), v.getData()))
                .orElseThrow(StoryVideoServiceImpl::notFound));
    }

    /** Writes the motion, makes the clip and saves it, recording how it went for status. */
    /** A chat line's picture, animated (the player, 30 Nov); its progress is kept under −chatId. */
    @Override
    public StoryAnimation animateChat(Long storyId, Long chatId, String scene, Integer seconds) {
        if (storyId == null || chatId == null) throw bad("Which line is this for?");
        DtStory story = stories.findById(storyId).orElseThrow(StoryVideoServiceImpl::notFound);
        Long imageId = images.latestByChat(storyId).stream().filter(r -> chatId.equals(r[0])).map(r -> (Long) r[1]).findFirst().orElse(null);
        if (imageId == null) throw bad("Picture this line first, then animate it.");
        long key = -chatId;
        StoryAnimation working = new StoryAnimation(key, "working", null, null);
        StoryAnimation before = progress.putIfAbsent(key, working);
        if (before != null && "working".equals(before.state())) return before;
        progress.put(key, working);
        int secs = seconds != null && seconds == 3 ? 3 : 5;
        workers.submit(() -> make(story, null, chatId, scene, imageId, secs, key));
        return working;
    }

    @Override
    public StoryAnimation chatStatus(Long storyId, Long chatId) {
        if (chatId == null) throw bad("Which line is this for?");
        StoryAnimation known = progress.get(-chatId);
        if (known != null) return known;
        Long saved = videos.latestByChat(storyId).stream().filter(r -> chatId.equals(r[0])).map(r -> (Long) r[1]).findFirst().orElse(null);
        return new StoryAnimation(-chatId, saved == null ? "none" : "done", saved, null);
    }

    private void make(DtStory story, Long messageId, Long chatId, String scene, Long imageId, int seconds, long key) {
        usageTracker.start();
        try {
            DtStoryImage image = tx.execute(status -> {
                DtStoryImage i = images.findById(imageId).orElseThrow(StoryVideoServiceImpl::notFound);
                i.getData();
                return i;
            });
            String imagePrompt = image.getPrompt() == null ? "" : image.getPrompt();
            boolean mature = imagePrompt.contains(", nsfw, mature");
            Motion written = motionFor(story, imagePrompt, scene, mature);
            SceneVideos.Act act = actOf(written.act(), mature, imagePrompt);
            String prompt = promptOf(written.motion(), act, imagePrompt, animator.usesLoraAuthorsWording());
            String negative = NEGATIVE + (mature ? ", slow motion" + ("large".equals(breastSize(imagePrompt)) ? ", small breasts" : "")
                    : ", " + NOT_EXPLICIT);
            log.info("Animating story {} {} ({}, {}, {}s): {}", story.getId(), chatId != null ? "chat line " + chatId : "reply " + messageId,
                    mature ? "explicit" : "safe", act, seconds, prompt);
            Clip clip = animator.animate(new Still(image.getContentType(), image.getData(), image.getSourceUrl()), prompt, negative,
                    mature, seconds, act);
            Long[] saved = new Long[1];
            tx.executeWithoutResult(status -> {
                if (chatId != null) videos.deleteByChatId(chatId);
                else videos.deleteByMessageId(messageId);
                DtStoryVideo v = new DtStoryVideo();
                v.setStoryId(story.getId());
                v.setMessageId(messageId);
                v.setChatId(chatId);
                v.setImageId(imageId);
                v.setPrompt(prompt + "\n\nNegative: " + negative);
                v.setContentType(clip.contentType());
                v.setData(clip.data());
                saved[0] = videos.save(v).getId();
            });
            progress.put(key, new StoryAnimation(key, "done", saved[0], null));
        } catch (BusinessException e) {
            log.warn("Story {} {}: clip failed: {}", story.getId(), key, e.getMessage());
            progress.put(key, new StoryAnimation(key, "failed", null, e.getMessage()));
        } catch (RuntimeException e) {
            log.warn("Story {} {}: clip failed", story.getId(), key, e);
            progress.put(key, new StoryAnimation(key, "failed", null, "The clip couldn't be made. Try again."));
        } finally {
            usageTracker.finish(null, null);
        }
    }

    /** The clip's motion from Gemini; a plain one if it refuses or is busy, so a clip is still made. */
    private Motion motionFor(DtStory story, String imagePrompt, String scene, boolean mature) {
        String user = "# The picture's tags\n" + imagePrompt.split("\n\nNegative:")[0] + "\n\n# The scene\n"
                + cut(StoryServiceImpl.withoutMeanwhile(scene == null ? "" : scene), SCENE_CHARS);
        try {
            Motion m = gemini.json(story.getAiModel(), "story-video", StoryPrompts.VIDEO_MOTION, user, MOTION_SCHEMA, Motion.class,
                    MOTION_TOKENS);
            if (m != null && m.motion() != null && !m.motion().isBlank()) return new Motion(m.motion().trim(), m.act());
        } catch (RuntimeException e) {
            log.info("Story {}: motion not written ({}), using a plain one", story.getId(), e.getMessage());
        }
        return mature
                ? new Motion("The man thrusts into her slowly and deeply, and her hips rock with each thrust.", "other sex")
                : new Motion("Everyone breathes slowly and blinks, hair stirring slightly.", "no sex");
    }

    private Long latestImageOf(Long storyId, Long messageId) {
        Map<Long, Long> latest = new LinkedHashMap<>();
        for (Object[] row : images.latestByMessage(storyId)) latest.put((Long) row[0], (Long) row[1]);
        return latest.get(messageId);
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(s.length() - max);
    }

    private static BusinessException bad(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "That scene doesn't exist.");
    }
}
