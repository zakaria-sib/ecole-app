package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.dao.UtilisateurDao;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.exception.SuppressionImpossibleException;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class EnseignantService {

    public List<Enseignant> lister() {
        return TransactionUtil.executer(em -> new EnseignantDao(em).findAllAvecMatieres());
    }

    public Enseignant trouver(Long id) {
        return TransactionUtil.executer(em -> new EnseignantDao(em).findByIdAvecMatieres(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Enseignant", "id = " + id)));
    }

    /** Création du compte enseignant avec un mot de passe initial (haché en BCrypt). */
    public Enseignant creer(String nom, String prenom, String email, String motDePasse, String specialite) {
        String nomOk = Validation.obligatoire(nom, "nom", 60);
        String prenomOk = Validation.obligatoire(prenom, "prénom", 60);
        String emailOk = Validation.email(email);
        String specialiteOk = Validation.facultatif(specialite, "spécialité", 100);
        Validation.motDePasse(motDePasse);
        String empreinte = MotDePasseUtil.hacher(motDePasse);   // hors transaction (BCrypt est lent)

        return TransactionUtil.executer(em -> {
            verifierEmailLibre(new UtilisateurDao(em), emailOk, null);
            return new EnseignantDao(em).save(new Enseignant(nomOk, prenomOk, emailOk, empreinte, specialiteOk));
        });
    }

    public Enseignant modifier(Long id, String nom, String prenom, String email, String specialite) {
        String nomOk = Validation.obligatoire(nom, "nom", 60);
        String prenomOk = Validation.obligatoire(prenom, "prénom", 60);
        String emailOk = Validation.email(email);
        String specialiteOk = Validation.facultatif(specialite, "spécialité", 100);
        return TransactionUtil.executer(em -> {
            Enseignant enseignant = new EnseignantDao(em).getById(id);
            verifierEmailLibre(new UtilisateurDao(em), emailOk, id);
            enseignant.setNom(nomOk);
            enseignant.setPrenom(prenomOk);
            enseignant.setEmail(emailOk);
            enseignant.setSpecialite(specialiteOk);
            return enseignant;
        });
    }

    /** Affectation des matières enseignées (cases cochées) ; les notes déjà saisies restent dans l'historique. */
    public void definirMatieres(Long enseignantId, Set<Long> matiereIds) {
        TransactionUtil.executerSansResultat(em -> {
            Enseignant enseignant = new EnseignantDao(em).getById(enseignantId);
            MatiereDao matiereDao = new MatiereDao(em);
            Set<Matiere> voulues = matiereIds.stream()
                    .map(matiereDao::getById)
                    .collect(Collectors.toSet());

            Set<Matiere> aRetirer = enseignant.getMatieres().stream()
                    .filter(m -> !voulues.contains(m))
                    .collect(Collectors.toSet());
            aRetirer.forEach(enseignant::retirerMatiere);
            voulues.forEach(enseignant::ajouterMatiere);
        });
    }

    public void desactiver(Long id) {
        changerEtat(id, false);
    }

    public void reactiver(Long id) {
        changerEtat(id, true);
    }

    /**
     * Suppression définitive refusée si l'enseignant a saisi des notes (note.enseignant_id le référence).
     * Ses affectations (enseignant_matiere, possédées par lui) sont supprimées avec lui.
     */
    public void supprimer(Long id) {
        TransactionUtil.executerSansResultat(em -> {
            EnseignantDao enseignantDao = new EnseignantDao(em);
            Enseignant enseignant = enseignantDao.getById(id);
            long nbNotes = new NoteDao(em).countByEnseignant(id);
            if (nbNotes > 0) {
                throw new SuppressionImpossibleException(String.format(
                        "Impossible de supprimer l'enseignant %s : il a saisi %d note(s). Désactivez son compte à la place.",
                        enseignant.getNomComplet(), nbNotes));
            }
            // Côté inverse (Matiere.enseignants) tenu à jour en mémoire, par cohérence
            Set.copyOf(enseignant.getMatieres()).forEach(enseignant::retirerMatiere);
            enseignantDao.delete(enseignant);
        });
    }

    // EnseignantDao.getById échoue si l'id n'est pas celui d'un enseignant
    private void changerEtat(Long id, boolean actif) {
        TransactionUtil.executerSansResultat(em -> new EnseignantDao(em).getById(id).setActif(actif));
    }

    private void verifierEmailLibre(UtilisateurDao dao, String email, Long idExclu) {
        if (dao.emailExiste(email, idExclu)) {
            throw new DonneeInvalideException("Cet email est déjà utilisé par un autre compte.");
        }
    }
}
