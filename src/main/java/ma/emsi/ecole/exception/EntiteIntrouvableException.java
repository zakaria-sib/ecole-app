package ma.emsi.ecole.exception;

/** Levée quand une entité demandée (par id, email…) n'existe pas en base. */
public class EntiteIntrouvableException extends EcoleException {

    private static final long serialVersionUID = 1L;

    public EntiteIntrouvableException(String entite, Object identifiant) {
        super(entite + " introuvable (" + identifiant + ")");
    }
}
