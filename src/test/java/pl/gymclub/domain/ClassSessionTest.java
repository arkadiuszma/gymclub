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
    @DisplayName("Zajęcia zachowują podane dane i na początku nie mają zapisanych osób")
    void sessionKeepsGivenDataAndStartsEmpty() {
        ClassSession session = newSession(10);

        assertThat(session.name()).isEqualTo("Joga");
        assertThat(session.time()).isEqualTo(TIME);
        assertThat(session.capacity()).isEqualTo(10);
        assertThat(session.freeSpots()).isEqualTo(10);
        assertThat(session.enrolledMembers()).isEmpty();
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

        session.enroll(member, BEFORE_START);

        assertThat(session.isEnrolled(member)).isTrue();
        assertThat(session.freeSpots()).isEqualTo(9);
    }

    @Test
    @DisplayName("Zapisani członkowie są zwracani w kolejności zapisu")
    void enrolledMembersAreReturnedInOrderOfEnrollment() {
        ClassSession session = newSession(10);

        List<MemberId> members = Stream.generate(MemberId::generate).limit(5).toList();
        members.forEach(member -> session.enroll(member, BEFORE_START));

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
    @DisplayName("Próba zapisu po przekroczeniu limitu osób zwraca błąd i nie dodaje członka")
    void enrollingWhenSessionIsFullIsRejected() {
        ClassSession session = newSession(1);
        MemberId late = MemberId.generate();
        session.enroll(MemberId.generate(), BEFORE_START);

        assertThatThrownBy(() -> session.enroll(late, BEFORE_START))
                .isInstanceOf(NoFreeSpotsException.class);
        assertThat(session.isEnrolled(late)).isFalse();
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
}
