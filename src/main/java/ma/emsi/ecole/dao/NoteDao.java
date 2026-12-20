package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;

import java.util.List;
import java.util.Optional;

public class NoteDao extends GenericDao<Note, Long> {

    public NoteDao(EntityManager em) {
        super(em, Note.class);
    }

    /** Relevé d'un étudiant : la matière (nom, coefficient) est chargée avec chaque note. */
    public List<Note> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.matiere "
                        + "WHERE n.etudiant.id = :etudiantId ORDER BY n.matiere.code, n.type", Note.class)
                .setParameter("etudiantId", etudiantId)
                .getResultList();
    }

    public long countByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT COUNT(n) FROM Note n WHERE n.etudiant.id = :etudiantId", Long.class)
                .setParameter("etudiantId", etudiantId)
                .getSingleResult();
    }

    public long countByMatiere(Long matiereId) {
        return em.createQuery("SELECT COUNT(n) FROM Note n WHERE n.matiere.id = :matiereId", Long.class)
                .setParameter("matiereId", matiereId)
                .getSingleResult();
    }

    public long countByEnseignant(Long enseignantId) {
        return em.createQuery("SELECT COUNT(n) FROM Note n WHERE n.enseignant.id = :enseignantId", Long.class)
                .setParameter("enseignantId", enseignantId)
                .getSingleResult();
    }

    public long countByClasseEtMatiere(Long classeId, Long matiereId) {
        return em.createQuery("SELECT COUNT(n) FROM Note n "
                        + "WHERE n.etudiant.classe.id = :classeId AND n.matiere.id = :matiereId", Long.class)
                .setParameter("classeId", classeId)
                .setParameter("matiereId", matiereId)
                .getSingleResult();
    }

    /** Toutes les notes d'une classe, avec étudiant et matière : base du calcul des moyennes de classe. */
    public List<Note> findByClasse(Long classeId) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.etudiant JOIN FETCH n.matiere "
                        + "WHERE n.etudiant.classe.id = :classeId", Note.class)
                .setParameter("classeId", classeId)
                .getResultList();
    }

    /** Notes d'une classe dans une matière (formulaire de saisie de l'enseignant). */
    public List<Note> findByClasseEtMatiere(Long classeId, Long matiereId) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.etudiant "
                        + "WHERE n.etudiant.classe.id = :classeId AND n.matiere.id = :matiereId", Note.class)
                .setParameter("classeId", classeId)
                .setParameter("matiereId", matiereId)
                .getResultList();
    }

    /** Au plus une note par (étudiant, matière, type) : contrainte d'unicité en base. */
    public Optional<Note> findByEtudiantMatiereType(Long etudiantId, Long matiereId, TypeNote type) {
        return em.createQuery("SELECT n FROM Note n WHERE n.etudiant.id = :etudiantId "
                        + "AND n.matiere.id = :matiereId AND n.type = :type", Note.class)
                .setParameter("etudiantId", etudiantId)
                .setParameter("matiereId", matiereId)
                .setParameter("type", type)
                .getResultStream()
                .findFirst();
    }
}
