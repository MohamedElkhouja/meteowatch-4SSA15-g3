package com.meteowatch.forecast.messaging;

import com.meteowatch.forecast.model.Forecast;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class ForecastEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(ForecastEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ForecastEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishForecastsRefreshed(String city, List<Forecast> forecasts) {
        List<ForecastRefreshedEvent.ForecastDay> forecastDays = forecasts.stream()
                .map(forecast -> new ForecastRefreshedEvent.ForecastDay(
                        forecast.getForecastDate(),
                        forecast.getTempMin(),
                        forecast.getTempMax(),
                        forecast.getPrecipitation(),
                        forecast.getWindSpeed()))
                .toList();
        ForecastRefreshedEvent event =
                new ForecastRefreshedEvent(city, forecastDays, Instant.now());

        try {
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.RK_FORECAST_REFRESHED,
                    event);
            logger.info("Published forecast.refreshed event for city {}", city);
        } catch (AmqpException exception) {
            logger.warn("RabbitMQ unavailable; forecast.refreshed event for {} was not published: {}",
                    city, exception.getMessage());
        }
    }
}
