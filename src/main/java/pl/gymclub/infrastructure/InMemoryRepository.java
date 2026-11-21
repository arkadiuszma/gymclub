package pl.gymclub.infrastructure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import pl.gymclub.domain.Entity;
import pl.gymclub.domain.IRepository;

public class InMemoryRepository<T extends Entity<I>, I> implements IRepository<T, I> {
    private final Map<I, T> storage = new LinkedHashMap<>();

    @Override
    public void save(T entity) {
        Objects.requireNonNull(entity, "Encja nie może być pusta");
        storage.put(entity.id(), entity);
    }

    @Override
    public Optional<T> findById(I id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<T> findAll() {
        return List.copyOf(storage.values());
    }
}
