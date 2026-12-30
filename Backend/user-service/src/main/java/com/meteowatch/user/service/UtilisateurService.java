package com.meteowatch.user.service;

import com.meteowatch.user.dto.*;
import com.meteowatch.user.entity.Abonnement;
import com.meteowatch.user.entity.Utilisateur;
import com.meteowatch.user.repository.AbonnementRepository;
import com.meteowatch.user.repository.UtilisateurRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final AbonnementRepository abonnementRepository;

    public UtilisateurService(UtilisateurRepository utilisateurRepository,
                              AbonnementRepository abonnementRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.abonnementRepository = abonnementRepository;
    }

    /**
     * Utilisateur du jeton, cree au premier appel.
     * Volontairement hors transaction : si deux premiers appels arrivent en meme temps,
     * le second echoue sur la contrainte d'unicite puis relit le profil cree par le premier.
     */
    public Utilisateur courant(Jwt jwt) {
        String keycloakId = jwt.getSubject();
        return utilisateurRepository.findByKeycloakId(keycloakId).orElseGet(() -> {
            try {
                return utilisateurRepository.saveAndFlush(depuisJeton(jwt));
            } catch (DataIntegrityViolationException ex) {
                return utilisateurRepository.findByKeycloakId(keycloakId).orElseThrow(() -> ex);
            }
        });
    }

    public ProfilResponse modifier(Jwt jwt, ProfilRequest req) {
        Utilisateur utilisateur = courant(jwt);
        utilisateur.setNom(req.nom().trim());
        utilisateur.setEmail(req.email());
        utilisateur.setTelephone(req.telephone() == null || req.telephone().isBlank() ? null : req.telephone());
        return ProfilResponse.from(utilisateurRepository.save(utilisateur));
    }

    /** Tous les utilisateurs avec leurs abonnements (admin). */
    public List<UtilisateurResponse> lister() {
        Map<Long, List<AbonnementResponse>> abonnements = abonnementRepository.findAll(Sort.by("id")).stream()
                .collect(Collectors.groupingBy(Abonnement::getUtilisateurId,
                        Collectors.mapping(AbonnementResponse::from, Collectors.toList())));
        return utilisateurRepository.findAll(Sort.by("id")).stream()
                .map(u -> new UtilisateurResponse(u.getId(), u.getKeycloakId(), u.getNom(), u.getEmail(),
                        u.getTelephone(), abonnements.getOrDefault(u.getId(), List.of())))
                .toList();
    }

    private Utilisateur depuisJeton(Jwt jwt) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setKeycloakId(jwt.getSubject());
        utilisateur.setEmail(jwt.getClaimAsString("email"));
        utilisateur.setNom(jwt.getClaimAsString("name"));
        return utilisateur;
    }
}
