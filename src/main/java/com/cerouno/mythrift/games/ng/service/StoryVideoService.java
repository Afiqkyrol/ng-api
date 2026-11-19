package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryAnimation;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Clip;

/** Short clips that animate a story scene's picture, made when the player asks for one. */
public interface StoryVideoService {

    /**
     * Starts animating the picture of one narrator reply and returns at once: a clip takes minutes, longer than a
     * request may stay open. Ask status for how it goes.
     */
    StoryAnimation animate(PictureRequest request);

    /** How animating one reply's scene stands. */
    StoryAnimation status(Long storyId, Long messageId);

    /** A saved clip. */
    Clip clip(Long videoId);
}
