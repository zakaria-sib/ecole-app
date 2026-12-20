package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.exception.EcoleException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.service.UtilisateurConnecte;

import java.io.IOException;

/**
 * Classe mère abstraite des contrôleurs : code commun écrit une fois (héritage).
 *  - service() traduit les exceptions métier non traitées en codes HTTP (404, 403, 400) ;
 *    toute AUTRE exception remonte au conteneur -> page 500 générique (web.xml) ;
 *  - petites méthodes utilitaires : action demandée, vue, redirection, action POST + message flash.
 */
public abstract class BaseServlet extends HttpServlet {

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            super.service(req, resp);   // appelle doGet / doPost de la sous-classe (polymorphisme)
        } catch (EntiteIntrouvableException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (AccesRefuseException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (EcoleException e) {
            // Autre erreur métier non traitée par le contrôleur (ex. paramètre invalide dans une URL) :
            // c'est la requête qui est fautive -> 400, pas une erreur interne 500
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    /**
     * Id de l'utilisateur connecté, lu dans la SESSION (posé au login, non modifiable par le navigateur).
     * Les espaces enseignant et étudiant n'utilisent jamais un id d'utilisateur venant de l'URL (anti-IDOR).
     */
    protected static Long idConnecte(HttpServletRequest req) {
        return Sessions.utilisateur(req)
                .map(UtilisateurConnecte::getId)
                .orElseThrow(() -> new AccesRefuseException("Non connecté."));   // AuthFilter l'a déjà exclu
    }

    /** Partie de l'URL après le mapping "/xxx/*" : "" pour la liste, "/nouveau", "/modifier"… */
    protected String action(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        return (pathInfo == null || pathInfo.equals("/")) ? "" : pathInfo;
    }

    /** Forward vers /WEB-INF/views/{nom}.jsp */
    protected void vue(HttpServletRequest req, HttpServletResponse resp, String nom)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + nom + ".jsp").forward(req, resp);
    }

    protected void rediriger(HttpServletRequest req, HttpServletResponse resp, String chemin) throws IOException {
        resp.sendRedirect(req.getContextPath() + chemin);
    }

    /**
     * Action POST simple (désactiver, supprimer…) suivie d'une redirection (Post-Redirect-Get).
     * L'action est une lambda (Runnable) ; un refus MÉTIER (donnée invalide, suppression impossible)
     * devient un message flash d'erreur.
     * Un accès refusé ou une entité introuvable n'est PAS un refus métier : c'est une requête forgée
     * (id deviné, champ caché modifié). Ces exceptions remontent à service() -> 403 / 404, sans
     * expliquer à l'attaquant pourquoi c'est refusé.
     */
    protected void executerPuisRediriger(HttpServletRequest req, HttpServletResponse resp, Runnable action,
                                         String messageSucces, String retour) throws IOException {
        try {
            action.run();
            Flash.succes(req, messageSucces);
        } catch (AccesRefuseException | EntiteIntrouvableException e) {
            throw e;
        } catch (EcoleException e) {
            Flash.erreur(req, e.getMessage());
        }
        rediriger(req, resp, retour);
    }
}
