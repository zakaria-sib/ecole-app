package ma.emsi.ecole.service;

import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.NoteInvalideException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Règles de validation des saisies, partagées par les services. */
final class Validation {

    private static final Pattern FORMAT_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    public static final double NOTE_MIN = 0;
    public static final double NOTE_MAX = 20;

    private Validation() {
    }

    /** Champ texte obligatoire : renvoie la valeur sans espaces superflus. */
    static String obligatoire(String valeur, String champ, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            throw new DonneeInvalideException("Le champ « " + champ + " » est obligatoire.");
        }
        String nettoyee = valeur.trim();
        if (nettoyee.length() > longueurMax) {
            throw new DonneeInvalideException("Le champ « " + champ + " » dépasse " + longueurMax + " caractères.");
        }
        return nettoyee;
    }

    /** Champ texte facultatif : null si vide, sinon la valeur nettoyée (longueur contrôlée). */
    static String facultatif(String valeur, String champ, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        return obligatoire(valeur, champ, longueurMax);
    }

    /** Code matière : majuscules, chiffres, tiret ou souligné (ex. "JAVA", "BDD-2"). */
    static String code(String valeur) {
        String code = obligatoire(valeur, "code", 20).toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9_-]+")) {
            throw new DonneeInvalideException("Le code ne peut contenir que des lettres, chiffres, « - » et « _ ».");
        }
        return code;
    }

    static double coefficient(Double valeur) {
        if (valeur == null || valeur.isNaN() || valeur <= 0 || valeur > 10) {
            throw new DonneeInvalideException("Le coefficient doit être un nombre strictement positif, au plus 10.");
        }
        return valeur;
    }

    /** Email normalisé (minuscules) : "Admin@EMSI.ma" et "admin@emsi.ma" sont le même compte. */
    static String email(String valeur) {
        String email = obligatoire(valeur, "email", 120).toLowerCase(Locale.ROOT);
        if (!FORMAT_EMAIL.matcher(email).matches()) {
            throw new DonneeInvalideException("Adresse email invalide.");
        }
        return email;
    }

    /** Politique minimale : 8 caractères dont au moins une lettre et un chiffre. */
    static void motDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < 8
                || motDePasse.chars().noneMatch(Character::isLetter)
                || motDePasse.chars().noneMatch(Character::isDigit)) {
            throw new DonneeInvalideException(
                    "Le mot de passe doit contenir au moins 8 caractères, dont une lettre et un chiffre.");
        }
    }

    /** Note obligatoire, dans [0, 20] ; NaN (saisie non numérique convertie) est aussi refusé. */
    static void note(Double valeur) {
        if (valeur == null || valeur.isNaN() || valeur < NOTE_MIN || valeur > NOTE_MAX) {
            throw new NoteInvalideException(valeur);
        }
    }
}
