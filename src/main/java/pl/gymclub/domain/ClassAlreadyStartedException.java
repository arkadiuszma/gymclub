package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDateTime;

public class ClassAlreadyStartedException extends DomainException {

    public ClassAlreadyStartedException(LocalDateTime start) {
        super(format("Zajęcia rozpoczęły się o: %s", start));
    }
}
