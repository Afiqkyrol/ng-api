package com.cerouno.mythrift.games.ng.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AnimateRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AvatarIdRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AvatarSaveRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.BranchRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.CreateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.InnerMindRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.NewPlayRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.UseAvatarRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.RecordEditRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.SettingsRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.SendStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryTurn;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StreamStoryRequest;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.StoryService;
import com.cerouno.mythrift.games.ng.service.StoryWriterService;
import com.cerouno.mythrift.games.ng.service.StoryPictureService;
import com.cerouno.mythrift.games.ng.service.StoryVideoService;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Clip;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PictureRequest;
import com.cerouno.mythrift.games.ng.engine.SceneImages.Picture;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import java.time.Duration;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.GenerateStoryRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PresetIdRequest;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryDraft;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.WriterQuestionsRequest;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;

/** Free story mode. No login, like the game. */
@RestController
@RequestMapping("/story")
public class StoryController {

    private static final Logger log = LoggerFactory.getLogger(StoryController.class);

    private final StoryService storyService;
    private final StoryWriterService storyWriter;
    private final StoryPictureService storyPictures;
    private final StoryVideoService storyVideos;

    public StoryController(StoryService storyService, StoryWriterService storyWriter, StoryPictureService storyPictures,
                           StoryVideoService storyVideos) {
        this.storyService = storyService;
        this.storyWriter = storyWriter;
        this.storyPictures = storyPictures;
        this.storyVideos = storyVideos;
    }

