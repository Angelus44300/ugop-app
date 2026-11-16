package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ugop.app.api.dto.*;
import org.ugop.app.application.service.ActivityService;
import org.ugop.app.infrastructure.persistence.SessionAttendance;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/activities")
@RequiredArgsConstructor
@Tag(name = "Gestion des activités", description = "Création, publication et suivi des activités")
public class ActivityController {

    private final ActivityService activityService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR')")
    @Operation(summary = "Créer une activité")
    public ResponseEntity<ActivityResponse> createActivity(@Valid @RequestBody ActivityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.createActivity(request));
    }

    @GetMapping("/catalog")
    @Operation(summary = "Consulter le catalogue des activités publiées")
    public ResponseEntity<List<ActivityResponse>> getCatalogForParents() {
        return ResponseEntity.ok(activityService.getCatalogForParents());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR', 'ANIMATEUR')")
    @Operation(summary = "Lister les activités pour l'équipe")
    public ResponseEntity<List<ActivityResponse>> getAllActivitiesForStaff() {
        return ResponseEntity.ok(activityService.getAllActivitiesForStaff());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le détail d'une activité")
    public ResponseEntity<ActivityResponse> getActivityById(@PathVariable Long id) {
        return ResponseEntity.ok(activityService.getActivityById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR')")
    @Operation(summary = "Modifier une activité")
    public ResponseEntity<ActivityResponse> updateActivity(
            @PathVariable Long id,
            @Valid @RequestBody ActivityRequest request) {
        return ResponseEntity.ok(activityService.updateActivity(id, request));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR')")
    @Operation(summary = "Publier une activité")
    public ResponseEntity<ActivityResponse> publishActivity(@PathVariable Long id) {
        return ResponseEntity.ok(activityService.publishActivity(id));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Annuler une activité")
    public ResponseEntity<ActivityResponse> cancelActivity(@PathVariable Long id) {
        return ResponseEntity.ok(activityService.cancelActivity(id));
    }

    @PutMapping("/{id}/animators")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR')")
    @Operation(summary = "Affecter des animateurs à une activité")
    public ResponseEntity<ActivityResponse> assignAnimators(
            @PathVariable Long id,
            @RequestBody Set<Long> animatorIds) {
        return ResponseEntity.ok(activityService.assignAnimators(id, animatorIds));
    }

    @PatchMapping("/{id}/room/{roomId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR')")
    @Operation(summary = "Associer une salle réservée à une activité")
    public ResponseEntity<ActivityResponse> assignRoom(
            @PathVariable Long id,
            @PathVariable Long roomId) {
        return ResponseEntity.ok(activityService.assignRoom(id, roomId));
    }

    @PostMapping("/{id}/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR')")
    @Operation(summary = "Planifier une séance")
    public ResponseEntity<ActivityResponse> addSession(
            @PathVariable Long id,
            @Valid @RequestBody ActivitySessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.addSession(id, request));
    }

    @PostMapping("/sessions/{sessionId}/attendance/generate")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR', 'ANIMATEUR')")
    @Operation(summary = "Générer la liste de présence d'une séance")
    public ResponseEntity<List<SessionAttendanceResponse>> generateAttendanceList(
            @PathVariable Long sessionId,
            @RequestBody List<@NotNull Long> enrolledChildIds) {
        return ResponseEntity.ok(toAttendanceResponses(
                activityService.generateAttendanceList(sessionId, enrolledChildIds)));
    }

    @PutMapping("/sessions/{sessionId}/attendance")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'COLLABORATOR', 'ANIMATEUR')")
    @Operation(summary = "Enregistrer les présences d'une séance")
    public ResponseEntity<List<SessionAttendanceResponse>> markAttendance(
            @PathVariable Long sessionId,
            @Valid @RequestBody List<@Valid AttendanceUpdateRequest> updates) {
        return ResponseEntity.ok(toAttendanceResponses(activityService.markAttendance(sessionId, updates)));
    }

    private List<SessionAttendanceResponse> toAttendanceResponses(List<SessionAttendance> attendances) {
        return attendances.stream()
                .map(SessionAttendanceResponse::fromEntity)
                .toList();
    }
}
