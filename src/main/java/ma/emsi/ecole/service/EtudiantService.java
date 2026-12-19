package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.UtilisateurDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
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

    /** Suppression : cascade = ALL sur notes et absences, elles sont supprimées avec l'étudiant. */
    public void supprimer(Long id) {
        TransactionUtil.executerSansResultat(em -> new EtudiantDao(em).deleteById(id));
    }

    /** Étudiant avec sa classe chargée (utilisable dans une vue). */
    public Etudiant trouver(Long id) {
        return TransactionUtil.executer(em -> new EtudiantDao(em).findByIdAvecClasse(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Etudiant", "id = " + id)));
    }

    public List<Etudiant> lister() {
        return TransactionUtil.executer(em -> new EtudiantDao(em).findAllAvecClasse());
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
