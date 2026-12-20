package ma.emsi.ecole.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import ma.emsi.ecole.entity.Admin;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.service.UtilisateurConnecte;

import java.util.Map;
import java.util.Optional;

/** Accès centralisé à la session HTTP et aux pages d'accueil par rôle. */
public final class Sessions {

    /** Seul objet "utilisateur" stocké en session : immuable, sans empreinte de mot de passe. */
    public static final String UTILISATEUR = "utilisateurConnecte";

    private static final Map<String, String> ACCUEIL_PAR_ROLE = Map.of(
            Admin.ROLE, "/admin/tableau-de-bord",
            Enseignant.ROLE, "/enseignant/accueil",
            Etudiant.ROLE, "/etudiant/accueil");

    private Sessions() {
    }

    /** L'utilisateur connecté, sans créer de session s'il n'y en a pas. */
    public static Optional<UtilisateurConnecte> utilisateur(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return Optional.empty();
        }
        return Optional.ofNullable((UtilisateurConnecte) session.getAttribute(UTILISATEUR));
    }

    /** URL complète (avec le context path) de la page d'accueil du rôle. */
    public static String accueil(HttpServletRequest req, UtilisateurConnecte u) {
        return req.getContextPath() + ACCUEIL_PAR_ROLE.get(u.getRole());
    }

    /**
     * Chemin demandé, SANS le context path, tel que normalisé par le conteneur
     * (servletPath + pathInfo : les "..", "%2e", "//" sont déjà résolus -> pas de contournement par l'URL).
     */
    public static String chemin(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        return req.getServletPath() + (pathInfo == null ? "" : pathInfo);
    }
}
