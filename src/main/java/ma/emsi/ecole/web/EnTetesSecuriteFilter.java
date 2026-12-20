package ma.emsi.ecole.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * En-têtes HTTP de sécurité ajoutés à toutes les réponses (filtre n°1, déclaré dans web.xml).
 */
public class EnTetesSecuriteFilter extends HttpFilter {

    // Seules sources autorisées : l'application elle-même et le CDN Bootstrap ; aucun script inline
    private static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self' https://cdn.jsdelivr.net",
            "style-src 'self' https://cdn.jsdelivr.net",
            "img-src 'self' data:",
            "form-action 'self'",
            "frame-ancestors 'none'",
            "base-uri 'self'",
            "object-src 'none'");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        resp.setHeader("Content-Security-Policy", CSP);       // limite l'impact d'une éventuelle XSS
        resp.setHeader("X-Content-Type-Options", "nosniff");   // pas de "devinette" du type MIME
        resp.setHeader("X-Frame-Options", "DENY");             // anti-clickjacking (navigateurs anciens)
        resp.setHeader("Referrer-Policy", "same-origin");

        if (!Sessions.chemin(req).startsWith("/assets/")) {
            // Pages dynamiques : jamais en cache (bouton "Précédent" après déconnexion -> rien d'affiché)
            resp.setHeader("Cache-Control", "no-store");
        }
        chain.doFilter(req, resp);
    }
}
