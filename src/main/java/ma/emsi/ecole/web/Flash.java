package ma.emsi.ecole.web;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

/**
 * Message "flash" : posé en session juste avant une redirection (Post-Redirect-Get),
 * affiché UNE fois par la page suivante (entete.jspf) puis supprimé.
 */
public final class Flash implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final String ATTRIBUT = "flash";

    private final String type;      // classe d'alerte Bootstrap : success ou danger
    private final String message;

    private Flash(String type, String message) {
        this.type = type;
        this.message = message;
    }

    public static void succes(HttpServletRequest req, String message) {
        req.getSession().setAttribute(ATTRIBUT, new Flash("success", message));
    }

    public static void erreur(HttpServletRequest req, String message) {
        req.getSession().setAttribute(ATTRIBUT, new Flash("danger", message));
    }

    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
