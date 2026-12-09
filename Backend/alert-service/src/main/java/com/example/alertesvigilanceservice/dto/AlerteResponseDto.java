package com.example.alertesvigilanceservice.dto;

import com.example.alertesvigilanceservice.entity.StatutAlerte;

import java.time.LocalDateTime;

public record AlerteResponseDto(
        Long id,
        String titre,
        String description,
        String niveau,
        String emailAdmin,
        StatutAlerte statut,
        LocalDateTime dateCreation,
        LocalDateTime dateCloture
) {
}
