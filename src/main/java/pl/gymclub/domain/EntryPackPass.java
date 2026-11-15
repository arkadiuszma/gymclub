package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDate;

/**
 * Porównanie karnetu opiera się wyłącznie na identyfikatorze dziedziczącym z {@link Entity}. Pola z
 * danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public class EntryPackPass extends Pass {
    private int remainingEntries;

    public EntryPackPass(PassId id, MemberId memberId, ValidityPeriod validity, int entries) {
        super(id, memberId, validity);
        if (entries <= 0) {
            throw new IllegalArgumentException(
                    format("Liczba wejść musi być dodatnia: %s", entries));
        }
        this.remainingEntries = entries;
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
}
