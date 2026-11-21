package pl.gymclub.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.application.DomainEventPublisher;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.IDomainEvent;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.MemberPromotedFromWaitingList;

class PromotionNotifierTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    private final PromotionNotifier notifier =
            new PromotionNotifier(members, new PrintStream(bytes, true, StandardCharsets.UTF_8));

    private String printed() {
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static MemberPromotedFromWaitingList promotionOf(MemberId memberId) {
        return new MemberPromotedFromWaitingList(
                ClassSessionId.generate(), "Joga", memberId, START);
    }

    @Test
    @DisplayName("Powiadomienie zawiera imię i nazwisko członka, nazwę i termin zajęć")
    void notificationContainsMemberNameAndClassData() {
        Member member = new Member(MemberId.generate(), "Jan Kowalski", false);
        members.save(member);

        notifier.handle(promotionOf(member.id()));

        assertThat(printed()).contains("Jan Kowalski", "Joga", "10.03.2026 18:00");
    }

    @Test
    @DisplayName("Dla nieznanego członka powiadomienie zawiera jego identyfikator")
    void notificationFallsBackToIdWhenMemberIsUnknown() {
        MemberId unknown = MemberId.generate();

        notifier.handle(promotionOf(unknown));

        assertThat(printed()).contains(unknown.value().toString());
    }

    @Test
    @DisplayName("Inne zdarzenia są ignorowane")
    void otherEventsAreIgnored() {
        notifier.handle(new IDomainEvent() {});

        assertThat(printed()).isEmpty();
    }

    @Test
    @DisplayName("Powiadomienie działa jako obserwator wydawcy zdarzeń")
    void worksAsSubscriberOfPublisher() {
        Member member = new Member(MemberId.generate(), "Anna Nowak", true);
        members.save(member);
        DomainEventPublisher publisher = new DomainEventPublisher();
        publisher.subscribe(notifier);

        publisher.publish(promotionOf(member.id()));

        assertThat(printed()).contains("Anna Nowak");
    }
}
