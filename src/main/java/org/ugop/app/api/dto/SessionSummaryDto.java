package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.ActivitySession;

import java.time.LocalDate;
import java.time.LocalTime;

public record SessionSummaryDto(
        LocalDate sessionDate,
        LocalTime startTime,
        LocalTime endTime,
        String topic
) {
    public static SessionSummaryDto fromEntity(ActivitySession session) {
        return new SessionSummaryDto(
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime(),
                session.getTopic()
        );
    }
}
