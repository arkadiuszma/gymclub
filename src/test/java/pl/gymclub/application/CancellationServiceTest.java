package pl.gymclub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.CancellationOutcome;
import pl.gymclub.domain.ClassAlreadyStartedException;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.EntityNotFoundException;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.IDomainEvent;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.MemberPromotedFromWaitingList;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.TimePass;
import pl.gymclub.domain.ValidityPeriod;
import pl.gymclub.infrastructure.InMemoryRepository;

class CancellationServiceTest {
    private static final Clock ENROLLMENT_CLOCK = clockAt("2026-03-08T12:00:00Z");
    private static final String MORE_THAN_TWO_HOURS_BEFORE = "2026-03-09T12:00:00Z";
    private static final String LESS_THAN_TWO_HOURS_BEFORE = "2026-03-10T17:00:00Z";
    private static final String AFTER_START = "2026-03-10T18:30:00Z";
    private static final LocalDateTime CLASS_START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final ValidityPeriod MARCH =
            new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));

    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final InMemoryRepository<ClassSession, ClassSessionId> sessions =
            new InMemoryRepository<>();
    private final InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
    private final DomainEventPublisher publisher = new DomainEventPublisher();
    private final List<IDomainEvent> published = new ArrayList<>();
    private final EnrollmentService enrollment =
            new EnrollmentService(
                    members,
                    sessions,
                    passes,
                    EnrollmentChecks.standard(passes, sessions, ENROLLMENT_CLOCK),
                    ENROLLMENT_CLOCK);

    CancellationServiceTest() {
        publisher.subscribe(published::add);
    }

    private static Clock clockAt(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    private CancellationService cancellationAt(String instant) {
        return new CancellationService(members, sessions, passes, publisher, clockAt(instant));
    }

    private MemberId newMember() {
        Member member = new Member(MemberId.generate(), "Jan Kowalski", false);
        members.save(member);
        return member.id();
    }

    private MemberId memberWithTimePass() {
        MemberId memberId = newMember();
        passes.save(new TimePass(PassId.generate(), memberId, MARCH));
        return memberId;
    }

    private EntryPackPass packPassFor(MemberId memberId) {
        EntryPackPass pass = new EntryPackPass(PassId.generate(), memberId, MARCH, 10);
        passes.save(pass);
        return pass;
    }

    private ClassSession newSession(int capacity) {
        ClassTime time = new ClassTime(CLASS_START, Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, capacity);
        sessions.save(session);
        return session;
    }

    @Test
    @DisplayName("Anulowanie w terminie zwraca wejście do karnetu pakietowego")
    void onTimeCancellationRestoresEntryOfEntryPackPass() {
        MemberId memberId = newMember();
        EntryPackPass pass = packPassFor(memberId);
        ClassSession session = newSession(10);
        enrollment.enroll(memberId, session.id());

        CancellationOutcome outcome =
                cancellationAt(MORE_THAN_TWO_HOURS_BEFORE).cancel(memberId, session.id());

        assertThat(outcome).isEqualTo(CancellationOutcome.ON_TIME);
        assertThat(pass.remainingEntries()).isEqualTo(10);
        assertThat(session.isEnrolled(memberId)).isFalse();
    }

    @Test
    @DisplayName("Spóźnione anulowanie usuwa członka z zajęć, ale nie zwraca wejścia")
    void lateCancellationRemovesMemberButKeepsEntryUsed() {
        MemberId memberId = newMember();
        EntryPackPass pass = packPassFor(memberId);
        ClassSession session = newSession(10);
        enrollment.enroll(memberId, session.id());

        CancellationOutcome outcome =
                cancellationAt(LESS_THAN_TWO_HOURS_BEFORE).cancel(memberId, session.id());

        assertThat(outcome).isEqualTo(CancellationOutcome.LATE);
        assertThat(pass.remainingEntries()).isEqualTo(9);
        assertThat(session.isEnrolled(memberId)).isFalse();
    }

    @Test
    @DisplayName("Anulowanie w terminie z karnetem czasowym tylko usuwa członka z zajęć")
    void onTimeCancellationWithTimePassJustRemovesMember() {
        MemberId memberId = memberWithTimePass();
        ClassSession session = newSession(10);
        enrollment.enroll(memberId, session.id());

        CancellationOutcome outcome =
                cancellationAt(MORE_THAN_TWO_HOURS_BEFORE).cancel(memberId, session.id());

        assertThat(outcome).isEqualTo(CancellationOutcome.ON_TIME);
        assertThat(session.isEnrolled(memberId)).isFalse();
    }

    @Test
    @DisplayName("Anulowanie oddaje miejsce osobie z listy oczekujących i publikuje zdarzenie")
    void cancellationPromotesWaitingMemberAndPublishesEvent() {
        ClassSession session = newSession(1);
        MemberId enrolled = memberWithTimePass();
        MemberId waiting = memberWithTimePass();
        enrollment.enroll(enrolled, session.id());
        enrollment.enroll(waiting, session.id());

        cancellationAt(MORE_THAN_TWO_HOURS_BEFORE).cancel(enrolled, session.id());

        assertThat(session.isEnrolled(waiting)).isTrue();
        assertThat(published)
                .containsExactly(
                        new MemberPromotedFromWaitingList(
                                session.id(), "Joga", waiting, CLASS_START));
    }

    @Test
    @DisplayName("Anulowanie bez osób na liście oczekujących niczego nie publikuje")
    void cancellationWithoutWaitingMembersPublishesNothing() {
        MemberId memberId = memberWithTimePass();
        ClassSession session = newSession(10);
        enrollment.enroll(memberId, session.id());

        cancellationAt(MORE_THAN_TWO_HOURS_BEFORE).cancel(memberId, session.id());

        assertThat(published).isEmpty();
    }

    @Test
    @DisplayName("Odrzucone anulowanie nie zwraca wejścia i niczego nie publikuje")
    void rejectedCancellationDoesNotRestoreEntryOrPublish() {
        MemberId memberId = newMember();
        EntryPackPass pass = packPassFor(memberId);
        ClassSessionId sessionId = newSession(10).id();
        enrollment.enroll(memberId, sessionId);
        CancellationService afterStart = cancellationAt(AFTER_START);

        assertThatThrownBy(() -> afterStart.cancel(memberId, sessionId))
                .isInstanceOf(ClassAlreadyStartedException.class);
        assertThat(pass.remainingEntries()).isEqualTo(9);
        assertThat(published).isEmpty();
    }

    @Test
    @DisplayName("Nieznany członek lub nieznane zajęcia zwracają błąd")
    void unknownMemberOrSessionIsRejected() {
        CancellationService service = cancellationAt(MORE_THAN_TWO_HOURS_BEFORE);
        MemberId knownMember = newMember();
        ClassSessionId knownSession = newSession(10).id();
        MemberId unknownMember = MemberId.generate();
        ClassSessionId unknownSession = ClassSessionId.generate();

        assertThatThrownBy(() -> service.cancel(unknownMember, knownSession))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> service.cancel(knownMember, unknownSession))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
