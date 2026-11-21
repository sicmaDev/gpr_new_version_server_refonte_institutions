package com.sicmagroup.gpr.service.claim;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.sicmagroup.gpr.repository.ClaimRepository;
import com.sicmagroup.gpr.repository.SuggestionRepository;

import lombok.RequiredArgsConstructor;

/**
 * Code client d'une plainte ou d'une suggestion (« REC-4c12 », « DEN-… », « SUG-… »), donné au client pour
 * suivre son dossier. Il était tiré au hasard sans vérifier qu'il était libre : avec 4 caractères (65 536
 * possibilités), deux dossiers finissaient par avoir le même code et la recherche par code client échouait.
 * On vérifie maintenant qu'il n'existe ni dans les plaintes ni dans les suggestions (un dossier converti garde
 * son code). Le format court est gardé ; s'il devient difficile de trouver un code libre, on allonge d'un caractère.
 */
@Component
@RequiredArgsConstructor
public class CodeClientGenerator {

    private static final int ESSAIS_PAR_LONGUEUR = 20;
    private static final int LONGUEUR_MAX = 32;

    private final ClaimRepository claimRepository;
    private final SuggestionRepository suggestionRepository;

    /** @param prefixe « REC », « DEN » ou « SUG » */
    public String nouveau(String prefixe) {
        for (int longueur = 4; longueur <= LONGUEUR_MAX; longueur++) {
            for (int essai = 0; essai < ESSAIS_PAR_LONGUEUR; essai++) {
                String code = prefixe + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, longueur);
                if (estLibre(code)) {
                    return code;
                }
            }
        }
        throw new IllegalStateException("Aucun code client libre trouvé");
    }

    private boolean estLibre(String code) {
        return !claimRepository.existsByCodeClient(code) && !suggestionRepository.existsByCodeClient(code);
    }
}
