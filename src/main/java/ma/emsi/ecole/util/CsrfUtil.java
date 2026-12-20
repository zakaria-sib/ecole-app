package ma.emsi.ecole.util;

import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Jeton anti-CSRF "synchronizer token" : une valeur aléatoire par session, recopiée dans chaque formulaire POST.
 * Un site tiers peut faire envoyer un formulaire par le navigateur de la victime (avec son cookie),
 * mais il ne peut pas lire ce jeton : sa requête est donc rejetée.
 */
public final class CsrfUtil {

    public static final String ATTRIBUT_SESSION = "csrfJeton";
    public static final String PARAMETRE = "_csrf";

    private static final SecureRandom ALEATOIRE = new SecureRandom();   // générateur cryptographique

    private CsrfUtil() {
    }

    /** Jeton de la session, créé au premier appel (256 bits aléatoires, encodés en Base64 URL). */
    public static String jeton(HttpSession session) {
        String jeton = (String) session.getAttribute(ATTRIBUT_SESSION);
        if (jeton == null) {
            jeton = nouveauJeton(session);
        }
        return jeton;
    }

    public static String nouveauJeton(HttpSession session) {
        byte[] octets = new byte[32];
        ALEATOIRE.nextBytes(octets);
        String jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        session.setAttribute(ATTRIBUT_SESSION, jeton);
        return jeton;
    }

    /** Comparaison en temps constant (MessageDigest.isEqual) : pas de fuite d'information par le temps de réponse. */
    public static boolean estValide(String attendu, String recu) {
        if (attendu == null || recu == null) {
            return false;
        }
        return MessageDigest.isEqual(attendu.getBytes(StandardCharsets.UTF_8), recu.getBytes(StandardCharsets.UTF_8));
    }
}
