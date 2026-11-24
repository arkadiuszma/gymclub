package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EntryPackPassTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate END = LocalDate.of(2026, 3, 31);
    private static final MemberId MEMBER_ID = MemberId.generate();
    private static final ValidityPeriod PERIOD = new ValidityPeriod(START, END);

    private static EntryPackPass newPass(int entries) {
        return new EntryPackPass(PassId.generate(), MEMBER_ID, PERIOD, entries);
    }

    @Test
    @DisplayName("Karnet zachowuje właściciela, okres ważności i liczbę wejść")
    void passKeepsOwnerValidityAndEntries() {
        EntryPackPass pass = newPass(10);

        assertThat(pass.memberId()).isEqualTo(MEMBER_ID);
        assertThat(pass.validity()).isEqualTo(PERIOD);
        assertThat(pass.remainingEntries()).isEqualTo(10);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    @DisplayName("Zerowa lub ujemna liczba wejść zwraca błąd")
    void nonPositiveNumberOfEntriesIsRejected(int entries) {
        PassId id = PassId.generate();

        assertThatThrownBy(() -> new EntryPackPass(id, MEMBER_ID, PERIOD, entries))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Karnet jest aktywny, gdy zostały wejścia i trwa okres ważności")
    void passIsActiveWhenEntriesRemainWithinValidity() {
        EntryPackPass pass = newPass(5);

        assertThat(pass.isActiveOn(START)).isTrue();
    }

    @Test
    @DisplayName("Karnet nie jest aktywny poza okresem ważności, nawet gdy zostały wejścia")
    void passIsNotActiveOutsideValidityEvenWithEntriesLeft() {
        EntryPackPass pass = newPass(1);

        assertThat(pass.isActiveOn(END.plusDays(1))).isFalse();
    }

    @Test
    @DisplayName("Użycie wejścia zmniejsza liczbę pozostałych wejść o jedno")
    void usingEntryDecreasesRemainingEntriesByOne() {
        int entries = 10;

        EntryPackPass pass = newPass(entries);
        pass.useEntryOn(START);

        assertThat(pass.remainingEntries()).isEqualTo(entries - 1);
    }

    @Test
    @DisplayName("Karnet przestaje być aktywny po wykorzystaniu wszystkich wejść")
    void passIsNotActiveAfterAllEntriesAreUsed() {
        EntryPackPass pass = newPass(1);
        pass.useEntryOn(START);

        assertThat(pass.isActiveOn(START)).isFalse();
    }

    @Test
    @DisplayName("Użycie wejścia po wyczerpaniu pakietu zwraca błąd")
    void usingEntryWhenNoEntriesLeftIsRejected() {
        EntryPackPass pass = newPass(1);
        pass.useEntryOn(START);

        assertThatThrownBy(() -> pass.useEntryOn(START)).isInstanceOf(PassInactiveException.class);
    }

    @Test
    @DisplayName("Użycie wejścia po okresie ważności jest odrzucane i nie zużywa wejścia")
    void usingEntryAfterValidityIsRejectedAndKeepsEntries() {
        EntryPackPass pass = newPass(10);
        LocalDate afterEnd = END.plusDays(1);

        assertThatThrownBy(() -> pass.useEntryOn(afterEnd))
                .isInstanceOf(PassInactiveException.class)
                .hasMessageContaining(afterEnd.toString());
        assertThat(pass.remainingEntries()).isEqualTo(10);
    }

    @Test
    @DisplayName("Przywrócenie wejścia zwiększa liczbę pozostałych wejść o jedno")
    void restoringEntryIncreasesRemainingEntriesByOne() {
        EntryPackPass pass = newPass(10);
        pass.useEntryOn(START);

        pass.restoreEntry();

        assertThat(pass.remainingEntries()).isEqualTo(10);
    }

    @Test
    @DisplayName("Przywrócenie wejścia po wyczerpaniu pakietu znów aktywuje karnet")
    void restoringEntryAfterExhaustionActivatesPassAgain() {
        EntryPackPass pass = newPass(1);
        pass.useEntryOn(START);

        pass.restoreEntry();

        assertThat(pass.isActiveOn(START)).isTrue();
    }

    @Test
    @DisplayName("Nie można przywrócić więcej wejść, niż było w pakiecie")
    void restoringMoreEntriesThanPackContainsIsRejected() {
        EntryPackPass pass = newPass(10);

        assertThatThrownBy(pass::restoreEntry).isInstanceOf(IllegalStateException.class);
    }
}
