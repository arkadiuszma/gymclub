package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDate;
import java.util.Objects;

public record ValidityPeriod(LocalDate from, LocalDate to) {

    public ValidityPeriod {
        Objects.requireNonNull(from, "Data początku okresu nie może być pusta");
        Objects.requireNonNull(to, "Data końca okresu nie może być pusta");
        if (to.isBefore(from)) {
            throw new IllegalArgumentException(
                    format(
                            "Data końca okresu nie może być wcześniejsza niż data początku okresu (od %s, do %s)",
                            from, to));
        }
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    public ValidityPeriod extendByDays(long days) {
        if (days <= 0) {
            throw new IllegalArgumentException(format("Liczba dni musi być dodatnia: %s", days));
        }
        return new ValidityPeriod(from, to.plusDays(days));
    }
}
