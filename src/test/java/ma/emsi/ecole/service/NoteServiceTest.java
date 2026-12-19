package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.exception.NoteInvalideException;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NoteServiceTest extends JpaTestBase {

    private final NoteService service = new NoteService();
    private Donnees d;

    @BeforeEach
    void preparer() {
        d = creerDonnees();
    }

    private long nombreDeNotes() {
        return TransactionUtil.executer(em -> new NoteDao(em).count());
    }

    @Test
    void saisirNote_valide_enregistree() {
        Note note = service.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 15.5);

        List<Note> notes = service.notesEtudiant(d.etudiantA);
        assertEquals(1, notes.size());
        assertEquals(15.5, notes.get(0).getValeur());
        assertEquals("JAVA", notes.get(0).getMatiere().getCode());   // matière chargée (JOIN FETCH)
        assertEquals(note.getId(), notes.get(0).getId());
    }

    @ParameterizedTest(name = "note {0} -> NoteInvalideException")
    @ValueSource(doubles = {-0.5, 20.25, 25, Double.NaN})
    void saisirNote_horsIntervalle_refusee(double valeur) {
        assertThrows(NoteInvalideException.class,
                () -> service.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, valeur));
        assertEquals(0, nombreDeNotes());
    }

    @ParameterizedTest(name = "note {0} acceptée (borne)")
    @ValueSource(doubles = {0, 20})
    void saisirNote_bornes_acceptees(double valeur) {
        assertDoesNotThrow(() -> service.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.CONTROLE, valeur));
    }

    @Test
    @DisplayName("Un enseignant ne peut pas noter une matière qu'il n'enseigne pas")
    void saisirNote_matiereNonEnseignee_accesRefuse() {
        assertThrows(AccesRefuseException.class,
                () -> service.saisirNote(d.profMath, d.etudiantC, d.java, TypeNote.EXAMEN, 12.0));
    }

    @Test
    @DisplayName("Matière enseignée mais absente du programme de la classe de l'étudiant")
    void saisirNote_matiereHorsProgrammeClasse_accesRefuse() {
        // profMath enseigne MATH, mais la classe G1 (étudiant A) n'a pas MATH
        assertThrows(AccesRefuseException.class,
                () -> service.saisirNote(d.profMath, d.etudiantA, d.math, TypeNote.EXAMEN, 12.0));
    }

    @Test
    void saisirNote_etudiantInexistant_entiteIntrouvable() {
        assertThrows(EntiteIntrouvableException.class,
                () -> service.saisirNote(d.profJava, 9999L, d.java, TypeNote.EXAMEN, 12.0));
    }

    @Test
    @DisplayName("Deuxième saisie du même (étudiant, matière, type) : mise à jour, pas de doublon")
    void saisirNote_deuxFois_miseAJour() {
        service.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 9.0);
        service.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 11.0);

        assertEquals(1, nombreDeNotes());
        assertEquals(11.0, service.notesEtudiant(d.etudiantA).get(0).getValeur());
    }

    @Test
    @DisplayName("Saisie groupée : cases vides ignorées")
    void saisirNotesClasse_valide() {
        Map<Long, Double> saisies = new HashMap<>();
        saisies.put(d.etudiantA, 14.0);
        saisies.put(d.etudiantB, null);   // case vide

        int nb = service.saisirNotesClasse(d.profJava, d.classeG1, d.java, TypeNote.CONTROLE, saisies);

        assertEquals(1, nb);
        assertEquals(1, nombreDeNotes());
    }

    @Test
    @DisplayName("Saisie groupée tout-ou-rien : une note invalide -> aucune note enregistrée")
    void saisirNotesClasse_uneNoteInvalide_rienEnregistre() {
        Map<Long, Double> saisies = Map.of(d.etudiantA, 14.0, d.etudiantB, 21.0);

        assertThrows(NoteInvalideException.class,
                () -> service.saisirNotesClasse(d.profJava, d.classeG1, d.java, TypeNote.CONTROLE, saisies));
        assertEquals(0, nombreDeNotes());
    }

    @Test
    @DisplayName("Formulaire falsifié : un étudiant d'une autre classe -> refus et rollback")
    void saisirNotesClasse_etudiantHorsClasse_accesRefuse() {
        Map<Long, Double> saisies = Map.of(d.etudiantA, 14.0, d.etudiantC, 12.0);   // C est en G2

        assertThrows(AccesRefuseException.class,
                () -> service.saisirNotesClasse(d.profJava, d.classeG1, d.java, TypeNote.CONTROLE, saisies));
        assertEquals(0, nombreDeNotes());
    }
}
