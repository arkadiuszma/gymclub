package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDateTime;

public class ClassNotStartedYetException extends DomainException {

    public ClassNotStartedYetException(LocalDateTime start) {
        super(format("Zajęcia jeszcze się nie rozpoczęły, start: %s", start));
    }
}
