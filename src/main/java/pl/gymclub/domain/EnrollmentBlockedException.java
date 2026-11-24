package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDate;

public class EnrollmentBlockedException extends DomainException {

    public EnrollmentBlockedException(LocalDate unblockDate) {
        super(
                format(
                        "Zapisy są zablokowane z powodu nieobecności. Można zapisywać się od dnia %s",
                        unblockDate));
    }
}
