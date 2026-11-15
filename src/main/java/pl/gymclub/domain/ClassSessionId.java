package pl.gymclub.domain;

import java.util.Objects;
import java.util.UUID;

public record ClassSessionId(UUID value) {

    public ClassSessionId {
        Objects.requireNonNull(value, "Identyfikator zajęć nie może być pusty");
    }

    public static ClassSessionId generate() {
        return new ClassSessionId(UUID.randomUUID());
    }
}
