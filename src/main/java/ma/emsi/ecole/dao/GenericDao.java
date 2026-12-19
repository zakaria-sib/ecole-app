package ma.emsi.ecole.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import ma.emsi.ecole.exception.EntiteIntrouvableException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * DAO générique : les opérations CRUD communes à toutes les entités, écrites une seule fois.
 * T = type de l'entité, ID = type de sa clé primaire.
 *
 * Le DAO ne gère PAS les transactions : il reçoit l'EntityManager de la couche service,
 * qui décide où commence et où finit l'unité de travail (voir TransactionUtil).
 */
public abstract class GenericDao<T, ID> {

    protected final EntityManager em;
    private final Class<T> classeEntite;

    protected GenericDao(EntityManager em, Class<T> classeEntite) {
        this.em = Objects.requireNonNull(em, "EntityManager obligatoire");
        this.classeEntite = classeEntite;
    }

    /** INSERT : l'entité devient "managée" et reçoit son id. */
    public T save(T entite) {
        em.persist(entite);
        return entite;
    }

    public Optional<T> findById(ID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(classeEntite, id));
    }

    /** Comme findById, mais lève EntiteIntrouvableException si l'entité n'existe pas. */
    public T getById(ID id) {
        return findById(id).orElseThrow(
                () -> new EntiteIntrouvableException(classeEntite.getSimpleName(), "id = " + id));
    }

    /**
     * SELECT de toutes les lignes, via l'API Criteria : la requête est construite par objets,
     * sans concaténer le nom de l'entité dans une chaîne JPQL.
     */
    public List<T> findAll() {
        CriteriaQuery<T> requete = em.getCriteriaBuilder().createQuery(classeEntite);
        requete.select(requete.from(classeEntite));
        return em.createQuery(requete).getResultList();
    }

    /** Pour une entité DÉTACHÉE : merge copie son état dans une instance managée et la renvoie. */
    public T update(T entite) {
        return em.merge(entite);
    }

    /** remove exige une entité managée : on la rattache d'abord si besoin. */
    public void delete(T entite) {
        em.remove(em.contains(entite) ? entite : em.merge(entite));
    }

    public void deleteById(ID id) {
        em.remove(getById(id));
    }

    public long count() {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> requete = cb.createQuery(Long.class);
        requete.select(cb.count(requete.from(classeEntite)));
        return em.createQuery(requete).getSingleResult();
    }
}
