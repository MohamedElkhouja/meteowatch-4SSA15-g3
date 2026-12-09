package com.meteowatch.forecast.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReadingDto(
        Long id,
        Long stationId,
        Instant timestamp,
        Double temperature,
        Double humidity,
        Double pressure,
        Double windSpeed,
        Double rain
) {
}
