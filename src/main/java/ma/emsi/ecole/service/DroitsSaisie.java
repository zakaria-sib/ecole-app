package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.AccesRefuseException;

/**
 * Règle métier commune aux notes et aux absences :
 * un enseignant ne saisit que pour une matière QU'IL ENSEIGNE, dans une classe QUI A cette matière.
 * Vérifié côté serveur à chaque saisie : on ne fait jamais confiance aux ids envoyés par le formulaire.
 */
final class DroitsSaisie {

    private DroitsSaisie() {
    }

    static void verifier(EntityManager em, Long enseignantId, Long classeId, Long matiereId) {
        new EnseignantDao(em).getById(enseignantId);              // EntiteIntrouvableException si absent
        Matiere matiere = new MatiereDao(em).getById(matiereId);
        new ClasseDao(em).getById(classeId);

        if (!new EnseignantDao(em).enseigneMatiere(enseignantId, matiereId)) {
            throw new AccesRefuseException("Vous n'enseignez pas la matière " + matiere.getCode() + ".");
        }
        if (!new ClasseDao(em).classeAMatiere(classeId, matiereId)) {
            throw new AccesRefuseException(
                    "La matière " + matiere.getCode() + " n'est pas au programme de cette classe.");
        }
    }
}
