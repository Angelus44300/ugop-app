package org.ugop.app.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull(message = "L'ID de la cotisation est obligatoire")
        Long subscriptionId,

        @NotNull(message = "Le montant du paiement est obligatoire")
        @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0")
        BigDecimal amount,

        @NotBlank(message = "Le moyen de paiement est obligatoire (CASH, CHECK, CARD, TRANSFER)")
        String paymentMethod
) {}