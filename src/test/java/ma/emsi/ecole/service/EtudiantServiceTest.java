package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    @DisplayName("Suppression : les notes de l'étudiant sont supprimées en cascade")
    void supprimer_cascadeSurLesNotes() {
        Donnees d = creerDonnees();
        new NoteService().saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 14.0);

        service.supprimer(d.etudiantA);

        assertThrows(EntiteIntrouvableException.class, () -> service.trouver(d.etudiantA));
        long notesRestantes = TransactionUtil.executer(em -> new NoteDao(em).count());
        assertEquals(0, notesRestantes);
    }
}
