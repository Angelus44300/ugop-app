package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ugop.app.api.dto.*;
import org.ugop.app.application.service.RegistrationService;
import org.ugop.app.infrastructure.persistence.RegistrationStatus;

import java.util.List;

@RestController
@RequestMapping("/api/v1/registrations")
@RequiredArgsConstructor
@Tag(name = "4. Inscriptions aux Activités", description = "Gestion des demandes d'inscription, validations et suivi des présences")
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping
    @Operation(summary = "Créer une inscription annuelle ou à l'accueil de loisirs par un parent")
    public ResponseEntity<RegistrationResponse> create(@Valid @RequestBody RegistrationRequest request) {
        // Retrait du second argument null inutile
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.createRegistration(request));
    }

    @GetMapping("/family/{familyId}")
    @Operation(summary = "Historique des inscriptions d'une famille")
    public ResponseEntity<List<RegistrationResponse>> getByFamily(@PathVariable Long familyId) {
        return ResponseEntity.ok(registrationService.getRegistrationsByFamily(familyId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Consulter la liste des inscriptions (avec filtres optionnels)")
    public ResponseEntity<List<RegistrationResponse>> getAll(
            @RequestParam(required = false) RegistrationStatus status,
            @RequestParam(required = false) Long activityId) {
        return ResponseEntity.ok(registrationService.getAllRegistrations(status, activityId));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Valider ou refuser une inscription (Responsable / Admin)")
    public ResponseEntity<RegistrationResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam RegistrationStatus status) {
        return ResponseEntity.ok(registrationService.updateStatus(id, status));
    }

    @PutMapping("/{id}/parent-update")
    @Operation(summary = "Modification par le parent avant validation", description = "Un parent ne peut modifier son inscription que si le statut est PENDING.")
    public ResponseEntity<RegistrationResponse> updateByParent(
            @PathVariable Long id,
            @Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.ok(registrationService.updateRegistrationByParent(id, request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le statut d'une inscription par son ID", description = "Permet au parent ou au responsable de consulter le détail et le statut d'une inscription spécifique.")
    public ResponseEntity<RegistrationResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(registrationService.getRegistrationById(id));
    }
}