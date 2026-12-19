package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Moyennes calculées à partir de notes réellement enregistrées en base (H2). */
class MoyenneServiceTest extends JpaTestBase {

    private static final double PRECISION = 1e-9;

    private final NoteService notes = new NoteService();
    private final MoyenneService service = new MoyenneService();

    @Test
    @DisplayName("Étudiant de G2 : moyennes par matière puis moyenne générale pondérée")
    void moyennesEtudiant() {
        Donnees d = creerDonnees();
        notes.saisirNote(d.profJava, d.etudiantC, d.java, TypeNote.EXAMEN, 16.0);
        notes.saisirNote(d.profJava, d.etudiantC, d.java, TypeNote.CONTROLE, 11.0);
        notes.saisirNote(d.profMath, d.etudiantC, d.math, TypeNote.CONTROLE, 8.0);

        Map<Matiere, Double> parMatiere = service.moyennesParMatiere(d.etudiantC);
        assertEquals(List.of("JAVA", "MATH"), parMatiere.keySet().stream().map(Matiere::getCode).toList());
        assertEquals(List.of(14.0, 8.0), List.copyOf(parMatiere.values()));

        // (14 x 3 + 8 x 1,5) / 4,5 = 12
        assertEquals(12.0, service.moyenneGenerale(d.etudiantC).getAsDouble(), PRECISION);
    }

    @Test
    @DisplayName("Classe G1 : moyenne de chaque étudiant et moyenne de la classe")
    void moyennesClasse() {
        Donnees d = creerDonnees();
        notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 15.0);
        notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.CONTROLE, 10.0);   // A : 13
        notes.saisirNote(d.profJava, d.etudiantB, d.java, TypeNote.CONTROLE, 9.0);    // B : 9

        Map<Etudiant, Double> moyennes = service.moyennesGeneralesClasse(d.classeG1);

        assertEquals(List.of("Alami", "Bennis"), moyennes.keySet().stream().map(Etudiant::getNom).toList());
        assertEquals(List.of(13.0, 9.0), List.copyOf(moyennes.values()));
        assertEquals(11.0, service.moyenneClasse(d.classeG1).getAsDouble(), PRECISION);
    }

    @Test
    void moyenneGenerale_sansNote_vide() {
        Donnees d = creerDonnees();
        assertTrue(service.moyenneGenerale(d.etudiantA).isEmpty());
        assertTrue(service.moyenneClasse(d.classeG2).isEmpty());
    }

    @Test
    void moyennes_etudiantInexistant_entiteIntrouvable() {
        assertThrows(EntiteIntrouvableException.class, () -> service.moyennesParMatiere(4242L));
    }
}
