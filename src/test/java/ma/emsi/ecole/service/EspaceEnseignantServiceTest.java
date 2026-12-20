package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.entity.Absence;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.AccesRefuseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Espace enseignant. Jeu de données (JpaTestBase) :
 * G1 = {JAVA}, étudiants A, B ; G2 = {JAVA, MATH}, étudiant C ; profJava enseigne JAVA, profMath enseigne MATH.
 */
class EspaceEnseignantServiceTest extends JpaTestBase {

    private final EspaceEnseignantService espace = new EspaceEnseignantService();
    private final NoteService notes = new NoteService();
    private final AbsenceService absences = new AbsenceService();
    private Donnees d;

    @BeforeEach
    void preparer() {
        d = creerDonnees();
    }

    @Test
    @DisplayName("Affectations = matières enseignées x classes qui les ont au programme")
    void affectations() {
        List<String> profJava = espace.affectations(d.profJava).stream()
                .map(a -> a.getClasseNom() + "/" + a.getMatiereCode() + "/" + a.getNbEtudiantsActifs())
                .toList();
        assertEquals(List.of("G1/JAVA/2", "G2/JAVA/1"), profJava);

        List<String> profMath = espace.affectations(d.profMath).stream()
                .map(a -> a.getClasseNom() + "/" + a.getMatiereCode())
                .toList();
        assertEquals(List.of("G2/MATH"), profMath);
    }

