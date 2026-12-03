package com.example.alertesvigilanceservice.dto;

public record AlerteRequestDto(
        String titre,
        String description,
        String niveau,
        String emailAdmin
) {
}
