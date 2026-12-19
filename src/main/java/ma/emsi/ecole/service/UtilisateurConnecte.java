package ma.emsi.ecole.service;

import ma.emsi.ecole.entity.Utilisateur;

import java.io.Serializable;
import java.util.Objects;

/**
 * Ce qui est stocké en session HTTP après la connexion : un objet IMMUABLE et minimal,
 * jamais l'entité Utilisateur. Pourquoi :
 *  - pas d'empreinte de mot de passe en mémoire de session (ni dans une session sérialisée sur disque) ;
 *  - pas d'entité détachée avec des associations LAZY (LazyInitializationException dans les JSP) ;
 *  - immuable (classe final, champs final, aucun setter) : partageable sans risque entre requêtes.
 */
public final class UtilisateurConnecte implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nom;
    private final String prenom;
    private final String role;

    public UtilisateurConnecte(Long id, String nom, String prenom, String role) {
        this.id = Objects.requireNonNull(id);
        this.nom = nom;
        this.prenom = prenom;
        this.role = Objects.requireNonNull(role);
    }

    /** Polymorphisme : getRole() renvoie ADMIN, ENSEIGNANT ou ETUDIANT selon la sous-classe réelle. */
    public static UtilisateurConnecte depuis(Utilisateur utilisateur) {
        return new UtilisateurConnecte(utilisateur.getId(), utilisateur.getNom(),
                utilisateur.getPrenom(), utilisateur.getRole());
    }

    public boolean aLeRole(String roleAttendu) {
        return role.equals(roleAttendu);
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getRole() {
        return role;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    @Override
    public String toString() {
        return "UtilisateurConnecte{id=" + id + ", role=" + role + "}";
    }
}
