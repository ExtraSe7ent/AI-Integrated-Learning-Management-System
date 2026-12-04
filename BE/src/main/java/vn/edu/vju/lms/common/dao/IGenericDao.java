package vn.edu.vju.lms.common.dao;

import java.util.List;
import java.util.Optional;

public interface IGenericDao<K, T> {

    Optional<T> findById(K id);

    List<T> findAll();

    T persist(T entity);

    T merge(T entity);

    void remove(T entity);

    long count();
}
