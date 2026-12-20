package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Accueil étudiant (notes, moyennes, absences ajoutées en phase 7). */
@WebServlet(name = "AccueilEtudiantServlet", urlPatterns = "/etudiant/accueil")
public class AccueilEtudiantServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/etudiant/accueil.jsp").forward(req, resp);
    }
}
