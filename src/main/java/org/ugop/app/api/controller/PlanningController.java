package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.ugop.app.api.dto.*;
import org.ugop.app.application.service.PlanningService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/plannings")
@RequiredArgsConstructor
@Tag(name = "5. Planning et Présences Prévisionnelles", description = "Gestion des présences prévisionnelles par les parents")
public class PlanningController {

    private final PlanningService planningService;

    @GetMapping("/registration/{registrationId}")
    @Operation(summary = "Consulter le planning et vérifier s'il est modifiable")
    public ResponseEntity<PlanningStatusResponse> getPlanning(@PathVariable Long registrationId) {
        return ResponseEntity.ok(planningService.getPlanningStatus(registrationId));
    }

    @PostMapping("/registration/{registrationId}")
    @Operation(summary = "Enregistrer les présences prévisionnelles", description = "Valide le délai des 1 mois (petites vacances) ou 3 mois (grandes vacances) avant enregistrement.")
    public ResponseEntity<Void> saveAttendances(
            @PathVariable Long registrationId,
            @Valid @RequestBody List<PlannedAttendanceDTO> attendances) {
        planningService.saveAttendances(registrationId, attendances);
        return ResponseEntity.ok().build();
    }
}