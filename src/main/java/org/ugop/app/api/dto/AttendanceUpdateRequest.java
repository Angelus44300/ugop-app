package org.ugop.app.api.dto;

import jakarta.validation.constraints.NotNull;

public record AttendanceUpdateRequest(
        @NotNull Long childId,
        @NotNull Boolean isPresent
) {}
