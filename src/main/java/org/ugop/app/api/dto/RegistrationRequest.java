package org.ugop.app.api.dto;

import jakarta.validation.constraints.NotNull;

public record RegistrationRequest(

        Long memberId,
        @NotNull(message = "L'ID de la famille est obligatoire") Long familyId,
        @NotNull(message = "L'ID de l'activité est obligatoire") Long activityId,
        Boolean willParticipateStay,
        Integer childrenCount,
        String documentUrl // URL ou nom du document téléversé
) {}