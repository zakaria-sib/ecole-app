package ma.emsi.ecole.service;

import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.averagingDouble;
import static java.util.stream.Collectors.groupingBy;

/**
 * Calculs de moyennes en pur Java (Streams + lambdas), sans accès à la base :
 * testables directement avec des objets créés en mémoire.
 */
public final class CalculMoyennes {

    /** Matières triées par code ; le TreeMap compare avec ce Comparator (pas besoin d'equals/hashCode). */
    public static final Comparator<Matiere> PAR_CODE = Comparator.comparing(Matiere::getCode);

    private CalculMoyennes() {
    }

    /**
     * Moyenne d'UNE matière :
     * - EXAMEN et CONTROLE présents -> 0,6 x moyenne(EXAMEN) + 0,4 x moyenne(CONTROLE) ;
     * - un seul type présent        -> simple moyenne de ses notes ;
     * - aucune note                 -> vide.
     */
    public static OptionalDouble moyenneMatiere(Collection<Note> notesDUneMatiere) {
        // Map<TypeNote, moyenne des notes de ce type>
        Map<TypeNote, Double> moyenneParType = notesDUneMatiere.stream()
                .collect(groupingBy(Note::getType,
                        () -> new EnumMap<>(TypeNote.class),
                        averagingDouble(Note::getValeur)));

        if (moyenneParType.isEmpty()) {
            return OptionalDouble.empty();
        }
        if (moyenneParType.size() == TypeNote.values().length) {
            // Les deux types existent : somme pondérée (0,6 + 0,4 = 1)
            return OptionalDouble.of(moyenneParType.entrySet().stream()
                    .mapToDouble(e -> e.getKey().getPoids() * e.getValue())
                    .sum());
        }
        // Un seul type : sa moyenne
        return OptionalDouble.of(moyenneParType.values().iterator().next());
    }

    /** Regroupe les notes par matière puis calcule la moyenne de chaque matière. */
    public static Map<Matiere, Double> moyennesParMatiere(List<Note> notes) {
        return notes.stream()
                .collect(groupingBy(Note::getMatiere,
                        () -> new TreeMap<>(PAR_CODE),
                        Collectors.collectingAndThen(Collectors.toList(),
                                notesMatiere -> moyenneMatiere(notesMatiere).orElseThrow())));
    }

    /**
     * Moyenne générale pondérée par les coefficients : somme(moyenne x coef) / somme(coef).
     * Seules les matières ayant au moins une note comptent (une matière sans note n'est pas un 0).
     */
    public static OptionalDouble moyenneGenerale(Map<Matiere, Double> moyennesParMatiere) {
        double sommeCoefficients = moyennesParMatiere.keySet().stream()
                .mapToDouble(Matiere::getCoefficient)
                .sum();
        if (sommeCoefficients == 0) {
            return OptionalDouble.empty();
        }
        double sommePonderee = moyennesParMatiere.entrySet().stream()
                .mapToDouble(e -> e.getValue() * e.getKey().getCoefficient())
                .sum();
        return OptionalDouble.of(sommePonderee / sommeCoefficients);
    }

    /** Raccourci : liste de notes d'un étudiant -> sa moyenne générale. */
    public static OptionalDouble moyenneGeneraleDesNotes(List<Note> notesDUnEtudiant) {
        return moyenneGenerale(moyennesParMatiere(notesDUnEtudiant));
    }
}
