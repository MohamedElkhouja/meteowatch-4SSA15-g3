package com.meteowatch.readings.event;

import java.time.Instant;

/** Contrat RabbitMQ émis par station-service quand une station est désactivée. */
public record StationDeactivatedEvent(Long stationId, String nom, String ville, Instant dateDesactivation) {
}
