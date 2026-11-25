package pl.gymclub.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.application.EnrollmentChecks;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.EnrollmentResult;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassInactiveException;
import pl.gymclub.domain.TimeCollisionException;
import pl.gymclub.infrastructure.InMemoryRepository;

class DemoDataTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-08T12:00:00Z"), ZoneOffset.UTC);
    private static final int JAN = 0;
    private static final int ANNA = 1;
    private static final int PIOTR = 2;
    private static final int JOGA = 0;
    private static final int CROSSFIT = 2;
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

    DemoDataTest() {
        DemoData.load(members, sessions, passes, CLOCK);
    }

    private MemberId memberAt(int index) {
        return members.findAll().get(index).id();
    }

    private ClassSessionId sessionAt(int index) {
        return sessions.findAll().get(index).id();
    }

    @Test
    @DisplayName("Dane demonstracyjne zawierają członków, zajęcia i karnety")
    void demoDataContainsMembersSessionsAndPasses() {
        assertThat(members.findAll())
                .extracting(Member::fullName)
                .containsExactly("Jan Kowalski", "Anna Nowak", "Piotr Zieliński");
        assertThat(sessions.findAll())
                .extracting(ClassSession::name)
                .containsExactly("Joga", "Pilates", "Crossfit", "Spinning");
        assertThat(passes.findAll()).hasSize(2);
    }

    @Test
    @DisplayName("Zajęcia demonstracyjne są w przyszłości, poza Spinningiem, który już się odbył")
    void demoClassesAreInTheFutureExceptAlreadyHeldSpinning() {
        LocalDateTime now = LocalDateTime.now(CLOCK);
        List<ClassSession> all = sessions.findAll();

        assertThat(all.subList(0, 3))
                .allSatisfy(session -> assertThat(session.time().start()).isAfter(now));
        assertThat(all.get(3).time().start()).isBefore(now);
    }

    @Test
    @DisplayName("Członek z karnetem może się zapisać na zajęcia demonstracyjne")
    void memberWithPassCanEnrollInDemoClass() {
        EnrollmentResult result = service.enroll(memberAt(JAN), sessionAt(JOGA));

        assertThat(result).isEqualTo(EnrollmentResult.ENROLLED);
    }

    @Test
    @DisplayName("Członek bez karnetu nie może się zapisać")
    void memberWithoutPassCannotEnroll() {
        MemberId piotr = memberAt(PIOTR);
        ClassSessionId joga = sessionAt(JOGA);

        assertThatThrownBy(() -> service.enroll(piotr, joga))
                .isInstanceOf(PassInactiveException.class);
    }

    @Test
    @DisplayName("Zajęcia na jedno miejsce pozwalają pokazać listę oczekujących")
    void oneSpotClassShowsWaitingList() {
        service.enroll(memberAt(JAN), sessionAt(JOGA));

        EnrollmentResult result = service.enroll(memberAt(ANNA), sessionAt(JOGA));

        assertThat(result).isEqualTo(EnrollmentResult.WAITING_LIST);
    }

    @Test
    @DisplayName("Nakładające się zajęcia demonstracyjne nie mogą być zarezerwowane razem")
    void overlappingDemoClassesCannotBeBookedTogether() {
        MemberId jan = memberAt(JAN);
        ClassSessionId crossfit = sessionAt(CROSSFIT);
        service.enroll(jan, sessionAt(JOGA));

        assertThatThrownBy(() -> service.enroll(jan, crossfit))
                .isInstanceOf(TimeCollisionException.class);
    }
}
