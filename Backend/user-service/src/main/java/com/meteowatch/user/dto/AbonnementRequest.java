package com.meteowatch.user.dto;

import com.meteowatch.user.entity.CanalNotification;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record AbonnementRequest(
        @Schema(example = "Nord")
        @NotBlank(message = "La region est obligatoire") @Size(max = 255) String region,
        @Schema(example = "ORANGE", allowableValues = {"VERT", "JAUNE", "ORANGE", "ROUGE"})
        @NotNull(message = "Le niveau minimum est obligatoire")
        @Pattern(regexp = "VERT|JAUNE|ORANGE|ROUGE",
                message = "Niveau attendu : VERT, JAUNE, ORANGE ou ROUGE") String niveauMin,
        @Schema(example = "EMAIL")
        @NotNull(message = "Le canal est obligatoire") CanalNotification canal,
        @Schema(description = "true si absent", example = "true", nullable = true)
        Boolean actif
) {
}
