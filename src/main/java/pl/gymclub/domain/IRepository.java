package pl.gymclub.domain;

import java.util.List;
import java.util.Optional;

/**
 * @param <T> typ encji
 * @param <I> typ identyfikatora encji
 */
public interface IRepository<T extends Entity<I>, I> {

    void save(T entity);

    Optional<T> findById(I id);

    List<T> findAll();
}
