package ma.emsi.ecole.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hachage BCrypt : sel aléatoire intégré à chaque empreinte + coût réglable (lenteur volontaire
 * contre la force brute). Le mot de passe en clair n'est jamais stocké ni journalisé.
 */
public final class MotDePasseUtil {

    // 2^12 itérations : environ 0,2 à 0,5 s par hachage sur une machine modeste
    private static final int COUT = 12;

    private MotDePasseUtil() {
    }

    public static String hacher(String motDePasseClair) {
        if (motDePasseClair == null || motDePasseClair.isEmpty()) {
            throw new IllegalArgumentException("Mot de passe vide");
        }
        return BCrypt.hashpw(motDePasseClair, BCrypt.gensalt(COUT));
    }

    /** Comparaison via BCrypt.checkpw ; renvoie false (sans exception) si l'empreinte est invalide. */
    public static boolean verifier(String motDePasseClair, String empreinte) {
        if (motDePasseClair == null || empreinte == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasseClair, empreinte);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
