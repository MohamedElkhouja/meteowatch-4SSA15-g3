package com.example.alertesvigilanceservice.service;

/** Levée quand on tente de clôturer une alerte déjà clôturée (réponse HTTP 409). */
public class AlerteDejaClotureeException extends RuntimeException {

    public AlerteDejaClotureeException(Long id) {
        super("L'alerte " + id + " est déjà clôturée.");
    }
}
