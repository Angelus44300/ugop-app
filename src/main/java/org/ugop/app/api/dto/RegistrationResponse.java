package org.ugop.app.api.dto;

import java.time.Instant;

public record RegistrationResponse(
        Long id,
        Long memberId,
        Long familyId,
        Long activityId,
        String activityTitle,
        String status,
        Boolean willParticipateStay,
        Integer childrenCount,
        String documentUrl,
        Instant createdAt
) {}