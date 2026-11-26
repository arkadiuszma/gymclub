package pl.gymclub.domain;

import java.util.Objects;

public class PassPriceCalculator {
    private final IPricingStrategy standard;
    private final IPricingStrategy student;

    public PassPriceCalculator(IPricingStrategy standard, IPricingStrategy student) {
        this.standard = Objects.requireNonNull(standard, "Cennik podstawowy nie może być pusty");
        this.student = Objects.requireNonNull(student, "Cennik studencki nie może być pusty");
    }

    public Money priceFor(Member member, PassType type) {
        Objects.requireNonNull(member, "Członek nie może być pusty");
        IPricingStrategy strategy = member.isStudent() ? student : standard;
        return strategy.priceOf(type);
    }
}
