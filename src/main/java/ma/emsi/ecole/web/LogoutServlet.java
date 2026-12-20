package ma.emsi.ecole.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Déconnexion en POST uniquement (avec jeton CSRF vérifié par CsrfFilter) :
 * un lien ou une image piégés sur un autre site ne peuvent pas déconnecter l'utilisateur.
 * Un GET reçoit "405 Method Not Allowed" (doGet non redéfini).
 */
@WebServlet(name = "LogoutServlet", urlPatterns = "/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();   // supprime l'utilisateur ET le jeton CSRF côté serveur
        }
        resp.sendRedirect(req.getContextPath() + "/login?motif=deconnecte");
    }
}
