package pl.gymclub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.IDomainEvent;

class DomainEventPublisherTest {
    private record TestEvent(String name) implements IDomainEvent {}

    private final DomainEventPublisher publisher = new DomainEventPublisher();

    @Test
    @DisplayName("Obserwatorzy dostają zdarzenie w kolejności zapisania się")
    void subscribersAreNotifiedInOrderOfSubscription() {
        List<String> calls = new ArrayList<>();
        publisher.subscribe(event -> calls.add("first"));
        publisher.subscribe(event -> calls.add("second"));

        publisher.publish(new TestEvent("a"));

        assertThat(calls).containsExactly("first", "second");
    }

    @Test
    @DisplayName(
            "Każdy obserwator dostaje wszystkie opublikowane zdarzenia w kolejności publikacji")
    void everySubscriberReceivesAllEventsInOrder() {
        List<IDomainEvent> receivedByFirst = new ArrayList<>();
        List<IDomainEvent> receivedBySecond = new ArrayList<>();
        publisher.subscribe(receivedByFirst::add);
        publisher.subscribe(receivedBySecond::add);
        List<IDomainEvent> events = List.of(new TestEvent("a"), new TestEvent("b"));

        publisher.publishAll(events);

        assertThat(receivedByFirst).containsExactlyElementsOf(events);
        assertThat(receivedBySecond).containsExactlyElementsOf(events);
    }

    @Test
    @DisplayName("Publikacja bez obserwatorów nie zwraca błędu")
    void publishingWithoutSubscribersDoesNothing() {
        TestEvent event = new TestEvent("a");

        assertThatCode(() -> publisher.publish(event)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Zapisanie pustego obserwatora zwraca błąd")
    void subscribingNullIsRejected() {
        assertThatThrownBy(() -> publisher.subscribe(null))
                .isInstanceOf(NullPointerException.class);
    }
}
