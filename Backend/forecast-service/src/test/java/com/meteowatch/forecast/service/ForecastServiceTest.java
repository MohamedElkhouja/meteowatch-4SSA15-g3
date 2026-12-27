package com.meteowatch.forecast.service;

import com.meteowatch.forecast.client.OpenMeteoClient;
import com.meteowatch.forecast.client.StationClient;
import com.meteowatch.forecast.dto.OpenMeteoResponse;
import com.meteowatch.forecast.dto.StationDto;
import com.meteowatch.forecast.exception.ExternalApiException;
import com.meteowatch.forecast.messaging.ForecastEventPublisher;
import com.meteowatch.forecast.model.Forecast;
import com.meteowatch.forecast.repository.ForecastRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForecastServiceTest {

    @Mock
    private ForecastRepository forecastRepository;
    @Mock
    private StationClient stationClient;
    @Mock
    private OpenMeteoClient openMeteoClient;
    @Mock
    private ReadingsLookupService readingsLookupService;
    @Mock
    private ForecastEventPublisher forecastEventPublisher;

    private ForecastService forecastService;

    @BeforeEach
    void setUp() {
        forecastService = new ForecastService(
                forecastRepository, stationClient, openMeteoClient, readingsLookupService,
                forecastEventPublisher);
    }

    @Test
    void refreshWhenOpenMeteoIsDownReturnsStoredForecastsInException() {
        Forecast storedForecast = forecast(LocalDate.now(), "stored");
        List<Forecast> storedForecasts = List.of(storedForecast);
        when(forecastRepository.findByCityIgnoreCaseOrderByForecastDateAsc("Tunis"))
                .thenReturn(storedForecasts);
        when(stationClient.findStationsByCity("Tunis"))
                .thenReturn(List.of(station(36.8, 10.2)));
        when(openMeteoClient.fetchForecast(36.8, 10.2))
                .thenThrow(new ResourceAccessException("Open-Meteo is down"));

        ExternalApiException exception = assertThrows(
                ExternalApiException.class, () -> forecastService.refresh("Tunis"));

        assertEquals(storedForecasts, exception.getLastStoredForecasts());
        verify(forecastRepository, never()).save(any(Forecast.class));
        verify(forecastEventPublisher, never())
                .publishForecastsRefreshed(any(), any());
    }

    @Test
    void refreshUsesCachedCoordinatesWhenStationServiceIsDown() {
        Forecast cachedForecast = forecast(LocalDate.now(), "cached");
        when(forecastRepository.findByCityIgnoreCaseOrderByForecastDateAsc("Tunis"))
                .thenReturn(List.of(cachedForecast));
        when(stationClient.findStationsByCity("Tunis")).thenThrow(mockFeignFailure());
        when(openMeteoClient.fetchForecast(36.8, 10.2)).thenReturn(openMeteoResponse());
        when(forecastRepository.findByCityIgnoreCaseAndForecastDate(eq("Tunis"), any(LocalDate.class)))
                .thenReturn(Optional.empty());
        when(forecastRepository.save(any(Forecast.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<Forecast> forecasts = forecastService.refresh("Tunis");

        assertEquals(7, forecasts.size());
        assertEquals(36.8, forecasts.get(0).getLatitude());
        assertEquals(10.2, forecasts.get(0).getLongitude());
        verify(openMeteoClient).fetchForecast(36.8, 10.2);
        verify(forecastRepository, org.mockito.Mockito.times(7)).save(any(Forecast.class));
        verify(forecastEventPublisher).publishForecastsRefreshed("Tunis", forecasts);
    }

    @Test
    void refreshUpdatesExistingForecastInsteadOfCreatingDuplicate() {
        Forecast existingForecast = forecast(LocalDate.now(), "existing-id");
        when(forecastRepository.findByCityIgnoreCaseOrderByForecastDateAsc("Tunis"))
                .thenReturn(List.of(existingForecast));
        when(stationClient.findStationsByCity("Tunis"))
                .thenReturn(List.of(station(36.8, 10.2)));
        when(openMeteoClient.fetchForecast(36.8, 10.2)).thenReturn(openMeteoResponse());
        when(forecastRepository.findByCityIgnoreCaseAndForecastDate(eq("Tunis"), any(LocalDate.class)))
                .thenAnswer(invocation -> {
                    LocalDate date = invocation.getArgument(1);
                    return date.equals(existingForecast.getForecastDate())
                            ? Optional.of(existingForecast)
                            : Optional.empty();
                });
        when(forecastRepository.save(any(Forecast.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<Forecast> forecasts = forecastService.refresh("Tunis");

        assertEquals(7, forecasts.size());
        assertSame(existingForecast, forecasts.get(0));
        assertEquals("existing-id", forecasts.get(0).getId());
        verify(forecastRepository, org.mockito.Mockito.times(7)).save(any(Forecast.class));
        verify(forecastEventPublisher).publishForecastsRefreshed("Tunis", forecasts);
    }

    private static OpenMeteoResponse openMeteoResponse() {
        List<String> dates = IntStream.range(0, 7)
                .mapToObj(day -> LocalDate.now().plusDays(day).toString())
                .toList();
        List<Double> minimums = List.of(10.0, 11.0, 12.0, 13.0, 14.0, 15.0, 16.0);
        List<Double> maximums = List.of(20.0, 21.0, 22.0, 23.0, 24.0, 25.0, 26.0);
        List<Double> precipitation = List.of(0.0, 1.0, 0.0, 2.0, 0.0, 1.0, 0.0);
        List<Double> windSpeed = List.of(10.0, 11.0, 12.0, 13.0, 14.0, 15.0, 16.0);
        return new OpenMeteoResponse(new OpenMeteoResponse.Daily(
                dates, minimums, maximums, precipitation, windSpeed));
    }

    private static StationDto station(double latitude, double longitude) {
        return new StationDto(1L, "Station", "Tunis", latitude, longitude, true);
    }

    private static Forecast forecast(LocalDate date, String id) {
        Forecast forecast = new Forecast();
        forecast.setId(id);
        forecast.setCity("Tunis");
        forecast.setLatitude(36.8);
        forecast.setLongitude(10.2);
        forecast.setForecastDate(date);
        forecast.setTempMin(10.0);
        forecast.setTempMax(20.0);
        return forecast;
    }

    private static FeignException mockFeignFailure() {
        return org.mockito.Mockito.mock(FeignException.class);
    }
}
