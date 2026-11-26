package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDate;

/**
 * Porównanie karnetu opiera się wyłącznie na identyfikatorze dziedziczącym z {@link Entity}. Pola z
 * danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public class EntryPackPass extends Pass {
    private final int totalEntries;
    private int remainingEntries;

    public EntryPackPass(PassId id, MemberId memberId, ValidityPeriod validity, int entries) {
        super(id, memberId, validity);
        if (entries <= 0) {
            throw new IllegalArgumentException(
                    format("Liczba wejść musi być dodatnia: %s", entries));
        }
        this.totalEntries = entries;
        this.remainingEntries = entries;
    }

    public int totalEntries() {
        return totalEntries;
    }

    public int remainingEntries() {
        return remainingEntries;
    }

    @Override
    public boolean isActiveOn(LocalDate date) {
        return remainingEntries > 0 && super.isActiveOn(date);
    }

    public void useEntryOn(LocalDate date) {
        if (!isActiveOn(date)) {
            throw new PassInactiveException(date);
        }
        remainingEntries--;
    }

    public void restoreEntry() {
        if (remainingEntries >= totalEntries) {
            throw new IllegalStateException("Wszystkie wejścia z pakietu są już dostępne");
        }
        remainingEntries++;
    }

    @Override
    public void registerUsageOn(LocalDate date) {
        useEntryOn(date);
    }

    @Override
    public boolean canRefundUsage() {
        return remainingEntries < totalEntries;
    }

    @Override
    public void refundUsage() {
        restoreEntry();
    }
}
