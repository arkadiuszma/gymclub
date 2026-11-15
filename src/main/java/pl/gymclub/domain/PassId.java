package pl.gymclub.domain;

import java.util.Objects;
import java.util.UUID;

public record PassId(UUID value) {

    public PassId {
        Objects.requireNonNull(value, "Identyfikator karnetu nie może być pusty");
    }

    public static PassId generate() {
        return new PassId(UUID.randomUUID());
    }
}
