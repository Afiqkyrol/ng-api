package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AnimateRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryAnimation;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Clip;

/** Short clips that animate a story scene's picture, made when the player asks for one. */
public interface StoryVideoService {

    /**
     * Starts animating the picture of one narrator reply and returns at once: a clip takes minutes, longer than a
     * request may stay open. Ask status for how it goes.
     */
    StoryAnimation animate(AnimateRequest request);

    /** How animating one reply's scene stands. */
    StoryAnimation status(Long storyId, Long messageId);

    /** Starts animating a chat line's picture (Cultivation Life chat); its progress is keyed −chatId. */
    StoryAnimation animateChat(Long storyId, Long chatId, String scene, Integer seconds);

    /** How animating a chat line's picture stands. */
    StoryAnimation chatStatus(Long storyId, Long chatId);

    /** A saved clip. */
    Clip clip(Long videoId);
}
