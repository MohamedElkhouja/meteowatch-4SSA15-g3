package com.meteowatch.user.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "villes_favorites",
        uniqueConstraints = @UniqueConstraint(columnNames = {"utilisateurId", "ville"}))
public class VilleFavorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ville;

    @Column(nullable = false)
    private Long utilisateurId;

    public VilleFavorite() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }
}
