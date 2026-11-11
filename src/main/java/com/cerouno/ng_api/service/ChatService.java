package com.cerouno.ng_api.service;

import com.cerouno.ng_api.dto.custom.GameDtos.AskRequest;
import com.cerouno.ng_api.dto.custom.GameDtos.AskResponse;

/**
 * The story helper: answers the player's questions about their game. Read-only, and it spends no turn.
 */
public interface ChatService {

    AskResponse ask(AskRequest request);
}
