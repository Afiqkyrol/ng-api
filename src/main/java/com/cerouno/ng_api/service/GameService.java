package com.cerouno.ng_api.service;

import com.cerouno.ng_api.dto.custom.GameDtos.*;

import java.util.List;

public interface GameService {

    List<GameSummaryDto> list();

    CreateGameResponse create(CreateGameRequest request);

    void delete(Long gameId);

    List<SlotDto> slots(Long gameId);

    void saveSlot(Long gameId, Integer slot);

    LoadSlotResponse loadSlot(Long gameId, Object slot);

    StatusDto spendPoints(Long gameId, StatPointsDto points);

    RevealResultDto reveal(RevealSectionRequest request);
}
