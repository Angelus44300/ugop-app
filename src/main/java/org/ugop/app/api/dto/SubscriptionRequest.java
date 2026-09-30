package org.ugop.app.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record SubscriptionRequest(
        @NotNull(message = "L'ID du membre est obligatoire")
        Long memberId,

        @NotBlank(message = "La saison est obligatoire")
        String season,

        @NotNull(message = "Le montant est obligatoire")
        @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0")
        BigDecimal amount
) {}