package com.example.alertesvigilanceservice.controller;

import com.example.alertesvigilanceservice.dto.AlerteRequestDto;
import com.example.alertesvigilanceservice.dto.AlerteResponseDto;
import com.example.alertesvigilanceservice.service.AlerteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/alertes")
@Tag(name = "Alertes", description = "Gestion des alertes de vigilance")
public class AlerteController {

    private final AlerteService alerteService;

    public AlerteController(AlerteService alerteService) {
        this.alerteService = alerteService;
    }

    @GetMapping
    @Operation(summary = "Récupérer toutes les alertes")
    @ApiResponse(responseCode = "200", description = "Liste des alertes récupérée")
    public ResponseEntity<List<AlerteResponseDto>> findAll() {
        return ResponseEntity.ok(alerteService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une alerte par son identifiant")
    @ApiResponse(responseCode = "200", description = "Alerte récupérée",
            content = @Content(schema = @Schema(implementation = AlerteResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Alerte introuvable",
            content = @Content)
    public ResponseEntity<AlerteResponseDto> findById(@PathVariable Long id) {
        return alerteService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Créer une alerte")
    @ApiResponse(responseCode = "201", description = "Alerte créée",
            content = @Content(schema = @Schema(implementation = AlerteResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content)
    public ResponseEntity<AlerteResponseDto> create(@RequestBody AlerteRequestDto request) {
        AlerteResponseDto created = alerteService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une alerte")
    @ApiResponse(responseCode = "200", description = "Alerte modifiée",
            content = @Content(schema = @Schema(implementation = AlerteResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content)
    @ApiResponse(responseCode = "404", description = "Alerte introuvable",
            content = @Content)
    public ResponseEntity<AlerteResponseDto> update(
            @PathVariable Long id,
            @RequestBody AlerteRequestDto request
    ) {
        return alerteService.update(id, request)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une alerte")
    @ApiResponse(responseCode = "204", description = "Alerte supprimée",
            content = @Content)
    @ApiResponse(responseCode = "404", description = "Alerte introuvable",
            content = @Content)
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        if (!alerteService.deleteById(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
