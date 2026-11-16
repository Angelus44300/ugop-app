package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.SessionAttendance;

import java.time.LocalDateTime;

public record SessionAttendanceResponse(
        Long id,
        Long sessionId,
        Long childId,
        Boolean isPresent,
        LocalDateTime recordedAt
) {
    public static SessionAttendanceResponse fromEntity(SessionAttendance attendance) {
        return new SessionAttendanceResponse(
                attendance.getId(),
                attendance.getSession().getId(),
                attendance.getChildId(),
                attendance.getIsPresent(),
                attendance.getRecordedAt()
        );
    }
}
