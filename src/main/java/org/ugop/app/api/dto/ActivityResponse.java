package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.Activity;
import org.ugop.app.infrastructure.persistence.ActivityStatus;
import org.ugop.app.infrastructure.persistence.ActivityType;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record ActivityResponse(
        Long id,
        String title,
        String description,
        ActivityType type,
        ActivityStatus status,
        Integer minAge,
        Integer maxAge,
        Integer maxCapacity,
        BigDecimal price,
        LocalDate startDate,
        LocalDate endDate,
        Long roomId,
        String psychologistName,
        VacationPeriod vacationPeriod,
        String cancellationReason,
        Set<Long> animatorIds,
        int enrolledCount,
        int remainingPlaces,
        double fillRate
) {
    public static ActivityResponse fromEntity(Activity activity, int enrolledCount) {
        Integer maxCapacity = activity.getMaxCapacity();
        int remainingPlaces = maxCapacity == null ? 0 : Math.max(0, maxCapacity - enrolledCount);
        double fillRate = maxCapacity == null || maxCapacity <= 0
                ? 0.0
                : enrolledCount * 100.0 / maxCapacity;

        return new ActivityResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getDescription(),
                activity.getType(),
                activity.getStatus(),
                activity.getMinAge(),
                activity.getMaxAge(),
                maxCapacity,
                activity.getPrice(),
                activity.getStartDate(),
                activity.getEndDate(),
                activity.getRoomId(),
                activity.getPsychologistName(),
                activity.getVacationPeriod(),
                activity.getCancellationReason(),
                activity.getAnimatorIds() == null ? Set.of() : Set.copyOf(activity.getAnimatorIds()),
                enrolledCount,
                remainingPlaces,
                fillRate
        );
    }
}
