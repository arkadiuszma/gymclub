package pl.gymclub.domain;

import java.math.BigDecimal;
import java.util.Objects;

public class StudentPricing implements IPricingStrategy {
    private static final BigDecimal STUDENT_FACTOR = new BigDecimal("0.80");
    private final IPricingStrategy base;

    public StudentPricing(IPricingStrategy base) {
        this.base = Objects.requireNonNull(base, "Cennik bazowy nie może być pusty");
    }

    @Override
    public Money priceOf(PassType type) {
        return base.priceOf(type).multiply(STUDENT_FACTOR);
    }
}
