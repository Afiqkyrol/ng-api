package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.AskRequest;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.AskResponse;

/**
 * The story helper: answers the player's questions about their game. Read-only, and it spends no turn.
 */
public interface ChatService {

    AskResponse ask(AskRequest request);
}
