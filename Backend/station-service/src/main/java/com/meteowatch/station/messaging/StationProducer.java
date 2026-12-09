package com.meteowatch.station.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * Producteur RabbitMQ : envoie une notification dans la file "stationQueue"
 * a chaque creation de station. Le consommateur est notification-service.
 */
@Service
public class StationProducer {

    private static final Logger log = LoggerFactory.getLogger(StationProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public StationProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String texte) {
        // Message en texte simple (et non JSON) pour que le consommateur le recoive en String
        Message message = MessageBuilder.withBody(texte.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN)
                .setContentEncoding("UTF-8")
                .build();
        try {
            rabbitTemplate.send(RabbitConfig.STATION_QUEUE, message);
            log.info("Notification envoyee a RabbitMQ : {}", texte);
        } catch (AmqpException e) {
            // RabbitMQ arrete : la station est quand meme creee, on log seulement
            log.warn("RabbitMQ indisponible, notification non envoyee : {}", e.getMessage());
        }
    }
}