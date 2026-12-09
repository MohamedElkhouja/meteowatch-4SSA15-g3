package com.meteowatch.forecast.dto;

import java.time.LocalDate;

public record ForecastComparison(
        String city,
        LocalDate date,
        Double forecastTempMin,
        Double forecastTempMax,
        Double observedTemp,
        Double gap,
        boolean readingsAvailable
) {
}
