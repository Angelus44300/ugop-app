package org.ugop.app.infrastructure.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.ugop.app.infrastructure.persistence.Role;
import org.ugop.app.infrastructure.persistence.UserEntity;
import org.ugop.app.infrastructure.persistence.UserRepository;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.initial-email:}")
    private String adminEmail;

    @Value("${app.admin.initial-password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            log.info("Initial admin account creation skipped: email or password is not configured.");
            return;
        }

        if (userRepository.existsByEmail(adminEmail)) {
            log.info("Initial admin account already exists; no account was created.");
            return;
        }

        UserEntity admin = UserEntity.builder()
                .email(adminEmail)
                .password(passwordEncoder.encode(adminPassword))
                .firstName("Admin")
                .lastName("UGOP")
                .phone("0600000000")
                .role(Role.ADMIN)
                .enabled(true)
                .lastPasswordResetDate(Instant.now())
                .build();

        userRepository.save(admin);
        log.info("Initial admin account created for {}.", adminEmail);
    }
}
