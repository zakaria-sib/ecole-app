package ma.emsi.ecole.dao;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Utilisateur;
import ma.emsi.ecole.util.TransactionUtil;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EtudiantDaoTest extends JpaTestBase {

    @Test
    @DisplayName("save puis findById : l'étudiant est relu à l'identique (2 tables, même id)")
    void save_puisFindById() {
        Long id = TransactionUtil.executer(em -> new EtudiantDao(em).save(
                new Etudiant("Naciri", "Nada", "nada@test.ma", EMPREINTE_TEST, "E99",
                        LocalDate.of(2004, 2, 29))).getId());
        assertNotNull(id, "IDENTITY : l'id est généré par la base à l'insertion");

        // Nouvel EntityManager : la relecture vient bien de la base, pas du cache
        Etudiant relu = TransactionUtil.executer(em -> new EtudiantDao(em).findById(id)).orElseThrow();
        assertEquals("Naciri", relu.getNom());
        assertEquals("E99", relu.getMatricule());
        assertEquals(LocalDate.of(2004, 2, 29), relu.getDateNaissance());
        assertEquals("ETUDIANT", relu.getRole());
    }

    @Test
    @DisplayName("Requête polymorphe : findByEmail sur Utilisateur renvoie un Etudiant")
    void findByEmail_polymorphe() {
        creerDonnees();
        Optional<Utilisateur> u = TransactionUtil.executer(em -> new UtilisateurDao(em).findByEmail("ali@test.ma"));

        assertTrue(u.isPresent());
        assertInstanceOf(Etudiant.class, u.get());
        assertEquals(Etudiant.ROLE, u.get().getRole());
    }

    @Test
    void findById_inexistant_vide() {
        assertTrue(TransactionUtil.executer(em -> new EtudiantDao(em).findById(12345L)).isEmpty());
    }

    @Test
    @DisplayName("JOIN FETCH : la classe est utilisable après fermeture de l'EntityManager")
    void findAllAvecClasse_classeChargee() {
        creerDonnees();
        List<Etudiant> etudiants = TransactionUtil.executer(em -> new EtudiantDao(em).findAllAvecClasse());

        assertEquals(3, etudiants.size());
        assertEquals("Alami", etudiants.get(0).getNom());              // ORDER BY nom
        assertEquals("G1", etudiants.get(0).getClasse().getNom());     // pas de LazyInitializationException
    }

    @Test
    @DisplayName("Sans JOIN FETCH : accéder à la classe (LAZY) après fermeture -> LazyInitializationException")
    void findAll_sansJoinFetch_lazyException() {
        creerDonnees();
        List<Etudiant> etudiants = TransactionUtil.executer(em -> new EtudiantDao(em).findAll());

        assertThrows(LazyInitializationException.class, () -> etudiants.get(0).getClasse().getNom());
    }

    @Test
    void findByClasse_et_countByClasse() {
        Donnees d = creerDonnees();
        List<Etudiant> g1 = TransactionUtil.executer(em -> new EtudiantDao(em).findByClasse(d.classeG1));
        long nbG2 = TransactionUtil.executer(em -> new EtudiantDao(em).countByClasse(d.classeG2));

        assertEquals(List.of("Alami", "Bennis"), g1.stream().map(Etudiant::getNom).toList());
        assertEquals(1, nbG2);
    }
}
