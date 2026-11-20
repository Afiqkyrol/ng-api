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
    static final String NEGATIVE = "blurry, distorted, deformed, extra limbs, extra fingers, morphing, flickering, static image, "
            + "text, watermark, child, loli, shota, underage";
    /** Also kept out of a clip of a safe picture. */
    static final String NOT_EXPLICIT = "nudity, nude, nsfw, sex";

    /** What Gemini returns: the clip's motion. */
    record Motion(String motion) {
    }

    private static final Map<String, Object> MOTION_SCHEMA = Map.of("type", "object",
            "properties", Map.of("motion", Map.of("type", "string")), "required", List.of("motion"));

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

        StoryAnimation working = new StoryAnimation(reply.getId(), "working", null, null);
        StoryAnimation before = progress.putIfAbsent(reply.getId(), working);
        if (before != null && "working".equals(before.state())) return before;
        progress.put(reply.getId(), working);
        int seconds = request.seconds() != null && request.seconds() == 3 ? 3 : 5;
        workers.submit(() -> make(story, reply, imageId, seconds));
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
    private void make(DtStory story, DtStoryMessage reply, Long imageId, int seconds) {
        usageTracker.start();
        try {
            DtStoryImage image = tx.execute(status -> {
                DtStoryImage i = images.findById(imageId).orElseThrow(StoryVideoServiceImpl::notFound);
                i.getData();
                return i;
            });
            String imagePrompt = image.getPrompt() == null ? "" : image.getPrompt();
            boolean mature = imagePrompt.contains(", nsfw, mature");
            String motion = motionFor(story, imagePrompt, reply.getContent(), mature);
            String prompt = motion + " First-person view through the viewer's own eyes.";
            String negative = NEGATIVE + (mature ? "" : ", " + NOT_EXPLICIT);
            log.info("Animating story {} reply {} ({}, {}s): {}", story.getId(), reply.getId(), mature ? "explicit" : "safe", seconds, prompt);
            Clip clip = animator.animate(new Still(image.getContentType(), image.getData(), image.getSourceUrl()), prompt, negative, mature, seconds);
            Long[] saved = new Long[1];
            tx.executeWithoutResult(status -> {
                videos.deleteByMessageId(reply.getId());
                DtStoryVideo v = new DtStoryVideo();
                v.setStoryId(story.getId());
                v.setMessageId(reply.getId());
                v.setImageId(imageId);
                v.setPrompt(prompt + "\n\nNegative: " + negative);
                v.setContentType(clip.contentType());
                v.setData(clip.data());
                saved[0] = videos.save(v).getId();
            });
            progress.put(reply.getId(), new StoryAnimation(reply.getId(), "done", saved[0], null));
        } catch (BusinessException e) {
            log.warn("Story {} reply {}: clip failed: {}", story.getId(), reply.getId(), e.getMessage());
            progress.put(reply.getId(), new StoryAnimation(reply.getId(), "failed", null, e.getMessage()));
        } catch (RuntimeException e) {
            log.warn("Story {} reply {}: clip failed", story.getId(), reply.getId(), e);
            progress.put(reply.getId(), new StoryAnimation(reply.getId(), "failed", null, "The clip couldn't be made. Try again."));
        } finally {
            usageTracker.finish(null, null);
        }
    }

    /** The clip's motion from Gemini; a plain one if it refuses or is busy, so a clip is still made. */
    private String motionFor(DtStory story, String imagePrompt, String scene, boolean mature) {
        String user = "# The picture's tags\n" + imagePrompt.split("\n\nNegative:")[0] + "\n\n# The scene\n"
                + cut(StoryServiceImpl.withoutMeanwhile(scene == null ? "" : scene), SCENE_CHARS);
        try {
            Motion m = gemini.json(story.getAiModel(), "story-video", StoryPrompts.VIDEO_MOTION, user, MOTION_SCHEMA, Motion.class,
                    MOTION_TOKENS);
            if (m != null && m.motion() != null && !m.motion().isBlank()) return m.motion().trim();
        } catch (RuntimeException e) {
            log.info("Story {}: motion not written ({}), using a plain one", story.getId(), e.getMessage());
        }
        return mature
                ? "Their bodies move together in a slow, steady rhythm, breathing hard, skin flushed, as the view sways gently with them."
                : "Everyone moves naturally and breathes, hair and cloth stir slightly, the light shifts, and the view sways gently.";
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
