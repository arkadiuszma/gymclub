package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClassSessionEventsTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final ClassTime TIME = new ClassTime(START, Duration.ofHours(1));
    private static final LocalDateTime ENROLLMENT_TIME = START.minusDays(2);

    private static ClassSession newSession(int capacity) {
        return new ClassSession(ClassSessionId.generate(), "Joga", TIME, capacity);
    }

    @Test
    @DisplayName("Awans z listy oczekujących zapisuje zdarzenie z danymi awansowanego członka")
    void promotionRecordsEventWithPromotedMemberData() {
        ClassSession session = newSession(1);
        MemberId enrolled = MemberId.generate();
        MemberId waiting = MemberId.generate();
        session.enroll(enrolled, ENROLLMENT_TIME);
        session.enroll(waiting, ENROLLMENT_TIME);

        session.cancel(enrolled, START.minusHours(5));

        assertThat(session.pullEvents())
                .containsExactly(
                        new MemberPromotedFromWaitingList(session.id(), "Joga", waiting, START));
    }

    @Test
    @DisplayName("Pobranie zdarzeń czyści ich listę")
    void pullingEventsClearsThem() {
        ClassSession session = newSession(1);
        MemberId enrolled = MemberId.generate();
        session.enroll(enrolled, ENROLLMENT_TIME);
        session.enroll(MemberId.generate(), ENROLLMENT_TIME);
        session.cancel(enrolled, START.minusHours(5));
        session.pullEvents();

        assertThat(session.pullEvents()).isEmpty();
    }

    @Test
    @DisplayName("Anulowanie bez osób na liście oczekujących nie zapisuje zdarzeń")
    void cancellationWithoutWaitingMembersRecordsNoSaveEvents() {
        ClassSession session = newSession(10);
        MemberId member = MemberId.generate();
        session.enroll(member, ENROLLMENT_TIME);

        session.cancel(member, START.minusHours(5));

        assertThat(session.pullEvents()).isEmpty();
    }

    @Test
    @DisplayName("Sam zapis, także na listę oczekujących, nie zapisuje zdarzeń")
    void enrollingRecordsNoSaveEvents() {
        ClassSession session = newSession(1);
        session.enroll(MemberId.generate(), ENROLLMENT_TIME);
        session.enroll(MemberId.generate(), ENROLLMENT_TIME);

        assertThat(session.pullEvents()).isEmpty();
    }
}
