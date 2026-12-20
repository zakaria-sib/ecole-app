package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Tableau de bord administrateur (compteurs et moyennes ajoutés en phase 5). */
@WebServlet(name = "TableauDeBordAdminServlet", urlPatterns = "/admin/tableau-de-bord")
public class TableauDeBordAdminServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/admin/tableau-de-bord.jsp").forward(req, resp);
    }
}
