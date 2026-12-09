package tn.esprit.apigateway;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

/**
 * Fallback du circuit breaker "alertesCB" : appelé par la Gateway quand
 * alertes-vigilance-service est arrêté, trop lent ou en erreur.
 * Répond 503 pour que le client (Frontend) sache que l'opération n'a pas été faite.
 */
@RestController
public class AlertesFallbackController {

    @RequestMapping("/fallback/alertes")
    public Mono<ResponseEntity<Map<String, Object>>> alertesFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "message", "Service Alertes temporairement indisponible",
                "degraded", true,
                "service", "alertes-vigilance-service",
                "timestamp", Instant.now().toString()
        )));
    }
}
