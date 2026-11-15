package com.cerouno.mythrift.games.xianxia.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.security.SecurityAuth;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.ActRequest;
import com.cerouno.mythrift.games.xianxia.grid.GridDtos.NewRequest;
import com.cerouno.mythrift.games.xianxia.grid.GridService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The grid combat simulator (prototype/grid-combat.md): a practice fight per user, kept in memory. */
@RestController
@RequestMapping("/xianxia/grid")
public class XianxiaGridController {

    private final GridService grid;

    public XianxiaGridController(GridService grid) {
        this.grid = grid;
    }

    private static <T> T bodyOf(RequestDto<T> request) {
        if (request == null || request.getBody() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The request was empty.");
        }
        return request.getBody();
    }

    /** A rule refusing the action is the player's mistake, not a server error. */
    private static ResponseEntity<?> run(Supplier<Object> call) {
        try {
            return ResponseBuilder.success(AppConstants.SUCCESS_MSG, call.get());
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/new")
    public ResponseEntity<?> create(@RequestBody RequestDto<NewRequest> request, HttpServletRequest http) {
        return run(() -> grid.create(SecurityAuth.ExtractUserId(http), bodyOf(request)));
    }

    @GetMapping("/get")
    public ResponseEntity<?> get(HttpServletRequest http) {
        return run(() -> grid.get(SecurityAuth.ExtractUserId(http)));
    }

    @PostMapping("/act")
    public ResponseEntity<?> act(@RequestBody RequestDto<ActRequest> request, HttpServletRequest http) {
        return run(() -> grid.act(SecurityAuth.ExtractUserId(http), bodyOf(request)));
    }

    @GetMapping("/preview")
    public ResponseEntity<?> preview(@RequestParam(required = false) String skill, @RequestParam int x, @RequestParam int y,
                                     HttpServletRequest http) {
        return run(() -> grid.preview(SecurityAuth.ExtractUserId(http), skill, x, y));
    }
}
