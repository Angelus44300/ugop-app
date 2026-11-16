package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.AttendanceContext;

public record AttendanceItemDto(
        Long attendanceId,
        Long childId,
        String childFullName,
        AttendanceContext context,
        Boolean isPresent
) {}
