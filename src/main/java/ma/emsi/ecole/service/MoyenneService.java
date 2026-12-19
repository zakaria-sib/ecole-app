package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Moyennes calculées à partir des notes en base (lecture) ; le calcul lui-même est dans CalculMoyennes. */
public class MoyenneService {

    /** Étudiants triés par nom, prénom (puis id pour départager deux homonymes). */
    public static final Comparator<Etudiant> PAR_NOM = Comparator.comparing(Etudiant::getNom)
            .thenComparing(Etudiant::getPrenom)
            .thenComparing(Etudiant::getId);

    /** Moyenne de chaque matière pour un étudiant, triées par code matière. */
    public Map<Matiere, Double> moyennesParMatiere(Long etudiantId) {
        List<Note> notes = TransactionUtil.executer(em -> {
            new EtudiantDao(em).getById(etudiantId);
            return new NoteDao(em).findByEtudiant(etudiantId);
        });
        return CalculMoyennes.moyennesParMatiere(notes);
    }

    public OptionalDouble moyenneGenerale(Long etudiantId) {
        return CalculMoyennes.moyenneGenerale(moyennesParMatiere(etudiantId));
    }

    /**
     * Moyenne générale de chaque étudiant d'une classe (ceux qui ont au moins une note).
     * Une seule requête SQL charge toutes les notes de la classe, puis tout se fait en mémoire avec des Streams.
     */
    public Map<Etudiant, Double> moyennesGeneralesClasse(Long classeId) {
        List<Note> notes = TransactionUtil.executer(em -> {
            new ClasseDao(em).getById(classeId);
            return new NoteDao(em).findByClasse(classeId);
        });
        // 1) Map<Etudiant, ses notes>
        Map<Etudiant, List<Note>> notesParEtudiant = notes.stream()
                .collect(Collectors.groupingBy(Note::getEtudiant, () -> new TreeMap<>(PAR_NOM),
                        Collectors.toList()));

        // 2) Map<Etudiant, moyenne générale>
        Map<Etudiant, Double> moyennes = new TreeMap<>(PAR_NOM);
        notesParEtudiant.forEach((etudiant, sesNotes) ->
                CalculMoyennes.moyenneGeneraleDesNotes(sesNotes)
                        .ifPresent(moyenne -> moyennes.put(etudiant, moyenne)));
        return moyennes;
    }

    /** Moyenne de la classe = moyenne des moyennes générales de ses étudiants. */
    public OptionalDouble moyenneClasse(Long classeId) {
        return moyennesGeneralesClasse(classeId).values().stream()
                .mapToDouble(Double::doubleValue)
                .average();
    }
}
