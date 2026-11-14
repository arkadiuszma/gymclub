package pl.gymclub.domain;

import java.util.Objects;

/**
 * @param <I> typ identyfikatora encji
 */
public abstract class Entity<I> {
    private final I id;

    protected Entity(I id) {
        this.id = Objects.requireNonNull(id, "Identyfikator nie może być pusty");
    }

    public I id() {
        return id;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        return id.equals(((Entity<?>) other).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
}
