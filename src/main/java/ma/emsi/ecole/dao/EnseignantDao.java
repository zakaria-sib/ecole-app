package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Enseignant;

import java.util.List;
import java.util.Optional;

public class EnseignantDao extends GenericDao<Enseignant, Long> {

    public EnseignantDao(EntityManager em) {
        super(em, Enseignant.class);
    }

    /** Charge l'enseignant ET ses matières en une requête (affichage de la liste des matières). */
    public Optional<Enseignant> findByIdAvecMatieres(Long id) {
        return em.createQuery("SELECT e FROM Enseignant e LEFT JOIN FETCH e.matieres WHERE e.id = :id",
                        Enseignant.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    /** Hibernate 6 dédoublonne automatiquement les racines lors d'un JOIN FETCH sur une collection. */
    public List<Enseignant> findAllAvecMatieres() {
        return em.createQuery("SELECT e FROM Enseignant e LEFT JOIN FETCH e.matieres ORDER BY e.nom, e.prenom",
                        Enseignant.class)
                .getResultList();
    }

    /** Règle métier : l'enseignant enseigne-t-il cette matière ? (vérifié côté base, pas en mémoire) */
    public boolean enseigneMatiere(Long enseignantId, Long matiereId) {
        return em.createQuery("SELECT COUNT(m) FROM Enseignant e JOIN e.matieres m "
                        + "WHERE e.id = :enseignantId AND m.id = :matiereId", Long.class)
                .setParameter("enseignantId", enseignantId)
                .setParameter("matiereId", matiereId)
                .getSingleResult() > 0;
    }
}
