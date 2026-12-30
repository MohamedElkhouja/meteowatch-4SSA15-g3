package tn.esprit.apigateway;

import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;

import reactor.core.publisher.Flux;

/**
 * Securite de l'API Gateway avec Keycloak (Atelier Keycloak Gateway + cours, slides 24-25).
 * La gateway joue le role d'OAuth2 Resource Server : elle valide le token JWT
 * emis par Keycloak (realm MeteoWatch) avant de router vers les microservices.
 * Roles client "gateway" : admin et user.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity serverHttpSecurity) {
        return serverHttpSecurity.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**").permitAll()
                        // Documentation Swagger : lecture libre, les appels API restent proteges
                        .pathMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**").permitAll()
                        // Lecture des stations et capteurs : user ou admin
                        .pathMatchers(HttpMethod.GET, "/api/stations/**", "/api/capteurs/**").hasAnyRole("user", "admin")
                        // Creation, modification, suppression : admin seulement
                        .pathMatchers("/api/stations/**", "/api/capteurs/**").hasRole("admin")
                        // Abonnes d'une region : appel interne de notification-service, jamais via la gateway
                        .pathMatchers("/api/users/subscribers").denyAll()
                        // Liste de tous les utilisateurs : admin seulement
                        .pathMatchers(HttpMethod.GET, "/api/users").hasRole("admin")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())))
                .build();
    }

    /** Lit les roles du token : resource_access -> gateway -> roles (slide 24). */
    @Bean
    public ReactiveJwtAuthenticationConverter jwtConverter() {
        ReactiveJwtAuthenticationConverter conv = new ReactiveJwtAuthenticationConverter();
        conv.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> res = jwt.getClaim("resource_access");
            if (res == null || res.get("gateway") == null) {
                return Flux.empty();
            }
            @SuppressWarnings("unchecked")
            Map<String, List<String>> client = (Map<String, List<String>>) res.get("gateway");
            return Flux.fromIterable(client.get("roles"))
                    .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r));
        });
        return conv;
    }
}
