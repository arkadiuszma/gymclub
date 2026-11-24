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
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

class ConsoleMenuTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-08T12:00:00Z"), ZoneOffset.UTC);
    private static final ValidityPeriod MARCH =
            new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));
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
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

    private static final class FakeAction implements IMenuAction {
        private final String title;
        private int runs;

        FakeAction(String title) {
            this.title = title;
        }

        @Override
        public String title() {
            return title;
        }

        @Override
        public void run(ConsoleIO io) {
            runs++;
        }
    }

    private String runWith(String input, IMenuAction... actions) {
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        BufferedReader in = new BufferedReader(new StringReader(input));
        new ConsoleMenu(new ConsoleIO(in, out), List.of(actions)).run();
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private String run(String input) {
        return runWith(input, new EnrollAction(service, members, sessions));
    }

    private void addMemberWithoutPass() {
        members.save(new Member(MemberId.generate(), "Piotr Zieliński", false));
    }

    private MemberId memberWithPass(String name) {
        Member member = new Member(MemberId.generate(), name, false);
        members.save(member);
        passes.save(new TimePass(PassId.generate(), member.id(), MARCH));
        return member.id();
    }

    private ClassSession newSession(int day, int capacity) {
        ClassTime time = new ClassTime(LocalDateTime.of(2026, 3, day, 18, 0), Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, capacity);
        sessions.save(session);
        return session;
    }

    @Test
    @DisplayName("Opcja wyjścia kończy program")
    void exitOptionEndsProgram() {
        assertThat(run("0\n")).contains("Do widzenia");
    }

    @Test
    @DisplayName("Koniec danych wejściowych kończy program")
    void endOfInputEndsProgram() {
        assertThat(run("")).contains("Do widzenia");
    }

    @Test
    @DisplayName("Niepoprawny wybór w menu jest zgłaszany, a program pyta ponownie")
    void invalidChoiceIsReportedAndAskedAgain() {
        String output = run("abc\n7\n0\n");

        Arrays.asList("Niepoprawny wybór. Wpisz liczbę od 0 do 1.", "Do widzenia")
                .forEach(s -> assertThat(output).contains(s));
    }

    @Test
    @DisplayName("Zapis dotyczy wybranego członka i wybranych zajęć")
    void enrollmentConcernsSelectedMemberAndSession() {
        addMemberWithoutPass();
        MemberId withPass = memberWithPass("Anna Nowak");
        ClassSession first = newSession(10, 10);
        ClassSession second = newSession(11, 10);

        String output = run("1\n2\n2\n0\n");

        assertThat(output).contains("Zapisano na zajęcia");
        assertThat(second.isEnrolled(withPass)).isTrue();
        assertThat(first.isEnrolled(withPass)).isFalse();
    }

    @Test
    @DisplayName("Błąd reguły biznesowej jest pokazany użytkownikowi")
    void domainErrorIsShownToUser() {
        addMemberWithoutPass();
        newSession(10, 10);

        String output = run("1\n1\n1\n0\n");

        assertThat(output).contains("Nie udało się zapisać", "Karnet nie jest aktywny");
    }

    @Test
    @DisplayName("Zapis na pełne zajęcia informuje o liście oczekujących")
    void enrollingInFullClassInformsAboutWaitingList() {
        MemberId first = memberWithPass("Anna Nowak");
        MemberId second = memberWithPass("Jan Kowalski");
        ClassSession session = newSession(10, 1);
        service.enroll(first, session.id());

        String output = run("1\n2\n1\n0\n");

        assertThat(output).contains("listę oczekujących");
        assertThat(session.waitingList()).containsExactly(second);
    }

    @Test
    @DisplayName("Wybór zera przy wyborze członka wraca do menu bez zapisu")
    void zeroWhenChoosingMemberReturnsToMenuWithoutEnrolling() {
        memberWithPass("Anna Nowak");
        ClassSession session = newSession(10, 10);

        String output = run("1\n0\n0\n");

        assertThat(output).doesNotContain("Zapisano");
        assertThat(session.freeSpots()).isEqualTo(10);
    }

    @Test
    @DisplayName("Menu wyświetla tytuły akcji z numerami")
    void menuListsActionTitlesWithNumbers() {
        String output = runWith("0\n", new FakeAction("Pierwsza"), new FakeAction("Druga"));

        assertThat(output).contains("1. Pierwsza", "2. Druga", "0. Wyjście");
    }

    @Test
    @DisplayName("Menu uruchamia wybraną akcję i wraca do menu")
    void menuRunsSelectedActionAndReturnsToMenu() {
        FakeAction first = new FakeAction("Pierwsza");
        FakeAction second = new FakeAction("Druga");

        runWith("2\n2\n1\n0\n", first, second);

        assertThat(first.runs).isEqualTo(1);
        assertThat(second.runs).isEqualTo(2);
    }
}
