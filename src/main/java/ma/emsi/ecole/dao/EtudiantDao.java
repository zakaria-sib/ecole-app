package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Etudiant;

import java.util.List;
import java.util.Optional;

public class EtudiantDao extends GenericDao<Etudiant, Long> {

    public EtudiantDao(EntityManager em) {
        super(em, Etudiant.class);
    }

    /**
     * Liste pour l'écran d'administration, qui affiche le nom de la classe.
     * LEFT JOIN FETCH charge la classe dans la MÊME requête SQL : la vue peut appeler
     * etudiant.getClasse().getNom() après fermeture de l'EntityManager sans LazyInitializationException.
     * LEFT car un étudiant peut ne pas avoir de classe.
     */
    public List<Etudiant> findAllAvecClasse() {
        return em.createQuery("SELECT e FROM Etudiant e LEFT JOIN FETCH e.classe "
                        + "ORDER BY e.nom, e.prenom", Etudiant.class)
                .getResultList();
    }

    public Optional<Etudiant> findByIdAvecClasse(Long id) {
        return em.createQuery("SELECT e FROM Etudiant e LEFT JOIN FETCH e.classe WHERE e.id = :id", Etudiant.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    public List<Etudiant> findByClasse(Long classeId) {
        return em.createQuery("SELECT e FROM Etudiant e WHERE e.classe.id = :classeId "
                        + "ORDER BY e.nom, e.prenom", Etudiant.class)
                .setParameter("classeId", classeId)
                .getResultList();
    }

    public long countActifs() {
        return em.createQuery("SELECT COUNT(e) FROM Etudiant e WHERE e.actif = true", Long.class)
                .getSingleResult();
    }

    public long countByClasse(Long classeId) {
        return em.createQuery("SELECT COUNT(e) FROM Etudiant e WHERE e.classe.id = :classeId", Long.class)
                .setParameter("classeId", classeId)
                .getSingleResult();
    }

    public boolean matriculeExiste(String matricule, Long idExclu) {
        return em.createQuery("SELECT e.id FROM Etudiant e WHERE e.matricule = :matricule", Long.class)
                .setParameter("matricule", matricule)
                .getResultStream()
                .anyMatch(id -> !id.equals(idExclu));
    }
}
