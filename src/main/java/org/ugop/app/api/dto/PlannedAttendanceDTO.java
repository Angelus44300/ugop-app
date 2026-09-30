package org.ugop.app.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record PlannedAttendanceDTO(
        @NotNull LocalDate date,
        boolean present
) {}