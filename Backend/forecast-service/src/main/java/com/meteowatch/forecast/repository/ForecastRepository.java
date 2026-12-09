package com.meteowatch.forecast.repository;

import com.meteowatch.forecast.model.Forecast;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ForecastRepository extends MongoRepository<Forecast, String> {

    Optional<Forecast> findByCityIgnoreCaseAndForecastDate(String city, LocalDate forecastDate);

    List<Forecast> findByCityIgnoreCaseOrderByForecastDateAsc(String city);

    List<Forecast> findByCityIgnoreCaseAndForecastDateGreaterThanEqualOrderByForecastDate(
            String city, LocalDate forecastDate);
}
