package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GenerateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryDraft;

/** The story writer: the player's idea becomes a ready-made story they can review, edit, save, write again or delete. */
public interface StoryWriterService {

    /** A new draft from the idea. Nothing is saved; with presetId the draft keeps that id, so saving it replaces that story. */
    StoryDraft generate(GenerateStoryRequest request);

    /** Saves a draft as a new story, or over the saved one with the same presetId. */
    StoryDraft save(StoryDraft draft);

    /** A saved story in full, secrets included, for editing. */
    StoryDraft get(Long presetId);

    /** Takes a story off the list. Plays already started from it keep working. */
    void delete(Long presetId);
}
