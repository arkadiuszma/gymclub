package pl.gymclub.domain;

import java.util.Objects;
import java.util.UUID;

public record MemberId(UUID value) {

    public MemberId {
        Objects.requireNonNull(value, "Identyfikator członka nie może być pusty");
    }

    public static MemberId generate() {
        return new MemberId(UUID.randomUUID());
    }
}
