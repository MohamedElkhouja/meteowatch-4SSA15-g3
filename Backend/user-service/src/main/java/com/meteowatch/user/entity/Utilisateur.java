package com.meteowatch.user.entity;

import jakarta.persistence.*;

/** Profil lie au compte Keycloak : aucun mot de passe n'est stocke ici. */
@Entity
@Table(name = "utilisateurs")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Claim "sub" du JWT. */
    @Column(nullable = false, unique = true, updatable = false)
    private String keycloakId;

    private String nom;

    private String email;

    private String telephone;

    public Utilisateur() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getKeycloakId() { return keycloakId; }
    public void setKeycloakId(String keycloakId) { this.keycloakId = keycloakId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
}
