package vn.edu.vju.lms.common.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** EntityManager-based DAO shared by every entity; subclasses add their own JPQL queries. */
public abstract class HibernateGenericDao<K, T> implements IGenericDao<K, T> {

    @PersistenceContext
    protected EntityManager entityManager;

    private final Class<T> type;

    protected HibernateGenericDao(Class<T> type) {
        this.type = type;
    }

    @Override
    public Optional<T> findById(K id) {
        return id == null ? Optional.empty() : Optional.ofNullable(entityManager.find(type, id));
    }

    @Override
    public List<T> findAll() {
        return entityManager.createQuery("SELECT e FROM " + type.getSimpleName() + " e", type).getResultList();
    }

    @Override
    public T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    @Override
    public T merge(T entity) {
        return entityManager.merge(entity);
    }

    @Override
    public void remove(T entity) {
        entityManager.remove(entityManager.contains(entity) ? entity : entityManager.merge(entity));
    }

    @Override
    public long count() {
        return entityManager.createQuery("SELECT COUNT(e) FROM " + type.getSimpleName() + " e", Long.class)
                .getSingleResult();
    }

    /** Rows whose {@code field} equals {@code value}, in the given JPQL order (may be blank). */
    protected List<T> where(String field, Object value, String orderBy) {
        String jpql = "SELECT e FROM " + type.getSimpleName() + " e WHERE e." + field + " = :value"
                + (orderBy == null || orderBy.isBlank() ? "" : " ORDER BY " + orderBy);
        return list(jpql, Map.of("value", value));
    }

    protected List<T> whereIn(String field, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return list("SELECT e FROM " + type.getSimpleName() + " e WHERE e." + field + " IN :values",
                Map.of("values", values));
    }

    protected List<T> list(String jpql, Map<String, ?> parameters) {
        TypedQuery<T> query = entityManager.createQuery(jpql, type);
        parameters.forEach(query::setParameter);
        return query.getResultList();
    }

    protected Optional<T> single(String jpql, Map<String, ?> parameters) {
        TypedQuery<T> query = entityManager.createQuery(jpql, type).setMaxResults(1);
        parameters.forEach(query::setParameter);
        try {
            return Optional.of(query.getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }
}
