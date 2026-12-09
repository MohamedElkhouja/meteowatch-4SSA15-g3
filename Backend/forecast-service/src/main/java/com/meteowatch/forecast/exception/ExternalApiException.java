package com.meteowatch.forecast.exception;

import com.meteowatch.forecast.model.Forecast;

import java.util.List;

public class ExternalApiException extends RuntimeException {

    private final List<Forecast> lastStoredForecasts;

    public ExternalApiException(String message, List<Forecast> lastStoredForecasts) {
        super(message);
        this.lastStoredForecasts = List.copyOf(lastStoredForecasts);
    }

    public List<Forecast> getLastStoredForecasts() {
        return lastStoredForecasts;
    }
}
