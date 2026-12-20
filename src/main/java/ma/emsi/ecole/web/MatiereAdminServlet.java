package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.service.MatiereService;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * CRUD des matières.
 *  GET  /admin/matieres, /nouveau, /modifier?id=
 *  POST /admin/matieres/enregistrer, /supprimer
 */
@WebServlet(name = "MatiereAdminServlet", urlPatterns = "/admin/matieres/*")
public class MatiereAdminServlet extends BaseServlet {

    private static final String LISTE = "/admin/matieres";
    private static final String[] CHAMPS = {"id", "code", "nom", "coefficient"};

    private final MatiereService matiereService = new MatiereService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> {
                req.setAttribute("matieres", matiereService.lister());
                vue(req, resp, "admin/matieres/liste");
            }
            case "/nouveau" -> formulaire(req, resp, new HashMap<>());
            case "/modifier" -> formulaire(req, resp, valeurs(matiereService.trouver(Parametres.id(req))));
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "/enregistrer" -> enregistrer(req, resp);
            case "/supprimer" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> matiereService.supprimer(id), "Matière supprimée.", LISTE);
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void enregistrer(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = Parametres.longOuNull(req, "id");
        try {
            String code = req.getParameter("code");
            String nom = req.getParameter("nom");
            Double coefficient = Parametres.decimalOuNull(req, "coefficient", "Coefficient");
            if (id == null) {
                matiereService.creer(code, nom, coefficient);
                Flash.succes(req, "Matière créée.");
            } else {
                matiereService.modifier(id, code, nom, coefficient);
                Flash.succes(req, "Matière modifiée.");
            }
            rediriger(req, resp, LISTE);
        } catch (DonneeInvalideException e) {
            req.setAttribute("erreur", e.getMessage());
            formulaire(req, resp, Parametres.copier(req, CHAMPS));
        }
    }

    private void formulaire(HttpServletRequest req, HttpServletResponse resp, Map<String, String> valeurs)
            throws ServletException, IOException {
        req.setAttribute("form", valeurs);
        vue(req, resp, "admin/matieres/formulaire");
    }

    private Map<String, String> valeurs(Matiere m) {
        Map<String, String> v = new HashMap<>();
        v.put("id", String.valueOf(m.getId()));
        v.put("code", m.getCode());
        v.put("nom", m.getNom());
        // Affichage à la française : 1,5
        v.put("coefficient", String.valueOf(m.getCoefficient()).replace('.', ',').replaceAll(",0$", ""));
        return v;
    }
}
