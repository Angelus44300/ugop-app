package org.ugop.app.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateMemberRequest(
        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100)
        String lastName,

        @Email(message = "Format d'email invalide")
        String email,

        String phone,
        LocalDate birthDate,

        @Schema(defaultValue = "false")
        Boolean sejour
) {
    public CreateMemberRequest {
        if (sejour == null) {
            sejour = false;
        }
    }
}
