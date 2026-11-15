package pl.gymclub.domain;

import static java.lang.String.format;

public class NoFreeSpotsException extends DomainException {

    public NoFreeSpotsException(String className) {
        super(format("Brak wolnych miejsc na zajęciach: %s", className));
    }
}
