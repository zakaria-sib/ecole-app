package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringWriter;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bulletin et export CSV. Jeu de données : C est en G2 (JAVA coef 3, MATH coef 1,5). */
class BulletinServiceTest extends JpaTestBase {

    private final BulletinService service = new BulletinService();
    private final NoteService notes = new NoteService();
    private Donnees d;

    @BeforeEach
    void preparer() {
        d = creerDonnees();
        notes.saisirNote(d.profJava, d.etudiantC, d.java, TypeNote.CONTROLE, 10.0);
        notes.saisirNote(d.profJava, d.etudiantC, d.java, TypeNote.EXAMEN, 15.0);   // JAVA = 13
        notes.saisirNote(d.profMath, d.etudiantC, d.math, TypeNote.EXAMEN, 7.5);    // MATH = 7,5
        new AbsenceService().enregistrer(d.profMath, d.classeG2, d.etudiantC, d.math,
                LocalDate.of(2026, 3, 2), false, "=HYPERLINK(\"http://pirate.example\";\"Cliquez\")");
    }

    @Test
    @DisplayName("Contenu : moyennes par matière, moyenne générale pondérée, absences")
    void contenu() {
        Bulletin b = service.bulletin(d.etudiantC);
        assertEquals(List.of("JAVA", "MATH"), b.getLignes().stream().map(LigneBulletin::getCode).toList());
        LigneBulletin java = b.getLignes().get(0);
        assertEquals(10.0, java.getControle());
        assertEquals(15.0, java.getExamen());
        assertEquals(13.0, java.getMoyenne(), 1e-9);                       // 0,6 x 15 + 0,4 x 10
        assertNull(b.getLignes().get(1).getControle());
        // (13 x 3 + 7,5 x 1,5) / 4,5 = 11,1666…
        assertEquals(11.1666666, b.getMoyenneGenerale(), 1e-6);
        assertEquals(new MoyenneService().moyenneGenerale(d.etudiantC).getAsDouble(), b.getMoyenneGenerale(), 1e-9);
        assertEquals(1, b.getNbAbsencesNonJustifiees());
        assertEquals("G2", b.getClasse());
    }

    @Test
    @DisplayName("Matière au programme sans note : affichée, moyenne vide ; pas de moyenne générale")
    void sansNote() {
        Bulletin b = service.bulletin(d.etudiantA);                       // G1 = {JAVA}, aucune note
        assertEquals(1, b.getLignes().size());
        assertNull(b.getLignes().get(0).getMoyenne());
        assertNull(b.getMoyenneGenerale());
    }

    @Test
    void etudiantInexistant() {
        assertThrows(EntiteIntrouvableException.class, () -> service.bulletin(999_999L));
    }

    @Test
    @DisplayName("CSV : BOM, ';', virgule décimale, CRLF, formule neutralisée")
    void csv() throws IOException {
        new EtudiantService().modifier(d.etudiantC, "=cmd|' /C calc'!A0", "@Chama", "chama@test.ma",
                "E3", LocalDate.of(2003, 5, 10), d.classeG2);
        StringWriter sortie = new StringWriter();
        BulletinCsv.ecrire(service.bulletin(d.etudiantC), sortie);
        String csv = sortie.toString();

        assertEquals('\uFEFF', csv.charAt(0));
        assertTrue(csv.contains("Étudiant;'=cmd|' /C calc'!A0;'@Chama\r\n"), csv);
        assertTrue(csv.contains("JAVA;Java avancé;3,00;10,00;15,00;13,00\r\n"), csv);
        assertTrue(csv.contains("MATH;Mathématiques;1,50;;7,50;7,50\r\n"), csv);
        assertTrue(csv.contains("Moyenne générale;;;;;11,17\r\n"), csv);
        assertTrue(csv.contains("02/03/2026;MATH;non;\"'=HYPERLINK(\"\"http://pirate.example\"\";\"\"Cliquez\"\")\"\r\n"), csv);
        // Aucune cellule ne commence par un caractère dangereux non neutralisé
        csv.lines().flatMap(l -> List.of(l.split(";")).stream())
                .map(c -> c.startsWith("\"") ? c.substring(1) : c)
                .forEach(c -> assertFalse(!c.isEmpty() && "=+-@".indexOf(c.charAt(0)) >= 0, "cellule : " + c));
    }

    @Test
    @DisplayName("Nom de fichier : seuls lettres, chiffres, '-' et '_' du matricule")
    void nomFichier() {
        assertEquals("bulletin_E26001.csv", BulletinCsv.nomFichier("E26001"));
        assertEquals("bulletin____x_y__z.csv", BulletinCsv.nomFichier("../x\"y;\nz"));
        assertEquals("bulletin.csv", BulletinCsv.nomFichier(""));
    }
}
