package com.cerouno.mythrift.games.ng.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.CreateGameRequest;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.GameIdRequest;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.LoadSlotRequest;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.SaveSlotRequest;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.GameService;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    static <T> T bodyOf(RequestDto<T> request) {
        if (request == null || request.getBody() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The request was empty.");
        }
        return request.getBody();
    }

    @GetMapping("/list")
    public ResponseEntity<?> list() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, gameService.list());
    }

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody RequestDto<CreateGameRequest> request) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, gameService.create(bodyOf(request)));
    }

    @PostMapping("/delete")
    public ResponseEntity<?> delete(@RequestBody RequestDto<GameIdRequest> request) {
        gameService.delete(bodyOf(request).gameId());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }

    @GetMapping("/slots")
    public ResponseEntity<?> slots(@RequestParam Long gameId) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, gameService.slots(gameId));
    }

    @PostMapping("/saveSlot")
    public ResponseEntity<?> saveSlot(@RequestBody RequestDto<SaveSlotRequest> request) {
        SaveSlotRequest body = bodyOf(request);
        gameService.saveSlot(body.gameId(), body.slot());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }

    @PostMapping("/loadSlot")
    public ResponseEntity<?> loadSlot(@RequestBody RequestDto<LoadSlotRequest> request) {
        LoadSlotRequest body = bodyOf(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, gameService.loadSlot(body.gameId(), body.slot()));
    }
}
