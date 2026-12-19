package ma.emsi.ecole.exception;

/** Levée quand l'utilisateur n'a pas le droit d'effectuer l'opération demandée. */
public class AccesRefuseException extends EcoleException {

    private static final long serialVersionUID = 1L;

    public AccesRefuseException(String message) {
        super(message);
    }
}
