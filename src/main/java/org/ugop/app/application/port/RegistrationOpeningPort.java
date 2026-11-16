package org.ugop.app.application.port;

import java.time.LocalDate;

public interface RegistrationOpeningPort {

    boolean openSessionForRegistration(
            Long sessionId,
            Long activityId,
            LocalDate sessionDate,
            Integer maxCapacity,
            boolean requiresValidFamilyMembership);
}
