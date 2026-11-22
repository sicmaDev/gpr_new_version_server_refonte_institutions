package com.sicmagroup.gpr.domain.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solution provisoire (bouton « Sauvegarder ») d'une réclamation ou d'une dénonciation.
 * Plusieurs versions par dossier ; chacune n'est visible que par la personne qui l'a sauvegardée.
 * Toutes les versions du dossier sont effacées quand il est traité.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "gps_brouillon_solution", indexes = {
        @Index(name = "idx_brouillon_claim_user", columnList = "claimId,userId")
})
public class BrouillonSolution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long claimId;

    private Long userId;

    @Column(columnDefinition = "TEXT")
    private String contenu;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    private LocalDateTime createdAt;
}
