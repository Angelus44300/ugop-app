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

    @Transactional(readOnly = true)
    public PlanningStatusResponse getPlanningStatus(Long registrationId) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        ActivityEntity activity = registration.getActivity();
        boolean editable = isPlanningEditable(activity);
        String message = editable ? "Planning accessible" : buildLockMessage(activity);

        List<PlannedAttendanceDTO> attendances = attendanceRepository.findByRegistrationId(registrationId).stream()
                .map(a -> new PlannedAttendanceDTO(a.getAttendanceDate(), a.isPresent()))
                .toList();

        return new PlanningStatusResponse(
                registration.getId(),
                activity.getTitle(),
                activity.getType(),
                editable,
                message,
                attendances
        );
    }

    @Transactional
    public void saveAttendances(Long registrationId, List<PlannedAttendanceDTO> dtos) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        ActivityEntity activity = registration.getActivity();

        // Vérification stricte du délai (1 mois pour petites vacances, 3 mois pour grandes vacances)
        if (!isPlanningEditable(activity)) {
            throw new IllegalStateException(buildLockMessage(activity));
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

    private boolean isPlanningEditable(ActivityEntity activity) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = activity.getStartDate();

        return switch (activity.getType()) {
            case "LEISURE_CENTER_SHORT" -> ChronoUnit.MONTHS.between(today, startDate) >= 1;
            case "LEISURE_CENTER_SUMMER" -> ChronoUnit.MONTHS.between(today, startDate) >= 3;
            default -> true; // ANNUAL / PARENT_CAFE
        };
    }

    private String buildLockMessage(ActivityEntity activity) {
        if ("LEISURE_CENTER_SHORT".equals(activity.getType())) {
            return "Le planning est verrouillé : modification autorisée au moins 1 mois avant le début des vacances.";
        }
        if ("LEISURE_CENTER_SUMMER".equals(activity.getType())) {
            return "Le planning est verrouillé : modification autorisée au moins 3 mois avant le début des vacances.";
        }
        return "Planning indisponible";
    }
}