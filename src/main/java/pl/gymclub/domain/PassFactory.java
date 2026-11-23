package pl.gymclub.domain;

import java.time.LocalDate;
import java.util.Objects;

public class PassFactory {
    private static final int MONTHLY_VALIDITY_MONTHS = 1;
    private static final int PACK_VALIDITY_MONTHS = 3;
    private static final int ENTRIES_IN_PACK = 10;

    public Pass create(PassType type, MemberId memberId, LocalDate start) {
        Objects.requireNonNull(type, "Rodzaj karnetu nie może być pusty");
        Objects.requireNonNull(memberId, "Członek nie może być pusty");
        Objects.requireNonNull(start, "Data rozpoczęcia nie może być pusta");
        PassId id = PassId.generate();
        return switch (type) {
            case MONTHLY -> new TimePass(id, memberId, validityFor(start, MONTHLY_VALIDITY_MONTHS));
            case TEN_ENTRIES ->
                    new EntryPackPass(
                            id,
                            memberId,
                            validityFor(start, PACK_VALIDITY_MONTHS),
                            ENTRIES_IN_PACK);
        };
    }

    private static ValidityPeriod validityFor(LocalDate start, int months) {
        return new ValidityPeriod(start, start.plusMonths(months).minusDays(1));
    }
}
