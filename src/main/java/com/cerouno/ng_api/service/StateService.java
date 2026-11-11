package com.cerouno.ng_api.service;

import com.cerouno.ng_api.dto.custom.GameDtos.*;

import java.util.List;

/**
 * Read-only state panels. Hidden data (story threads, what NPCs know, raw engine results) is never exposed here.
 */
public interface StateService {

    StatusDto status(Long gameId);

    CreatureSheetDto sheet(Long gameId, String kind, Long targetId, String name);

    List<InventoryEntryDto> inventory(Long gameId);

    List<PowerEntryDto> powers(Long gameId);

    List<RelationshipEntryDto> relationships(Long gameId);

    List<QuestEntryDto> quests(Long gameId);

    List<TitleEntryDto> titles(Long gameId);

    MapDto map(Long gameId);

    List<FactionEntryDto> factions(Long gameId);

    List<LedgerEntryDto> ledger(Long gameId, String stat, Integer beforeTurn, Integer limit);

    AiUsageDto aiUsage(Long gameId);
}
