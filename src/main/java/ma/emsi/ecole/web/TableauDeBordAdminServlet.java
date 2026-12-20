package ma.emsi.ecole.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.ecole.service.TableauDeBordService;

import java.io.IOException;

/** Tableau de bord administrateur : compteurs et moyenne de chaque classe. */
@WebServlet(name = "TableauDeBordAdminServlet", urlPatterns = "/admin/tableau-de-bord")
public class TableauDeBordAdminServlet extends BaseServlet {

    private final TableauDeBordService tableauDeBordService = new TableauDeBordService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("tb", tableauDeBordService.calculer());
        vue(req, resp, "admin/tableau-de-bord");
    }
}
