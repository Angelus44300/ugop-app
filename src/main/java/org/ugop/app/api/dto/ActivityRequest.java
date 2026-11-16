package org.ugop.app.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.ugop.app.infrastructure.persistence.ActivityType;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ActivityRequest(
        @NotBlank String title,
        String description,
        @NotNull ActivityType type,
        @Min(0) Integer minAge,
        @Min(0) Integer maxAge,
        @NotNull @Min(1) Integer maxCapacity,
        BigDecimal price,
        LocalDate startDate,
        LocalDate endDate,
        Long roomId,
        String psychologistName,
        VacationPeriod vacationPeriod
) {}
