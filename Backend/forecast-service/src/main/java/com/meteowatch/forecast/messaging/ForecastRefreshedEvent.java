package com.meteowatch.forecast.messaging;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ForecastRefreshedEvent(
        String city,
        List<ForecastDay> forecasts,
        Instant publishedAt) {

    public record ForecastDay(
            LocalDate forecastDate,
            Double tempMin,
            Double tempMax,
            Double precipitation,
            Double windSpeed) {
    }
}
