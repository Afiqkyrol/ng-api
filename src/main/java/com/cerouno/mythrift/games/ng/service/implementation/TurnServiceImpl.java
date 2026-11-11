package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.ExtractionResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentAction;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PeopleUpdates;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.NpcCard;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.OffscreenAction;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.StoryPlanResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.ThreadSpec;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.CalculationDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.HighlightDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.TurnHistoryDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.TurnResultDto;
import com.cerouno.mythrift.games.ng.engine.ActionResolver;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.EncounterDirector;
import com.cerouno.mythrift.games.ng.engine.ActionResolver.Resolution;
import com.cerouno.mythrift.games.ng.engine.GameContextBuilder;
import com.cerouno.mythrift.games.ng.engine.GameStore;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.PlayerInputHelper;
import com.cerouno.mythrift.games.ng.engine.SceneEditor;
import com.cerouno.mythrift.games.ng.engine.SceneNames;
import com.cerouno.mythrift.games.ng.engine.SecretGuard;
import com.cerouno.mythrift.games.ng.engine.StatChangeHelper;
import com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator;
import com.cerouno.mythrift.games.ng.engine.WorldRegistrar;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.AiService;
import com.cerouno.mythrift.games.ng.service.SnapshotService;
import com.cerouno.mythrift.games.ng.service.StateService;
import com.cerouno.mythrift.games.ng.service.TurnService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The turn flow from design doc 05. The whole turn is one transaction, so an AI failure part-way rolls everything back and
 * nothing is spent.
 */
@Service
public class TurnServiceImpl implements TurnService {

    private static final Logger log = LoggerFactory.getLogger(TurnServiceImpl.class);

    private static final int MAX_INPUT = 2000;
    private static final int SUMMARY_EVERY = 10;
    private static final int PLAN_EVERY = 20;
    private static final String AUTO = "AUTO";
    private static final Set<String> SPEECH_ACTIONS = Set.of("persuade", "order_allies", "other");

    private final GameStore store;
    private final GameContextBuilder contextBuilder;
    private final ActionResolver resolver;
    private final WorldRegistrar registrar;
    private final AiService ai;
    private final SnapshotService snapshots;
    private final StateService state;
    private final TurnOptionsGenerator optionsGenerator;
    private final AiUsageTracker usageTracker;
    private final SceneEditor sceneEditor;
    private final SecretGuard secretGuard;
    private final EncounterDirector encounters;
    private final TransactionTemplate tx;

