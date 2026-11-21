package pl.gymclub.application;

import pl.gymclub.domain.IDomainEvent;

public interface IDomainEventListener {

    void handle(IDomainEvent event);
}
