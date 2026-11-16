package org.ugop.app.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelActivityRequest(
        @NotBlank(message = "Le motif d'annulation est obligatoire") String reason
) {}
