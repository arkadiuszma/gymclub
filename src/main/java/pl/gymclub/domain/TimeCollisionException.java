package pl.gymclub.domain;

import static java.lang.String.format;

public class TimeCollisionException extends DomainException {

    public TimeCollisionException(String className) {
        super(format("Zapis koliduje czasowo z zajęciami: %s", className));
    }
}
