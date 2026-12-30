package com.meteowatch.user.controller;

import com.meteowatch.user.dto.*;
import com.meteowatch.user.service.AbonnementService;
import com.meteowatch.user.service.FavorisService;
import com.meteowatch.user.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** L'identite vient toujours du JWT : aucune URI ne prend l'identifiant d'un utilisateur. */
@Tag(name = "Utilisateurs", description = "Profil, villes favorites et abonnements aux alertes")
@RestController
@RequestMapping("/api/users")
public class UtilisateurController {

    private final UtilisateurService utilisateurs;
    private final FavorisService favoris;
    private final AbonnementService abonnements;

    public UtilisateurController(UtilisateurService utilisateurs,
                                 FavorisService favoris,
                                 AbonnementService abonnements) {
        this.utilisateurs = utilisateurs;
        this.favoris = favoris;
        this.abonnements = abonnements;
    }

    // ---- Profil ----

    @Operation(summary = "Mon profil, cree au premier appel depuis le jeton")
    @GetMapping("/me")
    public ProfilResponse profil(@AuthenticationPrincipal Jwt jwt) {
        return ProfilResponse.from(utilisateurs.courant(jwt));
    }

    @Operation(summary = "Modifier mon profil")
    @ApiResponse(responseCode = "200", description = "Profil modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @PutMapping("/me")
    public ProfilResponse modifierProfil(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfilRequest req) {
        return utilisateurs.modifier(jwt, req);
    }

    // ---- Villes favorites ----

    @Operation(summary = "Mes villes favorites")
    @GetMapping("/me/favorites")
    public List<VilleFavoriteResponse> favoris(@AuthenticationPrincipal Jwt jwt) {
        return favoris.lister(idCourant(jwt));
    }

    @Operation(summary = "Ajouter une ville favorite")
    @ApiResponse(responseCode = "201", description = "Ville ajoutee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "409", description = "Ville deja favorite", content = @Content)
    @PostMapping("/me/favorites")
    @ResponseStatus(HttpStatus.CREATED)
    public VilleFavoriteResponse ajouterFavori(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody VilleFavoriteRequest req) {
        return favoris.ajouter(idCourant(jwt), req);
    }

    @Operation(summary = "Retirer une ville favorite")
    @ApiResponse(responseCode = "204", description = "Ville retiree")
    @ApiResponse(responseCode = "404", description = "Ville absente des favoris", content = @Content)
    @DeleteMapping("/me/favorites/{ville}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirerFavori(@AuthenticationPrincipal Jwt jwt, @PathVariable String ville) {
        favoris.retirer(idCourant(jwt), ville);
    }

    // ---- Abonnements ----

    @Operation(summary = "Mes abonnements")
    @GetMapping("/me/subscriptions")
    public List<AbonnementResponse> abonnements(@AuthenticationPrincipal Jwt jwt) {
        return abonnements.lister(idCourant(jwt));
    }

    @Operation(summary = "M'abonner aux alertes d'une region")
    @ApiResponse(responseCode = "201", description = "Abonnement cree")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "409", description = "Abonnement deja existant (region et canal)", content = @Content)
    @PostMapping("/me/subscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    public AbonnementResponse creerAbonnement(@AuthenticationPrincipal Jwt jwt,
                                              @Valid @RequestBody AbonnementRequest req) {
        return abonnements.creer(idCourant(jwt), req);
    }

    @Operation(summary = "Modifier un de mes abonnements")
    @ApiResponse(responseCode = "200", description = "Abonnement modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "404", description = "Abonnement introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Abonnement deja existant (region et canal)", content = @Content)
    @PutMapping("/me/subscriptions/{id}")
    public AbonnementResponse modifierAbonnement(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                 @Valid @RequestBody AbonnementRequest req) {
        return abonnements.modifier(idCourant(jwt), id, req);
    }

    @Operation(summary = "Supprimer un de mes abonnements")
    @ApiResponse(responseCode = "204", description = "Abonnement supprime")
    @ApiResponse(responseCode = "404", description = "Abonnement introuvable", content = @Content)
    @DeleteMapping("/me/subscriptions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerAbonnement(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        abonnements.supprimer(idCourant(jwt), id);
    }

    // ---- Appel interne et administration ----

    @Operation(summary = "Abonnes actifs d'une region (appel interne de notification-service)",
            description = "Avec un niveau, ne garde que les abonnements dont niveauMin est inferieur ou egal.")
    @SecurityRequirements
    @GetMapping("/subscribers")
    public List<AbonneResponse> abonnes(
            @Parameter(example = "Nord") @RequestParam @NotBlank String region,
            @Parameter(description = "VERT, JAUNE, ORANGE ou ROUGE", example = "ORANGE")
            @RequestParam(required = false) @Pattern(regexp = "VERT|JAUNE|ORANGE|ROUGE") String niveau) {
        return abonnements.abonnes(region, niveau);
    }

    @Operation(summary = "Tous les utilisateurs avec leurs abonnements (admin)")
    @ApiResponse(responseCode = "200", description = "Liste des utilisateurs")
    @ApiResponse(responseCode = "403", description = "Role admin requis", content = @Content)
    @GetMapping
    public List<UtilisateurResponse> lister() {
        return utilisateurs.lister();
    }

    private Long idCourant(Jwt jwt) {
        return utilisateurs.courant(jwt).getId();
    }
}
