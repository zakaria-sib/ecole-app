package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.UtilisateurDao;
import ma.emsi.ecole.entity.Utilisateur;
import ma.emsi.ecole.exception.AuthentificationException;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public class AuthService {

    static final String MSG_IDENTIFIANTS = "Email ou mot de passe incorrect.";
    static final String MSG_DESACTIVE = "Ce compte est désactivé. Contactez l'administration.";

    /*
     * Empreinte factice : si l'email n'existe pas, on fait quand même un BCrypt.checkpw.
     * Le temps de réponse est alors le même que pour un mauvais mot de passe :
     * un attaquant ne peut pas deviner quels emails existent en chronométrant les réponses.
     */
    private static final String EMPREINTE_FACTICE = MotDePasseUtil.hacher(UUID.randomUUID().toString());

    /**
     * @return l'utilisateur connecté (objet de session immuable)
     * @throws AuthentificationException identifiants faux, ou compte désactivé
     */
    public UtilisateurConnecte authentifier(String email, String motDePasse) {
        String emailNormalise = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        Optional<Utilisateur> trouve = emailNormalise.isEmpty()
                ? Optional.empty()
                : TransactionUtil.executer(em -> new UtilisateurDao(em).findByEmail(emailNormalise));

        String empreinte = trouve.map(Utilisateur::getMotDePasseHash).orElse(EMPREINTE_FACTICE);
        boolean motDePasseOk = MotDePasseUtil.verifier(motDePasse, empreinte);

        if (trouve.isEmpty() || !motDePasseOk) {
            throw new AuthentificationException(MSG_IDENTIFIANTS);   // même message dans les deux cas
        }
        Utilisateur utilisateur = trouve.get();
        // Vérifié APRÈS le mot de passe : on ne révèle l'état du compte qu'à qui connaît son mot de passe
        if (!utilisateur.isActif()) {
            throw new AuthentificationException(MSG_DESACTIVE);
        }
        return UtilisateurConnecte.depuis(utilisateur);
    }

    /** Appelé par AuthFilter à chaque requête : faux si le compte a été désactivé ou supprimé. */
    public boolean estToujoursActif(Long utilisateurId) {
        return TransactionUtil.executer(em -> new UtilisateurDao(em).estActif(utilisateurId)).orElse(false);
    }
}
