package pl.gymclub.domain;

public class AlreadyOnWaitingListException extends DomainException {

    public AlreadyOnWaitingListException() {
        super("Członek już oczekuje na wolne miejsce na tych zajęciach");
    }
}
