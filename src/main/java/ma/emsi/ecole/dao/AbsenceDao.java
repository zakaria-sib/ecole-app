package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Absence;

import java.util.List;

public class AbsenceDao extends GenericDao<Absence, Long> {

    public AbsenceDao(EntityManager em) {
        super(em, Absence.class);
    }

    public List<Absence> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT a FROM Absence a JOIN FETCH a.matiere "
                        + "WHERE a.etudiant.id = :etudiantId ORDER BY a.date DESC", Absence.class)
                .setParameter("etudiantId", etudiantId)
                .getResultList();
    }

    public long countByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT COUNT(a) FROM Absence a WHERE a.etudiant.id = :etudiantId", Long.class)
                .setParameter("etudiantId", etudiantId)
                .getSingleResult();
    }

    public long countByMatiere(Long matiereId) {
        return em.createQuery("SELECT COUNT(a) FROM Absence a WHERE a.matiere.id = :matiereId", Long.class)
                .setParameter("matiereId", matiereId)
                .getSingleResult();
    }

    public long countByClasseEtMatiere(Long classeId, Long matiereId) {
        return em.createQuery("SELECT COUNT(a) FROM Absence a "
                        + "WHERE a.etudiant.classe.id = :classeId AND a.matiere.id = :matiereId", Long.class)
                .setParameter("classeId", classeId)
                .setParameter("matiereId", matiereId)
                .getSingleResult();
    }

    public List<Absence> findByClasseEtMatiere(Long classeId, Long matiereId) {
        return em.createQuery("SELECT a FROM Absence a JOIN FETCH a.etudiant "
                        + "WHERE a.etudiant.classe.id = :classeId AND a.matiere.id = :matiereId "
                        + "ORDER BY a.date DESC", Absence.class)
                .setParameter("classeId", classeId)
                .setParameter("matiereId", matiereId)
                .getResultList();
    }
}
