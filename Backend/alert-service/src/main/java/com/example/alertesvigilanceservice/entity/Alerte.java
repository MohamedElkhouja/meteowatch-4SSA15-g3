package com.example.alertesvigilanceservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "alertes")
public class Alerte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String titre;

    @Column
    private String description;

    @Column
    private String niveau;

    @Column
    private String emailAdmin;

    /** Les lignes existantes reçoivent OUVERTE quand la colonne est ajoutée (ddl-auto=update). */
    @Enumerated(EnumType.STRING)
    @Column(length = 20, columnDefinition = "varchar(20) default 'OUVERTE'")
    private StatutAlerte statut = StatutAlerte.OUVERTE;

    @Column
    private LocalDateTime dateCreation;

    @Column
    private LocalDateTime dateCloture;

    public Alerte() {
    }

    @PrePersist
    void avantCreation() {
        if (statut == null) {
            statut = StatutAlerte.OUVERTE;
        }
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }

    /** Clôture l'alerte. Renvoie false si elle était déjà clôturée. */
    public boolean cloturer() {
        if (getStatut() == StatutAlerte.CLOTUREE) {
            return false;
        }
        statut = StatutAlerte.CLOTUREE;
        dateCloture = LocalDateTime.now();
        return true;
    }

    /** Rouvre une alerte clôturée (le danger revient). Renvoie false si elle était déjà ouverte. */
    public boolean rouvrir() {
        if (getStatut() == StatutAlerte.OUVERTE) {
            return false;
        }
        statut = StatutAlerte.OUVERTE;
        dateCloture = null;
        return true;
    }

    public StatutAlerte getStatut() {
        return statut == null ? StatutAlerte.OUVERTE : statut;
    }

    public void setStatut(StatutAlerte statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDateTime getDateCloture() {
        return dateCloture;
    }

    public void setDateCloture(LocalDateTime dateCloture) {
        this.dateCloture = dateCloture;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getNiveau() {
        return niveau;
    }

    public void setNiveau(String niveau) {
        this.niveau = niveau;
    }

    public String getEmailAdmin() {
        return emailAdmin;
    }

    public void setEmailAdmin(String emailAdmin) {
        this.emailAdmin = emailAdmin;
    }
}
