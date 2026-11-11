package com.cerouno.ng_api.controller;

import com.cerouno.ng_api.constant.AppConstants;
import com.cerouno.ng_api.dto.custom.GameDtos.SubmitTurnRequest;
import com.cerouno.ng_api.dto.custom.RequestDto;
import com.cerouno.ng_api.service.TurnService;
import com.cerouno.ng_api.utility.ResponseBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/turns")
public class TurnController {

    private final TurnService turnService;

    public TurnController(TurnService turnService) {
        this.turnService = turnService;
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submit(@RequestBody RequestDto<SubmitTurnRequest> request) {
        SubmitTurnRequest body = GameController.bodyOf(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, turnService.submit(body.gameId(), body.input(), body.expectedTurnNumber()));
    }

    @GetMapping("/history")
    public ResponseEntity<?> history(@RequestParam Long gameId, @RequestParam(required = false) Integer beforeTurn,
                                     @RequestParam(required = false) Integer limit) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, turnService.history(gameId, beforeTurn, limit));
    }

    @GetMapping("/calculation")
    public ResponseEntity<?> calculation(@RequestParam Long gameId, @RequestParam Integer turnNumber) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, turnService.calculation(gameId, turnNumber));
    }
}
