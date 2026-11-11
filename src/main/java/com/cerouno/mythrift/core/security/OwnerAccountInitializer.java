package com.cerouno.mythrift.core.security;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.entity.DtUser;
import com.cerouno.mythrift.core.repository.DtUserRepository;
import com.cerouno.mythrift.core.repository.LtGeneralStatusRepository;
import com.cerouno.mythrift.core.repository.LtRoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * The app has one account, the owner's, since registration is closed. On start-up it is created from app.owner.email and
 * app.owner.password (APP_OWNER_EMAIL and APP_OWNER_PASSWORD on the server) if it doesn't exist yet. An existing account is
 * never changed, so the password is only read the first time.
 */
@Component
public class OwnerAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OwnerAccountInitializer.class);

    private final DtUserRepository users;
    private final LtRoleRepository roles;
    private final LtGeneralStatusRepository statuses;
    private final BCryptPasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public OwnerAccountInitializer(DtUserRepository users, LtRoleRepository roles, LtGeneralStatusRepository statuses,
                                   BCryptPasswordEncoder passwordEncoder,
                                   @Value("${app.owner.email:}") String email, @Value("${app.owner.password:}") String password) {
        this.users = users;
        this.roles = roles;
        this.statuses = statuses;
        this.passwordEncoder = passwordEncoder;
        this.email = email == null ? "" : email.trim();
        this.password = password == null ? "" : password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || password.isEmpty()) {
            if (users.count() == 0) log.warn("No account exists. Set app.owner.email and app.owner.password to create the owner's.");
            return;
        }
        if (users.existsByEmail(email)) return;
        if (password.length() < 12) {
            log.error("The owner account was not created: app.owner.password must be at least 12 characters.");
            return;
        }
        DtUser owner = new DtUser();
        owner.setEmail(email);
        owner.setUsername(email.contains("@") ? email.substring(0, email.indexOf('@')) : email);
        owner.setPassword(passwordEncoder.encode(password));
        owner.setRole(roles.getReferenceById(AppConstants.ROLE_ADMIN));
        owner.setStatus(statuses.getReferenceById(AppConstants.GSTS_ACTIVE));
        users.save(owner);
        log.info("Owner account created for {}", email);
    }
}
