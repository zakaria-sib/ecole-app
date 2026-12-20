package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Matiere;

import java.util.List;
import java.util.Optional;

public class MatiereDao extends GenericDao<Matiere, Long> {

    public MatiereDao(EntityManager em) {
        super(em, Matiere.class);
    }

    public Optional<Matiere> findByCode(String code) {
        return em.createQuery("SELECT m FROM Matiere m WHERE m.code = :code", Matiere.class)
                .setParameter("code", code)
                .getResultStream()
                .findFirst();
    }

    public List<Matiere> findAllTriees() {
        return em.createQuery("SELECT m FROM Matiere m ORDER BY m.code", Matiere.class).getResultList();
    }

    /** Liste d'administration : chaque matière avec ses enseignants (une requête). */
    public List<Matiere> findAllAvecEnseignants() {
        return em.createQuery("SELECT m FROM Matiere m LEFT JOIN FETCH m.enseignants ORDER BY m.code",
                        Matiere.class)
                .getResultList();
    }

    public long countClasses(Long matiereId) {
        return em.createQuery("SELECT COUNT(c) FROM Classe c JOIN c.matieres m WHERE m.id = :matiereId", Long.class)
                .setParameter("matiereId", matiereId)
                .getSingleResult();
    }

    public long countEnseignants(Long matiereId) {
        return em.createQuery("SELECT COUNT(e) FROM Enseignant e JOIN e.matieres m WHERE m.id = :matiereId",
                        Long.class)
                .setParameter("matiereId", matiereId)
                .getSingleResult();
    }

    /** Matières enseignées par un enseignant (on part du côté propriétaire de la relation). */
    public List<Matiere> findByEnseignant(Long enseignantId) {
        return em.createQuery("SELECT m FROM Enseignant e JOIN e.matieres m WHERE e.id = :enseignantId "
                        + "ORDER BY m.code", Matiere.class)
                .setParameter("enseignantId", enseignantId)
                .getResultList();
    }
}
