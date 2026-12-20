package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

/** Lectures de l'espace enseignant. Les écritures passent par NoteService et AbsenceService. */
public class EspaceEnseignantService {

    /**
     * Couples (classe, matière) de l'enseignant : pour chaque matière qu'il enseigne,
     * chaque classe qui a cette matière à son programme (flatMap : une matière -> plusieurs classes).
     */
    public List<Affectation> affectations(Long enseignantId) {
        return TransactionUtil.executer(em -> {
            new EnseignantDao(em).getById(enseignantId);
            ClasseDao classeDao = new ClasseDao(em);
            Map<Long, Long> actifsParClasse = classeDao.nombreEtudiantsActifsParClasse();

            return new MatiereDao(em).findByEnseignant(enseignantId).stream()
                    .flatMap(matiere -> classeDao.findByMatiere(matiere.getId()).stream()
                            .map(classe -> new Affectation(classe.getId(), classe.getNom(),
                                    matiere.getId(), matiere.getCode(), matiere.getNom(),
                                    actifsParClasse.getOrDefault(classe.getId(), 0L))))
                    .sorted(Comparator.comparing(Affectation::getClasseNom)
                            .thenComparing(Affectation::getMatiereCode))
                    .toList();
        });
    }

    /**
     * Feuille (classe, matière) : droits vérifiés AVANT toute lecture des notes (anti-IDOR).
     * Deux requêtes : les étudiants de la classe, puis toutes les notes de la classe ; le reste en Streams.
     */
    public FeuilleClasse feuille(Long enseignantId, Long classeId, Long matiereId) {
        return TransactionUtil.executer(em -> {
            DroitsSaisie.verifier(em, enseignantId, classeId, matiereId);
            Classe classe = new ClasseDao(em).getById(classeId);
            Matiere matiere = new MatiereDao(em).getById(matiereId);

            // Map<id étudiant, toutes ses notes (toutes matières)>
            Map<Long, List<Note>> notesParEtudiant = new NoteDao(em).findByClasse(classeId).stream()
                    .collect(Collectors.groupingBy(note -> note.getEtudiant().getId()));

            List<LigneClasse> lignes = new EtudiantDao(em).findByClasse(classeId).stream()
                    .map(etudiant -> ligne(etudiant, notesParEtudiant.getOrDefault(etudiant.getId(), List.of()),
                            matiereId))
                    .toList();
            return new FeuilleClasse(classe.getId(), classe.getNom(), matiere.getId(), matiere.getCode(),
                    matiere.getNom(), lignes);
        });
    }

    private static LigneClasse ligne(Etudiant etudiant, List<Note> sesNotes, Long matiereId) {
        List<Note> dansLaMatiere = sesNotes.stream()
                .filter(note -> note.getMatiere().getId().equals(matiereId))
                .toList();
        // Au plus une note par type (contrainte d'unicité) : Map<TypeNote, valeur>
        Map<TypeNote, Double> valeurParType = dansLaMatiere.stream()
                .collect(Collectors.toMap(Note::getType, Note::getValeur));

        return new LigneClasse(etudiant.getId(), etudiant.getMatricule(), etudiant.getNom(), etudiant.getPrenom(),
                etudiant.isActif(),
                valeurParType.get(TypeNote.CONTROLE),
                valeurParType.get(TypeNote.EXAMEN),
                ouNull(CalculMoyennes.moyenneMatiere(dansLaMatiere)),
                ouNull(CalculMoyennes.moyenneGeneraleDesNotes(sesNotes)));
    }

    private static Double ouNull(OptionalDouble valeur) {
        return valeur.isPresent() ? valeur.getAsDouble() : null;
    }
}
