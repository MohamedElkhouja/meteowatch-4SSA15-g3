package com.meteowatch.forecast.service;

import com.meteowatch.forecast.client.ReadingsClient;
import com.meteowatch.forecast.dto.ReadingDto;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ReadingsLookupService {

    private static final Logger logger = LoggerFactory.getLogger(ReadingsLookupService.class);

    private final ReadingsClient readingsClient;

    public ReadingsLookupService(ReadingsClient readingsClient) {
        this.readingsClient = readingsClient;
    }

    public List<ReadingDto> findReadings(Long stationId, LocalDate date) {
        String from = date.atStartOfDay(ZoneOffset.UTC).toInstant().toString();
        String to = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toString();
        try {
            return readingsClient.findReadings(stationId, from, to);
        } catch (FeignException exception) {
            logger.warn("readings-service unavailable for station {} on {}; comparison will omit readings",
                    stationId, date, exception);
            return List.of();
        }
    }
}
