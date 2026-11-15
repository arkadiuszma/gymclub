package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDate;

public class PassInactiveException extends DomainException {

    public PassInactiveException(LocalDate date) {
        super(format("Karnet nie jest aktywny w dniu: %s", date));
    }
}
