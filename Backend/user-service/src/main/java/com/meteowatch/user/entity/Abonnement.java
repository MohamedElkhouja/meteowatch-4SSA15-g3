package com.meteowatch.user.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "abonnements",
        uniqueConstraints = @UniqueConstraint(columnNames = {"utilisateurId", "region", "canal"}))
public class Abonnement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long utilisateurId;

    @Column(nullable = false)
    private String region;

    /** VERT, JAUNE, ORANGE ou ROUGE : l'abonne est prevenu a partir de ce niveau. */
    @Column(nullable = false)
    private String niveauMin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CanalNotification canal;

    @Column(nullable = false)
    private boolean actif = true;

    public Abonnement() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getNiveauMin() { return niveauMin; }
    public void setNiveauMin(String niveauMin) { this.niveauMin = niveauMin; }

    public CanalNotification getCanal() { return canal; }
    public void setCanal(CanalNotification canal) { this.canal = canal; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
}
