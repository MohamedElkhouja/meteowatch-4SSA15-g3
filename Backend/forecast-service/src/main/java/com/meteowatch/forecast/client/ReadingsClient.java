package com.meteowatch.forecast.client;

import com.meteowatch.forecast.dto.ReadingDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "readings-service")
public interface ReadingsClient {

    // TODO: readings-service has no controller source yet; this contract follows its README.
    @GetMapping("/api/readings")
    List<ReadingDto> findReadings(@RequestParam("stationId") Long stationId,
                                  @RequestParam("from") String from,
                                  @RequestParam("to") String to);
}
