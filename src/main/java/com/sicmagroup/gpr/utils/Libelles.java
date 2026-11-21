package com.sicmagroup.gpr.utils;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Comparaison de libellés pour repérer les doublons : « Tribunal », « tribunal » et « Tribunal  »
 * sont le même libellé (casse, accents et espaces en trop ignorés).
 */
public final class Libelles {

    private Libelles() {
    }

    public static String normaliser(String texte) {
        if (texte == null) {
            return "";
        }
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents.replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    public static boolean memes(String a, String b) {
        String na = normaliser(a);
        return !na.isEmpty() && na.equals(normaliser(b));
    }
}
