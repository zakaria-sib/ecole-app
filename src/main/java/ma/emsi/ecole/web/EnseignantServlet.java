package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.service.AbsenceService;
import ma.emsi.ecole.service.EspaceEnseignantService;
import ma.emsi.ecole.service.FeuilleClasse;
import ma.emsi.ecole.service.NoteService;
import ma.emsi.ecole.service.UtilisateurConnecte;

import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Espace enseignant.
 *  GET  /enseignant/accueil                          ses couples (classe, matière)
 *  GET  /enseignant/notes?classeId=&matiereId=&type=  formulaire de saisie (une case par étudiant actif)
 *  GET  /enseignant/absences?classeId=&matiereId=     saisie + historique des absences
 *  GET  /enseignant/moyennes?classeId=&matiereId=     moyennes de la classe
 *  POST /enseignant/notes, /absences, /absences/justification, /absences/supprimer
 *
 * L'enseignant est TOUJOURS celui de la session, jamais un paramètre ; les ids de classe, matière,
 * étudiant reçus sont re-vérifiés par les services (AccesRefuseException -> 403 dans BaseServlet).
 */
@WebServlet(name = "EnseignantServlet", urlPatterns = "/enseignant/*")
public class EnseignantServlet extends BaseServlet {

    private final EspaceEnseignantService espaceService = new EspaceEnseignantService();
    private final NoteService noteService = new NoteService();
    private final AbsenceService absenceService = new AbsenceService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> rediriger(req, resp, "/enseignant/accueil");
            case "/accueil" -> {
                req.setAttribute("affectations", espaceService.affectations(moi(req)));
                vue(req, resp, "enseignant/accueil");
            }
            case "/notes" -> pageNotes(req, resp, Parametres.typeNote(req, TypeNote.CONTROLE));
            case "/absences" -> pageAbsences(req, resp);
            case "/moyennes" -> {
                req.setAttribute("feuille", feuille(req));
                vue(req, resp, "enseignant/moyennes");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "/notes" -> enregistrerNotes(req, resp);
            case "/absences" -> enregistrerAbsence(req, resp);
            case "/absences/justification" -> {
                Long absenceId = Parametres.id(req);
                boolean justifiee = "true".equals(req.getParameter("justifiee"));
                executerPuisRediriger(req, resp,
                        () -> absenceService.changerJustification(moi(req), absenceId, justifiee),
                        justifiee ? "Absence marquée justifiée." : "Absence marquée non justifiée.",
                        retourAbsences(req));
            }
            case "/absences/supprimer" -> {
                Long absenceId = Parametres.id(req);
                executerPuisRediriger(req, resp, () -> absenceService.supprimer(moi(req), absenceId),
                        "Absence supprimée.", retourAbsences(req));
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    // ---------------------------------------------------------------- notes

    private void pageNotes(HttpServletRequest req, HttpServletResponse resp, TypeNote type)
            throws ServletException, IOException {
        req.setAttribute("feuille", feuille(req));
        req.setAttribute("type", type);
        req.setAttribute("types", TypeNote.values());
        vue(req, resp, "enseignant/notes");
    }

    private void enregistrerNotes(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Long classeId = Parametres.id(req, "classeId");
        Long matiereId = Parametres.id(req, "matiereId");
        TypeNote type = Parametres.typeNote(req, null);
        // Champs "note_<id étudiant>" -> texte saisi ; une case vide = note inchangée
        Map<Long, String> saisies = Parametres.valeursIndexees(req, "note_");
        try {
            Map<Long, Double> notes = new HashMap<>();   // HashMap : accepte les valeurs null (cases vides)
            saisies.forEach((etudiantId, texte) -> notes.put(etudiantId, nombreOuNull(texte)));

            int nb = noteService.saisirNotesClasse(moi(req), classeId, matiereId, type, notes);
            Flash.succes(req, nb == 0 ? "Aucune note modifiée (toutes les cases étaient vides)."
                    : nb + " note(s) enregistrée(s).");
            rediriger(req, resp, "/enseignant/notes?classeId=" + classeId + "&matiereId=" + matiereId
                    + "&type=" + type);
        } catch (DonneeInvalideException e) {             // NoteInvalideException comprise (sous-classe)
            req.setAttribute("erreur", e.getMessage() + " Aucune note n'a été enregistrée.");
            req.setAttribute("saisies", saisies);           // ré-affichage de ce qui a été tapé
            pageNotes(req, resp, type == null ? TypeNote.CONTROLE : type);
        }
    }

    private static Double nombreOuNull(String texte) {
        if (texte.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(texte.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new DonneeInvalideException("« " + texte + " » n'est pas une note valide.");
        }
    }

    // ---------------------------------------------------------------- absences

    private void pageAbsences(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long classeId = Parametres.id(req, "classeId");
        Long matiereId = Parametres.id(req, "matiereId");
        req.setAttribute("feuille", espaceService.feuille(moi(req), classeId, matiereId));
        req.setAttribute("absences", absenceService.absencesClasseMatiere(moi(req), classeId, matiereId));
        req.setAttribute("aujourdhui", LocalDate.now().toString());
        vue(req, resp, "enseignant/absences");
    }

    private void enregistrerAbsence(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Long classeId = Parametres.id(req, "classeId");
        Long matiereId = Parametres.id(req, "matiereId");
        try {
            Long etudiantId = Parametres.longOuNull(req, "etudiantId");
            if (etudiantId == null) {
                throw new DonneeInvalideException("Choisissez un étudiant.");
            }
            absenceService.enregistrer(moi(req), classeId, etudiantId, matiereId,
                    Parametres.dateOuNull(req, "date"), req.getParameter("justifiee") != null,
                    req.getParameter("motif"));
            Flash.succes(req, "Absence enregistrée.");
            rediriger(req, resp, retourAbsences(req));
        } catch (DonneeInvalideException e) {
            req.setAttribute("erreur", e.getMessage());
            req.setAttribute("form", Parametres.copier(req, "etudiantId", "date", "justifiee", "motif"));
            pageAbsences(req, resp);
        }
    }

    private static String retourAbsences(HttpServletRequest req) {
        return "/enseignant/absences?classeId=" + Parametres.id(req, "classeId")
                + "&matiereId=" + Parametres.id(req, "matiereId");
    }

    // ---------------------------------------------------------------- commun

    private FeuilleClasse feuille(HttpServletRequest req) {
        return espaceService.feuille(moi(req), Parametres.id(req, "classeId"), Parametres.id(req, "matiereId"));
    }

    /** Id de l'enseignant connecté. AuthFilter garantit déjà la session et le rôle. */
    private static Long moi(HttpServletRequest req) {
        return Sessions.utilisateur(req)
                .map(UtilisateurConnecte::getId)
                .orElseThrow(() -> new AccesRefuseException("Non connecté."));
    }
}
