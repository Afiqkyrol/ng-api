package com.cerouno.mythrift.core.service.implementation;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.dto.custom.ChangePasswordDto;
import com.cerouno.mythrift.core.dto.custom.LoginDto;
import com.cerouno.mythrift.core.dto.custom.RequestDto;
import com.cerouno.mythrift.core.dto.custom.ResetPasswordDto;
import com.cerouno.mythrift.core.entity.DtUser;
import com.cerouno.mythrift.core.exception.AuthorizationDeniedException;
import com.cerouno.mythrift.core.repository.DtUserRepository;
import com.cerouno.mythrift.core.repository.LtGeneralStatusRepository;
import com.cerouno.mythrift.core.repository.LtRoleRepository;
import com.cerouno.mythrift.core.security.JwtSecurity;
import com.cerouno.mythrift.core.service.AuthService;
import com.cerouno.mythrift.core.service.EmailService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {

    private final DtUserRepository dtUserRepository;
    private final LtRoleRepository ltRoleRepository;
    private final LtGeneralStatusRepository ltGeneralStatusRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int PASSWORD_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    public AuthServiceImpl(DtUserRepository dtUserRepository, LtRoleRepository ltRoleRepository, LtGeneralStatusRepository ltGeneralStatusRepository, BCryptPasswordEncoder passwordEncoder, EmailService emailService) {
        this.dtUserRepository = dtUserRepository;
        this.ltRoleRepository = ltRoleRepository;
        this.ltGeneralStatusRepository = ltGeneralStatusRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    public String login(RequestDto<LoginDto> request) {
        DtUser dtUser = dtUserRepository.findByEmail(request.getBody().getEmail())
                .orElseThrow(() -> new AuthorizationDeniedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getBody().getPassword(), dtUser.getPassword())) {
            throw new AuthorizationDeniedException("Invalid email or password");
        }

        return JwtSecurity.generateToken(dtUser.getId(), dtUser.getRole().getId());
    }

    public String register(RequestDto<DtUser> request) {

        DtUser body = request.getBody();

        if (dtUserRepository.existsByEmail(body.getEmail())) {
            throw new RuntimeException("Email is already in use.");
        }

        // Copy only what a caller may choose: saving the body directly would let them set id, role or status
        DtUser dtUser = new DtUser();
        dtUser.setEmail(body.getEmail());
        dtUser.setUsername(body.getUsername());
        dtUser.setPassword(passwordEncoder.encode(body.getPassword()));
        dtUser.setRole(ltRoleRepository.getReferenceById(AppConstants.ROLE_USER));
        dtUser.setStatus(ltGeneralStatusRepository.getReferenceById(AppConstants.GSTS_ACTIVE));

        return JwtSecurity.generateToken(dtUserRepository.save(dtUser).getId(), AppConstants.ROLE_USER);
    }

    public void resetPassword(RequestDto<ResetPasswordDto> request) {
        String email = request.getBody().getEmail();
        Optional<DtUser> optionalUser = dtUserRepository.findByEmail(email);

        if (optionalUser.isPresent()) {
            DtUser dtUser = optionalUser.get();

            // Generate a random new password
            StringBuilder newPassword = new StringBuilder(PASSWORD_LENGTH);
            for (int i = 0; i < PASSWORD_LENGTH; i++) {
                newPassword.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
            }

            String plainTextPassword = newPassword.toString();

            dtUser.setPassword(passwordEncoder.encode(plainTextPassword));
            dtUserRepository.save(dtUser);

            // Send password reset email asynchronously
            emailService.sendPasswordResetEmail(email, plainTextPassword);
        }
        // If not present, we do nothing silently to prevent email enumeration
    }

    @Override
    public void changePassword(Long userId, RequestDto<ChangePasswordDto> request) {
        DtUser dtUser = dtUserRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.getBody().getCurrentPassword(), dtUser.getPassword())) {
            throw new AuthorizationDeniedException("Invalid current password");
        }

        dtUser.setPassword(passwordEncoder.encode(request.getBody().getNewPassword()));
        dtUserRepository.save(dtUser);
    }
}
