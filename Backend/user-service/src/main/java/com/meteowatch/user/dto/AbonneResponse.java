package com.meteowatch.user.dto;

import com.meteowatch.user.entity.CanalNotification;

/** Abonne a prevenir, lu par notification-service. */
public record AbonneResponse(String keycloakId, String email, CanalNotification canal) {
}
