package com.meteowatch.forecast.client;

import com.meteowatch.forecast.dto.StationDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "station-service")
public interface StationClient {

    @GetMapping("/api/stations")
    List<StationDto> findStationsByCity(@RequestParam("ville") String city);
}
