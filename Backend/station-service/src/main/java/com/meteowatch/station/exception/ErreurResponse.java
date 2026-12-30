package com.meteowatch.station.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/** Format des erreurs renvoyees par GlobalExceptionHandler (sert a la documentation OpenAPI). */
@Schema(name = "Erreur", description = "Format commun des erreurs de station-service")
public record ErreurResponse(
        @Schema(example = "2026-12-30T10:15:30Z") String timestamp,
        @Schema(example = "404") int status,
        @Schema(example = "Not Found") String erreur,
        @Schema(example = "Station 99 introuvable") String message,
        @Schema(description = "Erreurs par champ, seulement pour une validation (400)", nullable = true)
        Map<String, String> details
) {
}
