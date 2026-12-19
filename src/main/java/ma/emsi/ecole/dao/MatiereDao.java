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

    /** Matières enseignées par un enseignant (on part du côté propriétaire de la relation). */
    public List<Matiere> findByEnseignant(Long enseignantId) {
        return em.createQuery("SELECT m FROM Enseignant e JOIN e.matieres m WHERE e.id = :enseignantId "
                        + "ORDER BY m.code", Matiere.class)
                .setParameter("enseignantId", enseignantId)
                .getResultList();
    }
}
