package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PassPriceCalculatorTest {
    private final PassPriceCalculator calculator =
            new PassPriceCalculator(type -> Money.of("100.00"), type -> Money.of("70.00"));

    private static Member member(boolean student) {
        return new Member(MemberId.generate(), "Jan Kowalski", student);
    }

    @Test
    @DisplayName("Student płaci według cennika studenckiego")
    void studentPaysAccordingToStudentPricing() {
        Money price = calculator.priceFor(member(true), PassType.MONTHLY);

        assertThat(price).isEqualTo(Money.of("70.00"));
    }

    @Test
    @DisplayName("Osoba niebędąca studentem płaci według cennika podstawowego")
    void nonStudentPaysAccordingToStandardPricing() {
        Money price = calculator.priceFor(member(false), PassType.MONTHLY);

        assertThat(price).isEqualTo(Money.of("100.00"));
    }

    @Test
    @DisplayName("Brak wypełnienia członka zwraca błąd")
    void nullMemberIsRejected() {
        assertThatThrownBy(() -> calculator.priceFor(null, PassType.MONTHLY))
                .isInstanceOf(NullPointerException.class);
    }
}
