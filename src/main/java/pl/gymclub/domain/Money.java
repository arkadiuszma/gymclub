package pl.gymclub.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import static java.lang.String.format;


public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        Objects.requireNonNull(amount, "Kwota nie może być pusta");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException(format("Kwota nie może być ujemna: %s", amount));
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static Money of(String value) {
        return new Money(new BigDecimal(value));
    }

    public Money add(Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money subtract(Money other) {
        return new Money(amount.subtract(other.amount));
    }

    public Money multiply(BigDecimal factor) {
        return new Money(amount.multiply(factor));
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return amount + " zł";
    }
}

