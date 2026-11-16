package org.ugop.app.infrastructure.adapter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.ugop.app.application.port.RegistrationOpeningPort;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DefaultRegistrationOpeningAdapter implements RegistrationOpeningPort {

    private static final Logger logger = LoggerFactory.getLogger(DefaultRegistrationOpeningAdapter.class);

    @Override
    public boolean openSessionForRegistration(
            Long sessionId,
            Long activityId,
            LocalDate sessionDate,
            Integer maxCapacity,
            boolean requiresValidFamilyMembership) {
        logger.info(
                "Ouverture de la séance {} de l'activité {} aux inscriptions (date={}, capacité={}, adhésion requise={})",
                sessionId,
                activityId,
                sessionDate,
                maxCapacity,
                requiresValidFamilyMembership);
        return true;
    }

    @Override
    public boolean registerStayOptionInEnrollmentForm(
            Long stayId,
            String title,
            VacationPeriod vacationPeriod,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal price,
            Integer maxCapacity) {
        logger.info(
                "Mise à jour de l'option séjour {} dans le formulaire d'inscription (titre={}, période={}, dates={} à {}, tarif={}, capacité={})",
                stayId,
                title,
                vacationPeriod,
                startDate,
                endDate,
                price,
                maxCapacity);
        return true;
    }

    @Override
    public List<Long> getValidatedParentIdsForActivity(Long activityId) {
        return List.of();
    }

    @Override
    public List<EnrolledChildProjection> getValidatedChildrenForActivityOnDate(Long activityId, LocalDate date) {
        return List.of();
    }

    @Override
    public void notifyActivityCancelledToRegistrations(Long activityId, String cancellationReason) {
        logger.info(
                "Annulation de l'activité {} transmise au module Inscriptions (motif={})",
                activityId,
                cancellationReason);
    }
}
