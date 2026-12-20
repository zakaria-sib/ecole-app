package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Accueil enseignant (matières et classes ajoutées en phase 6). */
@WebServlet(name = "AccueilEnseignantServlet", urlPatterns = "/enseignant/accueil")
public class AccueilEnseignantServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/enseignant/accueil.jsp").forward(req, resp);
    }
}
