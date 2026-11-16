package org.ugop.app.application.port;

import org.ugop.app.infrastructure.persistence.VacationPeriod;
import org.ugop.app.infrastructure.persistence.AttendanceContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface RegistrationOpeningPort {

    record EnrolledChildProjection(Long childId, String childFullName, AttendanceContext context) {}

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

    List<EnrolledChildProjection> getValidatedChildrenForActivityOnDate(Long activityId, LocalDate date);

    void notifyActivityCancelledToRegistrations(Long activityId, String cancellationReason);
}
