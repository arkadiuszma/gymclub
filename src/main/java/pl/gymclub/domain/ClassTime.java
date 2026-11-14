package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

public record ClassTime(LocalDateTime start, Duration duration) {

    public ClassTime {
        Objects.requireNonNull(start, "Początek zajęć nie może być pusty");
        Objects.requireNonNull(duration, "Czas trwania zajęć nie może być pusty");
        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(
                    format("Czas trwania musi być dodatni: %s", duration));
        }
    }

    public LocalDateTime end() {
        return start.plus(duration);
    }

    public boolean hasStartedBy(LocalDateTime moment) {
        return !moment.isBefore(start);
    }

    public boolean overlapsWith(ClassTime other) {
        return start.isBefore(other.end()) && other.start.isBefore(end());
    }
}
