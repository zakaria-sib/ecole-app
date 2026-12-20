package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.AbsenceDao;
import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Absence;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Bulletin de l'étudiant connecté (page "Mon espace" et export CSV). */
public class BulletinService {

    public Bulletin bulletin(Long etudiantId) {
        return TransactionUtil.executer(em -> {
            Etudiant etudiant = new EtudiantDao(em).findByIdAvecClasse(etudiantId)
                    .orElseThrow(() -> new EntiteIntrouvableException("Étudiant", etudiantId));
            List<Note> notes = new NoteDao(em).findByEtudiant(etudiantId);              // matière chargée
            List<Absence> absences = new AbsenceDao(em).findByEtudiant(etudiantId);     // matière chargée

            // Matières affichées : le programme de la classe (même sans note encore)
            // + celles déjà notées (ex. note obtenue avant un changement de classe)
            Set<Matiere> programme = etudiant.getClasse() == null ? Set.of()
                    : new ClasseDao(em).findByIdAvecMatieres(etudiant.getClasse().getId())
                            .map(Classe::getMatieres)
                            .orElse(Set.of());
            Map<Matiere, List<Note>> notesParMatiere = notes.stream()
                    .collect(Collectors.groupingBy(Note::getMatiere));

            List<LigneBulletin> lignes = Stream.concat(programme.stream(), notesParMatiere.keySet().stream())
                    .distinct()                                  // equals() par id
                    .sorted(CalculMoyennes.PAR_CODE)
                    .map(matiere -> ligne(matiere, notesParMatiere.getOrDefault(matiere, List.of())))
                    .toList();

            OptionalDouble generale = CalculMoyennes.moyenneGenerale(CalculMoyennes.moyennesParMatiere(notes));
            return new Bulletin(etudiant.getNom(), etudiant.getPrenom(), etudiant.getMatricule(),
                    etudiant.getClasse() == null ? null : etudiant.getClasse().getNom(),
                    lignes, generale.isPresent() ? generale.getAsDouble() : null, absences);
        });
    }

    private static LigneBulletin ligne(Matiere matiere, List<Note> notes) {
        Map<TypeNote, Double> valeurParType = notes.stream()
                .collect(Collectors.toMap(Note::getType, Note::getValeur));   // une note par type au plus
        OptionalDouble moyenne = CalculMoyennes.moyenneMatiere(notes);
        return new LigneBulletin(matiere.getCode(), matiere.getNom(), matiere.getCoefficient(),
                valeurParType.get(TypeNote.CONTROLE), valeurParType.get(TypeNote.EXAMEN),
                moyenne.isPresent() ? moyenne.getAsDouble() : null);
    }
}
