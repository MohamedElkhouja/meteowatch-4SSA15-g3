package com.meteowatch.forecast.client;

import com.meteowatch.forecast.dto.ReadingsPage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "readings-service")
public interface ReadingsClient {

    /** Paginated; both bounds are inclusive and size is limited to 100 by readings-service. */
    @GetMapping("/api/releves")
    ReadingsPage findReadings(@RequestParam("stationId") Long stationId,
                              @RequestParam("from") String from,
                              @RequestParam("to") String to,
                              @RequestParam("page") int page,
                              @RequestParam("size") int size);
}