    @GetMapping("/presets")
    public ResponseEntity<?> presets() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.presets());
    }

    @GetMapping("/preset")
    public ResponseEntity<?> preset(@RequestParam String key) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.preset(key));
    }

    @PostMapping("/new-play")
    public ResponseEntity<?> newPlay(@RequestBody RequestDto<NewPlayRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.newPlay(GameController.bodyOf(request)));
    }

    @GetMapping("/avatars")
    public ResponseEntity<?> avatars() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.avatars());
    }

    @PostMapping("/avatars/save")
    public ResponseEntity<?> saveAvatar(@RequestBody RequestDto<AvatarSaveRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.saveAvatar(GameController.bodyOf(request)));
    }

    @PostMapping("/avatars/delete")
    public ResponseEntity<?> deleteAvatar(@RequestBody RequestDto<AvatarIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.deleteAvatar(GameController.bodyOf(request).avatarId()));
    }

    @PostMapping("/avatars/select")
    public ResponseEntity<?> selectAvatar(@RequestBody RequestDto<AvatarIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.selectAvatar(GameController.bodyOf(request).avatarId()));
    }

    @PostMapping("/use-avatar")
    public ResponseEntity<?> useAvatar(@RequestBody RequestDto<UseAvatarRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.useAvatar(GameController.bodyOf(request)));
    }

    @GetMapping("/list")
    public ResponseEntity<?> list() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.list());
    }

    @GetMapping("/view")
    public ResponseEntity<?> view(@RequestParam Long storyId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.view(storyId));
    }

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody RequestDto<CreateStoryRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.create(GameController.bodyOf(request)));
    }

    @PostMapping("/send")
    public ResponseEntity<?> send(@RequestBody RequestDto<SendStoryRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.send(GameController.bodyOf(request)));
    }

    /**
     * A turn streamed as it is written, as on ooc.ai: newline-delimited JSON events. {"type":"delta","text":...} for each piece of
     * the reply, then {"type":"done","turn":...} with the saved messages, then {"type":"suggestions","suggestions":[...]} once they
     * are written, or {"type":"error","message":...}. {"type":"notice","message":...} says the story's model is out of quota
     * and the other one is writing.
     * mode is send, retry or continue.
     */
    @PostMapping(value = "/stream", produces = "application/x-ndjson")
    public void stream(@RequestBody RequestDto<StreamStoryRequest> request, HttpServletResponse response) {
        StreamStoryRequest body = GameController.bodyOf(request);
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/x-ndjson");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Cache-Control", "no-cache");
        Events events = new Events(response);
        try {
            String mode = body.mode() == null ? "send" : body.mode();
            // A notice says the reply moved to the other model because this one ran out of free quota.
            Consumer<String> delta = text -> events.send(GeminiClient.RESET.equals(text)
                    ? Map.of("type", "reset")
                    : text.startsWith(GeminiClient.NOTICE)
                    ? Map.of("type", "notice", "message", text.substring(GeminiClient.NOTICE.length()))
                    : Map.of("type", "delta", "text", text));
            StoryTurn turn = switch (mode) {
                case "retry" -> storyService.retry(body.storyId(), delta);
                case "continue" -> storyService.continueReply(body.storyId(), delta);
                default -> storyService.send(new SendStoryRequest(body.storyId(), body.input()), delta);
            };
            events.send(Map.of("type", "done", "turn", turn));
            // The player can type as soon as the reply is saved; the suggestions follow a few seconds later.
            if (turn.suggestions().isEmpty()) {
                events.send(Map.of("type", "suggestions", "suggestions", storyService.suggestFor(body.storyId())));
            }
        } catch (BusinessException e) {
            events.send(Map.of("type", "error", "status", e.getStatus().value(), "message", e.getMessage()));
        } catch (RuntimeException e) {
            log.warn("Story stream failed", e);
            events.send(Map.of("type", "error", "status", 500, "message", "Something went wrong. Try again."));
        }
    }

    /**
     * Writes one JSON line and pushes it to the client at once. If the player has left, writing stops quietly so the turn still
     * finishes and saves.
     */
    private static final class Events {
        private final HttpServletResponse response;
        private boolean closed;

        Events(HttpServletResponse response) {
            this.response = response;
        }

        void send(Object value) {
            if (closed) return;
            try {
                response.getOutputStream().write((GameDefs.write(value) + "\n").getBytes(StandardCharsets.UTF_8));
                response.flushBuffer();
            } catch (IOException e) {
                closed = true;
                log.info("Story stream closed by the client: {}", e.getMessage());
            }
        }
    }

    @PostMapping("/retry")
    public ResponseEntity<?> retry(@RequestBody RequestDto<StoryIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.retry(GameController.bodyOf(request).storyId()));
    }

    /** Takes back the last turn and returns the story as it now stands. */
    @PostMapping("/rewind")
    public ResponseEntity<?> rewind(@RequestBody RequestDto<StoryIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.rewind(GameController.bodyOf(request).storyId()));
    }

    @PostMapping("/settings")
    public ResponseEntity<?> settings(@RequestBody RequestDto<SettingsRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.settings(GameController.bodyOf(request)));
    }

    @GetMapping("/records")
    public ResponseEntity<?> records(@RequestParam Long storyId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.records(storyId));
    }

    /** The status card, once the latest turn's memory is kept. */
    @GetMapping("/status")
    public ResponseEntity<?> status(@RequestParam Long storyId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.status(storyId));
    }

    /** The v2 panel for AI-only games: everything as of the latest turn. */
    @GetMapping("/panel")
    public ResponseEntity<?> panel(@RequestParam Long storyId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.panel(storyId));
    }

    /** An edit from the v2 panel; answers with the panel as it now is. */
    /** Cultivation Life: meditate, rest, study or practise in his personal space; answers with the panel as it now is. */
    @PostMapping("/property")
    public ResponseEntity<?> property(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.PropertyRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.property(GameController.bodyOf(request)));
    }

    @PostMapping("/space/store")
    public ResponseEntity<?> spaceStore(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.StoreRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceStore(GameController.bodyOf(request)));
    }

    @PostMapping("/space/boost")
    public ResponseEntity<?> spaceBoost(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.BoostRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceBoost(GameController.bodyOf(request)));
    }

    @PostMapping("/space/raid")
    public ResponseEntity<?> spaceRaid(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.RaidRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceRaid(GameController.bodyOf(request)));
    }

    @PostMapping("/auction/bid")
    public ResponseEntity<?> auctionBid(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.AuctionRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.auctionBid(GameController.bodyOf(request)));
    }

    @PostMapping("/auction/close")
    public ResponseEntity<?> auctionClose(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.auctionClose(GameController.bodyOf(request)));
    }

    @PostMapping("/system/pick")
    public ResponseEntity<?> systemPick(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.systemPick(GameController.bodyOf(request)));
    }

    @PostMapping("/system/simulate")
    public ResponseEntity<?> systemSimulate(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.systemSimulate(GameController.bodyOf(request)));
    }

    @PostMapping("/space/chat")
    public ResponseEntity<?> spaceChat(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceChat(GameController.bodyOf(request)));
    }

    @PostMapping("/space/act")
    public ResponseEntity<?> spaceAct(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceActRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceAct(GameController.bodyOf(request)));
    }

    /** Cultivation Life: undo his last action in his space (one of the last five since the story's last turn). */
    @PostMapping("/space/undo")
    public ResponseEntity<?> spaceUndo(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceUndo(GameController.bodyOf(request)));
    }

    /** Cultivation Life: answer the door to a visitor (let in, or not now). */
    @PostMapping("/space/door")
    public ResponseEntity<?> door(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.DoorRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.door(GameController.bodyOf(request)));
    }

    /** Cultivation Life: which events pause what he does in his space. */
    @PostMapping("/space/settings")
    public ResponseEntity<?> spaceSettings(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceSettingsRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.spaceSettings(GameController.bodyOf(request)));
    }

    /** Cultivation Life: go in as a guest at the home the story has him at. */
    @PostMapping("/space/visit")
    public ResponseEntity<?> visit(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryIdRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.visit(GameController.bodyOf(request)));
    }

    /** Cultivation Life: buy or sell at the market; answers with the panel as it now is. */
    @PostMapping("/shop")
    public ResponseEntity<?> shop(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ShopRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.shop(GameController.bodyOf(request)));
    }

    @PostMapping("/panel/edit")
    public ResponseEntity<?> editPanel(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PanelEditRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.editPanel(GameController.bodyOf(request)));
    }

    /** "Branch from here": returns the new story. */
    @PostMapping("/branch")
    public ResponseEntity<?> branch(@RequestBody RequestDto<BranchRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.branch(GameController.bodyOf(request)));
    }

    @PostMapping("/records/edit")
    public ResponseEntity<?> editRecord(@RequestBody RequestDto<RecordEditRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.editRecord(GameController.bodyOf(request)));
    }

    /** The avatar's inner-mind chat so far. */
    @GetMapping("/inner-mind")
    public ResponseEntity<?> innerMind(@RequestParam Long storyId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.innerMind(storyId));
    }

    /** Asks the player's character what they know; returns the whole inner-mind chat. */
    @PostMapping("/inner-mind/ask")
    public ResponseEntity<?> askInnerMind(@RequestBody RequestDto<InnerMindRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.askInnerMind(GameController.bodyOf(request)));
    }

    // ----- The story writer -----

    /** The writer's questions about the idea, asked before it writes the story. */
    @PostMapping("/writer/questions")
    public ResponseEntity<?> writerQuestions(@RequestBody RequestDto<WriterQuestionsRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyWriter.questions(GameController.bodyOf(request)));
    }

    /** A new story drafted from the player's idea and answers. Nothing is saved yet. */
    @PostMapping("/writer/generate")
    public ResponseEntity<?> generateStory(@RequestBody RequestDto<GenerateStoryRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyWriter.generate(GameController.bodyOf(request)));
    }

    @PostMapping("/writer/save")
    public ResponseEntity<?> saveStory(@RequestBody RequestDto<StoryDraft> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyWriter.save(GameController.bodyOf(request)));
    }

    /** One of the player's own stories in full, secrets included, for editing. */
    /** Draws the scene in one narrator reply. */
    @PostMapping("/picture")
    public ResponseEntity<?> picture(@RequestBody RequestDto<PictureRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyPictures.picture(GameController.bodyOf(request)));
    }

    /** A reply's picture menu: who is in it and the moments worth a picture of each. */
    @GetMapping("/picture/menu")
    public ResponseEntity<?> pictureMenu(@RequestParam Long storyId, @RequestParam Long messageId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyPictures.menu(storyId, messageId));
    }

    /** Draws a person's portrait from their picture tags. */
    @PostMapping("/portrait")
    public ResponseEntity<?> portrait(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PortraitRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyPictures.portrait(GameController.bodyOf(request)));
    }

    /** A portrait itself; a new one gets a new id, so it can be cached for good. */
    @GetMapping("/portrait/image")
    public ResponseEntity<byte[]> portraitImage(@RequestParam Long id) {
        Picture picture = storyPictures.portraitImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(picture.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(picture.data());
    }

    /** Every story's pictures, newest first, for the gallery. */
    @GetMapping("/gallery")
    public ResponseEntity<?> gallery() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyPictures.gallery());
    }

    /** A scene picture itself. A picture never changes (a new one gets a new id), so it can be cached for good. */
    /** Starts animating a reply's scene picture; returns at once, since a clip takes minutes. */
    /** A picture of a line said in his space (Cultivation Life chat). */
    @PostMapping("/chat/picture")
    public ResponseEntity<?> chatPicture(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatMediaRequest> request) {
        var body = GameController.bodyOf(request);
        var scene = storyService.chatScene(body.storyId(), body.chatId());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG,
                storyPictures.chatPicture(scene.storyId(), scene.chatId(), scene.seq(), scene.scene(), scene.speaker()));
    }

    /** A clip of a chat line's picture; returns at once, then ask chat/animation for how it goes. */
    @PostMapping("/chat/animate")
    public ResponseEntity<?> chatAnimate(@RequestBody RequestDto<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatMediaRequest> request) {
        var body = GameController.bodyOf(request);
        var scene = storyService.chatScene(body.storyId(), body.chatId());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyVideos.animateChat(scene.storyId(), scene.chatId(), scene.scene(), body.seconds()));
    }

    @GetMapping("/chat/animation")
    public ResponseEntity<?> chatAnimation(@RequestParam Long storyId, @RequestParam Long chatId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyVideos.chatStatus(storyId, chatId));
    }

    /** Cultivation Life: every past stay's talks, for one place (or all), kept for good with their pictures and clips. */
    @GetMapping("/chat/history")
    public ResponseEntity<?> chatHistory(@RequestParam Long storyId, @RequestParam(required = false) String place) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyService.chatHistory(storyId, place));
    }

    @PostMapping("/animate")
    public ResponseEntity<?> animate(@RequestBody RequestDto<AnimateRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyVideos.animate(GameController.bodyOf(request)));
    }

    /** How animating one reply's scene stands: working, done (with the clip) or failed (with why). */
    @GetMapping("/animate/status")
    public ResponseEntity<?> animateStatus(@RequestParam Long storyId, @RequestParam Long messageId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyVideos.status(storyId, messageId));
    }

    /** A clip itself. A clip never changes (a new one gets a new id), so it can be cached for good. */
    @GetMapping("/video")
    public ResponseEntity<byte[]> video(@RequestParam Long id) {
        Clip clip = storyVideos.clip(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(clip.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(clip.data());
    }

    @GetMapping("/image")
    public ResponseEntity<byte[]> image(@RequestParam Long id) {
        Picture picture = storyPictures.image(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(picture.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(picture.data());
    }

    @GetMapping("/writer/story")
    public ResponseEntity<?> writtenStory(@RequestParam Long presetId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, storyWriter.get(presetId));
    }

    @PostMapping("/writer/delete")
    public ResponseEntity<?> deleteWrittenStory(@RequestBody RequestDto<PresetIdRequest> request) {
        storyWriter.delete(GameController.bodyOf(request).presetId());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }

    @PostMapping("/delete")
    public ResponseEntity<?> delete(@RequestBody RequestDto<StoryIdRequest> request) {
        storyService.delete(GameController.bodyOf(request).storyId());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }
}
