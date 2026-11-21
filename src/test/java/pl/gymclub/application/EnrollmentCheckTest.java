package pl.gymclub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.PassInactiveException;

class EnrollmentCheckTest {
    private final List<String> calls = new ArrayList<>();

    private EnrollmentCheck passing(String name) {
        return new EnrollmentCheck() {
            @Override
            protected void check(EnrollmentContext context) {
                calls.add(name);
            }
        };
    }

    private EnrollmentCheck failing(String name) {
        return new EnrollmentCheck() {
            @Override
            protected void check(EnrollmentContext context) {
                calls.add(name);
                throw new PassInactiveException(LocalDate.of(2026, 3, 10));
            }
        };
    }

    private static EnrollmentContext context() {
        Member member = new Member(MemberId.generate(), "Jan Kowalski", false);
        ClassTime time = new ClassTime(LocalDateTime.of(2026, 3, 10, 18, 0), Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, 10);
        return new EnrollmentContext(member, session);
    }

    @Test
    @DisplayName("Kontrole wykonują się w kolejności, w jakiej zostały połączone")
    void checksRunInOrderTheyAreLinked() {
        EnrollmentCheck first = passing("first");
        first.linkWith(passing("second")).linkWith(passing("third"));

        first.handle(context());

        assertThat(calls).containsExactly("first", "second", "third");
    }

    @Test
    @DisplayName("Pojedyncza kontrola działa samodzielnie")
    void singleCheckWithoutNextRunsAlone() {
        EnrollmentCheck only = passing("only");

        only.handle(context());

        assertThat(calls).containsExactly("only");
    }

    @Test
    @DisplayName("Łańcuch zatrzymuje się na pierwszej kontroli, która zwraca błąd")
    void chainStopsAtFirstFailingCheck() {
        EnrollmentCheck first = passing("first");
        first.linkWith(failing("second")).linkWith(passing("third"));
        EnrollmentContext context = context();

        assertThatThrownBy(() -> first.handle(context)).isInstanceOf(PassInactiveException.class);
        assertThat(calls).containsExactly("first", "second");
    }
}
