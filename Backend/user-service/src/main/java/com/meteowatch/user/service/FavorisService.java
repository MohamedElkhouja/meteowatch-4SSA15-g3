package com.meteowatch.user.service;

import com.meteowatch.user.dto.VilleFavoriteRequest;
import com.meteowatch.user.dto.VilleFavoriteResponse;
import com.meteowatch.user.entity.VilleFavorite;
import com.meteowatch.user.exception.ConflitException;
import com.meteowatch.user.exception.ResourceNotFoundException;
import com.meteowatch.user.repository.VilleFavoriteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class FavorisService {

    private final VilleFavoriteRepository repository;

    public FavorisService(VilleFavoriteRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<VilleFavoriteResponse> lister(Long utilisateurId) {
        return repository.findByUtilisateurIdOrderById(utilisateurId).stream()
                .map(VilleFavoriteResponse::from).toList();
    }

    public VilleFavoriteResponse ajouter(Long utilisateurId, VilleFavoriteRequest req) {
        String ville = req.ville().trim();
        if (repository.findByUtilisateurIdAndVilleIgnoreCase(utilisateurId, ville).isPresent()) {
            throw new ConflitException(ville + " est deja dans les villes favorites");
        }
        VilleFavorite favorite = new VilleFavorite();
        favorite.setUtilisateurId(utilisateurId);
        favorite.setVille(ville);
        return VilleFavoriteResponse.from(repository.save(favorite));
    }

    public void retirer(Long utilisateurId, String ville) {
        repository.delete(repository.findByUtilisateurIdAndVilleIgnoreCase(utilisateurId, ville.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Ville favorite " + ville + " introuvable")));
    }
}
