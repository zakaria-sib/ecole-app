package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.emsi.ecole.exception.AuthentificationException;
import ma.emsi.ecole.service.AuthService;
import ma.emsi.ecole.service.UtilisateurConnecte;
import ma.emsi.ecole.util.CsrfUtil;
import ma.emsi.ecole.util.LimiteurTentatives;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

@WebServlet(name = "LoginServlet", urlPatterns = "/login")
public class LoginServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(LoginServlet.class.getName());
    private static final String VUE = "/WEB-INF/views/login.jsp";

    /*
     * Le paramètre "motif" choisit un message PRÉDÉFINI : la valeur reçue n'est jamais affichée telle quelle
     * (pas de réflexion de saisie utilisateur dans la page).
     */
    private static final Map<String, String> MESSAGES = Map.of(
            "desactive", "Votre compte a été désactivé.",
            "expiree", "Votre session a expiré. Veuillez vous reconnecter.",
            "deconnecte", "Vous êtes déconnecté.");

    /** Code HTTP 429 "Too Many Requests" (pas de constante dans HttpServletResponse). */
    private static final int TROP_DE_REQUETES = 429;

    private final AuthService authService = new AuthService();
    // Une seule instance de servlet -> un seul limiteur partagé par toutes les requêtes
    private final LimiteurTentatives limiteur = new LimiteurTentatives(Clock.systemUTC());

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Optional<UtilisateurConnecte> dejaConnecte = Sessions.utilisateur(req);
        if (dejaConnecte.isPresent()) {
            resp.sendRedirect(Sessions.accueil(req, dejaConnecte.get()));
            return;
        }
        String motif = req.getParameter("motif");
        if (motif != null) {
            req.setAttribute("info", MESSAGES.get(motif));   // null si motif inconnu : rien n'est affiché
        }
        req.getRequestDispatcher(VUE).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        String motDePasse = req.getParameter("motDePasse");
        // Adresse de la connexion TCP. Jamais l'en-tête X-Forwarded-For : le client peut l'inventer.
        String ip = req.getRemoteAddr();

        // Anti force brute : vérifié AVANT BCrypt -> une tentative trop rapide ne teste aucun mot de passe
        long attente = limiteur.secondesAvantTentative(email, ip);
        if (attente > 0) {
            LOG.warning("Tentative de connexion freinée (" + attente + " s) pour « " + pourJournal(email)
                    + " » depuis " + ip);
            resp.setStatus(TROP_DE_REQUETES);
            resp.setHeader("Retry-After", String.valueOf(attente));
            req.setAttribute("erreur", "Trop de tentatives de connexion. Réessayez dans " + attente + " seconde(s).");
            req.setAttribute("email", email);
            req.getRequestDispatcher(VUE).forward(req, resp);
            return;
        }
        try {
            UtilisateurConnecte utilisateur = authService.authentifier(email, motDePasse);
            limiteur.succes(email);

            // Anti fixation de session : l'ancienne session (et son identifiant) est détruite,
            // une NOUVELLE session avec un nouvel identifiant et un nouveau jeton CSRF est créée.
            HttpSession ancienne = req.getSession(false);
            if (ancienne != null) {
                ancienne.invalidate();
            }
            HttpSession session = req.getSession(true);
            session.setAttribute(Sessions.UTILISATEUR, utilisateur);
            CsrfUtil.nouveauJeton(session);

            LOG.info("Connexion réussie : " + utilisateur + " depuis " + req.getRemoteAddr());
            resp.sendRedirect(Sessions.accueil(req, utilisateur));   // Post-Redirect-Get
        } catch (AuthentificationException e) {
            // Jamais le mot de passe dans les logs ; l'email est nettoyé (anti-injection de lignes dans le journal)
            limiteur.echec(email, ip);
            LOG.warning("Échec de connexion pour « " + pourJournal(email) + " » depuis " + ip);
            req.setAttribute("erreur", e.getMessage());
            req.setAttribute("email", email);   // re-affiché échappé par <c:out>
            req.getRequestDispatcher(VUE).forward(req, resp);
        }
    }

    private static String pourJournal(String valeur) {
        if (valeur == null) {
            return "";
        }
        String nettoyee = valeur.replaceAll("[\\r\\n\\t]", "_");
        return nettoyee.length() > 120 ? nettoyee.substring(0, 120) + "…" : nettoyee;
    }
}
