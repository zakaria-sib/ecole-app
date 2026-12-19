package ma.emsi.ecole.service;

import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires purs (aucune base) : objets créés en mémoire. */
class CalculMoyennesTest {

    private static final double PRECISION = 1e-9;

    private final Matiere java = new Matiere("JAVA", "Java", 3);
    private final Matiere math = new Matiere("MATH", "Maths", 1.5);

    private static Note note(Matiere m, TypeNote type, double valeur) {
        return new Note(valeur, type, m, null);
    }

    @Test
    @DisplayName("Examen et contrôle : 0,6 x examen + 0,4 x contrôle")
    void moyenneMatiere_examenEtControle_ponderee() {
        OptionalDouble moy = CalculMoyennes.moyenneMatiere(List.of(
                note(java, TypeNote.EXAMEN, 15), note(java, TypeNote.CONTROLE, 10)));
        assertEquals(13.0, moy.getAsDouble(), PRECISION);   // 9 + 4
    }

    @Test
    @DisplayName("Un seul type de note : simple moyenne")
    void moyenneMatiere_seulementControle_moyenneSimple() {
        OptionalDouble moy = CalculMoyennes.moyenneMatiere(List.of(note(java, TypeNote.CONTROLE, 12.5)));
        assertEquals(12.5, moy.getAsDouble(), PRECISION);
    }

    @Test
    void moyenneMatiere_aucuneNote_vide() {
        assertTrue(CalculMoyennes.moyenneMatiere(List.of()).isEmpty());
    }

    @Test
    @DisplayName("Regroupement par matière (groupingBy), triées par code")
    void moyennesParMatiere_groupeParMatiere() {
        Map<Matiere, Double> moyennes = CalculMoyennes.moyennesParMatiere(List.of(
                note(math, TypeNote.CONTROLE, 8),
                note(java, TypeNote.EXAMEN, 16),
                note(java, TypeNote.CONTROLE, 11)));

        assertEquals(2, moyennes.size());
        assertEquals(14.0, moyennes.get(java), PRECISION);  // 0,6x16 + 0,4x11
        assertEquals(8.0, moyennes.get(math), PRECISION);
        assertEquals("JAVA", moyennes.keySet().iterator().next().getCode());
    }

    @Test
    @DisplayName("Moyenne générale pondérée par les coefficients")
    void moyenneGenerale_pondereeParCoefficient() {
        // (14 x 3 + 8 x 1,5) / (3 + 1,5) = 54 / 4,5 = 12
        OptionalDouble moy = CalculMoyennes.moyenneGenerale(Map.of(java, 14.0, math, 8.0));
        assertEquals(12.0, moy.getAsDouble(), PRECISION);
    }

    @Test
    void moyenneGenerale_aucuneMatiere_vide() {
        assertTrue(CalculMoyennes.moyenneGenerale(Map.of()).isEmpty());
    }
}
