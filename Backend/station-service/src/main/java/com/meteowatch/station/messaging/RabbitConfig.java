package com.meteowatch.station.messaging;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** Exchange commun a tous les microservices MeteoWatch. */
    public static final String EXCHANGE = "meteowatch.events";

    /** Cle de routage de l'evenement publie par ce service. */
    public static final String RK_STATION_DEACTIVATED = "station.deactivated";

    /** File de l'atelier RabbitMQ : station-service (producteur) -> notification-service (consommateur). */
    public static final String STATION_QUEUE = "stationQueue";

    @Bean
    public TopicExchange meteowatchExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /** File durable : elle survit au redemarrage de RabbitMQ. */
    @Bean
    public Queue stationQueue() {
        return new Queue(STATION_QUEUE, true);
    }
}