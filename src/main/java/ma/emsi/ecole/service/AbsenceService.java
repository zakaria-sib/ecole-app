package ma.emsi.ecole.service;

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

    public Absence enregistrer(Long enseignantId, Long etudiantId, Long matiereId,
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
            Etudiant etudiant = new EtudiantDao(em).getById(etudiantId);
            if (etudiant.getClasse() == null) {
                throw new AccesRefuseException("Cet étudiant n'est affecté à aucune classe.");
            }
            DroitsSaisie.verifier(em, enseignantId, etudiant.getClasse().getId(), matiereId);

            Absence absence = new Absence(date, justifiee, motifNettoye, new MatiereDao(em).getById(matiereId));
            etudiant.ajouterAbsence(absence);
            return new AbsenceDao(em).save(absence);
        });
    }

    public List<Absence> absencesEtudiant(Long etudiantId) {
        return TransactionUtil.executer(em -> {
            new EtudiantDao(em).getById(etudiantId);
            return new AbsenceDao(em).findByEtudiant(etudiantId);
        });
    }

    public List<Absence> absencesClasseMatiere(Long classeId, Long matiereId) {
        return TransactionUtil.executer(em -> new AbsenceDao(em).findByClasseEtMatiere(classeId, matiereId));
    }
}
