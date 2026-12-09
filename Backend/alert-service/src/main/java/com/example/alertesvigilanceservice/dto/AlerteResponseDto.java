package com.example.alertesvigilanceservice.dto;

public record AlerteResponseDto(
        Long id,
        String titre,
        String description,
        String niveau,
        String emailAdmin
) {
}
