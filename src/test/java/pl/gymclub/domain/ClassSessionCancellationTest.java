package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClassSessionCancellationTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final ClassTime TIME = new ClassTime(START, Duration.ofHours(1));
    private static final LocalDateTime ENROLLMENT_TIME = START.minusDays(2);

    private static ClassSession newSession(int capacity) {
        return new ClassSession(ClassSessionId.generate(), "Joga", TIME, capacity);
    }

    private static ClassSession sessionWithMember(MemberId member) {
        ClassSession session = newSession(10);
        session.enroll(member, ENROLLMENT_TIME);
        return session;
    }

    @ParameterizedTest
    @ValueSource(longs = {180, 120})
    @DisplayName("Anulowanie co najmniej 2 godziny przed rozpoczęciem jest w terminie")
    void cancellingAtLeastTwoHoursBeforeStartIsOnTime(long minutesBeforeStart) {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWithMember(member);
        LocalDateTime now = START.minusMinutes(minutesBeforeStart);

        CancellationOutcome outcome = session.cancel(member, now);

        assertThat(outcome).isEqualTo(CancellationOutcome.ON_TIME);
    }

    @ParameterizedTest
    @ValueSource(longs = {119, 60, 1})
    @DisplayName("Anulowanie mniej niż 2 godziny przed rozpoczęciem jest spóźnione")
    void cancellingLessThanTwoHoursBeforeStartIsLate(long minutesBeforeStart) {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWithMember(member);
        LocalDateTime now = START.minusMinutes(minutesBeforeStart);

        CancellationOutcome outcome = session.cancel(member, now);

        assertThat(outcome).isEqualTo(CancellationOutcome.LATE);
    }

    @ParameterizedTest
    @ValueSource(longs = {180, 60})
    @DisplayName("Anulowanie usuwa członka z zajęć i zwalnia miejsce")
    void cancellingRemovesMemberAndFreesSpot(long minutesBeforeStart) {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWithMember(member);
        LocalDateTime now = START.minusMinutes(minutesBeforeStart);

        session.cancel(member, now);

        assertThat(session.isEnrolled(member)).isFalse();
        assertThat(session.freeSpots()).isEqualTo(10);
    }

    @ParameterizedTest
    @ValueSource(longs = {180, 60})
    @DisplayName("Anulowanie oddaje miejsce pierwszej osobie z listy oczekujących")
    void cancellingPromotesFirstMemberFromWaitingList(long minutesBeforeStart) {
        ClassSession session = newSession(1);
        MemberId enrolled = MemberId.generate();
        MemberId firstWaiting = MemberId.generate();
        MemberId secondWaiting = MemberId.generate();
        session.enroll(enrolled, ENROLLMENT_TIME);
        session.enroll(firstWaiting, ENROLLMENT_TIME);
        session.enroll(secondWaiting, ENROLLMENT_TIME);

        session.cancel(enrolled, START.minusMinutes(minutesBeforeStart));

        assertThat(session.enrolledMembers()).containsExactly(firstWaiting);
        assertThat(session.waitingList()).containsExactly(secondWaiting);
        assertThat(session.freeSpots()).isZero();
    }

    @Test
    @DisplayName("Anulowanie obecności przyznaje wolne miejsca w kolejności z listy oczekujących")
    void successiveCancellationsPromoteMembersInOrderOfWaitingList() {
        ClassSession session = newSession(2);
        List<MemberId> enrolled = Stream.generate(MemberId::generate).limit(2).toList();
        List<MemberId> waiting = Stream.generate(MemberId::generate).limit(2).toList();
        enrolled.forEach(member -> session.enroll(member, ENROLLMENT_TIME));
        waiting.forEach(member -> session.enroll(member, ENROLLMENT_TIME));

        enrolled.forEach(member -> session.cancel(member, START.minusHours(5)));

        assertThat(session.enrolledMembers()).containsExactlyElementsOf(waiting);
        assertThat(session.waitingList()).isEmpty();
    }

    @Test
    @DisplayName("Anulowanie przez członka, który nie jest zapisany, zwraca błąd")
    void cancellingByNotEnrolledMemberIsRejected() {
        ClassSession session = sessionWithMember(MemberId.generate());
        MemberId stranger = MemberId.generate();
        LocalDateTime now = START.minusHours(5);

        assertThatThrownBy(() -> session.cancel(stranger, now))
                .isInstanceOf(NotEnrolledException.class);
    }

    @Test
    @DisplayName("Anulowanie przez członka z listy oczekujących zwraca błąd i nie rusza listy")
    void cancellingByWaitingMemberIsRejected() {
        ClassSession session = newSession(1);
        session.enroll(MemberId.generate(), ENROLLMENT_TIME);
        MemberId waiting = MemberId.generate();
        session.enroll(waiting, ENROLLMENT_TIME);
        LocalDateTime now = START.minusHours(5);

        assertThatThrownBy(() -> session.cancel(waiting, now))
                .isInstanceOf(NotEnrolledException.class);
        assertThat(session.waitingList()).containsExactly(waiting);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 30})
    @DisplayName("Anulowanie w chwili rozpoczęcia lub po rozpoczęciu zajęć zwraca błąd")
    void cancellingAtOrAfterStartIsRejected(long minutesAfterStart) {
        MemberId member = MemberId.generate();
        ClassSession session = sessionWithMember(member);
        LocalDateTime now = START.plusMinutes(minutesAfterStart);

        assertThatThrownBy(() -> session.cancel(member, now))
                .isInstanceOf(ClassAlreadyStartedException.class);
        assertThat(session.isEnrolled(member)).isTrue();
    }
}
