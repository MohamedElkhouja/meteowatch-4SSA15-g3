package tn.esprit.apigateway;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@RestController
public class AlertesFallbackController {

    @GetMapping("/fallback/alertes")
    public Mono<ResponseEntity<Map<String, Object>>> alertesFallback() {
        return Mono.just(ResponseEntity.ok(Map.of(
                "message", "Service Alertes temporairement indisponible",
                "degraded", true
        )));
    }
}
