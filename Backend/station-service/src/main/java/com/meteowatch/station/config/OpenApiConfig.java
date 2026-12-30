package com.meteowatch.station.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation OpenAPI / Swagger de station-service.
 * L'URL du serveur est relative : ouverte depuis la Gateway, les essais passent par la Gateway.
 * Le jeton JWT (Keycloak) est verifie par l'API Gateway.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "MeteoWatch - station-service",
                version = "1.0",
                description = "Gestion des stations meteo et de leurs capteurs. "
                        + "Lecture : roles user et admin. Creation, modification, desactivation : role admin."),
        servers = @Server(url = "/", description = "Serveur courant (API Gateway)"),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER))
@SecurityScheme(
        name = OpenApiConfig.BEARER,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Jeton d'acces delivre par Keycloak (realm MeteoWatch)")
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";
}
