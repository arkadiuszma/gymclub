package pl.gymclub.domain;

public class AlreadyEnrolledException extends DomainException {

    public AlreadyEnrolledException() {
        super("Członek jest już zapisany na te zajęcia");
    }
}
