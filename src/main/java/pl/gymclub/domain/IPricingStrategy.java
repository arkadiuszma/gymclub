package pl.gymclub.domain;

public interface IPricingStrategy {

    Money priceOf(PassType type);
}
