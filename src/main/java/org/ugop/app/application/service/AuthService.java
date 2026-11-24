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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // 1. Inscription autonome des parents/utilisateurs externes (Génération du token & simulation envoi d'email)
    @Transactional
    public void registerExternal(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Un compte existe déjà avec cet email.");
        }

        String token = UUID.randomUUID().toString();

        UserEntity user = UserEntity.builder()
                .email(request.email())
                .password(passwordEncoder.encode(UUID.randomUUID().toString())) // Mot de passe temporaire inutilisable
                .firstName(request.firstName())
                .lastName(request.lastName())
                .phone(request.phone())
                .role(Role.EXTERNAL_USER)
                .enabled(false) // Inactif par défaut jusqu'à activation par l'utilisateur
                .activationToken(token)
                .activationTokenExpiry(Instant.now().plus(24, ChronoUnit.HOURS))
                .lastPasswordResetDate(Instant.now())
                .build();

        userRepository.save(user);

        // Simulation de l'envoi d'email avec lien de définition du mot de passe
        System.out.println("Lien d'activation envoyé à " + request.email() + " : http://localhost:8080/api/v1/auth/set-password?token=" + token);
    }

    // 2. Définition du mot de passe (robuste) & Activation du compte
    @Transactional
    public void setPasswordAndActivate(SetPasswordRequest request) {
        UserEntity user = userRepository.findByActivationToken(request.token())
                .orElseThrow(() -> new IllegalArgumentException("Jeton d'activation invalide ou expiré."));

        if (user.getActivationTokenExpiry() != null && user.getActivationTokenExpiry().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Le jeton d'activation a expiré.");
        }

        user.setPassword(passwordEncoder.encode(request.password()));
        user.setEnabled(true); // Activation du compte !
        user.setActivationToken(null);
        user.setActivationTokenExpiry(null);
        user.setLastPasswordResetDate(Instant.now());

        userRepository.save(user);
    }

    // 3. Connexion avec vérifications de statut & de péremption du mot de passe en septembre
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Identifiants incorrects."));

        if (!user.isEnabled()) {
            throw new IllegalArgumentException("Ce compte n'est pas encore activé ou a été désactivé par un administrateur.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Identifiants incorrects.");
        }

        if (isPasswordChangeRequiredInSeptember(user.getLastPasswordResetDate())) {
            throw new IllegalArgumentException("Votre mot de passe a expiré (renouvellement annuel obligatoire en septembre). Veuillez le réinitialiser.");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole().name());
    }

    // Création collaborateur avec jeton d'activation (Diagramme 1)
    @Transactional
    public void createCollaborator(CreateCollaboratorRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Un compte existe déjà avec cet email.");
        }

        String token = UUID.randomUUID().toString();

        UserEntity collaborator = UserEntity.builder()
                .email(request.email())
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .phone(request.phone())
                .role(Role.COLLABORATOR)
                .enabled(false) // Inactif jusqu'à la définition du mot de passe par le collaborateur
                .activationToken(token)
                .activationTokenExpiry(Instant.now().plus(24, ChronoUnit.HOURS))
                .lastPasswordResetDate(Instant.now())
                .build();
        userRepository.save(collaborator);
        System.out.println("Lien d'activation Collaborateur envoyé à " + request.email() + " : http://localhost:8080/api/v1/auth/set-password?token=" + token);
    }

    // 5. Réinitialisation du mot de passe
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

    // 6. Activation / Désactivation de compte (ADMIN)
    @Transactional
    public void toggleUserStatus(Long userId, boolean enabled) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouvé."));
        user.setEnabled(enabled);
        userRepository.save(user);
    }

    private boolean isPasswordChangeRequiredInSeptember(Instant lastReset) {
        if (lastReset == null) return false;
        LocalDate now = LocalDate.now();
        LocalDate lastResetDate = lastReset.atZone(ZoneId.systemDefault()).toLocalDate();
        return now.getMonthValue() == 9 && lastResetDate.isBefore(LocalDate.of(now.getYear(), 9, 1));
    }

    // Demande de réinitialisation - Mot de passe oublié (Diagramme 3)
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Aucun compte associé à cet email."));

        String token = UUID.randomUUID().toString();
        user.setActivationToken(token);
        user.setActivationTokenExpiry(Instant.now().plus(2, ChronoUnit.HOURS));
        userRepository.save(user);

        System.out.println("Lien de réinitialisation envoyé à " + request.email() + " : http://localhost:8080/api/v1/auth/set-password?token=" + token);
    }

    // Consultation de tous les comptes par l'Admin (Diagramme 4)
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(Role role, Boolean enabled) {
        return userRepository.findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> enabled == null || u.isEnabled() == enabled)
                .map(u -> new UserResponse(
                        u.getId(),
                        u.getEmail(),
                        u.getFirstName(),
                        u.getLastName(),
                        u.getRole().name(),
                        u.isEnabled(),
                        u.getCreatedAt()
                ))
                .toList();
    }
}