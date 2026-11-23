package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StandardPricingTest {
    private final StandardPricing pricing = new StandardPricing();

    @ParameterizedTest
    @CsvSource({"MONTHLY, 120.00", "TEN_ENTRIES, 150.00"})
    @DisplayName("Cena podstawowa zależy od rodzaju karnetu")
    void basePriceDependsOnPassType(PassType type, String expectedPrice) {
        assertThat(pricing.priceOf(type)).isEqualTo(Money.of(expectedPrice));
    }

    @Test
    @DisplayName("Brak wypełnienia rodzaju karnetu zwraca błąd")
    void nullTypeIsRejected() {
        assertThatThrownBy(() -> pricing.priceOf(null)).isInstanceOf(NullPointerException.class);
    }
}
