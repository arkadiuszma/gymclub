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
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.application.AbsenceService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.infrastructure.InMemoryRepository;

class MarkAbsenceActionTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-10T19:00:00Z"), ZoneOffset.UTC);
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final InMemoryRepository<ClassSession, ClassSessionId> sessions =
            new InMemoryRepository<>();

    private String run(String input) {
        AbsenceService service = new AbsenceService(members, sessions, CLOCK);
        MarkAbsenceAction action = new MarkAbsenceAction(service, members, sessions, CLOCK);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        action.run(new ConsoleIO(new BufferedReader(new StringReader(input)), out));
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private Member newMember(String name) {
        Member member = new Member(MemberId.generate(), name, false);
        members.save(member);
        return member;
    }

    private void addSessionOnDay(String name, int day, Member... enrolledMembers) {
        LocalDateTime start = LocalDateTime.of(2026, 3, day, 18, 0);
        ClassTime time = new ClassTime(start, Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), name, time, 10);
        Arrays.stream(enrolledMembers)
                .forEach(member -> session.enroll(member.id(), start.minusDays(2)));
        sessions.save(session);
    }

    @Test
    @DisplayName("Lista zawiera tylko rozpoczęte zajęcia z zapisanymi osobami")
    void listContainsOnlyStartedSessionsWithEnrolledMembers() {
        addSessionOnDay("Joga", 10, newMember("Anna Nowak"));
        addSessionOnDay("Pilates", 12, newMember("Jan Kowalski"));
        addSessionOnDay("Crossfit", 9);

        String output = run("0\n");

        assertThat(output).contains("Joga").doesNotContain("Pilates").doesNotContain("Crossfit");
    }

    @Test
    @DisplayName("Wybrany członek dostaje nieobecność z datą zajęć")
    void selectedMemberGetsAbsenceWithClassDate() {
        Member anna = newMember("Anna Nowak");
        Member jan = newMember("Jan Kowalski");
        addSessionOnDay("Joga", 10, anna, jan);

        String output = run("1\n2\n");

        assertThat(output).contains("Zapisano nieobecność");
        assertThat(jan.absences()).containsExactly(LocalDate.of(2026, 3, 10));
        assertThat(anna.absences()).isEmpty();
    }

    @Test
    @DisplayName("Trzecia nieobecność w miesiącu pokazuje informację o blokadzie zapisów")
    void thirdAbsenceShowsEnrollmentBlockInformation() {
        Member anna = newMember("Anna Nowak");
        anna.recordAbsence(LocalDate.of(2026, 3, 2));
        anna.recordAbsence(LocalDate.of(2026, 3, 3));
        addSessionOnDay("Joga", 10, anna);

        String output = run("1\n1\n");

        assertThat(output).contains("blokadę zapisów", "17.03.2026");
    }

    @Test
    @DisplayName("Brak rozpoczętych zajęć jest zgłaszany użytkownikowi")
    void noStartedSessionsIsReported() {
        addSessionOnDay("Pilates", 12, newMember("Jan Kowalski"));

        assertThat(run("")).contains("Brak rozpoczętych zajęć");
    }

    @Test
    @DisplayName("Gdy wszyscy mają już nieobecność, program informuje o tym")
    void whenEveryoneIsAlreadyMarkedUserIsInformed() {
        addSessionOnDay("Joga", 10, newMember("Anna Nowak"));
        run("1\n1\n");

        assertThat(run("1\n")).contains("Wszyscy zapisani mają już oznaczoną nieobecność");
    }

    @Test
    @DisplayName("Wybór zera przy wyborze członka wraca bez oznaczania nieobecności")
    void zeroWhenChoosingMemberReturnsWithoutMarking() {
        Member anna = newMember("Anna Nowak");
        addSessionOnDay("Joga", 10, anna);

        run("1\n0\n");

        assertThat(anna.absences()).isEmpty();
    }
}
