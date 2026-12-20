package ma.emsi.ecole.web;

import jakarta.servlet.http.HttpServletRequest;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Conversion des paramètres HTTP (toujours des chaînes) vers les types Java.
 * Une valeur mal formée devient une exception métier explicite, jamais une NumberFormatException (erreur 500).
 */
public final class Parametres {

    private Parametres() {
    }

    /** Identifiant d'URL : absent ou non numérique -> 404 (la ressource "n'existe pas"). */
    public static Long id(HttpServletRequest req) {
        return id(req, "id");
    }

    /** Identifiant obligatoire de nom quelconque (classeId, matiereId…) : absent ou invalide -> 404. */
    public static Long id(HttpServletRequest req, String nom) {
        Long id = longOuNull(req, nom);
        if (id == null) {
            throw new EntiteIntrouvableException("Ressource", "identifiant absent");
        }
        return id;
    }

    /** Type de note (CONTROLE / EXAMEN) ; absent -> valeur par défaut, inconnu -> DonneeInvalideException. */
    public static TypeNote typeNote(HttpServletRequest req, TypeNote parDefaut) {
        String valeur = req.getParameter("type");
        if (valeur == null || valeur.isBlank()) {
            return parDefaut;
        }
        try {
            return TypeNote.valueOf(valeur.trim());
        } catch (IllegalArgumentException e) {
            throw new DonneeInvalideException("Type de note inconnu.");
        }
    }

    /**
     * Champs nommés prefixe + id ("note_12", "note_15"…) -> Map<id, valeur saisie>, triée par id.
     * Un suffixe non numérique (formulaire falsifié) -> 404, comme un id d'URL invalide.
     */
    public static Map<Long, String> valeursIndexees(HttpServletRequest req, String prefixe) {
        return req.getParameterMap().entrySet().stream()
                .filter(champ -> champ.getKey().startsWith(prefixe))
                .collect(Collectors.toMap(
                        champ -> identifiant(champ.getKey().substring(prefixe.length())),
                        champ -> champ.getValue()[0].trim(),
                        (premiere, doublon) -> premiere,
                        TreeMap::new));
    }

    private static Long identifiant(String texte) {
        try {
            return Long.valueOf(texte);
        } catch (NumberFormatException e) {
            throw new EntiteIntrouvableException("Ressource", "identifiant invalide");
        }
    }

    public static Long longOuNull(HttpServletRequest req, String nom) {
        String valeur = req.getParameter(nom);
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valeur.trim());
        } catch (NumberFormatException e) {
            throw new EntiteIntrouvableException("Ressource", "identifiant invalide");
        }
    }

    /** Champ <input type="date"> (format ISO yyyy-MM-dd) ; vide -> null. */
    public static LocalDate dateOuNull(HttpServletRequest req, String nom) {
        String valeur = req.getParameter(nom);
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valeur.trim());
        } catch (DateTimeParseException e) {
            throw new DonneeInvalideException("Date invalide.");
        }
    }

    /** Nombre décimal ; la virgule française est acceptée ("1,5"). Vide -> null. */
    public static Double decimalOuNull(HttpServletRequest req, String nom, String libelle) {
        String valeur = req.getParameter(nom);
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(valeur.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new DonneeInvalideException("« " + libelle + " » doit être un nombre.");
        }
    }

    /** Cases à cocher de même nom -> ensemble d'identifiants (vide si aucune case cochée). */
    public static Set<Long> ids(HttpServletRequest req, String nom) {
        String[] valeurs = req.getParameterValues(nom);
        if (valeurs == null) {
            return Set.of();
        }
        try {
            return Arrays.stream(valeurs)
                    .map(String::trim)
                    .map(Long::valueOf)
                    .collect(Collectors.toSet());
        } catch (NumberFormatException e) {
            throw new DonneeInvalideException("Sélection invalide.");
        }
    }

    /** Copie des champs saisis, pour ré-afficher le formulaire tel quel après une erreur de validation. */
    public static Map<String, String> copier(HttpServletRequest req, String... noms) {
        Map<String, String> valeurs = new HashMap<>();
        for (String nom : noms) {
            valeurs.put(nom, req.getParameter(nom));
        }
        return valeurs;
    }
}
