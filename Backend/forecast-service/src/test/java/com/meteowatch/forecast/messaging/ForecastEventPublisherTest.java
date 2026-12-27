package com.meteowatch.forecast.messaging;

import com.meteowatch.forecast.model.Forecast;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class ForecastEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void publishesForecastRefreshedEventWithDailyForecastData() {
        Forecast forecast = new Forecast();
        forecast.setForecastDate(LocalDate.of(2026, 12, 10));
        forecast.setTempMin(10.0);
        forecast.setTempMax(20.0);
        forecast.setPrecipitation(2.5);
        forecast.setWindSpeed(12.0);

        ForecastEventPublisher publisher = new ForecastEventPublisher(rabbitTemplate);
        publisher.publishForecastsRefreshed("Tunis", List.of(forecast));

        ArgumentCaptor<ForecastRefreshedEvent> eventCaptor =
                ArgumentCaptor.forClass(ForecastRefreshedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitConfig.EXCHANGE),
                eq(RabbitConfig.RK_FORECAST_REFRESHED),
                eventCaptor.capture());

        ForecastRefreshedEvent event = eventCaptor.getValue();
        assertEquals("Tunis", event.city());
        assertNotNull(event.publishedAt());
        assertEquals(
                new ForecastRefreshedEvent.ForecastDay(
                        LocalDate.of(2026, 12, 10), 10.0, 20.0, 2.5, 12.0),
                event.forecasts().get(0));
    }

    @Test
    void keepsRefreshSuccessfulWhenRabbitMqIsUnavailable() {
        doThrow(new AmqpException("broker unavailable"))
                .when(rabbitTemplate)
                .convertAndSend(
                eq(RabbitConfig.EXCHANGE),
                eq(RabbitConfig.RK_FORECAST_REFRESHED),
                any(ForecastRefreshedEvent.class));

        ForecastEventPublisher publisher = new ForecastEventPublisher(rabbitTemplate);

        assertDoesNotThrow(() -> publisher.publishForecastsRefreshed("Tunis", List.of()));
    }
}
