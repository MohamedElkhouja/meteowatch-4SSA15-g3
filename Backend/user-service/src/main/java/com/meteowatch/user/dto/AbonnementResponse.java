package com.meteowatch.user.dto;

import com.meteowatch.user.entity.Abonnement;
import com.meteowatch.user.entity.CanalNotification;

public record AbonnementResponse(Long id, String region, String niveauMin, CanalNotification canal, boolean actif) {

    public static AbonnementResponse from(Abonnement a) {
        return new AbonnementResponse(a.getId(), a.getRegion(), a.getNiveauMin(), a.getCanal(), a.isActif());
    }
}
