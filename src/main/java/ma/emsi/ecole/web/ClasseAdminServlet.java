package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.service.ClasseService;
import ma.emsi.ecole.service.MatiereService;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * CRUD des classes + programme (matières) de chaque classe.
 *  GET  /admin/classes, /nouveau, /modifier?id=, /matieres?id=
 *  POST /admin/classes/enregistrer, /matieres, /supprimer
 */
@WebServlet(name = "ClasseAdminServlet", urlPatterns = "/admin/classes/*")
public class ClasseAdminServlet extends BaseServlet {

    private static final String LISTE = "/admin/classes";
    private static final String[] CHAMPS = {"id", "nom", "niveau", "filiere"};

    private final ClasseService classeService = new ClasseService();
    private final MatiereService matiereService = new MatiereService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> {
                req.setAttribute("classes", classeService.lister());
                req.setAttribute("effectifs", classeService.nombreEtudiantsParClasse());
                vue(req, resp, "admin/classes/liste");
            }
            case "/nouveau" -> formulaire(req, resp, new HashMap<>());
            case "/modifier" -> formulaire(req, resp, valeurs(classeService.trouver(Parametres.id(req))));
            case "/matieres" -> {
                Classe classe = classeService.trouver(Parametres.id(req));
                req.setAttribute("classe", classe);
                req.setAttribute("matieres", matiereService.listerSimple());
                req.setAttribute("coches", classe.getMatieres().stream()
                        .map(Matiere::getId).collect(Collectors.toSet()));
                vue(req, resp, "admin/classes/matieres");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "/enregistrer" -> enregistrer(req, resp);
            case "/matieres" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp,
                        () -> classeService.definirMatieres(id, Parametres.ids(req, "matiereIds")),
                        "Programme de la classe mis à jour.", LISTE);
            }
            case "/supprimer" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> classeService.supprimer(id), "Classe supprimée.", LISTE);
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void enregistrer(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = Parametres.longOuNull(req, "id");
        try {
            String nom = req.getParameter("nom");
            String niveau = req.getParameter("niveau");
            String filiere = req.getParameter("filiere");
            if (id == null) {
                classeService.creer(nom, niveau, filiere);
                Flash.succes(req, "Classe créée. Définissez maintenant son programme (matières).");
            } else {
                classeService.modifier(id, nom, niveau, filiere);
                Flash.succes(req, "Classe modifiée.");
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
        vue(req, resp, "admin/classes/formulaire");
    }

    private Map<String, String> valeurs(Classe c) {
        Map<String, String> v = new HashMap<>();
        v.put("id", String.valueOf(c.getId()));
        v.put("nom", c.getNom());
        v.put("niveau", c.getNiveau());
        v.put("filiere", c.getFiliere());
        return v;
    }
}
