package org.ugop.app.api.dto;

import java.util.Map;

public record DashboardStatsDTO(
        long totalRegistrations,
        long pendingRegistrations,
        long validatedRegistrations,
        long rejectedRegistrations,
        long totalFamilies,
        long totalMembers,
        Map<String, Long> registrationsByActivityType
) {}