package ma.emsi.ecole.exception;

/**
 * Levée quand on tente de supprimer définitivement une entité encore référencée
 * (étudiant avec des notes, matière déjà notée, classe non vide…).
 * Règle : on ne perd jamais d'historique ; pour un utilisateur, on désactive son compte à la place.
 */
public class SuppressionImpossibleException extends EcoleException {

    private static final long serialVersionUID = 1L;

    public SuppressionImpossibleException(String message) {
        super(message);
    }
}
