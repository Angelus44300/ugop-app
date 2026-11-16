package org.ugop.app.api.dto;

import org.ugop.app.infrastructure.persistence.Activity;

import java.util.Set;

public record ActivityAnimatorAssignmentResponse(
        Long activityId,
        int requiredAnimators,
        Set<Long> assignedAnimatorIds,
        int remainingAnimatorsNeeded
) {
    public static ActivityAnimatorAssignmentResponse fromActivity(Activity activity) {
        int requiredAnimators = activity.getRequiredAnimators() == null
                ? 0
                : activity.getRequiredAnimators();
        Set<Long> assignedAnimatorIds = activity.getAnimatorIds() == null
                ? Set.of()
                : Set.copyOf(activity.getAnimatorIds());
        int remainingAnimatorsNeeded = Math.max(0, requiredAnimators - assignedAnimatorIds.size());

        return new ActivityAnimatorAssignmentResponse(
                activity.getId(),
                requiredAnimators,
                assignedAnimatorIds,
                remainingAnimatorsNeeded
        );
    }
}
