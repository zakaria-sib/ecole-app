package ma.emsi.ecole.exception;

/** Levée quand une donnée saisie ne respecte pas les règles de validation (champ vide, email déjà pris…). */
public class DonneeInvalideException extends EcoleException {

    private static final long serialVersionUID = 1L;

    public DonneeInvalideException(String message) {
        super(message);
    }
}
