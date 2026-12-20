package ma.emsi.ecole.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Racine de l'application ("" = exactement "/") : renvoie chacun vers l'accueil de son rôle.
 * AuthFilter garantit qu'un utilisateur est connecté avant d'arriver ici.
 */
@WebServlet(name = "AccueilServlet", urlPatterns = "")
public class AccueilServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String cible = Sessions.utilisateur(req)
                .map(u -> Sessions.accueil(req, u))
                .orElse(req.getContextPath() + "/login");
        resp.sendRedirect(cible);
    }
}
