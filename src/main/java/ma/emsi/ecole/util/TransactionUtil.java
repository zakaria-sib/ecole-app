package ma.emsi.ecole.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Exécute une "unité de travail" dans une transaction, avec un EntityManager dédié :
 * ouverture -> begin -> travail -> commit (ou rollback si exception) -> fermeture dans finally.
 *
 * Le travail est passé sous forme de lambda (interface fonctionnelle Function / Consumer) :
 * le code transactionnel répétitif est écrit UNE seule fois ici.
 * L'EntityManager n'est jamais partagé : chaque appel (donc chaque thread/requête) a le sien.
 */
public final class TransactionUtil {

    private TransactionUtil() {
    }

    public static <R> R executer(Function<EntityManager, R> travail) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            R resultat = travail.apply(em);
            tx.commit();
            return resultat;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();   // rien n'est écrit en base si une étape échoue
            }
            throw e;             // l'exception métier remonte telle quelle au contrôleur
        } finally {
            em.close();          // les entités renvoyées deviennent "détachées"
        }
    }

    public static void executerSansResultat(Consumer<EntityManager> travail) {
        executer(em -> {
            travail.accept(em);
            return null;
        });
    }
}
