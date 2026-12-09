package com.meteowatch.forecast.service;

import com.meteowatch.forecast.client.ReadingsClient;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadingsLookupServiceTest {

    @Mock
    private ReadingsClient readingsClient;

    @Test
    void returnsNoReadingsWhenReadingsServiceIsDown() {
        when(readingsClient.findReadings(1L, "2026-12-03T00:00:00Z", "2026-12-04T00:00:00Z"))
                .thenThrow(org.mockito.Mockito.mock(FeignException.class));
        ReadingsLookupService lookupService = new ReadingsLookupService(readingsClient);

        List<?> readings = lookupService.findReadings(1L, LocalDate.of(2026, 12, 3));

        assertTrue(readings.isEmpty());
    }
}
