package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.UtilisateurDao;
import ma.emsi.ecole.entity.Admin;
import ma.emsi.ecole.entity.Utilisateur;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;

/**
 * Opérations communes à tous les comptes (requêtes polymorphes sur Utilisateur).
 * Les utilisateurs sont DÉSACTIVÉS, pas supprimés : leurs notes, absences et saisies restent dans l'historique.
 */
public class UtilisateurService {

    public void desactiver(Long utilisateurId) {
        TransactionUtil.executerSansResultat(em -> {
            UtilisateurDao dao = new UtilisateurDao(em);
            Utilisateur utilisateur = dao.getById(utilisateurId);   // Admin, Enseignant ou Etudiant
            // instanceof : règle propre aux administrateurs, ne jamais bloquer l'accès à l'application
            if (utilisateur instanceof Admin && utilisateur.isActif() && dao.compterAdminsActifs() <= 1) {
                throw new AccesRefuseException("Impossible de désactiver le dernier administrateur actif.");
            }
            utilisateur.setActif(false);   // entité managée : UPDATE au commit
        });
    }

    public void reactiver(Long utilisateurId) {
        TransactionUtil.executerSansResultat(em -> new UtilisateurDao(em).getById(utilisateurId).setActif(true));
    }

    /** L'administrateur fixe un nouveau mot de passe (même politique qu'à la création), haché en BCrypt. */
    public void reinitialiserMotDePasse(Long utilisateurId, String nouveauMotDePasse) {
        Validation.motDePasse(nouveauMotDePasse);
        String empreinte = MotDePasseUtil.hacher(nouveauMotDePasse);
        TransactionUtil.executerSansResultat(em ->
                new UtilisateurDao(em).getById(utilisateurId).setMotDePasseHash(empreinte));
    }
}
