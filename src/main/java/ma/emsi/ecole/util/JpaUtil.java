package ma.emsi.ecole.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Détient l'UNIQUE EntityManagerFactory de l'application.
 * - L'EMF est coûteux à créer (lecture du mapping, pool de connexions) et thread-safe : un seul pour toute l'appli.
 * - L'EntityManager est léger et NON thread-safe : un nouveau par opération, fermé aussitôt après.
 */
public final class JpaUtil {

    public static final String UNITE_PRODUCTION = "ecolePU";
    public static final String UNITE_TEST = "testPU";

    private static final String UTILISATEUR_PAR_DEFAUT = "ecole_app";

    private static EntityManagerFactory emf;

    private JpaUtil() {
        // classe utilitaire : pas d'instance
    }

    /** Démarrage de l'application : unité PostgreSQL + identifiants lus dans l'environnement. */
    public static synchronized void init() {
        init(UNITE_PRODUCTION, identifiantsDepuisEnvironnement());
    }

    /** Démarrage générique (utilisé aussi par les tests avec testPU). */
    public static synchronized void init(String unite, Map<String, Object> proprietes) {
        if (emf != null && emf.isOpen()) {
            throw new IllegalStateException("JpaUtil est déjà initialisé");
        }
        // Les propriétés passées ici REMPLACENT celles de persistence.xml
        emf = Persistence.createEntityManagerFactory(unite, proprietes);
    }

    /**
     * Lit DB_USER (défaut "ecole_app"), DB_PASSWORD (obligatoire) et DB_URL (facultatif).
     * Échec immédiat et explicite si le mot de passe manque, sans jamais afficher sa valeur.
     */
    static Map<String, Object> identifiantsDepuisEnvironnement() {
        String utilisateur = lireVariable("DB_USER").orElse(UTILISATEUR_PAR_DEFAUT);
        String motDePasse = lireVariable("DB_PASSWORD").orElseThrow(() -> new IllegalStateException(
                "Variable d'environnement DB_PASSWORD absente : définissez-la avant de lancer l'application."));

        Map<String, Object> proprietes = new HashMap<>();
        proprietes.put("jakarta.persistence.jdbc.user", utilisateur);
        proprietes.put("jakarta.persistence.jdbc.password", motDePasse);
        lireVariable("DB_URL").ifPresent(url -> proprietes.put("jakarta.persistence.jdbc.url", url));
        return proprietes;
    }

    private static Optional<String> lireVariable(String nom) {
        return Optional.ofNullable(System.getenv(nom)).filter(v -> !v.isBlank());
    }

    /** Un nouvel EntityManager, à fermer par l'appelant (bloc finally). */
    public static EntityManager getEntityManager() {
        if (emf == null || !emf.isOpen()) {
            throw new IllegalStateException("JpaUtil n'est pas initialisé (le listener de démarrage a-t-il échoué ?)");
        }
        return emf.createEntityManager();
    }

    /** Arrêt de l'application : ferme l'EMF et donc le pool de connexions. */
    public static synchronized void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
        emf = null;
    }
}
