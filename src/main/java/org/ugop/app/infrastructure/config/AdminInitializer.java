package org.ugop.app.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.ugop.app.infrastructure.persistence.Role;
import org.ugop.app.infrastructure.persistence.UserEntity;
import org.ugop.app.infrastructure.persistence.UserRepository;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.findAll().stream().noneMatch(u -> u.getRole() == Role.ADMIN)) {
            UserEntity admin = UserEntity.builder()
                    .email("admin@ugop.org")
                    .password(passwordEncoder.encode("AdminUgop2026!"))
                    .firstName("System")
                    .lastName("Admin")
                    .role(Role.ADMIN)
                    .enabled(true)
                    .lastPasswordResetDate(Instant.now())
                    .build();
            userRepository.save(admin);
            System.out.println("Compte Administrateur initialisé : admin@ugop.org");
        }
    }
}