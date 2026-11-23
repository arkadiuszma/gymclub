package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StudentPricingTest {

    @Test
    @DisplayName("Cena studencka to 80% ceny bazowej")
    void studentPriceIsEightyPercentOfBasePrice() {
        StudentPricing pricing = new StudentPricing(type -> Money.of("100.00"));

        assertThat(pricing.priceOf(PassType.MONTHLY)).isEqualTo(Money.of("80.00"));
    }

    @Test
    @DisplayName("Cena studencka jest zaokrąglana do dwóch miejsc po przecinku")
    void studentPriceIsRoundedToTwoDecimalPlaces() {
        StudentPricing pricing = new StudentPricing(type -> Money.of("99.99"));

        assertThat(pricing.priceOf(PassType.MONTHLY)).isEqualTo(Money.of("79.99"));
    }

    @Test
    @DisplayName("Cennik studencki pyta cennik bazowy o ten sam rodzaj karnetu")
    void asksBasePricingAboutTheSamePassType() {
        AtomicReference<PassType> asked = new AtomicReference<>();
        StudentPricing pricing =
                new StudentPricing(type -> {
                    asked.set(type);
                    return Money.of("10.00");
                });

        pricing.priceOf(PassType.TEN_ENTRIES);

        assertThat(asked.get()).isEqualTo(PassType.TEN_ENTRIES);
    }

    @Test
    @DisplayName("Brak wypełnienia cennika bazowego zwraca błąd")
    void nullBasePricingIsRejected() {
        assertThatThrownBy(() -> new StudentPricing(null)).isInstanceOf(NullPointerException.class);
    }
}
