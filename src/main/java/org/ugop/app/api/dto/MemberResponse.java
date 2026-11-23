package org.ugop.app.api.dto;

import java.time.Instant;
import java.time.LocalDate;

public record MemberResponse(
        Long id,
        Long familyId,
        String firstName,
        String lastName,
        String email,
        String phone,
        LocalDate birthDate,
        boolean sejour,
        String membershipStatus,
        String registrationFormUrl,
        Instant createdAt
) {}