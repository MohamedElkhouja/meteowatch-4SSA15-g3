package com.meteowatch.forecast.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StationDto(
        Long id,
        String nom,
        String ville,
        Double latitude,
        Double longitude,
        boolean active
) {
}
