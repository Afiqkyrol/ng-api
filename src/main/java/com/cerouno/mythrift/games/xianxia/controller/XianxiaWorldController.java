package com.cerouno.mythrift.games.xianxia.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.security.SecurityAuth;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.ActionRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.CreateWorldRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.NarrateRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.StartLifeRequest;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.WorldIdRequest;
import com.cerouno.mythrift.games.xianxia.service.XianxiaWorldService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The xianxia game's worlds, lives and actions (docs/games/xianxia/api.md). Each user sees only their own worlds. */
@RestController
@RequestMapping("/xianxia/worlds")
public class XianxiaWorldController {

    private final XianxiaWorldService worldService;

    public XianxiaWorldController(XianxiaWorldService worldService) {
        this.worldService = worldService;
    }

    private static <T> T bodyOf(RequestDto<T> request) {
        if (request == null || request.getBody() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The request was empty.");
        }
        return request.getBody();
    }

    @GetMapping("/list")
    public ResponseEntity<?> list(HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.list(SecurityAuth.ExtractUserId(http)));
    }

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody RequestDto<CreateWorldRequest> request, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.create(SecurityAuth.ExtractUserId(http), bodyOf(request)));
    }

    @GetMapping("/get")
    public ResponseEntity<?> get(@RequestParam Long worldId, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.get(SecurityAuth.ExtractUserId(http), worldId));
    }

    @PostMapping("/delete")
    public ResponseEntity<?> delete(@RequestBody RequestDto<WorldIdRequest> request, HttpServletRequest http) {
        worldService.delete(SecurityAuth.ExtractUserId(http), bodyOf(request).worldId());
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }

    @PostMapping("/startLife")
    public ResponseEntity<?> startLife(@RequestBody RequestDto<StartLifeRequest> request, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.startLife(SecurityAuth.ExtractUserId(http), bodyOf(request)));
    }

    @PostMapping("/act")
    public ResponseEntity<?> act(@RequestBody RequestDto<ActionRequest> request, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.act(SecurityAuth.ExtractUserId(http), bodyOf(request)));
    }

    @PostMapping("/narrate")
    public ResponseEntity<?> narrate(@RequestBody RequestDto<NarrateRequest> request, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.narrate(SecurityAuth.ExtractUserId(http), bodyOf(request)));
    }

    @GetMapping("/usage")
    public ResponseEntity<?> usage(@RequestParam Long worldId, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.usage(SecurityAuth.ExtractUserId(http), worldId));
    }

    @GetMapping("/people")
    public ResponseEntity<?> people(@RequestParam Long worldId, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.people(SecurityAuth.ExtractUserId(http), worldId));
    }

    @GetMapping("/art")
    public ResponseEntity<?> art(@RequestParam Long worldId, @RequestParam String id, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.art(SecurityAuth.ExtractUserId(http), worldId, id));
    }

    @GetMapping("/map")
    public ResponseEntity<?> map(@RequestParam(required = false) Long worldId, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.map(SecurityAuth.ExtractUserId(http), worldId));
    }

    @GetMapping("/scenes")
    public ResponseEntity<?> scenes(@RequestParam Long worldId, @RequestParam(defaultValue = "0") int page, HttpServletRequest http) {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, worldService.scenes(SecurityAuth.ExtractUserId(http), worldId, page));
    }
}
