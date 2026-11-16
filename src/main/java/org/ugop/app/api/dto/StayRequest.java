package org.ugop.app.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StayRequest(
        @NotBlank String title,
        String description,
        @NotNull VacationPeriod vacationPeriod,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
        @NotNull @Min(1) Integer maxCapacity
) {}
