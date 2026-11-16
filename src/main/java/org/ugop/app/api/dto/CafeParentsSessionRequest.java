package org.ugop.app.api.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CafeParentsSessionRequest(
        @NotNull LocalDate sessionDate,
        String topic,
        String psychologistName
) {}
