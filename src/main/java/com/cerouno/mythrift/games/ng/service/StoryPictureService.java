package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPicture;
import com.cerouno.mythrift.games.ng.engine.SceneImages.Picture;

/** Pictures of a story's scenes, drawn when the player asks for one. */
public interface StoryPictureService {

    /** Draws the scene in one narrator reply, replacing any picture it had. */
    StoryPicture picture(PictureRequest request);

    /** A saved picture. */
    Picture image(Long imageId);
}
