package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GalleryPicture;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureMenu;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PortraitRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPicture;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPortrait;
import com.cerouno.mythrift.games.ng.engine.SceneImages.Picture;

import java.util.List;

/** Pictures of a story's scenes and portraits of its people, drawn when the player asks for one. */
public interface StoryPictureService {

    /** Who is in one narrator reply and the moments worth a picture of each; made once per reply and kept. */
    PictureMenu menu(Long storyId, Long messageId);

    /** Draws one person in one moment of a reply (or the menu's best, Auto), replacing any picture it had. */
    StoryPicture picture(PictureRequest request);

    /** A picture of a line said in his space (Cultivation Life chat), from the line and the lines before it. */
    StoryPicture chatPicture(Long storyId, Long chatId, int seq, String scene, String speaker);

    /** A saved picture. */
    Picture image(Long imageId);

    /** Draws a person's portrait from their body tags and the outfit they were first seen in, replacing any they had. */
    StoryPortrait portrait(PortraitRequest request);

    /** A saved portrait. */
    Picture portraitImage(Long portraitId);

    /** Every saved picture of every story, newest first, without the pictures themselves. */
    List<GalleryPicture> gallery();

    /**
     * Keeps each person's picture tags after a scene: anyone on a card or new in the scene without them gets body,
     * intimate and outfit tags; anyone the scene re-dresses or undresses gets their new outfit. Body and intimate tags
     * never change once set; the player's character is never recorded (they are never drawn).
     */
    void recordLooks(Long storyId, String scene);

    /**
     * LoRA first (the player, 2 Dec): the narrator's line offering the looks of the faces kept free for new women, or null
     * where the story gives no faces. The looks step then gives a new woman the face her description used.
     */
    String newFacesNote(Long storyId);
}
