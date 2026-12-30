package com.meteowatch.station.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record StationRequest(
        @Schema(example = "Tunis-Carthage")
        @NotBlank(message = "Le nom est obligatoire") String nom,
        @Schema(example = "Tunis")
        @NotBlank(message = "La ville est obligatoire") String ville,
        @Schema(example = "36.851")
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @Schema(example = "10.227")
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Schema(description = "Altitude en metres", example = "6")
        Double altitude,
        @Schema(example = "2024-05-10")
        @PastOrPresent LocalDate dateInstallation
) {
}
