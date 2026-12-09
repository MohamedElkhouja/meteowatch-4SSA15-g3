package com.example.alertesvigilanceservice.service;

import com.example.alertesvigilanceservice.dto.AlerteResponseDto;
import com.example.alertesvigilanceservice.entity.Alerte;
import com.example.alertesvigilanceservice.entity.StatutAlerte;
import com.example.alertesvigilanceservice.repository.AlerteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlerteServiceTest {

    private AlerteRepository repository;
    private AlerteService service;

    @BeforeEach
    void setUp() {
        repository = mock(AlerteRepository.class);
        when(repository.save(any(Alerte.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service = new AlerteService(repository);
    }

    private static Alerte alerte(long id, StatutAlerte statut) {
        Alerte a = new Alerte();
        a.setId(id);
        a.setTitre("Vents violents");
        a.setStatut(statut);
        return a;
    }

    @Test
    void cloturerPasseLAlerteEnClotureeAvecUneDate() {
        when(repository.findById(1L)).thenReturn(Optional.of(alerte(1, StatutAlerte.OUVERTE)));

        AlerteResponseDto dto = service.cloturer(1L).orElseThrow();

        assertEquals(StatutAlerte.CLOTUREE, dto.statut());
        assertNotNull(dto.dateCloture());
    }

    @Test
    void cloturerUneAlerteDejaClotureeLeveUneErreur() {
        when(repository.findById(2L)).thenReturn(Optional.of(alerte(2, StatutAlerte.CLOTUREE)));

        assertThrows(AlerteDejaClotureeException.class, () -> service.cloturer(2L));
        verify(repository, never()).save(any());
    }

    @Test
    void cloturerUneAlerteInconnueRenvoieVide() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(service.cloturer(99L).isEmpty());
    }

    @Test
    void rouvrirRepasseLAlerteEnOuverteEtEffaceLaDateDeCloture() {
        Alerte cloturee = alerte(5, StatutAlerte.OUVERTE);
        cloturee.cloturer();
        when(repository.findById(5L)).thenReturn(Optional.of(cloturee));

        AlerteResponseDto dto = service.rouvrir(5L).orElseThrow();

        assertEquals(StatutAlerte.OUVERTE, dto.statut());
        assertNull(dto.dateCloture());
    }

    @Test
    void rouvrirUneAlerteDejaOuverteLeveUneErreur() {
        when(repository.findById(6L)).thenReturn(Optional.of(alerte(6, StatutAlerte.OUVERTE)));

        assertThrows(AlerteDejaOuverteException.class, () -> service.rouvrir(6L));
        verify(repository, never()).save(any());
    }

    @Test
    void rouvrirUneAlerteInconnueRenvoieVide() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(service.rouvrir(99L).isEmpty());
    }

    @Test
    void uneAncienneAlerteSansStatutEstConsidereeOuverte() {
        when(repository.findAll()).thenReturn(List.of(alerte(3, null), alerte(4, StatutAlerte.CLOTUREE)));

        List<AlerteResponseDto> ouvertes = service.findAll(StatutAlerte.OUVERTE);

        assertEquals(1, ouvertes.size());
        assertEquals(3L, ouvertes.get(0).id());
        assertEquals(StatutAlerte.OUVERTE, ouvertes.get(0).statut());
    }
}
