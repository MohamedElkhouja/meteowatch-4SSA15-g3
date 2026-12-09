package com.example.alertesvigilanceservice.service;

import com.example.alertesvigilanceservice.dto.AlerteRequestDto;
import com.example.alertesvigilanceservice.dto.AlerteResponseDto;
import com.example.alertesvigilanceservice.entity.Alerte;
import com.example.alertesvigilanceservice.entity.StatutAlerte;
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
        return findAll(null);
    }

    /** Toutes les alertes, ou seulement celles du statut demandé. */
    public List<AlerteResponseDto> findAll(StatutAlerte statut) {
        return alerteRepository.findAll().stream()
                .filter(alerte -> statut == null || alerte.getStatut() == statut)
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

    /** Modifie le contenu de l'alerte ; le statut ne change qu'avec {@link #cloturer(Long)}. */
    public Optional<AlerteResponseDto> update(Long id, AlerteRequestDto request) {
        return alerteRepository.findById(id)
                .map(alerte -> {
                    copyRequest(request, alerte);
                    return toResponseDto(alerteRepository.save(alerte));
                });
    }

    /**
     * Clôture une alerte ouverte.
     *
     * @return l'alerte clôturée, ou vide si elle n'existe pas
     * @throws AlerteDejaClotureeException si elle était déjà clôturée
     */
    public Optional<AlerteResponseDto> cloturer(Long id) {
        return alerteRepository.findById(id)
                .map(alerte -> {
                    if (!alerte.cloturer()) {
                        throw new AlerteDejaClotureeException(id);
                    }
                    return toResponseDto(alerteRepository.save(alerte));
                });
    }

    /**
     * Rouvre une alerte clôturée : elle repasse à OUVERTE et perd sa date de clôture.
     *
     * @return l'alerte rouverte, ou vide si elle n'existe pas
     * @throws AlerteDejaOuverteException si elle était déjà ouverte
     */
    public Optional<AlerteResponseDto> rouvrir(Long id) {
        return alerteRepository.findById(id)
                .map(alerte -> {
                    if (!alerte.rouvrir()) {
                        throw new AlerteDejaOuverteException(id);
                    }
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
                alerte.getEmailAdmin(),
                alerte.getStatut(),
                alerte.getDateCreation(),
                alerte.getDateCloture()
        );
    }
}
