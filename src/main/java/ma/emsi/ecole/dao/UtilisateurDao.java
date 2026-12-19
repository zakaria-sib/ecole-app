package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Utilisateur;

import java.util.Optional;

/**
 * Requêtes POLYMORPHES : "FROM Utilisateur" renvoie des Admin, Enseignant ou Etudiant
 * (Hibernate fait les jointures avec les tables des sous-classes grâce à la stratégie JOINED).
 */
public class UtilisateurDao extends GenericDao<Utilisateur, Long> {

    public UtilisateurDao(EntityManager em) {
        super(em, Utilisateur.class);
    }

    /** L'email doit déjà être normalisé (trim + minuscules) par la couche service. */
    public Optional<Utilisateur> findByEmail(String email) {
        return em.createQuery("SELECT u FROM Utilisateur u WHERE u.email = :email", Utilisateur.class)
                .setParameter("email", email)
                .getResultStream()
                .findFirst();
    }

    public long compterAdminsActifs() {
        return em.createQuery("SELECT COUNT(a) FROM Admin a WHERE a.actif = true", Long.class)
                .getSingleResult();
    }

    /** Email déjà pris par un AUTRE utilisateur que idExclu (null à la création). */
    public boolean emailExiste(String email, Long idExclu) {
        return em.createQuery("SELECT u.id FROM Utilisateur u WHERE u.email = :email", Long.class)
                .setParameter("email", email)
                .getResultStream()
                .anyMatch(id -> !id.equals(idExclu));
    }
}
