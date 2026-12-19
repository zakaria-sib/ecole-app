package ma.emsi.ecole.exception;

/** Cas particulier de donnée invalide : une note hors de l'intervalle [0, 20]. */
public class NoteInvalideException extends DonneeInvalideException {

    private static final long serialVersionUID = 1L;

    private final Double valeur;

    public NoteInvalideException(Double valeur) {
        super("Note invalide (" + valeur + ") : elle doit être comprise entre 0 et 20.");
        this.valeur = valeur;
    }

    public Double getValeur() {
        return valeur;
    }
}
