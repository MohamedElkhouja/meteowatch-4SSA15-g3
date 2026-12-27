package com.meteowatch.forecast.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/** Reading as returned by readings-service; field names follow its JSON contract. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReadingDto(
        String id,
        String stationId,
        Instant horodatage,
        Double temperature,
        Double humidite,
        Double pression,
        Double vitesseVent,
        Double precipitation
) {
}
