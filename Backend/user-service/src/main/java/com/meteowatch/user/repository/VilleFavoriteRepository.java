package com.meteowatch.user.repository;

import com.meteowatch.user.entity.VilleFavorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VilleFavoriteRepository extends JpaRepository<VilleFavorite, Long> {

    List<VilleFavorite> findByUtilisateurIdOrderById(Long utilisateurId);

    Optional<VilleFavorite> findByUtilisateurIdAndVilleIgnoreCase(Long utilisateurId, String ville);
}
