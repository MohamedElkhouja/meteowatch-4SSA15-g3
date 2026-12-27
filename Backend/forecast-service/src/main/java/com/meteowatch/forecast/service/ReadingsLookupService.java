package com.meteowatch.forecast.service;

import com.meteowatch.forecast.client.ReadingsClient;
import com.meteowatch.forecast.dto.ReadingDto;
import com.meteowatch.forecast.dto.ReadingsPage;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReadingsLookupService {

    private static final Logger logger = LoggerFactory.getLogger(ReadingsLookupService.class);

    private static final int PAGE_SIZE = 100;

    private final ReadingsClient readingsClient;

    public ReadingsLookupService(ReadingsClient readingsClient) {
        this.readingsClient = readingsClient;
    }

    public List<ReadingDto> findReadings(Long stationId, LocalDate date) {
        String from = date.atStartOfDay(ZoneOffset.UTC).toInstant().toString();
        // Inclusive bound: stop just before midnight so the next day's first reading is excluded.
        String to = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1).toString();
        try {
            List<ReadingDto> readings = new ArrayList<>();
            int page = 0;
            ReadingsPage result;
            do {
                result = readingsClient.findReadings(stationId, from, to, page, PAGE_SIZE);
                readings.addAll(result.content());
                page++;
            } while (page < result.totalPages());
            return readings;
        } catch (FeignException exception) {
            logger.warn("readings-service unavailable for station {} on {}; comparison will omit readings",
                    stationId, date, exception);
            return List.of();
        }
    }
}
