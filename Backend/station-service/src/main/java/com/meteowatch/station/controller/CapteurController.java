package com.meteowatch.station.controller;

import com.meteowatch.station.dto.CapteurResponse;
import com.meteowatch.station.dto.EtatCapteurRequest;
import com.meteowatch.station.exception.ErreurResponse;
import com.meteowatch.station.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Capteurs", description = "Etat des capteurs")
@ApiResponse(responseCode = "401", description = "Jeton absent ou invalide (API Gateway)", content = @Content)
@ApiResponse(responseCode = "403", description = "Role insuffisant (API Gateway)", content = @Content)
@RestController
@RequestMapping("/api/capteurs")
public class CapteurController {

    private final StationService service;

    public CapteurController(StationService service) {
        this.service = service;
    }

    /** PATCH /api/capteurs/{id}/etat -> 200 / 400 / 404 */
    @Operation(summary = "Changer l'etat d'un capteur (admin)")
    @ApiResponse(responseCode = "200", description = "Etat modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @ApiResponse(responseCode = "404", description = "Capteur introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErreurResponse.class)))
    @PatchMapping("/{id}/etat")
    public CapteurResponse changerEtat(@PathVariable Long id, @Valid @RequestBody EtatCapteurRequest req) {
        return service.changerEtatCapteur(id, req);
    }
}
