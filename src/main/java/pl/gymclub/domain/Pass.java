package pl.gymclub.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Porównanie karnetu opiera się wyłącznie na identyfikatorze dziedziczącym z {@link Entity}. Pola z
 * danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public abstract class Pass extends Entity<PassId> {
    private final MemberId memberId;
    private ValidityPeriod validity;

    protected Pass(PassId id, MemberId memberId, ValidityPeriod validity) {
        super(id);
        this.memberId = Objects.requireNonNull(memberId, "Członek nie może być pusty");
        this.validity = Objects.requireNonNull(validity, "Okres ważności nie może być pusty");
    }

    public MemberId memberId() {
        return memberId;
    }

    public ValidityPeriod validity() {
        return validity;
    }

    public boolean isActiveOn(LocalDate date) {
        return validity.contains(date);
    }

    protected void replaceValidity(ValidityPeriod updated) {
        this.validity = Objects.requireNonNull(updated, "Okres ważności nie może być pusty");
    }

    public abstract void registerUsageOn(LocalDate date);

    public abstract boolean canRefundUsage();

    public abstract void refundUsage();
}
