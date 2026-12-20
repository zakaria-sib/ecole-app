package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.exception.SuppressionImpossibleException;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EtudiantServiceTest extends JpaTestBase {

    private final EtudiantService service = new EtudiantService();

    @Test
    @DisplayName("Création : email normalisé, mot de passe haché en BCrypt, classe associée")
    void creer_puisTrouver() {
        Donnees d = creerDonnees();
        Etudiant cree = service.creer("  Saidi ", "Sanae", "Sanae.SAIDI@Test.ma", "MotDePasse1",
                "E50", LocalDate.of(2004, 1, 15), d.classeG1);

        Etudiant relu = service.trouver(cree.getId());
        assertEquals("Saidi", relu.getNom());                          // espaces retirés
        assertEquals("sanae.saidi@test.ma", relu.getEmail());          // minuscules
        assertEquals("G1", relu.getClasse().getNom());
        assertNotEquals("MotDePasse1", relu.getMotDePasseHash());      // jamais en clair
        assertTrue(relu.getMotDePasseHash().startsWith("$2a$"));
        assertTrue(MotDePasseUtil.verifier("MotDePasse1", relu.getMotDePasseHash()));
    }

    @Test
    void creer_emailDejaUtilise_refuse() {
        creerDonnees();   // contient ali@test.ma
        DonneeInvalideException ex = assertThrows(DonneeInvalideException.class, () ->
                service.creer("X", "Y", "ALI@test.ma", "MotDePasse1", "E77", null, null));
        assertTrue(ex.getMessage().contains("email"));
    }

    @Test
    void creer_matriculeDejaUtilise_refuse() {
        creerDonnees();   // contient E1
        assertThrows(DonneeInvalideException.class, () ->
                service.creer("X", "Y", "nouveau@test.ma", "MotDePasse1", "E1", null, null));
    }

    @Test
    void creer_motDePasseTropFaible_refuse() {
        assertThrows(DonneeInvalideException.class, () ->
                service.creer("X", "Y", "x@test.ma", "court", "E70", null, null));
    }

    @Test
    void trouver_idInexistant_entiteIntrouvable() {
        assertThrows(EntiteIntrouvableException.class, () -> service.trouver(999L));
    }

    @Test
    @DisplayName("Modification : son propre email reste autorisé ; changement de classe")
    void modifier_changeClasse() {
        Donnees d = creerDonnees();
        service.modifier(d.etudiantA, "Alami", "Ali", "ali@test.ma", "E1", null, d.classeG2);
        assertEquals("G2", service.trouver(d.etudiantA).getClasse().getNom());
    }

    @Test
    @DisplayName("Désactivation puis réactivation : le compte et ses notes restent en base")
    void desactiver_puisReactiver() {
        Donnees d = creerDonnees();
        new NoteService().saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 14.0);

        service.desactiver(d.etudiantA);
        assertFalse(service.trouver(d.etudiantA).isActif());
        assertEquals(1, new NoteService().notesEtudiant(d.etudiantA).size());   // historique conservé

        service.reactiver(d.etudiantA);
        assertTrue(service.trouver(d.etudiantA).isActif());
    }

    @Test
    void desactiver_idQuiNestPasUnEtudiant_entiteIntrouvable() {
        Donnees d = creerDonnees();
        assertThrows(EntiteIntrouvableException.class, () -> service.desactiver(d.profJava));
    }

    @Test
    @DisplayName("Suppression définitive refusée si l'étudiant a des notes ou des absences")
    void supprimer_avecHistorique_refuse() {
        Donnees d = creerDonnees();
        new NoteService().saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 14.0);
        new AbsenceService().enregistrer(d.profJava, d.classeG1, d.etudiantA, d.java, LocalDate.now(), false, null);

        SuppressionImpossibleException ex = assertThrows(SuppressionImpossibleException.class,
                () -> service.supprimer(d.etudiantA));

        assertTrue(ex.getMessage().contains("1 note(s) et 1 absence(s)"), ex.getMessage());
        assertEquals("Alami", service.trouver(d.etudiantA).getNom());            // toujours là
        long notesRestantes = TransactionUtil.executer(em -> new NoteDao(em).count());
        assertEquals(1, notesRestantes);
    }

    @Test
    @DisplayName("Suppression définitive autorisée pour un étudiant sans historique")
    void supprimer_sansHistorique_supprime() {
        Donnees d = creerDonnees();
        service.supprimer(d.etudiantB);
        assertThrows(EntiteIntrouvableException.class, () -> service.trouver(d.etudiantB));
    }
}
