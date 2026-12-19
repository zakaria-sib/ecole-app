package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Servlet de vérification du squelette (phase 1).
 * Le pattern "" (chaîne vide) correspond exactement à la racine de l'application : http://localhost:8080/
 */
@WebServlet(name = "HelloServlet", urlPatterns = {""})
public class HelloServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // Le contrôleur prépare les données...
        req.setAttribute("message", "Bienvenue dans Gestion d'École");
        req.setAttribute("dateHeure",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        req.setAttribute("javaVersion", System.getProperty("java.version"));
        req.setAttribute("serveur", getServletContext().getServerInfo());
        req.setAttribute("modules", List.of(
                "Servlet 6 (Jakarta EE 10)",
                "JSP + JSTL 3",
                "JPA / Hibernate 6.4",
                "PostgreSQL 17"));

        // ...et délègue l'affichage à la vue. Les JSP sont dans WEB-INF : inaccessibles directement par URL.
        req.getRequestDispatcher("/WEB-INF/views/index.jsp").forward(req, resp);
    }
}
