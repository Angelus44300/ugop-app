package org.ugop.app.application.port;

import java.util.List;

public interface ActivityNotificationPort {

    void notifyParentsOfActivityModification(Long activityId, String activityTitle, List<Long> parentIds);

    void notifyParentsOfActivityCancellation(
            Long activityId,
            String activityTitle,
            String reason,
            List<Long> parentIds);
}
