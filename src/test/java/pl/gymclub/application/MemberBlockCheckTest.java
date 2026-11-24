package pl.gymclub.application;

import static org.assertj.core.api.Assertions.assertThatCode;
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
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.EnrollmentBlockedException;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

class MemberBlockCheckTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-08T12:00:00Z"), ZoneOffset.UTC);

    private final MemberBlockCheck check = new MemberBlockCheck(CLOCK);

    private static EnrollmentContext contextOf(Member member) {
        ClassTime time = new ClassTime(LocalDateTime.of(2026, 3, 10, 18, 0), Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, 10);
        return new EnrollmentContext(member, session);
    }

    private static Member memberWithAbsences(LocalDate... dates) {
        Member member = new Member(MemberId.generate(), "Jan Kowalski", false);
        Arrays.stream(dates).forEach(member::recordAbsence);
        return member;
    }

    @Test
    @DisplayName("Członek z aktywną blokadą zapisów jest odrzucany")
    void memberWithActiveBlockIsRejected() {
        EnrollmentContext context =
                contextOf(
                        memberWithAbsences(
                                LocalDate.of(2026, 3, 2),
                                LocalDate.of(2026, 3, 3),
                                LocalDate.of(2026, 3, 4)));

        assertThatThrownBy(() -> check.handle(context))
                .isInstanceOf(EnrollmentBlockedException.class);
    }

    @Test
    @DisplayName("Członek, któremu blokada już się skończyła, przechodzi kontrolę")
    void memberWhoseBlockHasEndedPasses() {
        EnrollmentContext context =
                contextOf(
                        memberWithAbsences(
                                LocalDate.of(2026, 2, 20),
                                LocalDate.of(2026, 2, 21),
                                LocalDate.of(2026, 2, 22)));

        assertThatCode(() -> check.handle(context)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Członek bez nieobecności przechodzi kontrolę")
    void memberWithoutAbsencesPasses() {
        EnrollmentContext context = contextOf(memberWithAbsences());

        assertThatCode(() -> check.handle(context)).doesNotThrowAnyException();
    }
}