    @Test
    @DisplayName("Feuille : notes de la matière, moyenne pondérée 0,6/0,4")
    void feuille_contenu() {
        notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.CONTROLE, 14.0);
        notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 16.0);

        FeuilleClasse f = espace.feuille(d.profJava, d.classeG1, d.java);
        LigneClasse a = f.getLignes().get(0);       // tri par nom : Alami puis Bennis
        assertEquals("Alami", a.getNom());
        assertEquals(14.0, a.getControle());
        assertEquals(16.0, a.getExamen());
        assertEquals(15.2, a.getMoyenneMatiere(), 1e-9);
        assertNull(f.getLignes().get(1).getMoyenneMatiere());
        assertEquals(1, f.getNbSansNote());
    }

    /** IDOR : chaque id reçu du navigateur est re-vérifié côté serveur. */
    @Nested
    class AccesInterdits {

        @Test
        @DisplayName("Lire une matière qu'il n'enseigne pas (profJava -> MATH)")
        void feuille_matiereNonEnseignee() {
            assertThrows(AccesRefuseException.class, () -> espace.feuille(d.profJava, d.classeG2, d.math));
        }

        @Test
        @DisplayName("Lire une matière qu'il enseigne mais absente du programme de la classe (MATH en G1)")
        void feuille_matiereHorsProgramme() {
            assertThrows(AccesRefuseException.class, () -> espace.feuille(d.profMath, d.classeG1, d.math));
        }

        @Test
        @DisplayName("Lire les absences d'une matière d'un collègue")
        void absences_matiereNonEnseignee() {
            assertThrows(AccesRefuseException.class,
                    () -> absences.absencesClasseMatiere(d.profMath, d.classeG1, d.java));
        }

        @Test
        @DisplayName("POST falsifié : classe/matière d'un collègue -> refus, rien d'écrit")
        void notes_matiereNonEnseignee() {
            assertThrows(AccesRefuseException.class, () -> notes.saisirNotesClasse(d.profMath, d.classeG2, d.java,
                    TypeNote.EXAMEN, Map.of(d.etudiantC, 12.0)));
            assertTrue(notes.notesEtudiant(d.etudiantC).isEmpty());
        }

        @Test
        @DisplayName("POST falsifié : étudiant d'une autre classe glissé dans le formulaire -> refus, rien d'écrit")
        void notes_etudiantAutreClasse() {
            // profJava enseigne bien JAVA en G2, mais le formulaire est celui de G1
            assertThrows(AccesRefuseException.class, () -> notes.saisirNotesClasse(d.profJava, d.classeG1, d.java,
                    TypeNote.EXAMEN, Map.of(d.etudiantA, 15.0, d.etudiantC, 12.0)));
            assertTrue(notes.notesEtudiant(d.etudiantA).isEmpty());     // tout ou rien
            assertTrue(notes.notesEtudiant(d.etudiantC).isEmpty());
        }

        @Test
        @DisplayName("Absence pour un étudiant d'une autre classe -> refus")
        void absence_etudiantAutreClasse() {
            assertThrows(AccesRefuseException.class, () -> absences.enregistrer(d.profJava, d.classeG1,
                    d.etudiantC, d.java, LocalDate.now(), false, null));
            assertTrue(absences.absencesEtudiant(d.etudiantC).isEmpty());
        }

        @Test
        @DisplayName("Absence dans une matière d'un collègue -> refus")
        void absence_matiereNonEnseignee() {
            assertThrows(AccesRefuseException.class, () -> absences.enregistrer(d.profMath, d.classeG1,
                    d.etudiantA, d.java, LocalDate.now(), false, null));
        }

        @Test
        @DisplayName("Modifier / supprimer l'absence d'un collègue (id deviné) -> refus")
        void absence_dUnCollegue() {
            Absence a = absences.enregistrer(d.profJava, d.classeG1, d.etudiantA, d.java,
                    LocalDate.now(), false, null);
            assertThrows(AccesRefuseException.class, () -> absences.changerJustification(d.profMath, a.getId(), true));
            assertThrows(AccesRefuseException.class, () -> absences.supprimer(d.profMath, a.getId()));
            assertEquals(1, absences.absencesEtudiant(d.etudiantA).size());
        }
    }

    @Test
    void absence_justifierPuisSupprimer() {
        Absence a = absences.enregistrer(d.profJava, d.classeG1, d.etudiantA, d.java,
                LocalDate.now().minusDays(1), false, "  retard bus  ");
        assertEquals("retard bus", absences.absencesEtudiant(d.etudiantA).get(0).getMotif());

        absences.changerJustification(d.profJava, a.getId(), true);
        assertTrue(absences.absencesEtudiant(d.etudiantA).get(0).isJustifiee());

        absences.supprimer(d.profJava, a.getId());
        assertTrue(absences.absencesEtudiant(d.etudiantA).isEmpty());
    }

    /** Décision : désactivé = masqué des saisies, mais conservé dans les moyennes et l'historique. */
    @Nested
    class EtudiantDesactive {

        @BeforeEach
        void notesPuisDesactivation() {
            notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.CONTROLE, 14.0);
            notes.saisirNote(d.profJava, d.etudiantB, d.java, TypeNote.CONTROLE, 10.0);
            absences.enregistrer(d.profJava, d.classeG1, d.etudiantB, d.java, LocalDate.now(), false, null);
            new EtudiantService().desactiver(d.etudiantB);
        }

        @Test
        void masqueDesSaisies() {
            FeuilleClasse f = espace.feuille(d.profJava, d.classeG1, d.java);
            assertEquals(List.of("Alami"), f.getLignesActives().stream().map(LigneClasse::getNom).toList());
            assertEquals(1, espace.affectations(d.profJava).get(0).getNbEtudiantsActifs());
        }

        @Test
        void conserveDansMoyennesEtHistorique() {
            FeuilleClasse f = espace.feuille(d.profJava, d.classeG1, d.java);
            assertEquals(2, f.getLignes().size());
            assertFalse(f.getLignes().get(1).isActif());
            assertEquals(12.0, f.getMoyenneMatiere(), 1e-9);                   // (14 + 10) / 2
            assertEquals(12.0, new MoyenneService().moyenneClasse(d.classeG1).getAsDouble(), 1e-9);
            assertEquals(1, absences.absencesClasseMatiere(d.profJava, d.classeG1, d.java).size());
        }

        @Test
        @DisplayName("Formulaire falsifié pour réintroduire l'étudiant désactivé -> refus")
        void saisieRefusee() {
            assertThrows(AccesRefuseException.class, () -> notes.saisirNotesClasse(d.profJava, d.classeG1, d.java,
                    TypeNote.CONTROLE, Map.of(d.etudiantB, 18.0)));
            assertThrows(AccesRefuseException.class,
                    () -> notes.saisirNote(d.profJava, d.etudiantB, d.java, TypeNote.EXAMEN, 18.0));
            assertThrows(AccesRefuseException.class, () -> absences.enregistrer(d.profJava, d.classeG1,
                    d.etudiantB, d.java, LocalDate.now(), false, null));
            assertEquals(10.0, notes.notesEtudiant(d.etudiantB).get(0).getValeur());   // inchangée
        }
    }
}
