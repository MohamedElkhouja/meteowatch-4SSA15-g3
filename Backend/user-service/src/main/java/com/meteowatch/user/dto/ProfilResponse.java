package com.meteowatch.user.dto;

import com.meteowatch.user.entity.Utilisateur;

public record ProfilResponse(Long id, String keycloakId, String nom, String email, String telephone) {

    public static ProfilResponse from(Utilisateur u) {
        return new ProfilResponse(u.getId(), u.getKeycloakId(), u.getNom(), u.getEmail(), u.getTelephone());
    }
}
