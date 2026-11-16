package org.ugop.app.infrastructure.adapter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;
import org.ugop.app.application.port.RegistrationOpeningPort;

import java.time.LocalDate;

@Component
@ConditionalOnMissingBean(RegistrationOpeningPort.class)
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
}
