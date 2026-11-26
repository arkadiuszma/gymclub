package pl.gymclub.domain;

import java.util.Objects;

public class StandardPricing implements IPricingStrategy {
    private static final Money MONTHLY_PRICE = Money.of("120.00");
    private static final Money TEN_ENTRIES_PRICE = Money.of("150.00");

    @Override
    public Money priceOf(PassType type) {
        Objects.requireNonNull(type, "Rodzaj karnetu nie może być pusty");
        return switch (type) {
            case MONTHLY -> MONTHLY_PRICE;
            case TEN_ENTRIES -> TEN_ENTRIES_PRICE;
        };
    }
}
