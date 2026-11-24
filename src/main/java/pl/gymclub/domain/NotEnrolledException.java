package pl.gymclub.domain;

public class NotEnrolledException extends DomainException {

    public NotEnrolledException() {
        super("Członek nie jest zapisany na te zajęcia");
    }
}
