package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.*;
import com.cerouno.mythrift.games.ng.engine.ActionResolver;
import com.cerouno.mythrift.games.ng.engine.Appraisal;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;
import com.cerouno.mythrift.games.ng.engine.SoulWeaponCatalog;
import com.cerouno.mythrift.games.ng.engine.StatChangeHelper;
import org.springframework.data.domain.PageRequest;
import com.cerouno.mythrift.games.ng.engine.GameStore;
import com.cerouno.mythrift.games.ng.engine.RulesHelper;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.engine.StartingSkillCatalog;
import com.cerouno.mythrift.games.ng.engine.WorldRegistrar;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.StateService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cerouno.mythrift.games.ng.repository.DtAiUsageRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StateServiceImpl implements StateService {

    private static final int RELATIONSHIP_NUMBERS_APPRAISAL_LEVEL = 5;
    private static final int DEFAULT_LEDGER_SIZE = 50;
    private static final int MAX_LEDGER_SIZE = 200;
    private static final int RECENT_USAGE_TURNS = 20;

    private final GameStore store;
    private final ActionResolver resolver;
    private final DtAiUsageRepository aiUsage;
    private final Appraisal appraisal;

    public StateServiceImpl(GameStore store, ActionResolver resolver, DtAiUsageRepository aiUsage, Appraisal appraisal) {
        this.appraisal = appraisal;
        this.store = store;
        this.resolver = resolver;
        this.aiUsage = aiUsage;
    }

    private DtGame game(Long gameId) {
        if (gameId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Please say which game you mean.");
        }
        return store.games.findById(gameId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That game doesn't exist."));
    }

    @Override
    public StatusDto status(Long gameId) {
        DtGame game = game(gameId);
        DtCharacter a = game.getAvatar();
        Attrs attrs = store.effectiveAttrs(a);
        List<AffinityDto> affinities = store.affinities.findByCharacterId(a.getId()).stream()
                .map(x -> new AffinityDto(x.getElement(), x.getAffinity())).toList();
        List<StatusEffectDto> statuses = store.activeStatuses.findByCharacterId(a.getId()).stream()
                .map(s -> new StatusEffectDto(s.getStatusEffect().getCode(), s.getStatusEffect().getName(), s.getTurnsLeft(), s.getStacks())).toList();
        DtLocation here = a.getLocation();
        return new StatusDto(a.getName(), a.getSex(), a.getAppearance(), a.getLevel(), a.getXp(), RulesHelper.xpToNext(a.getLevel()),
                a.getHp(), store.maxHp(a), a.getMp(), store.maxMp(a), a.getStamina(), store.maxStamina(a), a.getMoneyCp(),
                new StatusAttributesDto(attrs.str(), attrs.dex(), attrs.vit(), attrs.intel(), attrs.agi(), attrs.luk()),
                a.getUnspentPoints(), affinities, statuses, game.getGameDay(), game.getGameMinute(),
                here == null ? null : here.getId(), here == null ? null : here.getName(), game.getFame(), game.getGuildRank(),
                SoulWeaponCatalog.describe(a.getSoulWeapon(), a.getLevel()), resolver.combatStats(a), unclaimedCorpsesHere(a), bookings(game), needs(a));
    }

    private NeedsDto needs(DtCharacter avatar) {
        RulesHelper.Needs n = store.needsOf(avatar);
        List<String> effects = new ArrayList<>();
        if (n.staminaMultiplier() < 1.0) effects.add("Max Stamina −" + Math.round((1 - n.staminaMultiplier()) * 100) + "%");
        if (n.accuracyPenalty() > 0) effects.add("Accuracy −" + Math.round(n.accuracyPenalty()) + "%");
        if (n.restMultiplier() < 1.0) effects.add("Rest recovers " + Math.round((1 - n.restMultiplier()) * 100) + "% less");
        if (n.starving()) effects.add("Losing 5% of Max HP each day");
        if (n.collapsing()) effects.add("About to collapse");
        return new NeedsDto(n.hunger(), n.hoursUntilHungry(), n.hoursHungry(), n.tiredness(), n.hoursAwake(), effects);
    }

    private List<BookingDto> bookings(DtGame game) {
        return store.relevantBookings(game).stream().map(b -> {
            boolean active = GameStore.isActive(b, game);
            return new BookingDto(b.getId(), b.getLabel(), b.getLocation() == null ? null : b.getLocation().getId(),
                    b.getLocation() == null ? null : b.getLocation().getName(), b.getStartDay(), b.getEndDay(),
                    active ? b.getEndDay() - game.getGameDay() : 0, active);
        }).toList();
    }

    private List<UnclaimedCorpseDto> unclaimedCorpsesHere(DtCharacter avatar) {
        Map<Long, List<DtEncounterEnemy>> byKind = resolver.unclaimedCorpsesHere(avatar).stream()
                .collect(Collectors.groupingBy(e -> e.getMonster().getId(), LinkedHashMap::new, Collectors.toList()));
        return byKind.values().stream().map(corpses -> {
            DtMonster monster = corpses.getFirst().getMonster();
            return new UnclaimedCorpseDto(monster.getName() + " Corpse", corpses.size(),
                    RulesHelper.monsterMaterialValueCp(monster.getRankCode(), monster.getLevel()));
        }).toList();
    }

    @Override
    public CreatureSheetDto sheet(Long gameId, String kind, Long targetId, String name) {
        return appraisal.sheet(game(gameId), kind, targetId, name);
    }

    @Override
    public List<InventoryEntryDto> inventory(Long gameId) {
        DtCharacter a = game(gameId).getAvatar();
        return store.inventory.findByCharacterId(a.getId()).stream().map(e -> {
            DtItem item = e.getItem();
            GameDefs.ItemDef def = store.itemDef(item);
            return new InventoryEntryDto(item.getId(), item.getName(), item.getType(), item.getRarity(), e.getQuantity(), e.getSlot(),
                    e.getDurability(), def.maxDurability() > 0 ? def.maxDurability() : null, def.description(), def.weaponBase(), def.weaponStyle(),
                    def.twoHanded(), def.armorBase(), def.statBonuses(), def.hpRestore(), def.mpRestore(), def.fullRestore(), ActionResolver.saleValueCp(item),
                    e.getStoredAt() == null ? null : e.getStoredAt().getId(), e.getStoredAt() == null ? null : e.getStoredAt().getName(), def.wardBase());
        }).toList();
    }

    @Override
    public List<PowerEntryDto> powers(Long gameId) {
        DtCharacter a = game(gameId).getAvatar();
        return store.characterPowers.findByCharacterId(a.getId()).stream().map(row -> {
            DtPower power = row.getPower();
            int level = StartingSkillCatalog.APPRAISAL_EYE.equals(power.getCode()) ? store.appraisalLevel(a) : store.skillLevel(a);
            PowerDef def = GameDefs.read(power.getDefinition(), PowerDef.class);
            int mp = resolver.currentMpCost(a, power, def);
            Integer dailyLimit = dailyLimit(power.getCode(), level);
            return new PowerEntryDto(power.getId(), power.getName(), power.getType(), GameStore.elementsOf(power.getElements()),
                    def.startingSkill() ? level : null, new PowerCostDto(mp, def.staminaCost(), def.moneyCost()), row.getCooldownLeft(),
                    dailyLimit == null ? null : Math.max(0, dailyLimit - row.getUsesToday()), def.description(),
                    def.startingSkill() ? nextSkillUnlock(level) : null,
                    def.startingSkill() ? StartingSkillCatalog.levelsAt(power.getCode(), level) : null);
        }).toList();
    }

    private static Integer nextSkillUnlock(int level) {
        return level >= RulesHelper.POWER_UNLOCK_LEVELS.length ? null : RulesHelper.POWER_UNLOCK_LEVELS[level];
    }

    private static Integer dailyLimit(String code, int level) {
        return switch (code) {
            case StartingSkillCatalog.FATE_REWRITE -> StartingSkillCatalog.fateRerolls(level);
            case StartingSkillCatalog.UNDYING -> StartingSkillCatalog.undyingUses(level);
            default -> null;
        };
    }

    /** Tiers are always visible. The numbers stay hidden until Appraisal Eye reaches level 5. */
    @Override
    public List<RelationshipEntryDto> relationships(Long gameId) {
        DtGame game = game(gameId);
        DtCharacter a = game.getAvatar();
        boolean showNumbers = store.appraisalLevel(a) >= RELATIONSHIP_NUMBERS_APPRAISAL_LEVEL;
        return store.relationships.findByGameId(game.getId()).stream().map(rel -> {
            DtCharacter npc = rel.getNpc();
            return new RelationshipEntryDto(npc.getId(), npc.getName(), RulesHelper.friendshipTier(rel.getFriendship()),
                    rel.getAffection() == null ? null : RulesHelper.affectionTier(rel.getAffection()),
                    showNumbers ? rel.getFriendship() : null, showNumbers ? rel.getAffection() : null,
                    rel.getRomanceStatus(), Boolean.TRUE.equals(npc.getIsCompanion()), Boolean.TRUE.equals(npc.getIsTraveling()), npc.getStatus());
        }).toList();
    }

    @Override
    public List<TitleEntryDto> titles(Long gameId) {
        return store.titles.findByGameIdOrderByIdAsc(game(gameId).getId()).stream()
                .map(t -> new TitleEntryDto(t.getId(), t.getName(), t.getSaidBy(), t.getPlaceName(), t.getGameDay(), t.getTurnNumber())).toList();
    }

    @Override
    public List<QuestEntryDto> quests(Long gameId) {
        // A job the avatar never took and that came down isn't theirs to list.
        return store.quests.findByGameId(game(gameId).getId()).stream().filter(q -> !WorldRegistrar.QUEST_WITHDRAWN.equals(q.getStatus())).map(q -> new QuestEntryDto(q.getId(), q.getTitle(),
                q.getGiver() == null ? null : q.getGiver().getName(), q.getLocation() == null ? null : q.getLocation().getName(),
                q.getRankCode(), q.getObjective(), q.getReward(), q.getDeadlineDay(), q.getStatus())).toList();
    }

    @Override
    public MapDto map(Long gameId) {
        DtGame game = game(gameId);
        DtLocation here = game.getAvatar().getLocation();
        List<LocationEntryDto> locations = store.locations.findByGameId(game.getId()).stream().map(l -> new LocationEntryDto(l.getId(), l.getName(), l.getType(),
                l.getParent() == null ? null : l.getParent().getId(), l.getLevelMin(), l.getLevelMax(), l.getDescription(), Boolean.TRUE.equals(l.getHasTeleport()))).toList();
        return new MapDto(here == null ? null : here.getId(), locations);
    }

    @Override
    public List<LedgerEntryDto> ledger(Long gameId, String stat, Integer beforeTurn, Integer limit) {
        int size = limit == null ? DEFAULT_LEDGER_SIZE : Math.max(1, Math.min(MAX_LEDGER_SIZE, limit));
        String wanted = stat == null || stat.isBlank() ? null : stat.trim();
        return store.statLogs.findLedger(game(gameId).getId(), wanted, beforeTurn, PageRequest.of(0, size)).stream()
                .map(StatChangeHelper::ledgerEntry).toList();
    }

    @Override
    public AiUsageDto aiUsage(Long gameId) {
        List<DtAiUsage> rows = aiUsage.findByGameIdOrderByIdAsc(game(gameId).getId());

        Map<String, List<DtAiUsage>> byRole = rows.stream().collect(Collectors.groupingBy(DtAiUsage::getRole, LinkedHashMap::new, Collectors.toList()));
        List<AiUsageRoleDto> roles = byRole.entrySet().stream()
                .map(e -> new AiUsageRoleDto(e.getKey(), e.getValue().size(), inputOf(e.getValue()), outputOf(e.getValue()), costOf(e.getValue())))
                .sorted(Comparator.comparingDouble(AiUsageRoleDto::costUsd).reversed()).toList();

        // Turn 0 is the opening, and helper questions have no turn.
        Map<Integer, List<DtAiUsage>> byTurn = rows.stream().filter(r -> r.getTurnNumber() != null && r.getTurnNumber() > 0)
                .collect(Collectors.groupingBy(DtAiUsage::getTurnNumber, TreeMap::new, Collectors.toList()));
        List<AiUsageTurnDto> turns = byTurn.entrySet().stream()
                .map(e -> new AiUsageTurnDto(e.getKey(), e.getValue().size(), inputOf(e.getValue()), outputOf(e.getValue()), costOf(e.getValue()))).toList();
        double average = turns.isEmpty() ? 0 : turns.stream().mapToDouble(AiUsageTurnDto::costUsd).average().orElse(0);
        List<AiUsageTurnDto> recent = new ArrayList<>(turns.subList(Math.max(0, turns.size() - RECENT_USAGE_TURNS), turns.size()));
        Collections.reverse(recent);

        return new AiUsageDto(costOf(rows), rows.size(), inputOf(rows), outputOf(rows), average, roles, recent);
    }

    private static long inputOf(List<DtAiUsage> rows) {
        return rows.stream().mapToLong(r -> r.getInputTokens() + r.getCacheReadTokens() + r.getCacheWriteTokens()).sum();
    }

    private static long outputOf(List<DtAiUsage> rows) {
        return rows.stream().mapToLong(DtAiUsage::getOutputTokens).sum();
    }

    private static double costOf(List<DtAiUsage> rows) {
        return rows.stream().mapToLong(DtAiUsage::getCostMicroUsd).sum() / 1_000_000.0;
    }

    @Override
    public List<FactionEntryDto> factions(Long gameId) {
        return store.factions.findByGameId(game(gameId).getId()).stream().map(f -> new FactionEntryDto(f.getId(), f.getName(), f.getType(), f.getDescription(),
                f.getReputation(), RulesHelper.reputationTier(f.getReputation()))).toList();
    }
}
