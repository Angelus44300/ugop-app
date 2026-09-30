package org.ugop.app.api.dto;

import java.time.Instant;

public record UserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String role,
        boolean enabled,
        Instant createdAt
) {}