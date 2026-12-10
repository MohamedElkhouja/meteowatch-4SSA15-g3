package com.example.alertesvigilanceservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** Exchange commun a tous les microservices MeteoWatch (meme declaration que station-service). */
    public static final String EXCHANGE = "meteowatch.events";

    /** Cle de routage de l'evenement publie par ce service. */
    public static final String RK_ALERT_TRIGGERED = "alert.triggered";

    @Bean
    public TopicExchange meteowatchExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** JSON avec les dates en ISO-8601 (chaine) et non en nombre epoch. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
