package com.meteowatch.forecast.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Page returned by readings-service (GET /api/releves). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReadingsPage(
        List<ReadingDto> content,
        int totalPages
) {
}
