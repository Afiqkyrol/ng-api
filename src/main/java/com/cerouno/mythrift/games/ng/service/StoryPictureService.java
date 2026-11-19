package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GalleryPicture;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPicture;
import com.cerouno.mythrift.games.ng.engine.SceneImages.Picture;

import java.util.List;

/** Pictures of a story's scenes, drawn when the player asks for one. */
public interface StoryPictureService {

    /** Draws the scene in one narrator reply, replacing any picture it had. */
    StoryPicture picture(PictureRequest request);

    /** A saved picture. */
    Picture image(Long imageId);

    /** Every saved picture of every story, newest first, without the pictures themselves. */
    List<GalleryPicture> gallery();

    /**
     * Reads a new scene and saves, in detail, how anyone new in it looks, so every picture of them matches. A look once
     * saved is kept; the player's character is never recorded (they are never drawn).
     */
    void recordLooks(Long storyId, String scene);
}
