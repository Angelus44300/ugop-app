package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.ActivitySession;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record ActivitySessionResponse(
        Long id,
        Long activityId,
        LocalDate sessionDate,
        LocalTime startTime,
        LocalTime endTime,
        String topic,
        String psychologistName,
        Integer maxCapacity,
        Boolean requiresValidMembership,
        Boolean isOpenForRegistration,
        Set<Long> animatorIds
) {
    public static ActivitySessionResponse fromEntity(ActivitySession session) {
        return new ActivitySessionResponse(
                session.getId(),
                session.getActivity().getId(),
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime(),
                session.getTopic(),
                session.getPsychologistName(),
                session.getMaxCapacity(),
                session.getRequiresValidMembership(),
                session.getIsOpenForRegistration(),
                session.getAnimatorIds() == null ? Set.of() : Set.copyOf(session.getAnimatorIds())
        );
    }
}
