package com.cerouno.crm_api.controller;

import com.cerouno.crm_api.constant.AppConstants;
import com.cerouno.crm_api.dto.custom.ChangePasswordDto;
import com.cerouno.crm_api.dto.custom.LoginDto;
import com.cerouno.crm_api.dto.custom.RequestDto;
import com.cerouno.crm_api.dto.custom.ResetPasswordDto;
import com.cerouno.crm_api.entity.DtUser;
import com.cerouno.crm_api.exception.AuthorizationDeniedException;
import com.cerouno.crm_api.security.SecurityAuth;
import com.cerouno.crm_api.service.AuthService;
import com.cerouno.crm_api.utility.ResponseBuilder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    @Autowired
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody RequestDto<LoginDto> request) {
        String token = authService.login(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, token);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RequestDto<DtUser> request) {
        String token = authService.register(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, token);
    }

    @PostMapping("/resetPassword")
    public ResponseEntity<?> resetPassword(@RequestBody RequestDto<ResetPasswordDto> request) {
        authService.resetPassword(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }

    @PostMapping("/changePassword")
    public ResponseEntity<?> changePassword(HttpServletRequest httpRequest, @RequestBody RequestDto<ChangePasswordDto> request) {
        if (!SecurityAuth.AuthorizeToken(httpRequest)) {
            throw new AuthorizationDeniedException(AppConstants.INVALID_TOKEN_MSG);
        }
        Long userId = SecurityAuth.ExtractUserId(httpRequest);
        authService.changePassword(userId, request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, null);
    }
}
