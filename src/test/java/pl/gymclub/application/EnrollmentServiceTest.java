package pl.gymclub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.AlreadyEnrolledException;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.EnrollmentBlockedException;
import pl.gymclub.domain.EnrollmentResult;
import pl.gymclub.domain.EntityNotFoundException;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassInactiveException;
import pl.gymclub.domain.TimeCollisionException;
import pl.gymclub.domain.TimePass;
import pl.gymclub.domain.ValidityPeriod;
import pl.gymclub.infrastructure.InMemoryRepository;

class EnrollmentServiceTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-08T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime CLASS_START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final ValidityPeriod MARCH =
            new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final InMemoryRepository<ClassSession, ClassSessionId> sessions =
            new InMemoryRepository<>();
    private final InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
    private final EnrollmentService service =
            new EnrollmentService(
                    members,
                    sessions,
                    passes,
                    EnrollmentChecks.standard(passes, sessions, CLOCK),
                    CLOCK);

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

    private ClassSession newSession(LocalDateTime start, int capacity) {
        ClassTime time = new ClassTime(start, Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, capacity);
        sessions.save(session);
        return session;
    }

    @Test
    @DisplayName("Członek z aktywnym karnetem czasowym zostaje zapisany na zajęcia")
    void memberWithActiveTimePassIsEnrolled() {
        MemberId memberId = memberWithTimePass();
        ClassSession session = newSession(CLASS_START, 10);

        EnrollmentResult result = service.enroll(memberId, session.id());

        assertThat(result).isEqualTo(EnrollmentResult.ENROLLED);
        assertThat(session.isEnrolled(memberId)).isTrue();
    }

    @Test
    @DisplayName("Zapis z karnetem pakietowym zużywa jedno wejście")
    void enrollingWithEntryPackPassUsesOneEntry() {
        MemberId memberId = newMember();
        EntryPackPass pass = new EntryPackPass(PassId.generate(), memberId, MARCH, 10);
        passes.save(pass);
        ClassSession session = newSession(CLASS_START, 10);

        service.enroll(memberId, session.id());

        assertThat(pass.remainingEntries()).isEqualTo(9);
    }

    @Test
    @DisplayName("Członek bez karnetu nie może się zapisać")
    void memberWithoutPassIsRejected() {
        MemberId memberId = newMember();
        ClassSessionId sessionId = newSession(CLASS_START, 10).id();

        assertThatThrownBy(() -> service.enroll(memberId, sessionId))
                .isInstanceOf(PassInactiveException.class);
    }

    @Test
    @DisplayName("Karnet, który wygasa przed zajęciami, nie pozwala się zapisać")
    void passExpiringBeforeClassIsRejected() {
        MemberId memberId = newMember();
        ValidityPeriod endsBeforeClass =
                new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 9));
        passes.save(new TimePass(PassId.generate(), memberId, endsBeforeClass));
        ClassSessionId sessionId = newSession(CLASS_START, 10).id();

        assertThatThrownBy(() -> service.enroll(memberId, sessionId))
                .isInstanceOf(PassInactiveException.class);
    }

    @Test
    @DisplayName("Zapis na zajęcia kolidujące czasowo z innymi zajęciami jest odrzucany")
    void enrollingInCollidingClassIsRejected() {
        MemberId memberId = memberWithTimePass();
        service.enroll(memberId, newSession(CLASS_START, 10).id());
        ClassSession colliding = newSession(CLASS_START.plusMinutes(30), 10);
        ClassSessionId collidingId = colliding.id();

        assertThatThrownBy(() -> service.enroll(memberId, collidingId))
                .isInstanceOf(TimeCollisionException.class);
        assertThat(colliding.isEnrolled(memberId)).isFalse();
    }

    @Test
    @DisplayName("Zapis na pełne zajęcia dodaje członka na listę oczekujących")
    void enrollingInFullClassPutsMemberOnWaitingList() {
        ClassSession session = newSession(CLASS_START, 1);
        service.enroll(memberWithTimePass(), session.id());
        MemberId late = memberWithTimePass();

        EnrollmentResult result = service.enroll(late, session.id());

        assertThat(result).isEqualTo(EnrollmentResult.WAITING_LIST);
        assertThat(session.waitingList()).containsExactly(late);
    }

    @Test
    @DisplayName("Odrzucony zapis nie zużywa wejścia z karnetu")
    void rejectedEnrollmentDoesNotUseEntry() {
        MemberId memberId = newMember();
        EntryPackPass pass = new EntryPackPass(PassId.generate(), memberId, MARCH, 10);
        passes.save(pass);
        ClassSessionId sessionId = newSession(CLASS_START, 10).id();
        service.enroll(memberId, sessionId);

        assertThatThrownBy(() -> service.enroll(memberId, sessionId))
                .isInstanceOf(AlreadyEnrolledException.class);
        assertThat(pass.remainingEntries()).isEqualTo(9);
    }

    @Test
    @DisplayName("Nieznany członek lub nieznane zajęcia zwracają błąd")
    void unknownMemberOrSessionIsRejected() {
        MemberId knownMember = newMember();
        ClassSessionId knownSession = newSession(CLASS_START, 10).id();
        MemberId unknownMember = MemberId.generate();
        ClassSessionId unknownSession = ClassSessionId.generate();

        assertThatThrownBy(() -> service.enroll(unknownMember, knownSession))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> service.enroll(knownMember, unknownSession))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("Członek z blokadą zapisów z powodu nieobecności nie może się zapisać")
    void blockedMemberCannotEnroll() {
        MemberId memberId = memberWithTimePass();
        Member member = members.findById(memberId).orElseThrow();
        member.recordAbsence(LocalDate.of(2026, 3, 2));
        member.recordAbsence(LocalDate.of(2026, 3, 3));
        member.recordAbsence(LocalDate.of(2026, 3, 4));
        ClassSessionId sessionId = newSession(CLASS_START, 10).id();

        assertThatThrownBy(() -> service.enroll(memberId, sessionId))
                .isInstanceOf(EnrollmentBlockedException.class);
    }
}
