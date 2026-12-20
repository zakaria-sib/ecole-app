package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.service.EnseignantService;
import ma.emsi.ecole.service.MatiereService;
import ma.emsi.ecole.service.UtilisateurService;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * CRUD des enseignants + affectation de leurs matières.
 *  GET  /admin/enseignants, /nouveau, /modifier?id=, /matieres?id=
 *  POST /admin/enseignants/enregistrer, /matieres, /desactiver, /reactiver, /supprimer, /mot-de-passe
 */
@WebServlet(name = "EnseignantAdminServlet", urlPatterns = "/admin/enseignants/*")
public class EnseignantAdminServlet extends BaseServlet {

    private static final String LISTE = "/admin/enseignants";
    private static final String[] CHAMPS = {"id", "nom", "prenom", "email", "specialite"};

    private final EnseignantService enseignantService = new EnseignantService();
    private final MatiereService matiereService = new MatiereService();
    private final UtilisateurService utilisateurService = new UtilisateurService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> {
                req.setAttribute("enseignants", enseignantService.lister());
                vue(req, resp, "admin/enseignants/liste");
            }
            case "/nouveau" -> formulaire(req, resp, new HashMap<>());
            case "/modifier" -> formulaire(req, resp, valeurs(enseignantService.trouver(Parametres.id(req))));
            case "/matieres" -> {
                Enseignant enseignant = enseignantService.trouver(Parametres.id(req));
                req.setAttribute("enseignant", enseignant);
                req.setAttribute("matieres", matiereService.listerSimple());
                req.setAttribute("coches", enseignant.getMatieres().stream()
                        .map(Matiere::getId).collect(Collectors.toSet()));
                vue(req, resp, "admin/enseignants/matieres");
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
                        () -> enseignantService.definirMatieres(id, Parametres.ids(req, "matiereIds")),
                        "Matières de l'enseignant mises à jour.", LISTE);
            }
            case "/desactiver" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> enseignantService.desactiver(id),
                        "Compte enseignant désactivé (notes saisies conservées).", LISTE);
            }
            case "/reactiver" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> enseignantService.reactiver(id),
                        "Compte enseignant réactivé.", LISTE);
            }
            case "/supprimer" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> enseignantService.supprimer(id),
                        "Enseignant supprimé définitivement.", LISTE);
            }
            case "/mot-de-passe" -> {
                Long id = Parametres.id(req);
                String nouveau = req.getParameter("nouveauMotDePasse");
                executerPuisRediriger(req, resp, () -> utilisateurService.reinitialiserMotDePasse(id, nouveau),
                        "Mot de passe réinitialisé.", LISTE + "/modifier?id=" + id);
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void enregistrer(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = Parametres.longOuNull(req, "id");
        try {
            String nom = req.getParameter("nom");
            String prenom = req.getParameter("prenom");
            String email = req.getParameter("email");
            String specialite = req.getParameter("specialite");
            if (id == null) {
                enseignantService.creer(nom, prenom, email, req.getParameter("motDePasse"), specialite);
                Flash.succes(req, "Enseignant créé. Pensez à lui affecter ses matières.");
            } else {
                enseignantService.modifier(id, nom, prenom, email, specialite);
                Flash.succes(req, "Enseignant modifié.");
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
        vue(req, resp, "admin/enseignants/formulaire");
    }

    private Map<String, String> valeurs(Enseignant e) {
        Map<String, String> v = new HashMap<>();
        v.put("id", String.valueOf(e.getId()));
        v.put("nom", e.getNom());
        v.put("prenom", e.getPrenom());
        v.put("email", e.getEmail());
        v.put("specialite", e.getSpecialite());
        return v;
    }
}
