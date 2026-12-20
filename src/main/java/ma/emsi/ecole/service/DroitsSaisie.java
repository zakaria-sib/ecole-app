package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.AccesRefuseException;

/**
 * Règle métier commune aux notes et aux absences :
 * un enseignant ne saisit que pour une matière QU'IL ENSEIGNE, dans une classe QUI A cette matière.
 * Vérifié côté serveur à chaque lecture et à chaque saisie : on ne fait jamais confiance aux ids
 * envoyés par le navigateur (URL ou champs cachés modifiables = attaque IDOR).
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

    /**
     * L'étudiant visé doit appartenir à la classe pour laquelle les droits ont été vérifiés,
     * et être actif : un compte désactivé est masqué des formulaires, et un formulaire falsifié est refusé.
     */
    static void verifierEtudiant(Etudiant etudiant, Long classeId) {
        if (etudiant.getClasse() == null || !etudiant.getClasse().getId().equals(classeId)) {
            throw new AccesRefuseException("Cet étudiant n'appartient pas à cette classe.");
        }
        if (!etudiant.isActif()) {
            throw new AccesRefuseException("Ce compte étudiant est désactivé : aucune saisie possible.");
        }
    }
}
