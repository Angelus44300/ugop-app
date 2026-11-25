package org.ugop.app.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateCollaboratorRequest(

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Format d'email invalide")
        String email,

        @NotBlank(message = "Le prénom est obligatoire")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        String lastName,

        // Téléphone obligatoire : exactement 10 chiffres
        @NotBlank(message = "Le téléphone est obligatoire")
        @Pattern(
                regexp = "^[0-9]{10}$",
                message = "Le téléphone doit contenir exactement 10 chiffres, sans indicatif international"
        )
        String phone
) {}