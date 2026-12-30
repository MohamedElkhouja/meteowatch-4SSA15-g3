package com.meteowatch.user.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation OpenAPI / Swagger de user-service.
 * L'URL du serveur est relative : ouverte depuis la Gateway, les essais passent par la Gateway.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "MeteoWatch - user-service",
                version = "1.0",
                description = "Profil, villes favorites et abonnements aux alertes de l'utilisateur connecte. "
                        + "Liste complete des utilisateurs : role admin."),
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
