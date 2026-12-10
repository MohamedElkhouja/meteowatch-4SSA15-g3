package com.example.alertesvigilanceservice.messaging;

import java.time.LocalDateTime;

/** Evenement publie quand une alerte est declenchee (creee). */
public record AlertTriggeredEvent(Long alerteId, String titre, String description, String niveau,
                                  String statut, LocalDateTime dateCreation) {
}
