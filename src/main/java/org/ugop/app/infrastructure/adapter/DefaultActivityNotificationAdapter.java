package org.ugop.app.infrastructure.adapter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.ugop.app.application.port.ActivityNotificationPort;

import java.util.List;

public class DefaultActivityNotificationAdapter implements ActivityNotificationPort {

    private static final Logger logger = LoggerFactory.getLogger(DefaultActivityNotificationAdapter.class);

    @Override
    public void notifyParentsOfActivityModification(
            Long activityId,
            String activityTitle,
            List<Long> parentIds) {
        logger.info(
                "Notification de modification de l'activité {} ({}) aux parents {}. Une alerte téléphonique est requise.",
                activityId,
                activityTitle,
                parentIds);
    }

    @Override
    public void notifyParentsOfActivityCancellation(
            Long activityId,
            String activityTitle,
            String reason,
            List<Long> parentIds) {
        logger.info(
                "Notification d'annulation de l'activité {} ({}) aux parents {}. Motif : {}. Une alerte téléphonique est requise.",
                activityId,
                activityTitle,
                parentIds,
                reason);
    }
}
