package ma.emsi.ecole.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * OUTIL DE TEST, jamais livré : ce fichier est dans src/test, donc absent du .war.
 * Chargé seulement par : .\mvnw.cmd jetty:run "-Djetty.testScope=true"
 *
 * Simule une panne imprévue (exception non métier) pour vérifier que la page 500 est générique :
 * le message ci-dessous, volontairement "sensible", ne doit JAMAIS apparaître dans la réponse HTTP.
 */
@WebServlet(name = "PanneServlet", urlPatterns = "/dev/panne")
public class PanneServlet extends HttpServlet {

    public static final String MARQUEUR = "MARQUEUR-SECRET-7f3a jdbc:postgresql://localhost/ecole_db password=xyz";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        throw new IllegalStateException(MARQUEUR);
    }
}
