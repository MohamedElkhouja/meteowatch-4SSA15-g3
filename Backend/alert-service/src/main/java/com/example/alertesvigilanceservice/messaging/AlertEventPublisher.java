package com.example.alertesvigilanceservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie alert.triggered sur meteowatch.events une fois l'alerte enregistree (apres le commit) :
 * aucun message n'est envoye pour une alerte dont l'enregistrement a echoue.
 */
@Component
public class AlertEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AlertEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public AlertEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publierAlerteDeclenchee(AlertTriggeredEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RK_ALERT_TRIGGERED, event);
            log.info("Evenement AlertTriggered publie pour l'alerte {}", event.alerteId());
        } catch (AmqpException e) {
            // L'alerte reste enregistree meme si RabbitMQ est indisponible.
            log.warn("RabbitMQ indisponible, evenement non publie pour l'alerte {} : {}",
                    event.alerteId(), e.getMessage());
        }
    }
}
