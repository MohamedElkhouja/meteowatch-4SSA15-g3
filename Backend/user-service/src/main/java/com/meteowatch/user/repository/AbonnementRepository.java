package com.meteowatch.user.repository;

import com.meteowatch.user.entity.Abonnement;
import com.meteowatch.user.entity.CanalNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AbonnementRepository extends JpaRepository<Abonnement, Long> {

    List<Abonnement> findByUtilisateurIdOrderById(Long utilisateurId);

    /** L'identifiant du proprietaire fait partie de la recherche : pas d'acces aux donnees d'un autre. */
    Optional<Abonnement> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    Optional<Abonnement> findByUtilisateurIdAndRegionIgnoreCaseAndCanal(
            Long utilisateurId, String region, CanalNotification canal);

    List<Abonnement> findByRegionIgnoreCaseAndActifTrueOrderById(String region);
}
