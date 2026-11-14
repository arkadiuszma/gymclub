package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    @DisplayName("Kwota jest przechowywana z dwoma miejscami po przecinku")
    void amountIsKeptWithTwoDecimalPlaces() {
        Money money = Money.of("10");

        assertThat(money.amount()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    @DisplayName("Kwoty o tej samej wartości są równe niezależnie od zapisu")
    void moneyWithSameValueIsEqualRegardlessOfNotation() {
        assertThat(Money.of("10")).isEqualTo(Money.of("10.00"));
    }

    @Test
    @DisplayName("Stała ZERO ma kwotę zero")
    void zeroConstantHasZeroAmount() {
        assertThat(Money.of("0.00")).isEqualTo(Money.ZERO);
    }

    @Test
    @DisplayName("Ujemna kwota zwraca błąd")
    void negativeAmountIsRejected() {
        assertThatThrownBy(() -> Money.of("-0.01")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Brak wpisania kwoty jest odrzucany")
    void nullAmountIsRejected() {
        assertThatThrownBy(() -> new Money(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Dodawanie dwóch kwot daje ich sumę")
    void addsTwoAmounts() {
        Money result = Money.of("19.99").add(Money.of("0.01"));

        assertThat(result).isEqualTo(Money.of("20.00"));
    }

    @Test
    @DisplayName("Odejmowanie mniejszej kwoty daje różnicę")
    void subtractsSmallerAmount() {
        Money result = Money.of("50.00").subtract(Money.of("12.50"));

        assertThat(result).isEqualTo(Money.of("37.50"));
    }

    @Test
    @DisplayName("Odejmowanie, po którym wynik byłby ujemny zwraca błąd")
    void subtractionResultingInNegativeAmountIsRejected() {
        Money smaller = Money.of("5.00");
        Money larger = Money.of("5.01");

        assertThatThrownBy(() -> smaller.subtract(larger))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Mnożenie zaokrągla wynik do dwóch miejsc po przecinku")
    void multiplicationRoundsHalfUpToTwoDecimalPlaces() {
        Money result = Money.of("9.99").multiply(new BigDecimal("0.5"));

        assertThat(result).isEqualTo(Money.of("5.00"));
    }

    @Test
    @DisplayName("Zapis tekstowy zawiera kwotę i walutę")
    void toStringContainsAmountAndCurrency() {
        assertThat(Money.of("7")).hasToString("7.00 zł");
    }
}
