package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.*;
import org.ugop.app.infrastructure.persistence.Role;
import org.ugop.app.infrastructure.persistence.UserEntity;
import org.ugop.app.infrastructure.persistence.UserRepository;
import org.ugop.app.infrastructure.security.JwtService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // 1. Inscription autonome des parents/utilisateurs externes
    @Transactional
    public AuthResponse registerExternal(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Un compte existe déjà avec cet email.");
        }

        UserEntity user = UserEntity.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role(Role.EXTERNAL_USER)
                .enabled(true)
                .build();

        userRepository.save(user);
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole().name());
    }

    // 2. Connexion avec vérification de statut & règle du mois de septembre
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Identifiants incorrects."));

        if (!user.isEnabled()) {
            throw new IllegalArgumentException("Ce compte a été désactivé par un administrateur.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Identifiants incorrects.");
        }

        // Règle métier : Vérification du changement de mot de passe en septembre
        if (isPasswordChangeRequiredInSeptember(user.getLastPasswordResetDate())) {
            throw new IllegalArgumentException("Votre mot de passe a expiré (renouvellement annuel obligatoire en septembre). Veuillez réinitialiser votre mot de passe.");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole().name());
    }

    // 3. Création d'un collaborateur par un ADMIN
    @Transactional
    public void createCollaborator(CreateCollaboratorRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Un compte existe déjà avec cet email.");
        }

        // Mot de passe temporaire par défaut à changer à la 1ère connexion
        UserEntity collaborator = UserEntity.builder()
                .email(request.email())
                .password(passwordEncoder.encode("Ugop2026!Temp"))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role(Role.COLLABORATOR)
                .enabled(true)
                .build();

        userRepository.save(collaborator);
    }

    // 4. Réinitialisation du mot de passe
    @Transactional
    public void resetPassword(String userEmail, ResetPasswordRequest request) {
        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouvé."));

        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Ancien mot de passe incorrect.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setLastPasswordResetDate(Instant.now());
        userRepository.save(user);
    }

    // 5. Activation / Désactivation de compte (ADMIN)
    @Transactional
    public void toggleUserStatus(Long userId, boolean enabled) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouvé."));
        user.setEnabled(enabled);
        userRepository.save(user);
    }

    private boolean isPasswordChangeRequiredInSeptember(Instant lastReset) {
        LocalDate now = LocalDate.now();
        LocalDate lastResetDate = lastReset.atZone(ZoneId.systemDefault()).toLocalDate();

        // Si nous sommes en septembre (mois 9) et que le dernier changement est antérieur à septembre de cette année
        return now.getMonthValue() == 9 && lastResetDate.isBefore(LocalDate.of(now.getYear(), 9, 1));
    }
}