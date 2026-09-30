package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.*;
import org.ugop.app.infrastructure.persistence.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanningService {

    private final RegistrationRepository registrationRepository;
    private final PlannedAttendanceRepository attendanceRepository;

    @Transactional
    public void initializePlanningForRegistration(RegistrationEntity registration) {
        // Initialisation de la structure du planning par défaut si nécessaire
    }

    @Transactional(readOnly = true)
    public PlanningStatusResponse getPlanningStatus(Long registrationId) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        ActivityEntity activity = registration.getActivity();
        boolean isEditable = checkAccessibility(activity);

        String statusMessage = switch (activity.getType()) {
            case "ANNUAL" -> "Ateliers du mercredi : Accessible immédiatement.";
            case "LEISURE_CENTER_SHORT" -> isEditable
                    ? "Petites vacances : Planning accessible."
                    : "Petites vacances : Planning grisé (accessible 1 mois avant le début).";
            case "LEISURE_CENTER_SUMMER" -> isEditable
                    ? "Grandes vacances : Planning accessible."
                    : "Grandes vacances : Planning grisé (accessible 3 mois avant le début).";
            default -> "Planning accessible.";
        };

        List<PlannedAttendanceDTO> attendances = attendanceRepository.findByRegistrationId(registrationId).stream()
                .map(a -> new PlannedAttendanceDTO(a.getAttendanceDate(), a.isPresent()))
                .toList();

        return new PlanningStatusResponse(
                registration.getId(),
                activity.getTitle(),
                activity.getType(),
                isEditable,
                statusMessage,
                attendances
        );
    }

    private boolean checkAccessibility(ActivityEntity activity) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = activity.getStartDate();

        return switch (activity.getType()) {
            case "LEISURE_CENTER_SHORT" -> ChronoUnit.MONTHS.between(today, startDate) >= 1;
            case "LEISURE_CENTER_SUMMER" -> ChronoUnit.MONTHS.between(today, startDate) >= 3;
            default -> true; // "ANNUAL" (Ateliers du mercredi)
        };
    }

    @Transactional
    public void saveAttendances(Long registrationId, List<PlannedAttendanceDTO> dtos) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        ActivityEntity activity = registration.getActivity();

        if (!checkAccessibility(activity)) {
            throw new IllegalStateException("Le planning est actuellement verrouillé pour cette période.");
        }

        attendanceRepository.deleteByRegistrationId(registrationId);

        List<PlannedAttendanceEntity> entities = dtos.stream()
                .map(dto -> PlannedAttendanceEntity.builder()
                        .registration(registration)
                        .attendanceDate(dto.date())
                        .present(dto.present())
                        .build())
                .toList();

        attendanceRepository.saveAll(entities);
    }
}