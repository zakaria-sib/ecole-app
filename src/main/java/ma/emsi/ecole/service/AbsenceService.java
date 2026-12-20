package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.AbsenceDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.entity.Absence;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.util.TransactionUtil;

import java.time.LocalDate;
import java.util.List;

public class AbsenceService {

    /**
     * Absence saisie par un enseignant depuis la page d'une (classe, matière).
     * Vérifie les droits sur (classe, matière) PUIS que l'étudiant est un étudiant actif de CETTE classe.
     */
    public Absence enregistrer(Long enseignantId, Long classeId, Long etudiantId, Long matiereId,
                               LocalDate date, boolean justifiee, String motif) {
        if (date == null) {
            throw new DonneeInvalideException("La date de l'absence est obligatoire.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new DonneeInvalideException("La date de l'absence ne peut pas être dans le futur.");
        }
        String motifNettoye = (motif == null || motif.isBlank()) ? null : motif.trim();
        if (motifNettoye != null && motifNettoye.length() > 255) {
            throw new DonneeInvalideException("Le motif dépasse 255 caractères.");
        }

        return TransactionUtil.executer(em -> {
            DroitsSaisie.verifier(em, enseignantId, classeId, matiereId);
            Etudiant etudiant = new EtudiantDao(em).getById(etudiantId);
            DroitsSaisie.verifierEtudiant(etudiant, classeId);

            Absence absence = new Absence(date, justifiee, motifNettoye, new MatiereDao(em).getById(matiereId));
            etudiant.ajouterAbsence(absence);
            return new AbsenceDao(em).save(absence);
        });
    }

    /** Un justificatif arrive après coup : l'enseignant de la matière change l'état de l'absence. */
    public void changerJustification(Long enseignantId, Long absenceId, boolean justifiee) {
        TransactionUtil.executerSansResultat(em ->
                absenceModifiable(em, enseignantId, absenceId).setJustifiee(justifiee));   // dirty checking
    }

    /** Correction d'une saisie erronée. */
    public void supprimer(Long enseignantId, Long absenceId) {
        TransactionUtil.executerSansResultat(em -> {
            Absence absence = absenceModifiable(em, enseignantId, absenceId);
            absence.getEtudiant().getAbsences().remove(absence);   // orphanRemoval -> DELETE au commit
        });
    }

    /** Absences d'une classe dans une matière (historique : comptes désactivés compris), droits vérifiés. */
    public List<Absence> absencesClasseMatiere(Long enseignantId, Long classeId, Long matiereId) {
        return TransactionUtil.executer(em -> {
            DroitsSaisie.verifier(em, enseignantId, classeId, matiereId);
            return new AbsenceDao(em).findByClasseEtMatiere(classeId, matiereId);
        });
    }

    public List<Absence> absencesEtudiant(Long etudiantId) {
        return TransactionUtil.executer(em -> {
            new EtudiantDao(em).getById(etudiantId);
            return new AbsenceDao(em).findByEtudiant(etudiantId);
        });
    }

    // L'absence doit relever d'une (classe, matière) de l'enseignant ; un id d'absence deviné ne suffit pas
    private Absence absenceModifiable(EntityManager em, Long enseignantId, Long absenceId) {
        Absence absence = new AbsenceDao(em).getById(absenceId);
        Etudiant etudiant = absence.getEtudiant();
        if (etudiant.getClasse() == null) {
            throw new AccesRefuseException("Cet étudiant n'est affecté à aucune classe.");
        }
        DroitsSaisie.verifier(em, enseignantId, etudiant.getClasse().getId(), absence.getMatiere().getId());
        return absence;
    }
}
