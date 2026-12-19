package ma.emsi.ecole.exception;

/**
 * Racine des exceptions métier de l'application.
 * Non vérifiée (RuntimeException) car :
 *  - elle traverse des lambdas (Function.apply ne peut pas lever d'exception vérifiée) ;
 *  - c'est la convention de JPA (PersistenceException est elle aussi non vérifiée).
 * Les contrôleurs l'attrapent pour afficher un message clair à l'utilisateur.
 */
public class EcoleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EcoleException(String message) {
        super(message);
    }

    public EcoleException(String message, Throwable cause) {
        super(message, cause);
    }
}
