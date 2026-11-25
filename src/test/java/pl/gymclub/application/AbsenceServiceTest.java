package pl.gymclub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.AlreadyMarkedAbsentException;
import pl.gymclub.domain.ClassNotStartedYetException;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.EntityNotFoundException;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.NotEnrolledException;
import pl.gymclub.infrastructure.InMemoryRepository;

class AbsenceServiceTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-10T19:00:00Z"), ZoneOffset.UTC);
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final InMemoryRepository<ClassSession, ClassSessionId> sessions =
            new InMemoryRepository<>();
    private final AbsenceService service = new AbsenceService(members, sessions, CLOCK);

    private Member newMember() {
        Member member = new Member(MemberId.generate(), "Jan Kowalski", false);
        members.save(member);
        return member;
    }

    private ClassSession sessionOnDay(int day, MemberId... enrolledMembers) {
        LocalDateTime start = LocalDateTime.of(2026, 3, day, 18, 0);
        ClassTime time = new ClassTime(start, Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, 10);
        Arrays.stream(enrolledMembers)
                .forEach(member -> session.enroll(member, start.minusDays(2)));
        sessions.save(session);
        return session;
    }

    @Test
    @DisplayName("Nieobecność trafia do historii członka z datą zajęć")
    void absenceIsRecordedOnMemberWithClassDate() {
        Member member = newMember();
        ClassSession session = sessionOnDay(10, member.id());

        service.markAbsent(member.id(), session.id());

        assertThat(member.absences()).containsExactly(LocalDate.of(2026, 3, 10));
        assertThat(session.isAbsent(member.id())).isTrue();
    }

    @Test
    @DisplayName("Pierwsza nieobecność nie blokuje zapisów")
    void firstAbsenceDoesNotBlockEnrollment() {
        Member member = newMember();
        ClassSession session = sessionOnDay(10, member.id());

        assertThat(service.markAbsent(member.id(), session.id())).isEmpty();
    }

    @Test
    @DisplayName("Trzecia nieobecność w miesiącu zwraca datę odblokowania zapisów")
    void thirdAbsenceInMonthReturnsUnblockDate() {
        Member member = newMember();
        ClassSession first = sessionOnDay(2, member.id());
        ClassSession second = sessionOnDay(3, member.id());
        ClassSession third = sessionOnDay(4, member.id());
        service.markAbsent(member.id(), first.id());
        service.markAbsent(member.id(), second.id());

        assertThat(service.markAbsent(member.id(), third.id())).contains(LocalDate.of(2026, 3, 11));
    }

    @Test
    @DisplayName("Oznaczenie nieobecności przed rozpoczęciem zajęć zwraca błąd")
    void markingBeforeClassStartedIsRejected() {
        Member member = newMember();
        ClassSessionId futureSession = sessionOnDay(12, member.id()).id();
        MemberId memberId = member.id();

        assertThatThrownBy(() -> service.markAbsent(memberId, futureSession))
                .isInstanceOf(ClassNotStartedYetException.class);
        assertThat(member.absences()).isEmpty();
    }

    @Test
    @DisplayName("Nieobecność osoby niezapisanej na zajęcia zwraca błąd i nie trafia do historii")
    void absenceOfNotEnrolledMemberIsRejected() {
        Member stranger = newMember();
        ClassSessionId sessionId = sessionOnDay(10, newMember().id()).id();
        MemberId strangerId = stranger.id();

        assertThatThrownBy(() -> service.markAbsent(strangerId, sessionId))
                .isInstanceOf(NotEnrolledException.class);
        assertThat(stranger.absences()).isEmpty();
    }

    @Test
    @DisplayName("Ponowne oznaczenie tej samej nieobecności zwraca błąd i nie dubluje wpisu")
    void markingSameAbsenceTwiceIsRejectedAndRecordedOnce() {
        Member member = newMember();
        ClassSessionId sessionId = sessionOnDay(10, member.id()).id();
        MemberId memberId = member.id();
        service.markAbsent(memberId, sessionId);

        assertThatThrownBy(() -> service.markAbsent(memberId, sessionId))
                .isInstanceOf(AlreadyMarkedAbsentException.class);
        assertThat(member.absences()).hasSize(1);
    }

    @Test
    @DisplayName("Nieznany członek lub nieznane zajęcia zwracają błąd")
    void unknownMemberOrSessionIsRejected() {
        Member member = newMember();
        MemberId knownMember = member.id();
        ClassSessionId knownSession = sessionOnDay(10, knownMember).id();
        MemberId unknownMember = MemberId.generate();
        ClassSessionId unknownSession = ClassSessionId.generate();

        assertThatThrownBy(() -> service.markAbsent(unknownMember, knownSession))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> service.markAbsent(knownMember, unknownSession))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
