package org.ugop.app.api.dto;

import java.time.LocalDate;
import java.util.List;

public record AttendanceListResponse(
        Long activityId,
        Long sessionId,
        LocalDate date,
        List<AttendanceItemDto> associationChildren,
        List<AttendanceItemDto> stayChildren
) {
    public AttendanceListResponse {
        associationChildren = List.copyOf(associationChildren);
        stayChildren = List.copyOf(stayChildren);
    }}
