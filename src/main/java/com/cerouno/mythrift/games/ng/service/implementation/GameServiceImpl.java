package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.LocationSpec;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.NpcCard;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.NpcSpec;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PrologueResult;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.*;
import com.cerouno.mythrift.games.ng.engine.ActionResolver;
import com.cerouno.mythrift.games.ng.engine.Appraisal;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.DiceHelper;
import com.cerouno.mythrift.games.ng.engine.GameContextBuilder;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GameDefs.MonsterDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.WeakPointDef;
import com.cerouno.mythrift.games.ng.engine.GameStore;
import com.cerouno.mythrift.games.ng.engine.PartyRoller;
import com.cerouno.mythrift.games.ng.engine.RulesHelper;
import com.cerouno.mythrift.games.ng.engine.SceneEditor;
import com.cerouno.mythrift.games.ng.engine.SceneNames;
import com.cerouno.mythrift.games.ng.engine.MonsterKinds;
import com.cerouno.mythrift.games.ng.engine.SoulWeaponCatalog;
import com.cerouno.mythrift.games.ng.engine.StartingSkillCatalog;
import com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator;
import com.cerouno.mythrift.games.ng.engine.WorldRegistrar;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.AiService;
import com.cerouno.mythrift.games.ng.service.GameService;
import com.cerouno.mythrift.games.ng.service.SnapshotService;
import com.cerouno.mythrift.games.ng.service.StateService;
import com.cerouno.mythrift.core.utility.DateTimeHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class GameServiceImpl implements GameService {

    private static final int START_MINUTE = 480;
    private static final String AUTO = "AUTO";
    private static final String BUSY = "A turn is still being resolved for this game. Please wait a moment.";

    private static final String PROLOGUE_RESULTS = """
            - This is the fixed opening. The avatar falls through a rift, understanding the local language, with nothing but the soul-bound weapon \
            they can now feel inside them, and lands right in front of the adventurer party listed above, fighting three High Orcs and losing.
            - Show each of the four clearly: what she looks like, what she's doing and how she talks, so that no two could be confused. They shout to each other by name in the fight, as people do, so that all four names are heard in this scene. Nobody announces their own name.
            - Nothing has been resolved yet. Don't decide any outcome of the fight; end with the orcs and the party reacting, and the player free to act.""";

    private final GameStore store;
    private final WorldRegistrar registrar;
    private final ActionResolver resolver;
    private final GameContextBuilder contextBuilder;
    private final AiService ai;
    private final SnapshotService snapshots;
    private final StateService state;
    private final DiceHelper dice;
    private final TurnOptionsGenerator optionsGenerator;
    private final AiUsageTracker usageTracker;
    private static final Logger log = LoggerFactory.getLogger(GameServiceImpl.class);
    private static final int PARTY_SIZE = 4;
    private static final String NO_PARTY = "The story couldn't be set up this time. Nothing was created, so please try again.";

    private final PartyRoller partyRoller;
    private final SceneEditor sceneEditor;
    private final Appraisal appraisal;
    private final TransactionTemplate tx;

    public GameServiceImpl(GameStore store, WorldRegistrar registrar, ActionResolver resolver, GameContextBuilder contextBuilder, AiService ai,
                           SnapshotService snapshots, StateService state, DiceHelper dice, TurnOptionsGenerator optionsGenerator, AiUsageTracker usageTracker,
                           PartyRoller partyRoller, SceneEditor sceneEditor, PlatformTransactionManager transactionManager, Appraisal appraisal) {
        this.appraisal = appraisal;
        this.sceneEditor = sceneEditor;
        this.partyRoller = partyRoller;
        this.optionsGenerator = optionsGenerator;
        this.usageTracker = usageTracker;
        this.store = store;
        this.registrar = registrar;
        this.resolver = resolver;
        this.contextBuilder = contextBuilder;
        this.ai = ai;
        this.snapshots = snapshots;
        this.state = state;
        this.dice = dice;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /** The engine, not the AI, sets the opening party's levels. */
    private static final int PARTY_LEVEL_MIN = 8;
    private static final int PARTY_LEVEL_MAX = 12;

    private static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private DtGame requireGame(Long gameId) {
        if (gameId == null) throw badRequest("Please say which game you mean.");
        return store.games.findById(gameId).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That game doesn't exist."));
    }

    private <T> T locked(Long gameId, Supplier<T> action) {
        if (gameId == null) throw badRequest("Please say which game you mean.");
        if (!store.tryLock(gameId)) throw new BusinessException(HttpStatus.CONFLICT, BUSY);
        try {
            return tx.execute(status -> action.get());
        } finally {
            store.unlock(gameId);
        }
    }

    // ----- Listing -----

    @Override
    public List<GameSummaryDto> list() {
        return tx.execute(status -> store.games.findAllByOrderByIdDesc().stream().filter(g -> g.getAvatar() != null).map(g -> {
            DtCharacter a = g.getAvatar();
            return new GameSummaryDto(g.getId(), a.getName(), a.getLevel(), g.getGameDay(), g.getTurnNumber(), Boolean.TRUE.equals(g.getIsGameOver()),
                    DateTimeHelper.toCurrentTimeZone(g.getMaintainAt() != null ? g.getMaintainAt() : g.getCreatedAt()));
        }).toList());
    }

    // ----- Creation -----

    @Override
    public CreateGameResponse create(CreateGameRequest request) {
        validateCreation(request);
        Long[] createdId = new Long[1];
        usageTracker.start();
        try {
            return createGame(request, createdId);
        } catch (RuntimeException e) {
            // The game rolled back, so these calls have no game to belong to.
            createdId[0] = null;
            throw e;
        } finally {
            usageTracker.finish(createdId[0], 0);
        }
    }

    private CreateGameResponse createGame(CreateGameRequest request, Long[] createdId) {
        return tx.execute(status -> {
            DtGame game = new DtGame();
            game.setGameDay(1);
            game.setGameMinute(START_MINUTE);
            game.setTurnNumber(0);
            game.setIsGameOver(false);
            game.setFame(0);
            store.games.save(game);
            createdId[0] = game.getId();

            DtCharacter avatar = createAvatar(game, request);
            game.setAvatar(avatar);
            registrar.grantStartingSkill(game, avatar, request.startingSkillId());
            registrar.ensureAppraisalEye(game, avatar);
            grantAffinities(game, avatar, request.startingSkillId());
            resolver.grantWeaponSpells(game, avatar);

            String weaponName = SoulWeaponCatalog.find(request.startingWeaponId()).orElseThrow().name();
            List<String> usedNames = store.characters.findTop40ByIsPlayerFalseOrderByIdDesc().stream().map(DtCharacter::getName).distinct().toList();
            String description = request.name() + ", " + request.sex() + ". " + request.details()
                    + " Bound to their soul is a weapon that came through the rift with them: " + weaponName + "."
                    + partyRoller.roll(usedNames);
            PrologueResult prologue = ai.buildPrologue(description);
            // Without this the game starts anyway, and the scene invents people who aren't really there and never fight.
            if (!hasFullParty(prologue)) {
                log.warn("Prologue for game {} came back with {} party members, asking again", game.getId(), prologue == null || prologue.party() == null ? 0 : prologue.party().size());
                prologue = ai.buildPrologue(description);
            }
            if (!hasFullParty(prologue)) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, NO_PARTY);
            setUpPrologue(game, avatar, prologue);

            SceneEditor.Result edited = sceneEditor.edit(avatar.getName(), "", PROLOGUE_RESULTS, "(The game begins.)", ai.narrate(contextBuilder.build(game, avatar), PROLOGUE_RESULTS, "(The game begins.)", true));
            String narration = edited.scene();

            DtTurn turn = new DtTurn();
            turn.setGame(game);
            turn.setTurnNumber(0);
            turn.setNarration(narration);
            if (!edited.applied().isEmpty()) turn.setSceneEdits(GameDefs.write(edited.applied()));
            turn.setEngineResult(PROLOGUE_RESULTS);
            turn.setCalculation("The opening scene. No rolls yet.");
            List<HighlightDto> highlights = SceneNames.current(store, game.getId());
            turn.setHighlights(GameDefs.write(highlights));
            store.turns.save(turn);

            List<String> options = optionsGenerator.generate(game, avatar, turn);
            snapshots.save(game, AUTO);
            return new CreateGameResponse(game.getId(), 0, narration, state.status(game.getId()), options, List.of(), highlights);
        });
    }

    private void validateCreation(CreateGameRequest r) {
        if (r == null) throw badRequest("Please fill in your character.");
        if (r.name() == null || r.name().isBlank()) throw badRequest("Please give your character a name.");
        if (r.name().trim().length() > 60) throw badRequest("Your character's name can be at most 60 characters.");
        if (!"male".equals(r.sex()) && !"female".equals(r.sex())) throw badRequest("Please choose male or female.");
        if (r.details() == null || r.details().isBlank()) throw badRequest("Please describe your character's personality and appearance.");
        if (r.details().length() > 2000) throw badRequest("Your character's details can be at most 2,000 characters.");
        if (StartingSkillCatalog.find(r.startingSkillId()).isEmpty()) throw badRequest("Please choose one of the 8 starting skills.");
        if (r.startingWeaponId() == null || SoulWeaponCatalog.find(r.startingWeaponId()).isEmpty()) throw badRequest("Please choose one of the 6 starting weapons.");
        StatPointsDto p = r.statPoints();
        if (p == null) throw badRequest("Please distribute your stat points.");
        int cap = RulesHelper.CREATION_STAT_CAP - RulesHelper.BASE_STAT;
        for (int value : new int[]{p.str(), p.dex(), p.vit(), p.intel(), p.agi(), p.luk()}) {
            if (value < 0 || value > cap) throw badRequest("Each stat can take 0 to " + cap + " points, for a final value of at most " + RulesHelper.CREATION_STAT_CAP + ".");
        }
        if (p.total() != RulesHelper.CREATION_POINTS) {
            throw badRequest("You must spend exactly " + RulesHelper.CREATION_POINTS + " stat points; you've spent " + p.total() + ".");
        }
    }

    private DtCharacter createAvatar(DtGame game, CreateGameRequest r) {
        StatPointsDto p = r.statPoints();
        DtCharacter a = new DtCharacter();
        a.setGame(game);
        a.setIsPlayer(true);
        a.setName(r.name().trim());
        a.setSex(r.sex());
        a.setBloodRelatedToAvatar(false);
        // For the avatar this column holds their full details, personality included, so older saves keep working.
        a.setAppearance(r.details().trim());
        a.setStatus("alive");
        a.setIsCompanion(false);
        a.setSceneAlly(false);
        a.setLevel(1);
        a.setXp(0);
        a.setStrStat(RulesHelper.BASE_STAT + p.str());
        a.setDexStat(RulesHelper.BASE_STAT + p.dex());
        a.setVitStat(RulesHelper.BASE_STAT + p.vit());
        a.setIntStat(RulesHelper.BASE_STAT + p.intel());
        a.setAgiStat(RulesHelper.BASE_STAT + p.agi());
        a.setLukStat(RulesHelper.BASE_STAT + p.luk());
        a.setUnspentPoints(0);
        a.setHp(RulesHelper.maxHp(a.getStrStat(), a.getVitStat()));
        a.setMp(RulesHelper.maxMp(a.getIntStat()));
        a.setStamina(RulesHelper.maxStamina(1));
        a.setMoneyCp(0L);
        a.setStartingSkill(r.startingSkillId());
        a.setSoulWeapon(r.startingWeaponId());
        long now = GameStore.nowMinute(game);
        a.setAwakeSinceMinute(now);
        a.setFedUntilMinute(now + RulesHelper.START_FED_HOURS * 60L);
        return store.characters.save(a);
    }

    /** The rift grants 2 random elements at 21-35; some starting skills add more (docs 07, 08, 10). */
    private void grantAffinities(DtGame game, DtCharacter avatar, String skillId) {
        List<String> pool = new ArrayList<>(RulesHelper.ELEMENTS);
        for (int i = 0; i < 2; i++) {
            String element = pool.remove(dice.between(0, pool.size() - 1));
            store.addAffinity(game, avatar, element, dice.between(21, 35));
        }
        if (StartingSkillCatalog.ELEMENTAL_SOVEREIGN.equals(skillId)) {
            for (String element : RulesHelper.ELEMENTS) {
                raiseTo(game, avatar, element, 10);
            }
        }
        if (StartingSkillCatalog.TIME_STOP.equals(skillId)) {
            raiseTo(game, avatar, "time", 30);
        }
    }

    private void raiseTo(DtGame game, DtCharacter avatar, String element, int value) {
        int have = store.affinity(avatar, element);
        if (have < value) store.addAffinity(game, avatar, element, value - have);
    }

    private static boolean hasFullParty(PrologueResult prologue) {
        if (prologue == null || prologue.party() == null) return false;
        return prologue.party().stream().map(NpcSpec::name).filter(n -> n != null && !n.isBlank()).map(n -> n.trim().toLowerCase()).distinct().count() >= PARTY_SIZE;
    }

    private void setUpPrologue(DtGame game, DtCharacter avatar, PrologueResult prologue) {
        LocationSpec spec = prologue.location();
        DtLocation location = registrar.registerLocation(game, spec != null ? spec
                : new LocationSpec("The Rift's Edge", "region", "", 8, 14, "A wild stretch of land under a torn sky.", false));
        avatar.setLocation(location);

        // The party is registered at the start, and all 4 are adult women (doc 09); the romance rule then follows the avatar's sex.
        List<NpcSpec> party = prologue.party() == null ? List.of() : prologue.party();
        List<DtCharacter> witnesses = new ArrayList<>();
        party.stream().limit(4).forEach(member -> {
            NpcSpec adult = new NpcSpec(member.name(), "female", Math.max(18, member.age()), false, member.appearance(), member.likes(),
                    member.dislikes(), member.personality(), member.romanceAttitude(), member.occupation(), RulesHelper.clamp(member.level(), PARTY_LEVEL_MIN, PARTY_LEVEL_MAX),
                    member.rank(), member.attributes(), member.storyFriendship(), member.elements(), "background", member.gear(), member.skills(), false);
            DtCharacter npc = registrar.registerNpc(game, avatar, adult, null);
            if (npc != null) {
                npc.setSceneAlly(true);
                npc.setInScene(true);
                npc.setCardTier(WorldRegistrar.TIER_MAJOR);
                npc.setCardWritten(false);
                witnesses.add(npc);
            }
        });
        // A member the AI didn't write a card for keeps cardWritten false, so her card is written on the next turn.
        List<NpcCard> cards = prologue.cards() == null ? List.of() : prologue.cards();
        for (NpcCard card : cards) {
            witnesses.stream().filter(n -> n.getName().equalsIgnoreCase(String.valueOf(card.name()).trim())).findFirst()
                    .ifPresent(npc -> registrar.applyCard(game, npc, card));
        }
        store.setFlag(game, ActionResolver.RESCUE_FIGHT, "1");
        registrar.recordWitnessed(game, witnesses, "They saw a stranger fall out of a tear of light in the air, with empty hands and strange clothes, "
                + "in the middle of their fight with the High Orcs. None of them knows who this stranger is or what it means.", 0);

        // The High Orc anchor from doc 12.
        MonsterDef highOrc = new MonsterDef(42, 14, 34, 5, 11, 7, Map.of("earth", 20), List.of("fire"), List.of(),
                List.of(new WeakPointDef("neck", "a sharp or heavy weapon"), new WeakPointDef("eyes", "piercing weapon, arrow or spell")),
                "Crude greataxe", 25, 15, "aggressive, fights in groups", true, List.of());
        MonsterKinds.Kind kind = MonsterKinds.match("High Orc").orElseThrow();
        DtMonster monster = registrar.saveMonster(game, "high_orc", "High Orc", 10, "elite", highOrc, kind.levelMin(), kind.levelMax());
        // The opening fight is written exactly: three level 10 High Orcs, none rolled.
        registrar.spawnEnemies(game, monster, 3, null, false);
    }

    // ----- Deleting and saving -----

    @Override
    public void delete(Long gameId) {
        locked(gameId, () -> {
            requireGame(gameId);
            snapshots.deleteGame(gameId);
            return null;
        });
    }

    @Override
    public List<SlotDto> slots(Long gameId) {
        return tx.execute(status -> {
            requireGame(gameId);
            List<SlotDto> out = new ArrayList<>();
            out.add(slotDto("auto", AUTO, gameId));
            for (int slot = 1; slot <= 3; slot++) {
                out.add(slotDto(slot, String.valueOf(slot), gameId));
            }
            return out;
        });
    }

    private SlotDto slotDto(Object label, String key, Long gameId) {
        return store.slots.findByGameIdAndSlotKey(gameId, key)
                .map(s -> new SlotDto(label, false, s.getTurnNumber(), s.getGameDay(), s.getLocationName(),
                        DateTimeHelper.toCurrentTimeZone(s.getMaintainAt() != null ? s.getMaintainAt() : s.getCreatedAt())))
                .orElse(new SlotDto(label, true, null, null, null, null));
    }

    @Override
    public void saveSlot(Long gameId, Integer slot) {
        if (slot == null || slot < 1 || slot > 3) throw badRequest("Manual saves go in slot 1, 2 or 3.");
        locked(gameId, () -> {
            DtGame game = requireGame(gameId);
            if (Boolean.TRUE.equals(game.getIsGameOver())) {
                throw new BusinessException(HttpStatus.CONFLICT, "Your story has ended, so there's nothing to save. Load a save to continue.");
            }
            snapshots.save(game, String.valueOf(slot));
            return null;
        });
    }

    @Override
    public LoadSlotResponse loadSlot(Long gameId, Object slot) {
        String key = slotKey(slot);
        return locked(gameId, () -> {
            requireGame(gameId);
            DtGameSlot saved = store.slots.findByGameIdAndSlotKey(gameId, key)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That save slot is empty."));
            int turnNumber = saved.getTurnNumber();
            snapshots.restore(gameId, saved.getSnapshot());
            return new LoadSlotResponse(turnNumber, state.status(gameId));
        });
    }

    private static String slotKey(Object slot) {
        String value = slot == null ? "" : slot.toString().trim().toLowerCase();
        if (value.equals("auto")) return AUTO;
        if (value.equals("1") || value.equals("2") || value.equals("3")) return value;
        throw badRequest("Choose the autosave, or slot 1, 2 or 3.");
    }

    // ----- Level-up points -----

    @Override
    public RevealResultDto reveal(RevealSectionRequest r) {
        if (r == null) throw badRequest("Please say what to reveal.");
        return locked(r.gameId(), () -> {
            DtGame game = requireGame(r.gameId());
            if (Boolean.TRUE.equals(game.getIsGameOver())) {
                throw new BusinessException(HttpStatus.CONFLICT, "Your story has ended. Load a save to continue.");
            }
            CreatureSheetDto sheet = appraisal.reveal(game, r.kind(), r.targetId(), r.name(), r.section());
            return new RevealResultDto(sheet, state.status(r.gameId()));
        });
    }

    @Override
    public StatusDto spendPoints(Long gameId, StatPointsDto p) {
        if (p == null) throw badRequest("Please choose where to spend your points.");
        for (int value : new int[]{p.str(), p.dex(), p.vit(), p.intel(), p.agi(), p.luk()}) {
            if (value < 0) throw badRequest("Points can't be negative.");
        }
        if (p.total() == 0) throw badRequest("Please spend at least one point.");
        return locked(gameId, () -> {
            DtGame game = requireGame(gameId);
            if (Boolean.TRUE.equals(game.getIsGameOver())) {
                throw new BusinessException(HttpStatus.CONFLICT, "Your story has ended. Load a save to continue.");
            }
            DtCharacter a = game.getAvatar();
            if (p.total() > a.getUnspentPoints()) {
                throw badRequest("You only have " + a.getUnspentPoints() + " point(s) to spend.");
            }
            a.setStrStat(a.getStrStat() + p.str());
            a.setDexStat(a.getDexStat() + p.dex());
            a.setVitStat(a.getVitStat() + p.vit());
            a.setIntStat(a.getIntStat() + p.intel());
            a.setAgiStat(a.getAgiStat() + p.agi());
            a.setLukStat(a.getLukStat() + p.luk());
            a.setUnspentPoints(a.getUnspentPoints() - p.total());
            store.logStat(game, game.getTurnNumber(), a, "unspent_points", -p.total(), "spent level-up points");
            return state.status(gameId);
        });
    }
}
