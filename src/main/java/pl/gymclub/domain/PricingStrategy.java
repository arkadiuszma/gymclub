package pl.gymclub.domain;

public interface PricingStrategy {

    Money priceOf(PassType type);
}
