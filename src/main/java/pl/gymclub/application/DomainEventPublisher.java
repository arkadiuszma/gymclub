package pl.gymclub.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import pl.gymclub.domain.IDomainEvent;

/** Podmiot wzorca Obserwator: przekazuje zdarzenia domenowe wszystkim zapisanym obserwatorom. */
public class DomainEventPublisher {
    private final List<IDomainEventListener> listeners = new ArrayList<>();

    public void subscribe(IDomainEventListener listener) {
        listeners.add(Objects.requireNonNull(listener, "Obserwator nie może być pusty"));
    }

    public void publish(IDomainEvent event) {
        listeners.forEach(listener -> listener.handle(event));
    }

    public void publishAll(List<? extends IDomainEvent> events) {
        events.forEach(this::publish);
    }
}
