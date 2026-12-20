package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.service.ClasseService;
import ma.emsi.ecole.service.EtudiantService;
import ma.emsi.ecole.service.UtilisateurService;

import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * CRUD des étudiants (zone /admin, rôle vérifié par AuthFilter).
 *  GET  /admin/etudiants[?classeId=]        liste (filtrable par classe)
 *  GET  /admin/etudiants/nouveau             formulaire de création
 *  GET  /admin/etudiants/modifier?id=        formulaire de modification
 *  POST /admin/etudiants/enregistrer         création ou modification
 *  POST /admin/etudiants/desactiver|reactiver|supprimer|mot-de-passe
 */
@WebServlet(name = "EtudiantAdminServlet", urlPatterns = "/admin/etudiants/*")
public class EtudiantAdminServlet extends BaseServlet {

    private static final String LISTE = "/admin/etudiants";
    private static final String[] CHAMPS = {"id", "nom", "prenom", "email", "matricule", "dateNaissance", "classeId"};

    private final EtudiantService etudiantService = new EtudiantService();
    private final ClasseService classeService = new ClasseService();
    private final UtilisateurService utilisateurService = new UtilisateurService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> {
                Long classeId = Parametres.longOuNull(req, "classeId");
                req.setAttribute("etudiants", etudiantService.lister(classeId));
                req.setAttribute("classes", classeService.listerSimple());
                req.setAttribute("classeId", classeId);
                vue(req, resp, "admin/etudiants/liste");
            }
            case "/nouveau" -> formulaire(req, resp, new HashMap<>());
            case "/modifier" -> formulaire(req, resp, valeurs(etudiantService.trouver(Parametres.id(req))));
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "/enregistrer" -> enregistrer(req, resp);
            case "/desactiver" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> etudiantService.desactiver(id),
                        "Compte étudiant désactivé (notes et absences conservées).", LISTE);
            }
            case "/reactiver" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> etudiantService.reactiver(id), "Compte étudiant réactivé.", LISTE);
            }
            case "/supprimer" -> {
                Long id = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> etudiantService.supprimer(id),
                        "Étudiant supprimé définitivement.", LISTE);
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
            String matricule = req.getParameter("matricule");
            LocalDate dateNaissance = Parametres.dateOuNull(req, "dateNaissance");
            Long classeId = Parametres.longOuNull(req, "classeId");
            if (id == null) {
                etudiantService.creer(nom, prenom, email, req.getParameter("motDePasse"),
                        matricule, dateNaissance, classeId);
                Flash.succes(req, "Étudiant créé.");
            } else {
                etudiantService.modifier(id, nom, prenom, email, matricule, dateNaissance, classeId);
                Flash.succes(req, "Étudiant modifié.");
            }
            rediriger(req, resp, LISTE);
        } catch (DonneeInvalideException e) {
            // Ré-affichage du formulaire avec la saisie (jamais le mot de passe) et le message d'erreur
            req.setAttribute("erreur", e.getMessage());
            formulaire(req, resp, Parametres.copier(req, CHAMPS));
        }
    }

    private void formulaire(HttpServletRequest req, HttpServletResponse resp, Map<String, String> valeurs)
            throws ServletException, IOException {
        req.setAttribute("form", valeurs);
        req.setAttribute("classes", classeService.listerSimple());
        vue(req, resp, "admin/etudiants/formulaire");
    }

    private Map<String, String> valeurs(Etudiant e) {
        Map<String, String> v = new HashMap<>();
        v.put("id", String.valueOf(e.getId()));
        v.put("nom", e.getNom());
        v.put("prenom", e.getPrenom());
        v.put("email", e.getEmail());
        v.put("matricule", e.getMatricule());
        v.put("dateNaissance", e.getDateNaissance() == null ? "" : e.getDateNaissance().toString());
        v.put("classeId", e.getClasse() == null ? "" : String.valueOf(e.getClasse().getId()));
        v.put("actif", String.valueOf(e.isActif()));
        return v;
    }
}
