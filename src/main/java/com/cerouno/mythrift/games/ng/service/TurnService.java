package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.CalculationDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.TurnHistoryDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.TurnResultDto;

import java.util.List;

public interface TurnService {

    TurnResultDto submit(Long gameId, String input, Integer expectedTurnNumber);

    List<TurnHistoryDto> history(Long gameId, Integer beforeTurn, Integer limit);

    CalculationDto calculation(Long gameId, Integer turnNumber);
}
