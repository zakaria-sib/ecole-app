package ma.emsi.ecole.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protection contre la force brute sur la connexion : DÉLAI PROGRESSIF, pas de verrouillage.
 *
 * Deux compteurs d'échecs indépendants :
 *  - par email : freine l'attaque d'UN compte, même répartie sur beaucoup d'adresses IP ;
 *  - par IP    : freine le "password spraying" (un mot de passe courant essayé sur beaucoup d'emails).
 * Au-delà des échecs gratuits, la tentative suivante n'est acceptée qu'après 1 s, 2 s, 4 s, 8 s, 16 s,
 * puis 30 s au maximum. Une tentative refusée pour cause de délai n'est pas vérifiée et n'est pas comptée.
 *
 * Pourquoi pas un verrouillage du compte ? N'importe qui pourrait alors bloquer l'administrateur
 * en tapant 5 mauvais mots de passe avec son email (déni de service). Ici, au pire, il attend 30 s.
 *
 * L'horloge est injectée (java.time.Clock) : les tests avancent le temps sans attendre réellement.
 * Compteurs en mémoire (perdus au redémarrage, non partagés entre plusieurs serveurs) : suffisant ici.
 */
public final class LimiteurTentatives {

    public static final int ECHECS_GRATUITS_EMAIL = 3;
    /** Plus élevé : plusieurs étudiants peuvent partager la même IP (réseau de l'école, NAT). */
    public static final int ECHECS_GRATUITS_IP = 10;
    public static final Duration DELAI_MAX = Duration.ofSeconds(30);
    /** Un compteur sans nouvel échec depuis 15 min est oublié. */
    public static final Duration OUBLI = Duration.ofMinutes(15);
    private static final int TAILLE_AVANT_PURGE = 10_000;

    /** Nombre d'échecs et date du dernier échec, pour une clé ("email:..." ou "ip:..."). Immuable. */
    private record Compteur(int echecs, Instant dernierEchec) {
    }

    private final Clock horloge;
    // ConcurrentHashMap : plusieurs requêtes de connexion sont traitées en parallèle par le serveur
    private final Map<String, Compteur> compteurs = new ConcurrentHashMap<>();

    public LimiteurTentatives(Clock horloge) {
        this.horloge = horloge;
    }

    /** 0 si la tentative est autorisée, sinon le nombre de secondes à attendre (le plus grand des deux). */
    public long secondesAvantTentative(String email, String ip) {
        Instant maintenant = horloge.instant();
        return Math.max(attente(cleEmail(email), ECHECS_GRATUITS_EMAIL, maintenant),
                attente(cleIp(ip), ECHECS_GRATUITS_IP, maintenant));
    }

    public void echec(String email, String ip) {
        Instant maintenant = horloge.instant();
        if (compteurs.size() > TAILLE_AVANT_PURGE) {   // borne la mémoire (emails inventés en masse)
            compteurs.values().removeIf(c -> oublie(c, maintenant));
        }
        incrementer(cleEmail(email), maintenant);
        incrementer(cleIp(ip), maintenant);
    }

    /**
     * Connexion réussie : remet à zéro le compteur de l'EMAIL seulement.
     * Celui de l'IP est conservé : sinon un attaquant n'aurait qu'à se connecter régulièrement
     * à son propre compte pour effacer ses échecs sur les comptes des autres.
     */
    public void succes(String email) {
        compteurs.remove(cleEmail(email));
    }

    /** Délai après n échecs AU-DELÀ des gratuits : 1 -> 1 s, 2 -> 2 s, 3 -> 4 s… plafonné à DELAI_MAX. */
    static Duration delai(int echecsEnTrop) {
        long secondes = 1L << Math.min(echecsEnTrop - 1, 30);   // 2^(n-1)
        return Duration.ofSeconds(Math.min(secondes, DELAI_MAX.getSeconds()));
    }

    private void incrementer(String cle, Instant maintenant) {
        // merge est atomique : deux échecs simultanés ne peuvent pas "perdre" un incrément
        compteurs.merge(cle, new Compteur(1, maintenant), (ancien, premier) ->
                oublie(ancien, maintenant) ? premier : new Compteur(ancien.echecs() + 1, maintenant));
    }

    private long attente(String cle, int gratuits, Instant maintenant) {
        Compteur c = compteurs.get(cle);
        if (c == null || oublie(c, maintenant) || c.echecs() <= gratuits) {
            return 0;
        }
        Instant autorisee = c.dernierEchec().plus(delai(c.echecs() - gratuits));
        if (!maintenant.isBefore(autorisee)) {
            return 0;
        }
        long millis = Duration.between(maintenant, autorisee).toMillis();
        return (millis + 999) / 1000;   // arrondi à la seconde supérieure
    }

    private static boolean oublie(Compteur c, Instant maintenant) {
        return Duration.between(c.dernierEchec(), maintenant).compareTo(OUBLI) >= 0;
    }

    private static String cleEmail(String email) {
        return "email:" + (email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
    }

    private static String cleIp(String ip) {
        return "ip:" + ip;
    }
}
