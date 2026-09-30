package org.ugop.app.api.dto;

import java.util.List;

public record PlanningStatusResponse(
        Long registrationId,
        String activityTitle,
        String activityType,
        boolean editable,
        String message,
        List<PlannedAttendanceDTO> attendances
) {}