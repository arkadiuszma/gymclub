package pl.gymclub.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.application.CancellationService;
import pl.gymclub.application.DomainEventPublisher;
import pl.gymclub.application.EnrollmentChecks;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.TimePass;
import pl.gymclub.domain.ValidityPeriod;
import pl.gymclub.infrastructure.InMemoryRepository;
import pl.gymclub.infrastructure.PromotionNotifier;

class CancelActionTest {
    private static final Clock ENROLLMENT_CLOCK = clockAt("2026-03-08T12:00:00Z");
    private static final String MORE_THAN_TWO_HOURS_BEFORE = "2026-03-09T12:00:00Z";
    private static final String LESS_THAN_TWO_HOURS_BEFORE = "2026-03-10T17:00:00Z";
    private static final ValidityPeriod MARCH =
            new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final InMemoryRepository<ClassSession, ClassSessionId> sessions =
            new InMemoryRepository<>();
    private final InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
    private final DomainEventPublisher publisher = new DomainEventPublisher();
    private final EnrollmentService enrollment =
            new EnrollmentService(
                    members,
                    sessions,
                    passes,
                    EnrollmentChecks.standard(passes, sessions, ENROLLMENT_CLOCK),
                    ENROLLMENT_CLOCK);

    CancelActionTest() {
        publisher.subscribe(new PromotionNotifier(members, out));
    }

    private static Clock clockAt(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    private String cancel(String input, String instant) {
        CancellationService service =
                new CancellationService(members, sessions, passes, publisher, clockAt(instant));
        ConsoleIO io = new ConsoleIO(new BufferedReader(new StringReader(input)), out);
        new CancelAction(service, members, sessions).run(io);
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private MemberId memberWithPass(String name) {
        Member member = new Member(MemberId.generate(), name, false);
        members.save(member);
        passes.save(new TimePass(PassId.generate(), member.id(), MARCH));
        return member.id();
    }

    private ClassSession newSession(String name, int day, int capacity) {
        ClassTime time = new ClassTime(LocalDateTime.of(2026, 3, day, 18, 0), Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), name, time, capacity);
        sessions.save(session);
        return session;
    }

    @Test
    @DisplayName("Anulowanie dotyczy wybranych zajęć, a lista zawiera tylko zajęcia członka")
    void cancellationConcernsSelectedSessionAndListsOnlyMemberSessions() {
        MemberId memberId = memberWithPass("Anna Nowak");
        ClassSession joga = newSession("Joga", 10, 10);
        ClassSession pilates = newSession("Pilates", 11, 10);
        newSession("Crossfit", 12, 10);
        enrollment.enroll(memberId, joga.id());
        enrollment.enroll(memberId, pilates.id());

        String output = cancel("1\n2\n", MORE_THAN_TWO_HOURS_BEFORE);

        assertThat(output).contains("Zapis anulowany w terminie").doesNotContain("Crossfit");
        assertThat(pilates.isEnrolled(memberId)).isFalse();
        assertThat(joga.isEnrolled(memberId)).isTrue();
    }

    @Test
    @DisplayName("Członek niezapisany na żadne zajęcia dostaje informację")
    void memberWithoutEnrollmentsIsInformed() {
        memberWithPass("Anna Nowak");
        newSession("Joga", 10, 10);

        String output = cancel("1\n", MORE_THAN_TWO_HOURS_BEFORE);

        assertThat(output).contains("nie jest zapisany na żadne zajęcia");
    }

    @Test
    @DisplayName("Spóźnione anulowanie jest zgłaszane użytkownikowi")
    void lateCancellationIsReported() {
        MemberId memberId = memberWithPass("Anna Nowak");
        ClassSession joga = newSession("Joga", 10, 10);
        enrollment.enroll(memberId, joga.id());

        String output = cancel("1\n1\n", LESS_THAN_TWO_HOURS_BEFORE);

        assertThat(output).contains("zbyt późno");
        assertThat(joga.isEnrolled(memberId)).isFalse();
    }

    @Test
    @DisplayName("Anulowanie powiadamia osobę, która dostała zwolnione miejsce")
    void cancellationNotifiesPromotedMember() {
        ClassSession joga = newSession("Joga", 10, 1);
        MemberId enrolled = memberWithPass("Anna Nowak");
        MemberId waiting = memberWithPass("Jan Kowalski");
        enrollment.enroll(enrolled, joga.id());
        enrollment.enroll(waiting, joga.id());

        String output = cancel("1\n1\n", MORE_THAN_TWO_HOURS_BEFORE);

        assertThat(output).contains("Powiadomienie dla Jan Kowalski");
        assertThat(joga.isEnrolled(waiting)).isTrue();
    }

    @Test
    @DisplayName("Wybór zera przy wyborze zajęć wraca bez anulowania")
    void zeroWhenChoosingSessionReturnsWithoutCancelling() {
        MemberId memberId = memberWithPass("Anna Nowak");
        ClassSession joga = newSession("Joga", 10, 10);
        enrollment.enroll(memberId, joga.id());

        String output = cancel("1\n0\n", MORE_THAN_TWO_HOURS_BEFORE);

        assertThat(output).doesNotContain("anulowany");
        assertThat(joga.isEnrolled(memberId)).isTrue();
    }
}
