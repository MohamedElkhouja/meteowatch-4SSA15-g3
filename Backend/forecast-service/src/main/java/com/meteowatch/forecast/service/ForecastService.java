
package com.meteowatch.forecast.service;

import com.meteowatch.forecast.client.OpenMeteoClient;
import com.meteowatch.forecast.client.StationClient;
import com.meteowatch.forecast.dto.OpenMeteoResponse;
import com.meteowatch.forecast.dto.ForecastComparison;
import com.meteowatch.forecast.dto.ReadingDto;
import com.meteowatch.forecast.dto.StationDto;
import com.meteowatch.forecast.exception.ExternalApiException;
import com.meteowatch.forecast.exception.ResourceNotFoundException;
import com.meteowatch.forecast.messaging.ForecastEventPublisher;
import com.meteowatch.forecast.model.Forecast;
import com.meteowatch.forecast.repository.ForecastRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

@Service
public class ForecastService {

    private static final Logger logger =
            LoggerFactory.getLogger(ForecastService.class);

    private final ForecastRepository forecastRepository;
    private final StationClient stationClient;
    private final OpenMeteoClient openMeteoClient;
    private final ReadingsLookupService readingsLookupService;
    private final ForecastEventPublisher forecastEventPublisher;

    public ForecastService(
            ForecastRepository forecastRepository,
            StationClient stationClient,
            OpenMeteoClient openMeteoClient,
            ReadingsLookupService readingsLookupService,
            ForecastEventPublisher forecastEventPublisher) {

        this.forecastRepository = forecastRepository;
        this.stationClient = stationClient;
        this.openMeteoClient = openMeteoClient;
        this.readingsLookupService = readingsLookupService;
        this.forecastEventPublisher = forecastEventPublisher;
    }

    // Refresh forecasts using Open-Meteo
    public List<Forecast> refresh(String city) {

        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City is required");
        }

        List<Forecast> cachedForecasts = findAllStoredForCity(city);

        double[] coordinates = resolveCoordinates(city, cachedForecasts);

        OpenMeteoResponse response;

        try {
            response = openMeteoClient.fetchForecast(
                    coordinates[0],
                    coordinates[1]
            );
        } catch (RestClientException exception) {
            throw new ExternalApiException(
                    "Open-Meteo is unavailable",
                    cachedForecasts
            );
        }

        OpenMeteoResponse.Daily daily =
                response == null ? null : response.daily();

        if (!hasSevenAlignedValues(daily)) {
            throw new ExternalApiException(
                    "Open-Meteo returned an invalid forecast",
                    cachedForecasts
            );
        }

        Instant fetchedAt = Instant.now();

        List<Forecast> savedForecasts = new ArrayList<>();

        for (int i = 0; i < daily.time().size(); i++) {

            LocalDate forecastDate;

            try {
                forecastDate = LocalDate.parse(daily.time().get(i));
            } catch (DateTimeParseException exception) {
                throw new ExternalApiException(
                        "Open-Meteo returned an invalid forecast date",
                        cachedForecasts
                );
            }

            Forecast forecast = forecastRepository
                    .findByCityIgnoreCaseAndForecastDate(city, forecastDate)
                    .orElseGet(Forecast::new);

            forecast.setCity(city);
            forecast.setLatitude(coordinates[0]);
            forecast.setLongitude(coordinates[1]);
            forecast.setForecastDate(forecastDate);
            forecast.setTempMin(daily.temperature2mMin().get(i));
            forecast.setTempMax(daily.temperature2mMax().get(i));
            forecast.setPrecipitation(daily.precipitationSum().get(i));
            forecast.setWindSpeed(daily.windSpeed10mMax().get(i));
            forecast.setFetchedAt(fetchedAt);

            savedForecasts.add(forecastRepository.save(forecast));
        }

