package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.service.Bulletin;
import ma.emsi.ecole.service.BulletinCsv;
import ma.emsi.ecole.service.BulletinService;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/**
 * Espace étudiant.
 *  GET /etudiant/accueil       notes par matière, moyennes, absences
 *  GET /etudiant/bulletin.csv  téléchargement du bulletin
 *
 * Aucun paramètre n'est lu : l'étudiant est TOUJOURS celui de la session. Un ?id=… ajouté à l'URL
 * est simplement ignoré, il est donc impossible d'obtenir le bulletin d'un autre (anti-IDOR).
 */
@WebServlet(name = "EtudiantServlet", urlPatterns = "/etudiant/*")
public class EtudiantServlet extends BaseServlet {

    private final BulletinService bulletinService = new BulletinService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> rediriger(req, resp, "/etudiant/accueil");
            case "/accueil" -> {
                req.setAttribute("bulletin", bulletinService.bulletin(idConnecte(req)));
                vue(req, resp, "etudiant/accueil");
            }
            case "/bulletin.csv" -> exporterCsv(req, resp);
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void exporterCsv(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // 1) Tout lire AVANT d'écrire : si la base échoue, la réponse n'est pas encore commencée
        //    et l'utilisateur reçoit la page d'erreur normale, pas un fichier tronqué.
        Bulletin bulletin = bulletinService.bulletin(idConnecte(req));

        // 2) En-têtes : téléchargement (attachment) avec un nom de fichier assaini, jamais mis en cache
        resp.setContentType("text/csv");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"" + BulletinCsv.nomFichier(bulletin.getMatricule()) + "\"");
        resp.setHeader("Cache-Control", "no-store");

        // 3) java.io : flux d'octets de la réponse -> OutputStreamWriter (UTF-8) -> BufferedWriter.
        //    try-with-resources : le flux est vidé (flush) et fermé même en cas d'exception.
        try (Writer sortie = new BufferedWriter(
                new OutputStreamWriter(resp.getOutputStream(), StandardCharsets.UTF_8))) {
            BulletinCsv.ecrire(bulletin, sortie);
        }
    }
}
