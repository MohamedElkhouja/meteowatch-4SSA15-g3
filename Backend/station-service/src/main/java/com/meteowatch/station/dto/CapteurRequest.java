package com.meteowatch.station.dto;

import com.meteowatch.station.entity.TypeCapteur;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CapteurRequest(
        @NotNull(message = "Le type est obligatoire") TypeCapteur type,
        @Schema(description = "Unite de mesure, sans valeur", example = "mm")
        @NotBlank(message = "L'unite est obligatoire") String unite
) {
}