        forecastEventPublisher.publishForecastsRefreshed(city, savedForecasts);
        return savedForecasts;
    }

    // Get forecasts for a city
    public List<Forecast> getForecasts(String city, int days) {

        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City is required");
        }

        if (days < 1 || days > 7) {
            throw new IllegalArgumentException(
                    "Days must be between 1 and 7"
            );
        }

        List<Forecast> forecasts = forecastRepository
                .findByCityIgnoreCaseAndForecastDateGreaterThanEqualOrderByForecastDate(
                        city,
                        LocalDate.now()
                )
                .stream()
                .limit(days)
                .toList();

        if (forecasts.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No forecasts found for city: " + city
            );
        }

        return forecasts;
    }

    // Get one forecast by ID
    public Forecast getForecast(String id) {

        return forecastRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Forecast not found: " + id
                        )
                );
    }

    // Delete forecast by ID
    public void deleteForecast(String id) {

        Forecast forecast = getForecast(id);

        forecastRepository.delete(forecast);

        logger.info("Forecast deleted successfully: {}", id);
    }

    // Compare forecast with actual readings
    public ForecastComparison compare(String city, LocalDate date) {

        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City is required");
        }

        Forecast forecast = forecastRepository
                .findByCityIgnoreCaseAndForecastDate(city, date)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "No forecast found for city " + city
                                        + " on " + date
                        )
                );

        List<ReadingDto> readings = new ArrayList<>();

        try {
            List<StationDto> stations =
                    stationClient.findStationsByCity(city);

            if (stations != null) {
                for (StationDto station : stations) {

                    if (station.active() && station.id() != null) {
                        readings.addAll(
                                readingsLookupService.findReadings(
                                        station.id(),
                                        date
                                )
                        );
                    }
                }
            }

        } catch (FeignException exception) {
            logger.warn(
                    "station-service unavailable for city {}; comparison will omit readings",
                    city,
                    exception
            );
        }

        OptionalDouble observedTemperature = readings.stream()
                .map(ReadingDto::temperature)
                .filter(temperature -> temperature != null)
                .mapToDouble(Double::doubleValue)
                .average();

        Double observedTemp = observedTemperature.isPresent()
                ? observedTemperature.getAsDouble()
                : null;

        Double gap = observedTemp == null
                || forecast.getTempMin() == null
                || forecast.getTempMax() == null
                ? null
                : observedTemp - (
                forecast.getTempMin() + forecast.getTempMax()
        ) / 2.0;

        return new ForecastComparison(
                city,
                date,
                forecast.getTempMin(),
                forecast.getTempMax(),
                observedTemp,
                gap,
                observedTemp != null
        );
    }

    // Resolve city coordinates using Station Service
    private double[] resolveCoordinates(
            String city,
            List<Forecast> cachedForecasts) {

        List<StationDto> stations;

        try {
            stations = stationClient.findStationsByCity(city);
        } catch (FeignException exception) {
            return cachedCoordinates(city, cachedForecasts);
        }

        if (stations != null) {
            for (StationDto station : stations) {

                if (station.active()
                        && station.latitude() != null
                        && station.longitude() != null) {

                    return new double[]{
                            station.latitude(),
                            station.longitude()
                    };
                }
            }
        }

        return cachedCoordinates(city, cachedForecasts);
    }

    // Get coordinates from cached forecasts
    private double[] cachedCoordinates(
            String city,
            List<Forecast> cachedForecasts) {

        Forecast cachedForecast = cachedForecasts.stream()
                .filter(forecast ->
                        forecast.getLatitude() != null
                                && forecast.getLongitude() != null
                )
                .reduce((first, second) -> second)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "No station or cached coordinates found for city: "
                                        + city
                        )
                );

        return new double[]{
                cachedForecast.getLatitude(),
                cachedForecast.getLongitude()
        };
    }

    // Find all stored forecasts for a city
    private List<Forecast> findAllStoredForCity(String city) {

        return forecastRepository
                .findByCityIgnoreCaseOrderByForecastDateAsc(city);
    }

    // Validate Open-Meteo response
    private boolean hasSevenAlignedValues(
            OpenMeteoResponse.Daily daily) {

        return daily != null
                && daily.time() != null
                && daily.time().size() == 7
                && daily.temperature2mMin() != null
                && daily.temperature2mMin().size() == 7
                && daily.temperature2mMax() != null
                && daily.temperature2mMax().size() == 7
                && daily.precipitationSum() != null
                && daily.precipitationSum().size() == 7
                && daily.windSpeed10mMax() != null
                && daily.windSpeed10mMax().size() == 7;
    }
}
