package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Classe;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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

    /**
     * Nombre d'étudiants de chaque classe en UNE requête (GROUP BY), au lieu d'une requête par classe.
     * Résultat : Map<id classe, nombre> ; une classe vide n'y figure pas.
     */
    public Map<Long, Long> nombreEtudiantsParClasse() {
        return em.createQuery("SELECT e.classe.id, COUNT(e) FROM Etudiant e "
                        + "WHERE e.classe IS NOT NULL GROUP BY e.classe.id", Object[].class)
                .getResultStream()
                .collect(Collectors.toMap(ligne -> (Long) ligne[0], ligne -> (Long) ligne[1]));
    }

    /** Même chose en ne comptant que les comptes actifs (taille des formulaires de saisie). */
    public Map<Long, Long> nombreEtudiantsActifsParClasse() {
        return em.createQuery("SELECT e.classe.id, COUNT(e) FROM Etudiant e "
                        + "WHERE e.classe IS NOT NULL AND e.actif = true GROUP BY e.classe.id", Object[].class)
                .getResultStream()
                .collect(Collectors.toMap(ligne -> (Long) ligne[0], ligne -> (Long) ligne[1]));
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
