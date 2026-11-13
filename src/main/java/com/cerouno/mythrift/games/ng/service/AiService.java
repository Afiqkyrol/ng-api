package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.ExtractionResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.NpcCard;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PeopleUpdates;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.MonsterAdditions;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PrologueResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.SceneEdits;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.StoryPlanResult;

import java.util.List;

/**
 * The AI roles from design doc 05. Implementations throw a 503 BusinessException when the AI can't answer,
 * which rolls the turn back so nothing is spent.
 */
public interface AiService {

    IntentResult parseIntent(String context, String playerInput);

    /** bigMoment gives the scene more room. */
    String narrate(String context, String engineResults, String playerInput, boolean bigMoment);

    /** World builder and state extractor as one call. */
    ExtractionResult extractState(String context, String engineResults, String narration);

    /** Stats for someone the game has no record of, who the avatar is attacking or who has joined the avatar. Empty if they can't fight or are already listed. */
    MonsterAdditions describeCreature(String context, String name, boolean joining);

    /** A fresh reader's fixes for lines in a scene that don't make sense. The scene itself isn't rewritten. */
    SceneEdits editScene(String previousScene, String engineResults, String playerInput, String scene);

    /** Who is in the scene, how they feel, and any names they've given the avatar. */
    PeopleUpdates extractPeople(String context, String narration);

    /** Writes or deepens a character's card, keeping everything already established. tier is major or recurring. */
    NpcCard writeCard(String context, String npcName, String tier);

    PrologueResult buildPrologue(String avatarDescription);

    StoryPlanResult planStory(String context);

    String summarize(String previousSummary, String recentTurns);

    /**
     * Free text from a system prompt and one user message, on game mode's provider (app.ai.game.provider) and its fast
     * model. Used by other games that bring their own prompts (the xianxia narrator, docs/games/xianxia/13-events-and-narrator.md).
     */
    String write(String role, String system, String user);

    /** Suggested next responses. playerView must only hold what the player has already been shown. */
    List<String> suggestOptions(String playerView);

    /** The story helper. playerView must only hold what the player has already been shown. */
    String answerQuestion(String playerView, String conversation, String question);

}
