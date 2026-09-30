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
        String adminEmail = "admin@ugop.org";

        // Vérification de l'existence avant d'insérer pour éviter la violation de contrainte unique
        if (!userRepository.existsByEmail(adminEmail)) {
            UserEntity admin = UserEntity.builder()
                    .firstName("Admin")
                    .lastName("UGOP")
                    .email(adminEmail)
                    .password(passwordEncoder.encode("Admin1234!"))
                    .role(Role.ADMIN)
                    .enabled(true)
                    .build();

            userRepository.save(admin);
            System.out.println("Compte ADMIN initialisé avec succès : " + adminEmail);
        } else {
            System.out.println("Compte ADMIN déjà présent en base de données.");
        }
    }
}