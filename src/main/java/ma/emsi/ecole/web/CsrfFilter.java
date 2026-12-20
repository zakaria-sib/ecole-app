package ma.emsi.ecole.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.emsi.ecole.util.CsrfUtil;

import java.io.IOException;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Filtre n°2 : vérifie le jeton CSRF de toute requête qui modifie l'état (POST, PUT, PATCH, DELETE)
 * et met le jeton à disposition des JSP (attribut de requête "csrfJeton") pour les formulaires.
 */
public class CsrfFilter extends HttpFilter {

    private static final Logger LOG = Logger.getLogger(CsrfFilter.class.getName());
    private static final Set<String> METHODES_SURES = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        if (Sessions.chemin(req).startsWith("/assets/")) {
            chain.doFilter(req, resp);          // fichiers statiques : ni session ni jeton
            return;
        }

        if (!METHODES_SURES.contains(req.getMethod())) {
            HttpSession session = req.getSession(false);
            if (session == null) {
                // Session expirée (ou jamais ouverte) : on renvoie vers la connexion, rien n'est exécuté
                resp.sendRedirect(req.getContextPath() + "/login?motif=expiree");
                return;
            }
            String attendu = (String) session.getAttribute(CsrfUtil.ATTRIBUT_SESSION);
            if (!CsrfUtil.estValide(attendu, req.getParameter(CsrfUtil.PARAMETRE))) {
                LOG.warning("Jeton CSRF absent ou invalide : " + req.getMethod() + " " + Sessions.chemin(req)
                        + " depuis " + req.getRemoteAddr());
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }

        // Disponible dans les JSP via ${csrfJeton} (balise <e:csrf/>)
        req.setAttribute(CsrfUtil.ATTRIBUT_SESSION, CsrfUtil.jeton(req.getSession()));
        chain.doFilter(req, resp);
    }
}
