package com.meteowatch.user.dto;

import java.util.List;

/** Vue administrateur : un utilisateur et ses abonnements. */
public record UtilisateurResponse(
        Long id,
        String keycloakId,
        String nom,
        String email,
        String telephone,
        List<AbonnementResponse> abonnements
) {
}
