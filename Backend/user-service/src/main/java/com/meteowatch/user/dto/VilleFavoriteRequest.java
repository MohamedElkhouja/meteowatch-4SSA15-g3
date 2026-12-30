package com.meteowatch.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VilleFavoriteRequest(
        @Schema(example = "Tunis")
        @NotBlank(message = "La ville est obligatoire") @Size(max = 255) String ville
) {
}
