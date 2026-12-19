package ma.emsi.ecole.entity;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** equals/hashCode par id et collections Set sur les @ManyToMany. */
class EgaliteEntitesTest extends JpaTestBase {

    @Test
    @DisplayName("Deux entités non persistées (id null) ne sont jamais égales, même avec le même code")
    void transitoires_distinctes() {
        assertNotEquals(new Matiere("JAVA", "Java", 3), new Matiere("JAVA", "Java", 3));
    }

    @Test
    @DisplayName("HashSet : l'élément reste retrouvable après le persist (hashCode inchangé)")
    void hashCodeStable_apresPersist() {
        Matiere m = new Matiere("NEW", "Nouvelle", 1);
        Set<Matiere> ensemble = new HashSet<>(Set.of(m));
        TransactionUtil.executerSansResultat(em -> new MatiereDao(em).save(m));   // l'id passe de null à n

        assertTrue(ensemble.contains(m));
    }

    @Test
    @DisplayName("Même ligne chargée par deux EntityManager (et via un proxy) : égales, même hashCode")
    void memeId_egales_proxyCompris() {
        Donnees d = creerDonnees();
        Matiere chargee = TransactionUtil.executer(em -> new MatiereDao(em).getById(d.java));
        Matiere proxy = TransactionUtil.executer(em -> {
            Matiere p = em.getReference(Matiere.class, d.java);   // proxy Hibernate (sous-classe générée)
            p.getCode();                                          // initialisé avant fermeture de l'EM
            return p;
        });

        assertNotSame(chargee, proxy);
        assertEquals(chargee, proxy);
        assertEquals(proxy, chargee);
        assertEquals(chargee.hashCode(), proxy.hashCode());
    }

    @Test
    @DisplayName("Ajouter deux fois la même matière : ignorée par le Set")
    void ajouterMatiere_doublonIgnore() {
        Donnees d = creerDonnees();
        TransactionUtil.executerSansResultat(em -> {
            Enseignant prof = new EnseignantDao(em).getById(d.profJava);
            prof.ajouterMatiere(new MatiereDao(em).getById(d.java));   // déjà enseignée
            assertEquals(1, prof.getMatieres().size());
        });
    }

    @Test
    @DisplayName("Retirer une matière d'un enseignant : seule cette association disparaît")
    void retirerMatiere() {
        Donnees d = creerDonnees();
        TransactionUtil.executerSansResultat(em -> {
            Enseignant prof = new EnseignantDao(em).getById(d.profJava);
            prof.ajouterMatiere(new MatiereDao(em).getById(d.math));
        });
        TransactionUtil.executerSansResultat(em -> {
            Enseignant prof = new EnseignantDao(em).getById(d.profJava);
            prof.retirerMatiere(new MatiereDao(em).getById(d.java));
        });

        Enseignant relu = TransactionUtil.executer(em -> new EnseignantDao(em).findByIdAvecMatieres(d.profJava))
                .orElseThrow();
        assertEquals(List.of("MATH"), relu.getMatieres().stream().map(Matiere::getCode).toList());
    }

    @Test
    @DisplayName("Avec des Set, deux collections dans un même JOIN FETCH : pas de MultipleBagFetchException")
    void deuxCollectionsEnJoinFetch() {
        creerDonnees();
        assertDoesNotThrow(() -> TransactionUtil.executer(em -> em.createQuery(
                        "SELECT DISTINCT e FROM Enseignant e LEFT JOIN FETCH e.matieres m "
                                + "LEFT JOIN FETCH m.enseignants", Enseignant.class)
                .getResultList()));
    }
}
