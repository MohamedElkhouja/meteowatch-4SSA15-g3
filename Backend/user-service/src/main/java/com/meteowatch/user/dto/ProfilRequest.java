package com.meteowatch.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record ProfilRequest(
        @Schema(example = "Ali Test")
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 255) String nom,
        @Schema(example = "ali@meteowatch.tn")
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Email invalide") @Size(max = 255) String email,
        @Schema(example = "+216 20 123 456", nullable = true)
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,20}$", message = "Telephone invalide") String telephone
) {
}
