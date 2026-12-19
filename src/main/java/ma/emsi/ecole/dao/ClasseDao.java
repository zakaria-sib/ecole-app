package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Classe;

import java.util.List;
import java.util.Optional;

public class ClasseDao extends GenericDao<Classe, Long> {

    public ClasseDao(EntityManager em) {
        super(em, Classe.class);
    }

    public Optional<Classe> findByNom(String nom) {
        return em.createQuery("SELECT c FROM Classe c WHERE c.nom = :nom", Classe.class)
                .setParameter("nom", nom)
                .getResultStream()
                .findFirst();
    }

    public List<Classe> findAllTriees() {
        return em.createQuery("SELECT c FROM Classe c ORDER BY c.nom", Classe.class).getResultList();
    }

    public Optional<Classe> findByIdAvecMatieres(Long id) {
        return em.createQuery("SELECT c FROM Classe c LEFT JOIN FETCH c.matieres WHERE c.id = :id", Classe.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    public List<Classe> findAllAvecMatieres() {
        return em.createQuery("SELECT c FROM Classe c LEFT JOIN FETCH c.matieres ORDER BY c.nom", Classe.class)
                .getResultList();
    }

    /** Classes qui ont cette matière à leur programme. */
    public List<Classe> findByMatiere(Long matiereId) {
        return em.createQuery("SELECT c FROM Classe c JOIN c.matieres m WHERE m.id = :matiereId ORDER BY c.nom",
                        Classe.class)
                .setParameter("matiereId", matiereId)
                .getResultList();
    }

    /** Règle métier : la matière est-elle au programme de la classe ? */
    public boolean classeAMatiere(Long classeId, Long matiereId) {
        return em.createQuery("SELECT COUNT(m) FROM Classe c JOIN c.matieres m "
                        + "WHERE c.id = :classeId AND m.id = :matiereId", Long.class)
                .setParameter("classeId", classeId)
                .setParameter("matiereId", matiereId)
                .getSingleResult() > 0;
    }
}
