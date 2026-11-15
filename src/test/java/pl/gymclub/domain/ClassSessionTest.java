package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClassSessionTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final ClassTime TIME = new ClassTime(START, Duration.ofHours(1));
    private static final LocalDateTime BEFORE_START = START.minusHours(3);

    private static ClassSession newSession(int capacity) {
        return new ClassSession(ClassSessionId.generate(), "Joga", TIME, capacity);
    }

    @Test
    @DisplayName(
            "Zajęcia zachowują podane dane i na początku nie mają zapisanych ani oczekujących osób")
    void sessionKeepsGivenDataAndStartsEmpty() {
        ClassSession session = newSession(10);

        assertThat(session.name()).isEqualTo("Joga");
        assertThat(session.time()).isEqualTo(TIME);
        assertThat(session.capacity()).isEqualTo(10);
        assertThat(session.freeSpots()).isEqualTo(10);
        assertThat(session.enrolledMembers()).isEmpty();
        assertThat(session.waitingList()).isEmpty();
    }

    @Test
    @DisplayName("Puste lub niewypełnione dane zajęć zwracają błąd")
    void invalidSessionDataIsRejected() {
        ClassSessionId id = ClassSessionId.generate();

        assertThatThrownBy(() -> new ClassSession(id, "  ", TIME, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClassSession(id, "Joga", null, 10))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    @DisplayName("Zerowy lub ujemny limit miejsc zwraca błąd")
    void nonPositiveCapacityIsRejected(int capacity) {
        ClassSessionId id = ClassSessionId.generate();

        assertThatThrownBy(() -> new ClassSession(id, "Joga", TIME, capacity))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Zapis dodaje członka do zajęć i zmniejsza liczbę wolnych miejsc")
    void enrollingAddsMemberAndDecreasesFreeSpots() {
        ClassSession session = newSession(10);
        MemberId member = MemberId.generate();

        EnrollmentResult result = session.enroll(member, BEFORE_START);

        assertThat(result).isEqualTo(EnrollmentResult.ENROLLED);
        assertThat(session.isEnrolled(member)).isTrue();
        assertThat(session.freeSpots()).isEqualTo(9);
    }

    @Test
    @DisplayName("Zapisani członkowie są zwracani w kolejności zapisu")
    void enrolledMembersAreReturnedInOrderOfEnrollment() {
        ClassSession session = newSession(10);

        List<MemberId> members = enrollNewMembers(session, 5);

        assertThat(session.enrolledMembers()).containsExactlyElementsOf(members);
    }

    @Test
    @DisplayName("Ponowny zapis tego samego członka zwraca błąd")
    void enrollingSameMemberTwiceIsRejected() {
        ClassSession session = newSession(10);
        MemberId member = MemberId.generate();
        session.enroll(member, BEFORE_START);

        assertThatThrownBy(() -> session.enroll(member, BEFORE_START))
                .isInstanceOf(AlreadyEnrolledException.class);
        assertThat(session.freeSpots()).isEqualTo(9);
    }

    @Test
    @DisplayName("Zapis po przekroczeniu limitu osób dodaje członka na listę oczekujących")
    void enrollingWhenSessionIsFullPutsMemberOnWaitingList() {
        ClassSession session = newSession(1);
        MemberId late = MemberId.generate();
        session.enroll(MemberId.generate(), BEFORE_START);

        EnrollmentResult result = session.enroll(late, BEFORE_START);

        assertThat(result).isEqualTo(EnrollmentResult.WAITING_LIST);
        assertThat(session.isEnrolled(late)).isFalse();
        assertThat(session.waitingList()).containsExactly(late);
        assertThat(session.freeSpots()).isZero();
    }

    @Test
    @DisplayName("Lista oczekujących zachowuje kolejność zgłoszeń")
    void waitingListKeepsOrderOfArrival() {
        ClassSession session = newSession(1);
        session.enroll(MemberId.generate(), BEFORE_START);

        List<MemberId> waiting = enrollNewMembers(session, 5);

        assertThat(session.waitingList()).containsExactlyElementsOf(waiting);
    }

    @Test
    @DisplayName("Ponowny zapis członka z listy oczekujących zwraca błąd")
    void enrollingMemberAlreadyOnWaitingListIsRejected() {
        ClassSession session = newSession(1);
        MemberId waiting = MemberId.generate();
        session.enroll(MemberId.generate(), BEFORE_START);
        session.enroll(waiting, BEFORE_START);

        assertThatThrownBy(() -> session.enroll(waiting, BEFORE_START))
                .isInstanceOf(AlreadyOnWaitingListException.class);
        assertThat(session.waitingList()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 30})
    @DisplayName("Zapis w chwili rozpoczęcia lub po rozpoczęciu zwraca błąd")
    void enrollingAtOrAfterStartIsRejected(long minutesAfterStart) {
        ClassSession session = newSession(5);
        MemberId member = MemberId.generate();
        LocalDateTime now = START.plusMinutes(minutesAfterStart);

        assertThatThrownBy(() -> session.enroll(member, now))
                .isInstanceOf(ClassAlreadyStartedException.class);
    }

    @Test
    @DisplayName("Zapis bez wypełnienia członka klubu zwraca błąd")
    void enrollingNullMemberIsRejected() {
        ClassSession session = newSession(10);

        assertThatThrownBy(() -> session.enroll(null, BEFORE_START))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Pobranie listy zapisanych członków nie pozwala dodać nowych członków do zajęć")
    void returnedEnrolledListCannotBeModified() {
        ClassSession session = newSession(10);
        List<MemberId> members = session.enrolledMembers();
        MemberId intruder = MemberId.generate();

        assertThatThrownBy(() -> members.add(intruder))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Pobranie listy oczekujących nie pozwala dodać nowych osób do kolejki")
    void returnedWaitingListCannotBeModified() {
        ClassSession session = newSession(1);
        enrollNewMembers(session, 2);

        List<MemberId> waiting = session.waitingList();
        MemberId intruder = MemberId.generate();

        assertThatThrownBy(() -> waiting.add(intruder))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static List<MemberId> enrollNewMembers(ClassSession session, int count) {
        List<MemberId> members = Stream.generate(MemberId::generate).limit(count).toList();
        members.forEach(member -> session.enroll(member, BEFORE_START));
        return members;
    }
}
