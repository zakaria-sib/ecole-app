package ma.emsi.ecole.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.emsi.ecole.entity.Admin;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.service.AuthService;
import ma.emsi.ecole.service.UtilisateurConnecte;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Filtre n°3 : authentification puis autorisation par rôle, sur toutes les URL sauf /login et /assets/*.
 *  1. pas d'utilisateur en session        -> redirection vers /login ;
 *  2. compte désactivé ou supprimé entre-temps -> session invalidée, redirection vers /login ;
 *  3. /admin/*, /enseignant/*, /etudiant/* réservés au rôle correspondant -> sinon 403.
 */
public class AuthFilter extends HttpFilter {

    private static final Logger LOG = Logger.getLogger(AuthFilter.class.getName());

    /** Préfixe d'URL -> rôle exigé. */
    private static final Map<String, String> ROLE_PAR_ZONE = Map.of(
            "/admin", Admin.ROLE,
            "/enseignant", Enseignant.ROLE,
            "/etudiant", Etudiant.ROLE);

    private final AuthService authService = new AuthService();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String chemin = Sessions.chemin(req);

        if (estPublic(chemin)) {
            chain.doFilter(req, resp);
            return;
        }

        // 1. Authentification
        Optional<UtilisateurConnecte> connecte = Sessions.utilisateur(req);
        if (connecte.isEmpty()) {
            boolean expiree = req.getRequestedSessionId() != null && !req.isRequestedSessionIdValid();
            resp.sendRedirect(req.getContextPath() + "/login" + (expiree ? "?motif=expiree" : ""));
            return;
        }
        UtilisateurConnecte utilisateur = connecte.get();

        // 2. Le compte est-il toujours actif ? (une requête légère par id, à chaque requête)
        if (!authService.estToujoursActif(utilisateur.getId())) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            resp.sendRedirect(req.getContextPath() + "/login?motif=desactive");
            return;
        }

        // 3. Autorisation : le rôle exigé par la zone doit être celui de l'utilisateur
        String roleExige = roleExige(chemin);
        if (roleExige != null && !utilisateur.aLeRole(roleExige)) {
            LOG.warning("Accès refusé : " + utilisateur + " sur " + chemin);
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        chain.doFilter(req, resp);
    }

    private static boolean estPublic(String chemin) {
        return chemin.equals("/login") || chemin.startsWith("/assets/");
    }

    /** "/admin" et "/admin/..." mais pas "/administration" : on compare segment par segment. */
    private static String roleExige(String chemin) {
        return ROLE_PAR_ZONE.entrySet().stream()
                .filter(zone -> chemin.equals(zone.getKey()) || chemin.startsWith(zone.getKey() + "/"))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }
}
