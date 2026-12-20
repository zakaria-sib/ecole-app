package ma.emsi.ecole.util;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Mise en forme des cellules CSV pour Excel en français :
 *  - séparateur ';' (Excel FR attend ';', la virgule étant le séparateur décimal) ;
 *  - nombres avec virgule décimale (12,50) ;
 *  - fichier en UTF-8 précédé du BOM (sinon Excel lit les accents en Windows-1252 : "Ã©" au lieu de "é") ;
 *  - lignes terminées par CRLF (RFC 4180).
 *
 * Sécurité : injection de formule (CSV injection). Excel exécute une cellule qui commence par
 * = + - @ (ou tabulation / retour chariot), ex. =HYPERLINK("http://pirate","Cliquez ici").
 * Toute cellule de TEXTE qui commence par un de ces caractères est préfixée d'une apostrophe :
 * Excel l'affiche alors comme du texte et ne l'évalue pas.
 */
public final class Csv {

    public static final String SEPARATEUR = ";";
    public static final String FIN_LIGNE = "\r\n";
    public static final char BOM = '\uFEFF';

    private static final String DEBUTS_DANGEREUX = "=+-@\t\r";

    private Csv() {
    }

    /** Cellule de texte (donnée saisie par un utilisateur) : neutralisée puis, si besoin, entre guillemets. */
    public static String texte(String valeur) {
        if (valeur == null || valeur.isEmpty()) {
            return "";
        }
        String cellule = valeur;
        // 1) Neutraliser AVANT de mettre entre guillemets : Excel évalue aussi "=..." entre guillemets
        if (DEBUTS_DANGEREUX.indexOf(cellule.charAt(0)) >= 0) {
            cellule = "'" + cellule;
        }
        // 2) Guillemets si la valeur contient le séparateur, un guillemet ou un saut de ligne ("" = un ")
        if (cellule.contains(SEPARATEUR) || cellule.contains("\"") || cellule.contains("\n") || cellule.contains("\r")) {
            cellule = "\"" + cellule.replace("\"", "\"\"") + "\"";
        }
        return cellule;
    }

    /** Nombre au format français à 2 décimales ("12,50") ; null -> cellule vide. */
    public static String nombre(Double valeur) {
        return valeur == null ? "" : String.format(Locale.FRANCE, "%.2f", valeur);
    }

    /** Assemble des cellules DÉJÀ mises en forme (par texte() ou nombre()) en une ligne terminée par CRLF. */
    public static String ligne(String... cellules) {
        return Arrays.stream(cellules).collect(Collectors.joining(SEPARATEUR)) + FIN_LIGNE;
    }
}
