package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;
import org.ugop.app.api.dto.ActivityAnimatorAssignmentResponse;
import org.ugop.app.api.dto.ActivityDetailResponse;
import org.ugop.app.api.dto.ActivityRequest;
import org.ugop.app.api.dto.ActivityResponse;
import org.ugop.app.api.dto.ActivitySessionRequest;
import org.ugop.app.api.dto.ActivitySessionResponse;
import org.ugop.app.api.dto.AttendanceListResponse;
import org.ugop.app.api.dto.AttendanceUpdateRequest;
import org.ugop.app.api.dto.CafeParentsSessionRequest;
import org.ugop.app.api.dto.CancelActivityRequest;
import org.ugop.app.api.dto.SessionAttendanceResponse;
import org.ugop.app.api.dto.StayRequest;
import org.ugop.app.application.service.ActivityService;
import org.ugop.app.infrastructure.persistence.ActivityType;
import org.ugop.app.infrastructure.persistence.SessionAttendance;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/activities")
@RequiredArgsConstructor
@Tag(name = "Gestion des activités", description = "Création, publication et suivi des activités")
public class ActivityController {

    private final ActivityService activityService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Créer une activité")
    public ResponseEntity<ActivityResponse> createActivity(@Valid @RequestBody ActivityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.createActivity(request));
    }

    @PostMapping("/stays")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Créer un séjour de vacances")
    public ResponseEntity<ActivityResponse> createStay(@Valid @RequestBody StayRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.createStay(
                request.title(),
                request.description(),
                request.vacationPeriod(),
                request.startDate(),
                request.endDate(),
                request.price(),
                request.maxCapacity()));
    }

    @GetMapping("/catalog")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR', 'PARENT')")
    @Operation(summary = "Consulter le catalogue des activités publiées")
    public ResponseEntity<List<ActivityResponse>> getCatalogForParents() {
        return ResponseEntity.ok(activityService.getCatalogForParents());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR', 'PARENT')")
    @Operation(summary = "Rechercher les activités pour le catalogue et le planning")
    public ResponseEntity<List<ActivityResponse>> searchActivities(
            @RequestParam(required = false) ActivityType type,
            @RequestParam(required = false) VacationPeriod vacationPeriod,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isParent = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PARENT".equals(authority.getAuthority()));
        return ResponseEntity.ok(activityService.searchActivities(type, vacationPeriod, fromDate, toDate, isParent));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR', 'PARENT')")
    @Operation(summary = "Consulter le détail d'une activité")
    public ResponseEntity<ActivityDetailResponse> getActivityDetail(@PathVariable Long id) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isParent = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PARENT".equals(authority.getAuthority()));
        return ResponseEntity.ok(activityService.getActivityDetail(id, isParent));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Modifier une activité")
    public ResponseEntity<ActivityResponse> updateActivity(
            @PathVariable Long id,
            @Valid @RequestBody ActivityRequest request) {
        return ResponseEntity.ok(activityService.updateActivity(id, request));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Publier une activité")
    public ResponseEntity<ActivityResponse> publishActivity(@PathVariable Long id) {
        return ResponseEntity.ok(activityService.publishActivity(id));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Annuler une activité")
    public ResponseEntity<ActivityResponse> cancelActivity(
            @PathVariable Long id,
            @Valid @RequestBody CancelActivityRequest request) {
        return ResponseEntity.ok(activityService.cancelActivity(id, request.reason()));
    }

    @PutMapping("/{id}/animators")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Affecter des animateurs à une activité")
    public ResponseEntity<ActivityResponse> assignAnimators(
            @PathVariable Long id,
            @RequestBody Set<Long> animatorIds) {
        return ResponseEntity.ok(activityService.assignAnimators(id, animatorIds));
    }

    @GetMapping("/{id}/animators/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Consulter le statut d'affectation des animateurs")
    public ResponseEntity<ActivityAnimatorAssignmentResponse> getActivityAnimatorStatus(@PathVariable Long id) {
        return ResponseEntity.ok(activityService.getActivityAnimatorStatus(id));
    }

    @GetMapping("/{id}/animators/available")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Lister les animateurs disponibles sur la période")
    public ResponseEntity<List<Long>> getAvailableAnimatorsForActivity(
            @PathVariable Long id,
            @RequestParam List<Long> allAnimatorIds) {
        return ResponseEntity.ok(activityService.getAvailableAnimatorsForActivity(id, allAnimatorIds));
    }

    @PostMapping("/{id}/animators/{animatorId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Affecter un animateur à une activité")
    public ResponseEntity<ActivityAnimatorAssignmentResponse> assignAnimatorToActivity(
            @PathVariable Long id,
            @PathVariable Long animatorId) {
        return ResponseEntity.ok(activityService.assignAnimatorToActivity(id, animatorId));
    }

    @PatchMapping("/{id}/room/{roomId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Associer une salle réservée à une activité")
    public ResponseEntity<ActivityResponse> assignRoom(
            @PathVariable Long id,
            @PathVariable Long roomId) {
        return ResponseEntity.ok(activityService.assignRoom(id, roomId));
    }

    @PostMapping("/{id}/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Planifier une séance")
    public ResponseEntity<ActivityResponse> addSession(
            @PathVariable Long id,
            @Valid @RequestBody ActivitySessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.addSession(id, request));
    }

    @PostMapping("/sessions/{sessionId}/attendance/generate")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR')")
    @Operation(summary = "Générer la liste de présence d'une séance")
    public ResponseEntity<List<SessionAttendanceResponse>> generateAttendanceList(
            @PathVariable Long sessionId,
            @RequestBody List<@NotNull Long> enrolledChildIds) {
        return ResponseEntity.ok(toAttendanceResponses(
                activityService.generateAttendanceList(sessionId, enrolledChildIds)));
    }

    @GetMapping("/sessions/{sessionId}/attendance")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR')")
    @Operation(summary = "Consulter la liste de présence d'une séance")
    public ResponseEntity<AttendanceListResponse> getSessionAttendanceList(@PathVariable Long sessionId) {
        return ResponseEntity.ok(activityService.getSessionAttendanceList(sessionId));
    }

    @PutMapping("/sessions/{sessionId}/attendance")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR')")
    @Operation(summary = "Enregistrer les présences d'une séance")
    public ResponseEntity<AttendanceListResponse> recordSessionAttendances(
            @PathVariable Long sessionId,
            @Valid @RequestBody List<@Valid AttendanceUpdateRequest> updates) {
        return ResponseEntity.ok(activityService.recordSessionAttendances(sessionId, updates));
    }

    @PostMapping("/{id}/attendance-list")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE', 'ANIMATEUR')")
    @Operation(summary = "Générer la liste de présence pour une date")
    public ResponseEntity<AttendanceListResponse> generateAttendanceListForActivity(
            @PathVariable Long id,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(activityService.generateAttendanceListForActivity(id, date));
    }

    @PostMapping("/{activityId}/cafe-parents/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Planifier une séance du Café des parents")
    public ResponseEntity<ActivitySessionResponse> planCafeParentsSession(
            @PathVariable Long activityId,
            @Valid @RequestBody CafeParentsSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ActivitySessionResponse.fromEntity(
                activityService.planCafeParentsSession(
                        activityId,
                        request.sessionDate(),
                        request.topic(),
                        request.psychologistName())));
    }

    @GetMapping("/sessions/{sessionId}/available-animators")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Lister les animateurs disponibles sur le créneau")
    public ResponseEntity<Set<Long>> getAvailableAnimatorsForSession(
            @PathVariable Long sessionId,
            @RequestParam List<Long> allAnimatorIds) {
        return ResponseEntity.ok(activityService.getAvailableAnimatorsForSession(sessionId, allAnimatorIds));
    }

    @PutMapping("/sessions/{sessionId}/animators")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Affecter les animateurs à une séance")
    public ResponseEntity<ActivitySessionResponse> assignAnimatorsToSession(
            @PathVariable Long sessionId,
            @RequestBody Set<Long> animatorIds) {
        return ResponseEntity.ok(ActivitySessionResponse.fromEntity(
                activityService.assignAnimatorsToSession(sessionId, animatorIds)));
    }

    @PatchMapping("/sessions/{sessionId}/open-registrations")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSABLE')")
    @Operation(summary = "Transmettre la séance au module Inscriptions et ouvrir les inscriptions")
    public ResponseEntity<ActivitySessionResponse> openSessionRegistrations(@PathVariable Long sessionId) {
        return ResponseEntity.ok(ActivitySessionResponse.fromEntity(
                activityService.openSessionRegistrations(sessionId)));
    }

    private List<SessionAttendanceResponse> toAttendanceResponses(List<SessionAttendance> attendances) {
        return attendances.stream()
                .map(SessionAttendanceResponse::fromEntity)
                .toList();
    }
}
