package com.sicmagroup.gpr.service.claim;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sicmagroup.gpr.domain.model.BrouillonSolution;
import com.sicmagroup.gpr.domain.model.Claim;
import com.sicmagroup.gpr.repository.BrouillonSolutionRepository;
import com.sicmagroup.gpr.repository.ClaimRepository;

import lombok.RequiredArgsConstructor;

/**
 * Solutions provisoires multiples (bouton « Sauvegarder »), réservées à leur auteur.
 */
@Service
@RequiredArgsConstructor
public class BrouillonSolutionService {

    public static final int MAXIMUM_PAR_PERSONNE = 10;

    private final BrouillonSolutionRepository repository;
    private final ClaimRepository claimRepository;

    /** Versions de la personne pour ce dossier (la plus récente d'abord). */
    @Transactional
    public List<BrouillonSolution> lister(Long claimId, Long userId) throws Exception {
        reprendreAncienBrouillon(claimId, userId);
        return repository.findByClaimIdAndUserIdOrderByCreatedAtDesc(claimId, userId);
    }

    /** Nouvelle version (10 au plus par personne et par dossier). */
    @Transactional
    public BrouillonSolution ajouter(Long claimId, Long userId, String contenu, String commentaire) throws Exception {
        claimRepository.findById(claimId).orElseThrow(() -> new Exception("Dossier introuvable"));
        boolean vide = (contenu == null || contenu.isBlank()) && (commentaire == null || commentaire.isBlank());
        if (vide) {
            throw new Exception("Rien à sauvegarder : la solution et le commentaire sont vides.");
        }
        reprendreAncienBrouillon(claimId, userId);
        if (repository.countByClaimIdAndUserId(claimId, userId) >= MAXIMUM_PAR_PERSONNE) {
            throw new Exception("Vous avez déjà " + MAXIMUM_PAR_PERSONNE
                    + " solutions sauvegardées pour ce dossier : supprimez-en une avant d'en sauvegarder une nouvelle.");
        }
        return repository.save(BrouillonSolution.builder()
                .claimId(claimId)
                .userId(userId)
                .contenu(contenu == null ? "" : contenu)
                .commentaire(commentaire == null ? "" : commentaire)
                .createdAt(LocalDateTime.now())
                .build());
    }

    /** Suppression d'une version : seulement par son auteur. */
    @Transactional
    public void supprimer(Long brouillonId, Long userId) throws Exception {
        BrouillonSolution b = repository.findById(brouillonId)
                .orElseThrow(() -> new Exception("Solution sauvegardée introuvable"));
        if (!b.getUserId().equals(userId)) {
            throw new Exception("Vous ne pouvez supprimer que vos propres solutions sauvegardées.");
        }
        repository.delete(b);
    }

    /** Vrai si la solution envoyée est l'une des versions sauvegardées, sans modification. */
    public boolean estUneVersionSauvegardee(Long claimId, String contenu) {
        if (contenu == null || contenu.isBlank()) {
            return false;
        }
        String texte = contenu.trim();
        return repository.findByClaimId(claimId).stream()
                .anyMatch(b -> b.getContenu() != null && b.getContenu().trim().equals(texte));
    }

    /** Au traitement du dossier : toutes les versions sont effacées. */
    @Transactional
    public void effacerPourDossier(Long claimId) {
        repository.deleteByClaimId(claimId);
    }

    /**
     * Avant cette évolution, un dossier gardait une seule solution sauvegardée (champs du dossier) :
     * elle devient la première version de son auteur, puis ces champs sont vidés. Rien ne se perd.
     */
    private void reprendreAncienBrouillon(Long claimId, Long userId) throws Exception {
        Claim claim = claimRepository.findById(claimId).orElseThrow(() -> new Exception("Dossier introuvable"));
        boolean ancien = claim.getDraftUserId() != null && claim.getDraftUserId().equals(userId)
                && ((claim.getDraftSolution() != null && !claim.getDraftSolution().isBlank())
                    || (claim.getDraftCommentaire() != null && !claim.getDraftCommentaire().isBlank()));
        if (!ancien) {
            return;
        }
        repository.save(BrouillonSolution.builder()
                .claimId(claimId)
                .userId(userId)
                .contenu(claim.getDraftSolution() == null ? "" : claim.getDraftSolution())
                .commentaire(claim.getDraftCommentaire() == null ? "" : claim.getDraftCommentaire())
                .createdAt(claim.getDraftSavedAt() != null ? claim.getDraftSavedAt() : LocalDateTime.now())
                .build());
        claim.setDraftSolution(null);
        claim.setDraftCommentaire(null);
        claim.setDraftUserId(null);
        claim.setDraftSavedAt(null);
        claimRepository.save(claim);
    }
}
