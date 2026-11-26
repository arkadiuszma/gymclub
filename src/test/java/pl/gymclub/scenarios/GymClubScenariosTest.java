package pl.gymclub.scenarios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.CancellationOutcome;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.EnrollmentBlockedException;
import pl.gymclub.domain.EnrollmentResult;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.PassInactiveException;
import pl.gymclub.domain.ValidityPeriod;

/** Scenariusze BDD (Zakładając / Gdy / Wtedy) */
class GymClubScenariosTest {
    private final GymWorld world = new GymWorld();

    @Test
    @DisplayName(
            "Scenariusz 1. Zapisanie osoby na liste oczekujących, gdy nie ma wolnych miejsc na zajęcia")
    void fullClassPutsNextMemberOnWaitingList() {
        // Zakładając, że zajęcia mają jedno miejsce i jest ono już zajęte
        ClassSession yoga = world.classOn(10, 1);
        MemberId first = world.memberWithMonthlyPass("Anna Nowak");
        MemberId second = world.memberWithMonthlyPass("Jan Kowalski");
        world.enrollment.enroll(first, yoga.id());

        // Gdy kolejny członek z aktywnym karnetem próbuje się zapisać
        EnrollmentResult result = world.enrollment.enroll(second, yoga.id());

        // Wtedy trafia na listę oczekujących, a nie na zajęcia
        assertThat(result).isEqualTo(EnrollmentResult.WAITING_LIST);
        assertThat(yoga.waitingList()).containsExactly(second);
        assertThat(yoga.isEnrolled(second)).isFalse();
    }

    @Test
    @DisplayName(
            "Scenariusz 2. Wejście karnetowe przepada, gdy anulowanie obecności jest złożone zbyt późno")
    void lateCancellationDoesNotReturnEntry() {
        // Zakładając, że członek z pakietem 10 wejść jest zapisany na zajęcia
        MemberId memberId = world.member("Anna Nowak");
        EntryPackPass pack = world.tenEntryPackOf(memberId);
        ClassSession yoga = world.classOn(10, 10);
        world.enrollment.enroll(memberId, yoga.id());

        // Gdy anuluje zapis na godzinę przed rozpoczęciem zajęć
        world.timeIs("2026-03-10T17:00:00Z");
        CancellationOutcome outcome = world.cancellation.cancel(memberId, yoga.id());

        // Wtedy wejście nie wraca do pakietu, ale miejsce zostaje zwolnione
        assertThat(outcome).isEqualTo(CancellationOutcome.LATE);
        assertThat(pack.remainingEntries()).isEqualTo(9);
        assertThat(yoga.isEnrolled(memberId)).isFalse();
    }

    @Test
    @DisplayName(
            "Scenariusz 3. Anulowanie obecności w terminie oddaje miejsce osobie z listy oczekujących oraz oddaje wejście osobie anulującej")
    void onTimeCancellationPromotesWaitingMemberAndNotifiesThem() {
        // Zakładając, że zajęcia są pełne, a ktoś czeka na liście oczekujących
        ClassSession yoga = world.classOn(10, 1);
        MemberId enrolled = world.member("Anna Nowak");
        EntryPackPass pack = world.tenEntryPackOf(enrolled);
        MemberId waiting = world.memberWithMonthlyPass("Jan Kowalski");
        world.enrollment.enroll(enrolled, yoga.id());
        world.enrollment.enroll(waiting, yoga.id());

        // Gdy zapisana osoba anuluje zapis na dobę przed zajęciami
        world.timeIs("2026-03-09T12:00:00Z");
        CancellationOutcome outcome = world.cancellation.cancel(enrolled, yoga.id());

        // Wtedy wejście wraca, osoba z listy dostaje miejsce i powiadomienie
        assertThat(outcome).isEqualTo(CancellationOutcome.ON_TIME);
        assertThat(pack.remainingEntries()).isEqualTo(10);
        assertThat(yoga.isEnrolled(waiting)).isTrue();
        assertThat(world.notifications()).contains("Powiadomienie dla Jan Kowalski");
    }

    @Test
    @DisplayName("Scenariusz 4. Brak możliwości zapisu, gdy karnet nie jest ważny")
    void expiredPassPreventsEnrollment() {
        // Zakładając, że karnet członka wygasł dzień przed zajęciami
        ValidityPeriod endedBeforeClass =
                new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 9));
        MemberId memberId = world.memberWithTimePass("Anna Nowak", endedBeforeClass);
        ClassSessionId yoga = world.classOn(10, 10).id();

        // Gdy członek próbuje się zapisać na te zajęcia
        // Wtedy zapis jest odrzucony z informacją, że karnet jest nieaktywny
        assertThatThrownBy(() -> world.enrollment.enroll(memberId, yoga))
                .isInstanceOf(PassInactiveException.class)
                .hasMessageContaining("Karnet nie jest aktywny");
    }

    @Test
    @DisplayName("Scenariusz 5. Trzy nieobecności w miesiącu blokują kolejne zapisy")
    void threeAbsencesInMonthBlockFurtherEnrollment() {
        // Zakładając, że członek miał już dwie nieobecności w tym miesiącu
        MemberId memberId = world.memberWithMonthlyPass("Anna Nowak");
        ClassSession first = world.classOn(2, 10);
        ClassSession second = world.classOn(3, 10);
        ClassSession third = world.classOn(4, 10);
        world.alreadyEnrolled(first, memberId);
        world.alreadyEnrolled(second, memberId);
        world.alreadyEnrolled(third, memberId);
        world.timeIs("2026-03-05T19:00:00Z");
        world.absences.markAbsent(memberId, first.id());
        world.absences.markAbsent(memberId, second.id());
        ClassSessionId nextClass = world.classOn(8, 10).id();

        // Gdy prowadzący oznacza trzecią nieobecność
        Optional<LocalDate> unblockDate = world.absences.markAbsent(memberId, third.id());

        // Wtedy członek dostaje blokadę zapisów na tydzień i nie zapisze się na kolejne zajęcia
        assertThat(unblockDate).contains(LocalDate.of(2026, 3, 11));
        assertThatThrownBy(() -> world.enrollment.enroll(memberId, nextClass))
                .isInstanceOf(EnrollmentBlockedException.class);
    }
}
