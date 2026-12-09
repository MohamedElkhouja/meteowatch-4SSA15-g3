package com.example.alertesvigilanceservice.service;

/** Levée quand on tente de rouvrir une alerte qui est déjà ouverte (réponse HTTP 409). */
public class AlerteDejaOuverteException extends RuntimeException {

    public AlerteDejaOuverteException(Long id) {
        super("L'alerte " + id + " est déjà ouverte.");
    }
}
