
package com.meteowatch.forecast.controller;

import com.meteowatch.forecast.model.Forecast;
import com.meteowatch.forecast.dto.ForecastComparison;
import com.meteowatch.forecast.service.ForecastService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/forecasts")
@Tag(name = "Forecasts", description = "Consultation et actualisation des previsions meteo")
public class ForecastController {

    private final ForecastService forecastService;

    public ForecastController(ForecastService forecastService) {
        this.forecastService = forecastService;
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh forecasts", description = "Fetches seven days from Open-Meteo and stores them.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Forecasts saved",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Forecast.class)))),
            @ApiResponse(responseCode = "400", description = "Missing or invalid city",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "City has no station or cached coordinates",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "502", description = "Open-Meteo unavailable",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<Forecast>> refresh(@RequestParam String city) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(forecastService.refresh(city));
    }

    @GetMapping
    @Operation(summary = "List forecasts", description = "Returns forecasts from today, ordered by date.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Forecasts found",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Forecast.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid city or days (must be 1 to 7)",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No forecasts found for city",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<Forecast> getForecasts(
            @RequestParam String city,
            @RequestParam(defaultValue = "7") int days) {
        return forecastService.getForecasts(city, days);
    }

    @GetMapping("/compare")
    @Operation(summary = "Compare forecast with readings", description = "Compares the saved forecast with actual readings when available.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Comparison returned",
                    content = @Content(schema = @Schema(implementation = ForecastComparison.class))),
            @ApiResponse(responseCode = "400", description = "Invalid city or date",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No forecast found for city and date",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ForecastComparison compare(
            @RequestParam String city,
            @RequestParam LocalDate date) {
        return forecastService.compare(city, date);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get forecast", description = "Returns a forecast by its identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Forecast found",
                    content = @Content(schema = @Schema(implementation = Forecast.class))),
            @ApiResponse(responseCode = "404", description = "Forecast not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public Forecast getForecast(@PathVariable String id) {
        return forecastService.getForecast(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete forecast", description = "Deletes a forecast by its identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Forecast deleted"),
            @ApiResponse(responseCode = "404", description = "Forecast not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> deleteForecast(@PathVariable String id) {
        forecastService.deleteForecast(id);
        return ResponseEntity.noContent().build();
    }
}
