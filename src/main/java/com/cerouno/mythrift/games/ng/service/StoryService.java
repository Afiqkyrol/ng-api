package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AvatarSaveRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.BranchRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryStatus;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CreateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.InnerMindLine;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.InnerMindRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.NewPlayRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryAvatar;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPresetDetail;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.UseAvatarRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.RecordEditRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.SendStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.SettingsRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPresetSummary;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryRecords;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StorySettings;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StorySummary;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryTurn;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryView;

import java.util.List;
import java.util.function.Consumer;

/**
 * Free story mode: a chat-style story with no stats. AI failures throw a 503 BusinessException and nothing is saved.
 */
public interface StoryService {

    /** The ready-made stories a new story can start from. */
    List<StoryPresetSummary> presets();

    List<StorySummary> list();

    /** The story page for a ready-made story. */
    StoryPresetDetail preset(String key);

    /** New Play: a new episode of the ready-made story with the current avatar, opening on its fixed prologue. */
    StoryView newPlay(NewPlayRequest request);

    List<StoryAvatar> avatars();

    /** Adds or edits an avatar. The first one becomes current. */
    List<StoryAvatar> saveAvatar(AvatarSaveRequest request);

    List<StoryAvatar> deleteAvatar(Long avatarId);

    /** Makes this avatar the one New Play uses. */
    List<StoryAvatar> selectAvatar(Long avatarId);

    /** Plays this story as another avatar from the next reply on; it also becomes the current avatar. */
    StoryView useAvatar(UseAvatarRequest request);

    /** Creates the story and writes its opening scene. */
    StoryView create(CreateStoryRequest request);

    StoryView view(Long storyId);

    /** The player's message and the reply. Slash commands are handled here too. */
    StoryTurn send(SendStoryRequest request);

    /** Same as send, handing the reply to onDelta piece by piece as it is written. */
    StoryTurn send(SendStoryRequest request, Consumer<String> onDelta);

    /** Writes the last reply again, putting the records back the way they were before it. */
    StoryTurn retry(Long storyId);

    StoryTurn retry(Long storyId, Consumer<String> onDelta);

    /** Takes back the last turn (the player's message and its reply), putting the records back the way they were before it. */
    StoryView rewind(Long storyId);

    /** "Continue generating": extends the last reply where the length cap cut it off. */
    StoryTurn continueReply(Long storyId, Consumer<String> onDelta);

    /** Suggestions for the newest reply, written after it has been shown. */
    List<String> suggestFor(Long storyId);

    void delete(Long storyId);

    /** Writing style, reply length and world notes. They apply from the next reply. */
    StorySettings settings(SettingsRequest request);

    /** The Memories panel: Long-term, Temporary, Relationships and Goal. */
    StoryRecords records(Long storyId);

    /** One edit from the records panel; returns the records after it. */
    StoryRecords editRecord(RecordEditRequest request);

    /** The status card (money, items, injuries, rank, active contract), after the latest turn's memory is kept. */
    StoryStatus status(Long storyId);

    /** The v2 panel: everything about the story as of the latest turn, read once the memory step is done. */
    com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPanel panel(Long storyId);

    /** An edit from the v2 panel; returns the panel as it now is. */
    com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPanel editPanel(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PanelEditRequest request);

    /** Cultivation Life: one action in his personal space, counted by the code (docs/games/cultivation/01-design.md §9). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceAct(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActRequest request);

    /** Cultivation Life chat: a line as a scene to picture or animate. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatScene chatScene(Long storyId, Long chatId);

    /** Cultivation Life: the talks of every past stay, for one place or all (place null). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatHistory chatHistory(Long storyId, String place);

    /** Cultivation Life: makes a place his home, sells one, or leaves one. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult property(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.PropertyRequest request);

    /** Cultivation Life: puts a stack away at home, or takes one. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceStore(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.StoreRequest request);

    /** Cultivation Life: spirit stones set out for days of boosted meditation in the place he is in. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceBoost(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.BoostRequest request);

    /** Cultivation Life: raiders at the gate, fight or flee (phase 5). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceRaid(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.RaidRequest request);

    /** Cultivation Life: a bid at the auction he is at (phase 5). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult auctionBid(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.AuctionRequest request);

    /** Cultivation Life: he leaves the auction and the hammer falls (phase 5). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult auctionClose(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest request);

    /** Cultivation Life System: picks a milestone's or a simulation's reward (phase 4). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult systemPick(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemRequest request);

    /** Cultivation Life System: runs a waiting Life Simulation (phase 4). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult systemSimulate(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemRequest request);

    /** Cultivation Life chat: his message in a thread of his space and the answers (phase 3). */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceChat(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatRequest request);

    /** Cultivation Life: undo his last action in his space. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult spaceUndo(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest request);

    /** Cultivation Life: answer the door to a visitor. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult door(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.DoorRequest request);

    /** Cultivation Life: which events pause what he does in his space. */
    com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryPanel spaceSettings(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceSettingsRequest request);

    /** Cultivation Life: go in as a guest where the story has him at someone's home. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult visit(com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest request);

    /** Cultivation Life: buy or sell at the market while he is out in the world. */
    com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActResult shop(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ShopRequest request);

    /** "Branch from here": a new story copied up to and including that reply, with the memory as it was then. */
    StoryView branch(BranchRequest request);

    /** The avatar's inner-mind chat so far, oldest first. */
    List<InnerMindLine> innerMind(Long storyId);

    /**
     * Asks the player's own character what they know; the answer comes from their knowledge only. Returns the whole chat. The
     * story and its memory don't change.
     */
    List<InnerMindLine> askInnerMind(InnerMindRequest request);
}
