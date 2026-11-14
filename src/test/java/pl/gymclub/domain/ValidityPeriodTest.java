package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValidityPeriodTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate MIDDLE = LocalDate.of(2026, 1, 15);
    private static final LocalDate END = LocalDate.of(2026, 1, 31);

    @Test
    @DisplayName("Okres, w którym początek jest po końcu zwraca błąd")
    void periodWithStartAfterEndIsRejected() {
        assertThatThrownBy(() -> new ValidityPeriod(END, START))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Brak wypełnienia daty początku okresu zwraca błąd")
    void nullStartIsRejected() {
        assertThatThrownBy(() -> new ValidityPeriod(null, END))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Brak daty końca okresu zwraca błąd")
    void nullEndIsRejected() {
        assertThatThrownBy(() -> new ValidityPeriod(START, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Okres jednodniowy jest poprawny")
    void singleDayPeriodIsAccepted() {
        ValidityPeriod period = new ValidityPeriod(START, START);

        assertThat(period.contains(START)).isTrue();
    }

    @Test
    @DisplayName("Okres zawiera datę ze środka okresu oraz oba krańce")
    void containsDatesInsidePeriodIncludingBoundaries() {
        ValidityPeriod period = new ValidityPeriod(START, END);

        assertThat(period.contains(START)).isTrue();
        assertThat(period.contains(MIDDLE)).isTrue();
        assertThat(period.contains(END)).isTrue();
    }

    @Test
    @DisplayName("Okres nie zawiera daty sprzed początku")
    void doesNotContainDateBeforeStart() {
        ValidityPeriod period = new ValidityPeriod(START, END);

        assertThat(period.contains(START.minusDays(1))).isFalse();
    }

    @Test
    @DisplayName("Okres nie zawiera daty po końcu")
    void doesNotContainDateAfterEnd() {
        ValidityPeriod period = new ValidityPeriod(START, END);

        assertThat(period.contains(END.plusDays(1))).isFalse();
    }

    @Test
    @DisplayName("Przedłużenie przesuwa koniec okresu i zostawia początek")
    void extensionMovesEndAndKeepsStart() {
        ValidityPeriod period = new ValidityPeriod(START, END);

        ValidityPeriod extended = period.extendByDays(30);

        assertThat(extended).isEqualTo(new ValidityPeriod(START, END.plusDays(30)));
    }

    @Test
    @DisplayName("Przedłużenie o zero lub ujemną liczbę dni jest odrzucane")
    void extensionByNonPositiveNumberOfDaysIsRejected() {
        ValidityPeriod period = new ValidityPeriod(START, END);

        assertThatThrownBy(() -> period.extendByDays(0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> period.extendByDays(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

