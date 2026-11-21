package pl.gymclub.domain;

import static java.lang.String.format;

public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String entityName) {
        super(format("Nie znaleziono: %s", entityName));
    }
}
