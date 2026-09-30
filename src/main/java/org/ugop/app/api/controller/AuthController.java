package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.ugop.app.api.dto.*;
import org.ugop.app.application.service.AuthService;
import org.ugop.app.infrastructure.persistence.Role;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "1. Authentification & Comptes", description = "Endpoints de connexion, inscription et administration des comptes")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Connexion utilisateur", description = "Authentifie l'utilisateur si son compte est actif et valide son mot de passe.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Déconnexion", description = "Invalide la session côté client (suppression du JWT côté client).")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/collaborators")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Création d'un collaborateur interne (ADMIN uniquement)", description = "Seul un administrateur peut créer un compte collaborateur.")
    public ResponseEntity<Void> createCollaborator(@Valid @RequestBody CreateCollaboratorRequest request) {
        authService.createCollaborator(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/reset-password-confirm")
    @Operation(summary = "Enregistrer le nouveau mot de passe", description = "L'utilisateur clique sur le lien reçu par email et enregistre son nouveau mot de passe grâce au jeton.")
    public ResponseEntity<Void> resetPasswordConfirm(@Valid @RequestBody SetPasswordRequest request) {
        authService.setPasswordAndActivate(request);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/users/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activation / Désactivation de compte (ADMIN uniquement)")
    public ResponseEntity<Void> toggleStatus(@PathVariable Long userId, @RequestParam boolean enabled) {
        authService.toggleUserStatus(userId, enabled);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/register")
    @Operation(summary = "Création d'un compte externe", description = "Saisie des informations de l'utilisateur externe et génération du lien d'activation.")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.registerExternal(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/set-password")
    @Operation(summary = "Définition du mot de passe & Activation", description = "Définit un mot de passe robuste et active le compte utilisateur.")
    public ResponseEntity<Void> setPassword(@Valid @RequestBody SetPasswordRequest request) {
        authService.setPasswordAndActivate(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Demande de réinitialisation du mot de passe", description = "L'utilisateur externe/collaborateur saisit son email pour recevoir le lien de réinitialisation.")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consulter la liste des comptes utilisateurs (ADMIN uniquement)")
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean enabled) {
        return ResponseEntity.ok(authService.getAllUsers(role, enabled));
    }
}