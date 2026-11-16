package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.Activity;
import org.ugop.app.infrastructure.persistence.ActivityStatus;
import org.ugop.app.infrastructure.persistence.ActivityType;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ActivityDetailResponse(
        Long id,
        String title,
        String description,
        ActivityType type,
        ActivityStatus status,
        VacationPeriod vacationPeriod,
        LocalDate startDate,
        LocalDate endDate,
        Integer minAge,
        Integer maxAge,
        Integer maxCapacity,
        int enrolledCount,
        int remainingPlaces,
        double fillRate,
        BigDecimal price,
        Long roomId,
        String psychologistName,
        List<SessionSummaryDto> sessions
) {
    public static ActivityDetailResponse fromEntity(Activity activity, int enrolledCount) {
        int maxCapacity = activity.getMaxCapacity() == null ? 0 : activity.getMaxCapacity();
        int remainingPlaces = Math.max(0, maxCapacity - enrolledCount);
        double fillRate = maxCapacity <= 0 ? 0.0 : enrolledCount * 100.0 / maxCapacity;

        return new ActivityDetailResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getDescription(),
                activity.getType(),
                activity.getStatus(),
                activity.getVacationPeriod(),
                activity.getStartDate(),
                activity.getEndDate(),
                activity.getMinAge(),
                activity.getMaxAge(),
                activity.getMaxCapacity(),
                enrolledCount,
                remainingPlaces,
                fillRate,
                activity.getPrice(),
                activity.getRoomId(),
                activity.getPsychologistName(),
                activity.getSessions() == null
                        ? List.of()
                        : activity.getSessions().stream()
                                .map(SessionSummaryDto::fromEntity)
                                .toList()
        );
    }
}
