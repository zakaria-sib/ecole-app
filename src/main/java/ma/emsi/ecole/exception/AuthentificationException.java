package ma.emsi.ecole.exception;

/** Échec de connexion. Le message reste volontairement générique (pas d'indice sur l'existence du compte). */
public class AuthentificationException extends EcoleException {

    private static final long serialVersionUID = 1L;

    public AuthentificationException(String message) {
        super(message);
    }
}
