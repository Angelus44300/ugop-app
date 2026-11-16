package org.ugop.app.api.dto;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        int status,
        String error,
        String message,
        Map<String, String> validationErrors,
        Instant timestamp
) {
    public ErrorResponse {
        validationErrors = validationErrors == null ? null : Map.copyOf(validationErrors);
    }

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, null, Instant.now());
    }

    public static ErrorResponse ofValidation(int status, String error, Map<String, String> validationErrors) {
        return new ErrorResponse(status, error, "Erreur de validation des données", validationErrors, Instant.now());
    }
}