    public TurnServiceImpl(GameStore store, GameContextBuilder contextBuilder, ActionResolver resolver, WorldRegistrar registrar,
                           AiService ai, SnapshotService snapshots, StateService state, TurnOptionsGenerator optionsGenerator, AiUsageTracker usageTracker,
                           SceneEditor sceneEditor, SecretGuard secretGuard, EncounterDirector encounters, PlatformTransactionManager transactionManager) {
        this.encounters = encounters;
        this.secretGuard = secretGuard;
        this.sceneEditor = sceneEditor;
        this.optionsGenerator = optionsGenerator;
        this.usageTracker = usageTracker;
        this.store = store;
        this.contextBuilder = contextBuilder;
        this.resolver = resolver;
        this.registrar = registrar;
        this.ai = ai;
        this.snapshots = snapshots;
        this.state = state;
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Override
    public TurnResultDto submit(Long gameId, String input, Integer expectedTurnNumber) {
        if (gameId == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please say which game you mean.");
        if (input == null || PlayerInputHelper.parse(input).isEmpty()) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please type what you do or say.");
        if (input.length() > MAX_INPUT) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please keep your action under " + MAX_INPUT + " characters.");
        if (expectedTurnNumber == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "expectedTurnNumber is required.");
        if (!store.tryLock(gameId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Your last action is still being resolved. Please wait a moment.");
        }
        usageTracker.start();
        try {
            return tx.execute(status -> runTurn(gameId, input.trim(), expectedTurnNumber));
        } finally {
            usageTracker.finish(gameId, expectedTurnNumber + 1);
            store.unlock(gameId);
        }
    }

    private TurnResultDto runTurn(Long gameId, String input, int expectedTurnNumber) {
        DtGame game = store.games.findById(gameId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That game doesn't exist."));
        if (Boolean.TRUE.equals(game.getIsGameOver())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Your story has ended. Load a save to continue.");
        }
        if (game.getTurnNumber() != expectedTurnNumber) {
            throw new BusinessException(HttpStatus.CONFLICT, "The story has moved on since this page loaded. Please refresh and try again.");
        }
        DtCharacter avatar = game.getAvatar();
        int hpAtStart = avatar.getHp();
        int mpAtStart = avatar.getMp();
        int staminaAtStart = avatar.getStamina();

        registrar.ensureAppraisalEye(game, avatar);

        Optional<PlayerInputHelper.Command> command = PlayerInputHelper.parseCommand(input);
        if (command.isEmpty() && PlayerInputHelper.triesToAppraise(PlayerInputHelper.parse(input))) {
            return TurnResultDto.blocked(game.getTurnNumber(), PlayerInputHelper.APPRAISE_FROM_THE_SHEET);
        }
        if (command.isPresent()) {
            String commandBlocked = resolver.findCommandBlockedReason(game, command.get());
            if (commandBlocked != null) {
                return TurnResultDto.blocked(game.getTurnNumber(), commandBlocked);
            }
        }

        List<HighlightDto> namesBefore = SceneNames.current(store, gameId);
        String context = contextBuilder.build(game, avatar, input);
        String formattedInput;
        Resolution res;
        if (command.isPresent()) {
            // A command is an instruction to the game, so it never goes through the intent parser.
            formattedInput = PlayerInputHelper.formatCommandForAi(command.get());
            res = resolver.resolveCommand(game, avatar, command.get());
        } else {
            List<PlayerInputHelper.Segment> segments = PlayerInputHelper.parse(input);
            formattedInput = PlayerInputHelper.formatForAi(segments);
            IntentResult intent = ai.parseIntent(context, formattedInput);
            List<IntentAction> actions = intent.actions() == null ? List.of() : intent.actions();
            if (!PlayerInputHelper.hasAction(segments)) {
                // Otherwise "i attack the orc" would be said aloud, and the scene would have to invent what happens next.
                if (intent.looksLikeAction()) {
                    return TurnResultDto.blocked(game.getTurnNumber(), "That reads like something you do, but without asterisks it would only be said aloud. Did you mean *" + input + "*? Nothing was spent.");
                }
                // Words alone can persuade, but only text in asterisks can make the avatar do anything.
                actions = actions.stream().filter(a -> SPEECH_ACTIONS.contains(String.valueOf(a.type()).toLowerCase())).toList();
            }

            List<String> atHand = new ArrayList<>();
            String sceneBefore = store.turns.findTop5ByGameIdOrderByTurnNumberDesc(gameId).stream().findFirst().map(DtTurn::getNarration).orElse("");
            actions = resolver.makeDoWithWhatsAtHand(avatar, segments, actions, sceneBefore, atHand);
            resolver.giveUpIfAsked(game, segments, atHand);
            String blockedReason = resolver.findBlockedReason(game, avatar, actions);
            if (blockedReason != null) {
                return TurnResultDto.blocked(game.getTurnNumber(), blockedReason);
            }
            List<String> notes = encounters.prepareTargets(game, avatar, context, actions);
            res = resolver.resolve(game, avatar, actions);
            resolver.reloadIfAsked(game, avatar, segments, actions, res);
            resolver.carryOutWhatThePlayerWrote(segments, res);
            res.outcomes.addAll(0, notes);
            res.outcomes.addAll(0, atHand);
        }

        if (store.flag(gameId, "big_moment_next").isPresent()) {
            res.bigMoment = true;
            store.clearFlag(game, "big_moment_next");
        }

        resolver.tickStatuses(game, avatar, res);
        resolver.reportFight(game, res);
        String previousScene = store.turns.findTop5ByGameIdOrderByTurnNumberDesc(gameId).stream().findFirst().map(DtTurn::getNarration).orElse("");
        secretGuard.noteReveals(game, avatar, input);
        String sceneContext = context + contextBuilder.sceneDirection(game, avatar, input, res.bigMoment);
        String written = ai.narrate(sceneContext, res.engineResults(), formattedInput, res.bigMoment);
        boolean leaks = secretGuard.leaks(game, avatar, written);
        boolean presses = secretGuard.presses(game, input, written);
        boolean gameWords = SceneEditor.usesGameWords(written);
        if (leaks || presses || gameWords) {
            // A scene that gives away the player's secret, nags them for it or talks like a rulebook can't stand, so it gets one more try with the reason spelled out.
            log.info("Scene {} on turn {} of game {}: writing it again", leaks ? "revealed a secret" : presses ? "pressed about powers" : "used game words", nextTurnNumber(game), gameId);
            String reason = leaks ? SecretGuard.KEEP_THE_SECRET : presses ? SecretGuard.STOP_PRESSING : SceneEditor.NO_GAME_WORDS;
            written = ai.narrate(sceneContext, res.engineResults() + "\n- " + reason, formattedInput, res.bigMoment);
        }
        secretGuard.noteAsking(game, input, written);
        SceneEditor.Result edited = sceneEditor.edit(avatar.getName(), previousScene, res.engineResults(), formattedInput, written);
        String narration = edited.scene();
        int nextTurn = game.getTurnNumber() + 1;

        if (!res.avatarDied) {
            ExtractionResult extraction = ai.extractState(contextBuilder.build(game, avatar), res.engineResults(), narration);
            int dayBefore = game.getGameDay();
            registrar.apply(game, avatar, extraction, res, narration);
            updatePeople(game, avatar, narration, nextTurn);
            if (game.getGameDay() > dayBefore && command.filter(c -> PlayerInputHelper.SKIP.equals(c.name())).isPresent()) {
                resolver.eatCarriedFoodDuringSkip(game, avatar, res);
                resolver.restThroughSkippedNight(game, avatar, res);
            }
            resolver.endOfTurn(game, avatar, res);
        }
        if (res.avatarDied) {
            game.setIsGameOver(true);
            avatar.setStatus("dead");
        }
        logUnrecordedChange(game, avatar, nextTurn, "hp", avatar.getHp() - hpAtStart);
        logUnrecordedChange(game, avatar, nextTurn, "mp", avatar.getMp() - mpAtStart);
        logUnrecordedChange(game, avatar, nextTurn, "stamina", avatar.getStamina() - staminaAtStart);

        DtTurn turn = new DtTurn();
        turn.setGame(game);
        turn.setTurnNumber(nextTurn);
        turn.setPlayerInput(input);
        turn.setEngineResult(res.engineResults());
        turn.setCalculation(res.calculation.isEmpty() ? "No rolls this turn." : res.calculation.toString().trim());
        turn.setNarration(narration);
        if (!edited.applied().isEmpty()) turn.setSceneEdits(GameDefs.write(edited.applied()));
        List<HighlightDto> highlights = SceneNames.merge(namesBefore, SceneNames.current(store, gameId));
        turn.setHighlights(GameDefs.write(highlights));
        turn.setFightReport(GameDefs.write(res.fightReport));
        store.turns.save(turn);
        game.setTurnNumber(nextTurn);

        List<String> options = List.of();
        if (!res.avatarDied) {
            runPeriodicAi(game, avatar, nextTurn);
            options = optionsGenerator.generate(game, avatar, turn);
            // A fatal turn leaves the autosave alone, so reloading it returns to just before death.
            snapshots.save(game, AUTO);
        }

        return TurnResultDto.resolved(nextTurn, narration, res.avatarDied, state.status(gameId), options,
                StatChangeHelper.changes(store.statLogs.findByGameIdAndTurnNumberOrderByIdAsc(gameId, nextTurn)), highlights, res.fightReport);
    }

    private static int nextTurnNumber(DtGame game) {
        return game.getTurnNumber() + 1;
    }

    /**
     * Recovery comes from many places (rest, level-ups, weapon powers, regeneration). Whatever a turn's log doesn't explain is
     * added here, so a turn's entries for a stat always add up to its real change.
     */
    private void logUnrecordedChange(DtGame game, DtCharacter avatar, int turn, String stat, int actualChange) {
        long logged = store.statLogs.findByGameIdAndTurnNumberOrderByIdAsc(game.getId(), turn).stream()
                .filter(l -> stat.equals(l.getFieldName())).mapToLong(DtStatLog::getDelta).sum();
        long rest = actualChange - logged;
        if (rest != 0) {
            store.logStat(game, turn, avatar, stat, rest, rest > 0 ? "Recovered" : "Lost");
        }
    }

    /** Helpers too: if one fails, the scene stands, the mood stays as it was, and a card still owed is written on a later turn. */
    private void updatePeople(DtGame game, DtCharacter avatar, String narration, int turnNumber) {
        registrar.noteNamesGiven(game, narration);
        try {
            String peopleContext = contextBuilder.build(game, avatar);
            PeopleUpdates people = ai.extractPeople(peopleContext, narration);
            encounters.recruitUnknown(game, avatar, peopleContext, people.travelersJoined());
            registrar.applyPeople(game, avatar, people, turnNumber);
            for (DtCharacter npc : registrar.cardsToWrite(game)) {
                NpcCard card = ai.writeCard(contextBuilder.build(game, avatar, npc.getName()) + "\n\nThis person's wound comes from " + registrar.woundKind() + ".", npc.getName(), npc.getCardTier());
                if (card != null) registrar.applyCard(game, npc, card);
            }
        } catch (BusinessException e) {
            log.warn("People update skipped on turn {} of game {}: {}", turnNumber, game.getId(), e.getMessage());
        }
    }

    /** Summary and story plan are helpers: if one fails, the turn itself still stands, and it's retried on a later turn. */
    private void runPeriodicAi(DtGame game, DtCharacter avatar, int turnNumber) {
        try {
            if (turnNumber % SUMMARY_EVERY == 0) {
                updateSummary(game, turnNumber);
            }
            if (turnNumber == 1 || turnNumber % PLAN_EVERY == 0) {
                updateStoryPlan(game, avatar, turnNumber);
            }
        } catch (BusinessException e) {
            log.warn("Periodic AI step skipped on turn {} of game {}: {}", turnNumber, game.getId(), e.getMessage());
        }
    }

    private void updateSummary(DtGame game, int turnNumber) {
        String previous = store.summaries.findFirstByGameIdOrderByUpToTurnDesc(game.getId()).map(DtSummary::getSummary).orElse(null);
        List<DtTurn> recent = new ArrayList<>(store.turns.findByGameIdAndTurnNumberLessThanOrderByTurnNumberDesc(
                game.getId(), turnNumber + 1, PageRequest.of(0, SUMMARY_EVERY)));
        Collections.reverse(recent);
        String scenes = recent.stream().map(DtTurn::getNarration).collect(Collectors.joining("\n\n"));
        DtSummary summary = new DtSummary();
        summary.setGame(game);
        summary.setUpToTurn(turnNumber);
        summary.setSummary(ai.summarize(previous, scenes));
        store.summaries.save(summary);
    }

    private void updateStoryPlan(DtGame game, DtCharacter avatar, int turnNumber) {
        StoryPlanResult plan = ai.planStory(contextBuilder.build(game, avatar));
        List<DtStoryThread> existing = store.threads.findByGameId(game.getId());
        List<ThreadSpec> threads = plan.threads() == null ? List.of() : plan.threads();
        for (ThreadSpec spec : threads) {
            if (spec == null || spec.title() == null || spec.title().isBlank()) continue;
            String status = List.of("seeded", "active", "climax", "resolved", "abandoned").contains(String.valueOf(spec.status()).toLowerCase())
                    ? spec.status().toLowerCase() : "seeded";
            DtStoryThread thread = existing.stream().filter(t -> t.getTitle().equalsIgnoreCase(spec.title().trim())).findFirst().orElseGet(() -> {
                DtStoryThread created = new DtStoryThread();
                created.setGame(game);
                created.setTitle(spec.title().trim().length() > 255 ? spec.title().trim().substring(0, 255) : spec.title().trim());
                created.setStartedTurn(turnNumber);
                return created;
            });
            // A thread reaching its climax makes the next scene a big moment.
            if ("climax".equals(status) && !"climax".equals(thread.getStatus())) {
                store.setFlag(game, "big_moment_next", "1");
            }
            thread.setPlan(spec.plan());
            thread.setStatus(status);
            thread.setUpdatedTurn(turnNumber);
            store.threads.save(thread);
        }
        if (plan.narratorNote() != null && !plan.narratorNote().isBlank()) {
            store.setFlag(game, "story_note", plan.narratorNote());
        }
        // Only major characters who are away act off-screen, so nobody does something behind a scene they're standing in.
        for (OffscreenAction action : plan.offscreen() == null ? List.<OffscreenAction>of() : plan.offscreen()) {
            if (action == null || action.action() == null || action.action().isBlank()) continue;
            store.findNpc(game.getId(), action.npcName())
                    .filter(npc -> WorldRegistrar.TIER_MAJOR.equals(npc.getCardTier()) && "alive".equals(npc.getStatus()) && !Boolean.TRUE.equals(npc.getInScene()))
                    .ifPresent(npc -> npc.setOffscreenNote(action.action().trim()));
        }
    }

    @Override
    public List<TurnHistoryDto> history(Long gameId, Integer beforeTurn, Integer limit) {
        if (gameId == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please say which game you mean.");
        int size = limit == null ? 20 : Math.max(1, Math.min(100, limit));
        int before = beforeTurn == null ? Integer.MAX_VALUE : beforeTurn;
        return store.turns.findByGameIdAndTurnNumberLessThanOrderByTurnNumberDesc(gameId, before, PageRequest.of(0, size)).stream()
                .map(t -> new TurnHistoryDto(t.getTurnNumber(), t.getPlayerInput(), t.getNarration(), TurnOptionsGenerator.read(t),
                        StatChangeHelper.changes(store.statLogs.findByGameIdAndTurnNumberOrderByIdAsc(gameId, t.getTurnNumber())),
                        SceneNames.readHighlights(t), SceneNames.readFightReport(t))).toList();
    }

    @Override
    public CalculationDto calculation(Long gameId, Integer turnNumber) {
        if (gameId == null || turnNumber == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Please say which game and turn you mean.");
        }
        DtTurn turn = store.turns.findByGameIdAndTurnNumber(gameId, turnNumber)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That turn doesn't exist."));
        // Someone else's HP, level and defenses show only once Appraisal Eye has read that part of their sheet.
        return new CalculationDto(turn.getTurnNumber(), com.cerouno.mythrift.games.ng.engine.Hidden.reveal(turn.getCalculation(), key -> store.flag(gameId, key).isPresent()));
    }
}
