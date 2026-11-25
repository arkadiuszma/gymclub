package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClassSessionAbsenceTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final ClassTime TIME = new ClassTime(START, Duration.ofHours(1));
    private static final LocalDateTime ENROLLMENT_TIME = START.minusDays(2);
    private static final LocalDateTime AFTER_START = START.plusMinutes(30);

    private static ClassSession sessionWith(MemberId... enrolledMembers) {
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", TIME, 10);
        Arrays.stream(enrolledMembers).forEach(member -> session.enroll(member, ENROLLMENT_TIME));
        return session;
    }

    @Test
    @DisplayName("Nieobecność zapisanego członka po rozpoczęciu zajęć jest zapamiętana")
    void absenceOfEnrolledMemberAfterStartIsRemembered() {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWith(member);

        session.markAbsent(member, AFTER_START);

        assertThat(session.isAbsent(member)).isTrue();
    }

    @Test
    @DisplayName("Nieobecność można oznaczyć dokładnie w chwili rozpoczęcia zajęć")
    void absenceCanBeMarkedExactlyAtStart() {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWith(member);

        session.markAbsent(member, START);

        assertThat(session.isAbsent(member)).isTrue();
    }

    @Test
    @DisplayName("Oznaczenie nieobecności przed rozpoczęciem zajęć zwraca błąd")
    void absenceBeforeStartIsRejected() {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWith(member);
        LocalDateTime beforeStart = START.minusMinutes(1);

        assertThatThrownBy(() -> session.markAbsent(member, beforeStart))
                .isInstanceOf(ClassNotStartedYetException.class);
        assertThat(session.isAbsent(member)).isFalse();
    }

    @Test
    @DisplayName("Nieobecność osoby niezapisanej na zajęcia zwraca błąd")
    void absenceOfNotEnrolledMemberIsRejected() {
        ClassSession session = sessionWith(MemberId.generate());
        MemberId stranger = MemberId.generate();

        assertThatThrownBy(() -> session.markAbsent(stranger, AFTER_START))
                .isInstanceOf(NotEnrolledException.class);
    }

    @Test
    @DisplayName("Nieobecność osoby z listy oczekujących zwraca błąd")
    void absenceOfWaitingMemberIsRejected() {
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", TIME, 1);
        session.enroll(MemberId.generate(), ENROLLMENT_TIME);
        MemberId waiting = MemberId.generate();
        session.enroll(waiting, ENROLLMENT_TIME);

        assertThatThrownBy(() -> session.markAbsent(waiting, AFTER_START))
                .isInstanceOf(NotEnrolledException.class);
    }

    @Test
    @DisplayName("Ponowne oznaczenie tej samej nieobecności zwraca błąd")
    void markingSameAbsenceTwiceIsRejected() {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWith(member);
        session.markAbsent(member, AFTER_START);

        assertThatThrownBy(() -> session.markAbsent(member, AFTER_START))
                .isInstanceOf(AlreadyMarkedAbsentException.class);
    }

    @Test
    @DisplayName("Nieobecność jednego członka nie dotyczy pozostałych")
    void absenceOfOneMemberDoesNotAffectOthers() {
        MemberId absent = MemberId.generate();
        MemberId present = MemberId.generate();
        ClassSession session = sessionWith(absent, present);

        session.markAbsent(absent, AFTER_START);

        assertThat(session.isAbsent(present)).isFalse();
    }
}
