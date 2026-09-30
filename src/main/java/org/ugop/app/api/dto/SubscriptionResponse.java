package org.ugop.app.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record SubscriptionResponse(
        Long id,
        Long memberId,
        String season,
        BigDecimal amount,
        String status,
        Instant createdAt
) {}