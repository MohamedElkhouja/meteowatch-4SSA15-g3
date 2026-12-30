package com.meteowatch.user.service;

import com.meteowatch.user.dto.AbonneResponse;
import com.meteowatch.user.dto.AbonnementRequest;
import com.meteowatch.user.dto.AbonnementResponse;
import com.meteowatch.user.entity.Abonnement;
import com.meteowatch.user.entity.Utilisateur;
import com.meteowatch.user.exception.ConflitException;
import com.meteowatch.user.exception.ResourceNotFoundException;
import com.meteowatch.user.repository.AbonnementRepository;
import com.meteowatch.user.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class AbonnementService {

    /** Niveaux de vigilance, du plus faible au plus grave. */
    private static final List<String> NIVEAUX = List.of("VERT", "JAUNE", "ORANGE", "ROUGE");

    private final AbonnementRepository abonnementRepository;
    private final UtilisateurRepository utilisateurRepository;

    public AbonnementService(AbonnementRepository abonnementRepository,
                             UtilisateurRepository utilisateurRepository) {
        this.abonnementRepository = abonnementRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional(readOnly = true)
    public List<AbonnementResponse> lister(Long utilisateurId) {
        return abonnementRepository.findByUtilisateurIdOrderById(utilisateurId).stream()
                .map(AbonnementResponse::from).toList();
    }

    public AbonnementResponse creer(Long utilisateurId, AbonnementRequest req) {
        Abonnement abonnement = new Abonnement();
        abonnement.setUtilisateurId(utilisateurId);
        return enregistrer(abonnement, req);
    }

    public AbonnementResponse modifier(Long utilisateurId, Long id, AbonnementRequest req) {
        return enregistrer(getAbonnement(utilisateurId, id), req);
    }

    public void supprimer(Long utilisateurId, Long id) {
        abonnementRepository.delete(getAbonnement(utilisateurId, id));
    }

    /** Abonnes actifs d'une region ; avec un niveau, seulement ceux dont niveauMin <= niveau. */
    @Transactional(readOnly = true)
    public List<AbonneResponse> abonnes(String region, String niveau) {
        List<Abonnement> abonnements = abonnementRepository
                .findByRegionIgnoreCaseAndActifTrueOrderById(region.trim()).stream()
                .filter(a -> niveau == null || NIVEAUX.indexOf(a.getNiveauMin()) <= NIVEAUX.indexOf(niveau))
                .toList();
        Map<Long, Utilisateur> utilisateurs = utilisateurRepository
                .findAllById(abonnements.stream().map(Abonnement::getUtilisateurId).distinct().toList()).stream()
                .collect(Collectors.toMap(Utilisateur::getId, Function.identity()));
        return abonnements.stream()
                .filter(a -> utilisateurs.containsKey(a.getUtilisateurId()))
                .map(a -> {
                    Utilisateur u = utilisateurs.get(a.getUtilisateurId());
                    return new AbonneResponse(u.getKeycloakId(), u.getEmail(), a.getCanal());
                })
                .toList();
    }

    private AbonnementResponse enregistrer(Abonnement abonnement, AbonnementRequest req) {
        String region = req.region().trim();
        abonnementRepository.findByUtilisateurIdAndRegionIgnoreCaseAndCanal(
                        abonnement.getUtilisateurId(), region, req.canal())
                .filter(existant -> !existant.getId().equals(abonnement.getId()))
                .ifPresent(existant -> {
                    throw new ConflitException("Abonnement deja existant : " + region + " / " + req.canal());
                });
        abonnement.setRegion(region);
        abonnement.setNiveauMin(req.niveauMin());
        abonnement.setCanal(req.canal());
        abonnement.setActif(req.actif() == null || req.actif());
        return AbonnementResponse.from(abonnementRepository.save(abonnement));
    }

    /** L'abonnement d'un autre utilisateur est traite comme inexistant (404). */
    private Abonnement getAbonnement(Long utilisateurId, Long id) {
        return abonnementRepository.findByIdAndUtilisateurId(id, utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Abonnement " + id + " introuvable"));
    }
}
