package pl.gymclub.domain;

public class AlreadyMarkedAbsentException extends DomainException {

    public AlreadyMarkedAbsentException() {
        super("Nieobecność tego członka na tych zajęciach została już oznaczona");
    }
}
