package org.ugop.app.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long subscriptionId,
        BigDecimal amount,
        String paymentMethod,
        Instant paymentDate
) {}