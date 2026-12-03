package com.example.alertesvigilanceservice.service;

import com.example.alertesvigilanceservice.dto.AlerteRequestDto;
import com.example.alertesvigilanceservice.dto.AlerteResponseDto;
import com.example.alertesvigilanceservice.entity.Alerte;
import com.example.alertesvigilanceservice.repository.AlerteRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AlerteService {

    private final AlerteRepository alerteRepository;

    public AlerteService(AlerteRepository alerteRepository) {
        this.alerteRepository = alerteRepository;
    }

    public List<AlerteResponseDto> findAll() {
        return alerteRepository.findAll().stream()
                .map(this::toResponseDto)
                .toList();
    }

    public Optional<AlerteResponseDto> findById(Long id) {
        return alerteRepository.findById(id).map(this::toResponseDto);
    }

    public AlerteResponseDto create(AlerteRequestDto request) {
        Alerte alerte = new Alerte();
        copyRequest(request, alerte);
        return toResponseDto(alerteRepository.save(alerte));
    }

    public Optional<AlerteResponseDto> update(Long id, AlerteRequestDto request) {
        return alerteRepository.findById(id)
                .map(alerte -> {
                    copyRequest(request, alerte);
                    return toResponseDto(alerteRepository.save(alerte));
                });
    }

    public boolean deleteById(Long id) {
        return alerteRepository.findById(id)
                .map(alerte -> {
                    alerteRepository.delete(alerte);
                    return true;
                })
                .orElse(false);
    }

    private void copyRequest(AlerteRequestDto request, Alerte alerte) {
        alerte.setTitre(request.titre());
        alerte.setDescription(request.description());
        alerte.setNiveau(request.niveau());
        alerte.setEmailAdmin(request.emailAdmin());
    }

    private AlerteResponseDto toResponseDto(Alerte alerte) {
        return new AlerteResponseDto(
                alerte.getId(),
                alerte.getTitre(),
                alerte.getDescription(),
                alerte.getNiveau(),
                alerte.getEmailAdmin()
        );
    }
}
