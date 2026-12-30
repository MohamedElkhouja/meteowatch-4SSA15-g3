package com.meteowatch.station.controller;

import com.meteowatch.station.dto.*;
import com.meteowatch.station.exception.ErreurResponse;
import com.meteowatch.station.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Stations", description = "Stations meteo et ajout de capteurs")
@ApiResponse(responseCode = "401", description = "Jeton absent ou invalide (API Gateway)", content = @Content)
@ApiResponse(responseCode = "403", description = "Role insuffisant (API Gateway)", content = @Content)
@RestController
@RequestMapping("/api/stations")
public class StationController {

    private final StationService service;

    public StationController(StationService service) {
        this.service = service;
    }

    /** GET /api/stations et GET /api/stations?ville=Tunis -> 200 */
    @Operation(summary = "Lister les stations, avec filtre facultatif par ville")
    @ApiResponse(responseCode = "200", description = "Liste des stations")
    @GetMapping
    public List<StationResponse> lister(
            @Parameter(description = "Nom de la ville", example = "Tunis")
            @RequestParam(required = false) String ville) {
        return service.lister(ville);
    }

    /** GET /api/stations/{id} -> 200 / 404 (appele par Releves et Previsions via OpenFeign) */
    @Operation(summary = "Consulter une station")
    @ApiResponse(responseCode = "200", description = "Station trouvee")
    @ApiResponse(responseCode = "404", description = "Station introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @GetMapping("/{id}")
    public StationResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    /** POST /api/stations -> 201 / 400 */
    @Operation(summary = "Creer une station (admin)")
    @ApiResponse(responseCode = "201", description = "Station creee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @PostMapping
    public ResponseEntity<StationResponse> creer(@Valid @RequestBody StationRequest req) {
        StationResponse cree = service.creer(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    /** PUT /api/stations/{id} -> 200 / 400 / 404 */
    @Operation(summary = "Modifier une station (admin)")
    @ApiResponse(responseCode = "200", description = "Station modifiee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @ApiResponse(responseCode = "404", description = "Station introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @PutMapping("/{id}")
    public StationResponse modifier(@PathVariable Long id, @Valid @RequestBody StationRequest req) {
        return service.modifier(id, req);
    }

    /** DELETE /api/stations/{id} -> 204 / 404 + evenement StationDeactivated */
    @Operation(summary = "Desactiver une station (admin)",
            description = "Suppression logique : active passe a false et StationDeactivated est publie dans RabbitMQ.")
    @ApiResponse(responseCode = "204", description = "Station desactivee")
    @ApiResponse(responseCode = "404", description = "Station introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** POST /api/stations/{id}/capteurs -> 201 / 400 / 404 */
    @Operation(summary = "Ajouter un capteur a une station (admin)")
    @ApiResponse(responseCode = "201", description = "Capteur ajoute")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @ApiResponse(responseCode = "404", description = "Station introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @PostMapping("/{id}/capteurs")
    @ResponseStatus(HttpStatus.CREATED)
    public CapteurResponse ajouterCapteur(@PathVariable Long id, @Valid @RequestBody CapteurRequest req) {
        return service.ajouterCapteur(id, req);
    }
}
