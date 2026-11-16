package org.ugop.app.application.port;

import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface RegistrationOpeningPort {

    boolean openSessionForRegistration(
            Long sessionId,
            Long activityId,
            LocalDate sessionDate,
            Integer maxCapacity,
            boolean requiresValidFamilyMembership);

    boolean registerStayOptionInEnrollmentForm(
            Long stayId,
            String title,
            VacationPeriod vacationPeriod,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal price,
            Integer maxCapacity);

    List<Long> getValidatedParentIdsForActivity(Long activityId);

    void notifyActivityCancelledToRegistrations(Long activityId, String cancellationReason);
}
