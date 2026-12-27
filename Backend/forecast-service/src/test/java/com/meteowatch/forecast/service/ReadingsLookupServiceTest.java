package com.meteowatch.forecast.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.meteowatch.forecast.client.ReadingsClient;
import com.meteowatch.forecast.dto.ReadingDto;
import com.meteowatch.forecast.dto.ReadingsPage;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadingsLookupServiceTest {

    private static final String FROM = "2026-12-03T00:00:00Z";
    private static final String TO = "2026-12-03T23:59:59.999Z";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 3);

    @Mock
    private ReadingsClient readingsClient;

    @Test
    void returnsNoReadingsWhenReadingsServiceIsDown() {
        when(readingsClient.findReadings(1L, FROM, TO, 0, 100))
                .thenThrow(org.mockito.Mockito.mock(FeignException.class));

        assertTrue(new ReadingsLookupService(readingsClient).findReadings(1L, DATE).isEmpty());
    }

    @Test
    void collectsReadingsFromEveryPage() {
        when(readingsClient.findReadings(1L, FROM, TO, 0, 100))
                .thenReturn(new ReadingsPage(List.of(reading("a", 14.0)), 2));
        when(readingsClient.findReadings(1L, FROM, TO, 1, 100))
                .thenReturn(new ReadingsPage(List.of(reading("b", 18.0)), 2));

        List<ReadingDto> readings = new ReadingsLookupService(readingsClient).findReadings(1L, DATE);

        assertEquals(List.of("a", "b"), readings.stream().map(ReadingDto::id).toList());
    }

    @Test
    void readsTheReadingsServiceJsonFormat() throws Exception {
        String json = """
                {"content":[{"id":"6750a1f2c3","stationId":"1","horodatage":"2026-12-03T10:00:00Z",
                "temperature":22.4,"humidite":61.0,"pression":1014.0,"vitesseVent":18.0,
                "precipitation":0.2,"region":"Tunis","statut":"VALIDE"}],
                "page":0,"size":100,"totalElements":1,"totalPages":1}
                """;

        ReadingsPage page = new ObjectMapper().registerModule(new JavaTimeModule())
                .readValue(json, ReadingsPage.class);

        assertEquals(1, page.totalPages());
        assertEquals(new ReadingDto("6750a1f2c3", "1", Instant.parse("2026-12-03T10:00:00Z"),
                22.4, 61.0, 1014.0, 18.0, 0.2), page.content().get(0));
    }

    private static ReadingDto reading(String id, double temperature) {
        return new ReadingDto(id, "1", Instant.parse("2026-12-03T10:00:00Z"),
                temperature, 60.0, 1014.0, 10.0, 0.0);
    }
}
