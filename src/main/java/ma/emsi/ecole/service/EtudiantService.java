package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.AbsenceDao;
import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.dao.UtilisateurDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.exception.SuppressionImpossibleException;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;

import java.time.LocalDate;
import java.util.List;

public class EtudiantService {

    /** Création d'un étudiant et de son compte (mot de passe initial haché en BCrypt). */
    public Etudiant creer(String nom, String prenom, String email, String motDePasse,
                          String matricule, LocalDate dateNaissance, Long classeId) {
        String nomOk = Validation.obligatoire(nom, "nom", 60);
        String prenomOk = Validation.obligatoire(prenom, "prénom", 60);
        String emailOk = Validation.email(email);
        String matriculeOk = Validation.obligatoire(matricule, "matricule", 20);
        Validation.motDePasse(motDePasse);
        verifierDateNaissance(dateNaissance);
        // Hachage hors transaction : BCrypt est volontairement lent, inutile de garder une connexion ouverte
        String empreinte = MotDePasseUtil.hacher(motDePasse);

        return TransactionUtil.executer(em -> {
            verifierUnicite(em, emailOk, matriculeOk, null);
            Etudiant etudiant = new Etudiant(nomOk, prenomOk, emailOk, empreinte, matriculeOk, dateNaissance);
            if (classeId != null) {
                new ClasseDao(em).getById(classeId).ajouterEtudiant(etudiant);
            }
            return new EtudiantDao(em).save(etudiant);
        });
    }

    /** Modification : l'entité chargée est managée, le commit écrit les changements (pas besoin de merge). */
    public Etudiant modifier(Long id, String nom, String prenom, String email,
                             String matricule, LocalDate dateNaissance, Long classeId) {
        String nomOk = Validation.obligatoire(nom, "nom", 60);
        String prenomOk = Validation.obligatoire(prenom, "prénom", 60);
        String emailOk = Validation.email(email);
        String matriculeOk = Validation.obligatoire(matricule, "matricule", 20);
        verifierDateNaissance(dateNaissance);

        return TransactionUtil.executer(em -> {
            Etudiant etudiant = new EtudiantDao(em).getById(id);
            verifierUnicite(em, emailOk, matriculeOk, id);
            etudiant.setNom(nomOk);
            etudiant.setPrenom(prenomOk);
            etudiant.setEmail(emailOk);
            etudiant.setMatricule(matriculeOk);
            etudiant.setDateNaissance(dateNaissance);
            Classe classe = classeId == null ? null : new ClasseDao(em).getById(classeId);
            etudiant.setClasse(classe);
            return etudiant;
        });
    }

    /** Cas normal : on désactive le compte (l'historique de notes et d'absences est conservé). */
    public void desactiver(Long id) {
        changerEtat(id, false);
    }

    public void reactiver(Long id) {
        changerEtat(id, true);
    }

    // EtudiantDao.getById échoue si l'id n'est pas celui d'un étudiant ; entité managée -> UPDATE au commit
    private void changerEtat(Long id, boolean actif) {
        TransactionUtil.executerSansResultat(em -> new EtudiantDao(em).getById(id).setActif(actif));
    }

    /**
     * Suppression DÉFINITIVE, réservée à un étudiant sans aucune note ni absence
     * (ex. compte créé par erreur). Sinon SuppressionImpossibleException.
     */
    public void supprimer(Long id) {
        TransactionUtil.executerSansResultat(em -> {
            EtudiantDao etudiantDao = new EtudiantDao(em);
            Etudiant etudiant = etudiantDao.getById(id);
            long nbNotes = new NoteDao(em).countByEtudiant(id);
            long nbAbsences = new AbsenceDao(em).countByEtudiant(id);
            if (nbNotes > 0 || nbAbsences > 0) {
                throw new SuppressionImpossibleException(String.format(
                        "Impossible de supprimer l'étudiant %s : il a %d note(s) et %d absence(s) enregistrée(s). "
                                + "Désactivez son compte à la place.",
                        etudiant.getNomComplet(), nbNotes, nbAbsences));
            }
            etudiantDao.delete(etudiant);
        });
    }

    /** Étudiant avec sa classe chargée (utilisable dans une vue). */
    public Etudiant trouver(Long id) {
        return TransactionUtil.executer(em -> new EtudiantDao(em).findByIdAvecClasse(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Etudiant", "id = " + id)));
    }

    public List<Etudiant> lister() {
        return TransactionUtil.executer(em -> new EtudiantDao(em).findAllAvecClasse());
    }

    /** Liste filtrée par classe (null = toutes) ; classe chargée pour l'affichage. */
    public List<Etudiant> lister(Long classeId) {
        return lister().stream()
                .filter(e -> classeId == null
                        || (e.getClasse() != null && classeId.equals(e.getClasse().getId())))
                .toList();
    }

    public List<Etudiant> listerParClasse(Long classeId) {
        return TransactionUtil.executer(em -> {
            new ClasseDao(em).getById(classeId);
            return new EtudiantDao(em).findByClasse(classeId);
        });
    }

    private void verifierUnicite(EntityManager em, String email, String matricule, Long idExclu) {
        if (new UtilisateurDao(em).emailExiste(email, idExclu)) {
            throw new DonneeInvalideException("Cet email est déjà utilisé par un autre compte.");
        }
        if (new EtudiantDao(em).matriculeExiste(matricule, idExclu)) {
            throw new DonneeInvalideException("Ce matricule est déjà attribué.");
        }
    }

    private void verifierDateNaissance(LocalDate dateNaissance) {
        if (dateNaissance != null && !dateNaissance.isBefore(LocalDate.now())) {
            throw new DonneeInvalideException("La date de naissance doit être dans le passé.");
        }
    }
}
