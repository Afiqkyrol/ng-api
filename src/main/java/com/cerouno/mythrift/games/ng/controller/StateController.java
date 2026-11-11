package com.cerouno.mythrift.games.ng.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.RevealSectionRequest;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.SpendPointsRequest;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.games.ng.service.GameService;
import com.cerouno.mythrift.games.ng.service.StateService;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/state")
public class StateController {

    private final StateService stateService;
    private final GameService gameService;

    public StateController(StateService stateService, GameService gameService) {
        this.stateService = stateService;
        this.gameService = gameService;
    }

    @GetMapping("/status")
    public ResponseEntity<?> status(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.status(gameId));
    }

    /** Opening someone's sheet is free. Only what has been revealed comes back. */
    @GetMapping("/sheet")
    public ResponseEntity<?> sheet(@RequestParam Long gameId, @RequestParam(required = false) String kind,
                                   @RequestParam(required = false) Long targetId, @RequestParam(required = false) String name) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.sheet(gameId, kind, targetId, name));
    }

    @PostMapping("/reveal")
    public ResponseEntity<?> reveal(@RequestBody RequestDto<RevealSectionRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, gameService.reveal(GameController.bodyOf(request)));
    }

    @GetMapping("/inventory")
    public ResponseEntity<?> inventory(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.inventory(gameId));
    }

    @GetMapping("/powers")
    public ResponseEntity<?> powers(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.powers(gameId));
    }

    @GetMapping("/relationships")
    public ResponseEntity<?> relationships(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.relationships(gameId));
    }

    @GetMapping("/quests")
    public ResponseEntity<?> quests(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.quests(gameId));
    }

    @GetMapping("/map")
    public ResponseEntity<?> map(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.map(gameId));
    }

    @GetMapping("/factions")
    public ResponseEntity<?> factions(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.factions(gameId));
    }

    @GetMapping("/titles")
    public ResponseEntity<?> titles(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.titles(gameId));
    }

    @GetMapping("/ledger")
    public ResponseEntity<?> ledger(@RequestParam Long gameId, @RequestParam(required = false) String stat,
                                    @RequestParam(required = false) Integer beforeTurn, @RequestParam(required = false) Integer limit) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.ledger(gameId, stat, beforeTurn, limit));
    }

    @GetMapping("/aiUsage")
    public ResponseEntity<?> aiUsage(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, stateService.aiUsage(gameId));
    }

    @PostMapping("/spendPoints")
    public ResponseEntity<?> spendPoints(@RequestBody RequestDto<SpendPointsRequest> request) {
        SpendPointsRequest body = GameController.bodyOf(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, gameService.spendPoints(body.gameId(), body.points()));
    }
}
