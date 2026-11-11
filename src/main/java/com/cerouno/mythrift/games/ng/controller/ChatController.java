package com.cerouno.mythrift.games.ng.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.AskRequest;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.games.ng.service.ChatService;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/ask")
    public ResponseEntity<?> ask(@RequestBody RequestDto<AskRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, chatService.ask(GameController.bodyOf(request)));
    }
}
