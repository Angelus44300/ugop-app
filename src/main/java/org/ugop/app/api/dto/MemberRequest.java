package org.ugop.app.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record MemberRequest(
        Long familyId,

        @NotBlank(message = "Le prénom est obligatoire")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        String lastName,

        @Email(message = "Format d'email invalide")
        String email,

        String phone,
        LocalDate birthDate,
        String membershipStatus
) {}