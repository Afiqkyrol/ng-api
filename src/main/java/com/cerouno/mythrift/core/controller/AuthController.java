package com.cerouno.mythrift.core.controller;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.dto.custom.ChangePasswordDto;
import com.cerouno.mythrift.core.dto.custom.LoginDto;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.core.dto.custom.ResetPasswordDto;
import com.cerouno.mythrift.core.entity.DtUser;
import com.cerouno.mythrift.core.exception.AuthorizationDeniedException;
import com.cerouno.mythrift.core.security.SecurityAuth;
import com.cerouno.mythrift.core.service.AuthService;
import com.cerouno.mythrift.core.utility.ResponseBuilder;
import jakarta.servlet.http.HttpServletRequest;
import com.cerouno.mythrift.core.exception.BusinessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    /** The app is for one person: sign-up and emailed password resets stay off unless this is turned on. */
    private final boolean openRegistration;

    @Autowired
    public AuthController(AuthService authService, @Value("${app.auth.open-registration:false}") boolean openRegistration) {
        this.authService = authService;
        this.openRegistration = openRegistration;
    }

    private void requireOpenRegistration() {
        if (!openRegistration) throw new BusinessException(HttpStatus.FORBIDDEN, "Sign-up and password reset are turned off.");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody RequestDto<LoginDto> request) {
        String token = authService.login(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, token);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RequestDto<DtUser> request) {
        requireOpenRegistration();
        String token = authService.register(request);
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, token);
    }

    @PostMapping("/resetPassword")
    public ResponseEntity<?> resetPassword(@RequestBody RequestDto<ResetPasswordDto> request) {
        requireOpenRegistration();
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
