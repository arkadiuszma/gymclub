package pl.gymclub.ui;

import static java.lang.String.format;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.PassType;

final class Labels {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private Labels() {}

    static String session(ClassSession session) {
        String start = FORMAT.format(session.time().start());
        return format("%s, %s (wolnych miejsc: %d)", session.name(), start, session.freeSpots());
    }

    static String passType(PassType type) {
        return switch (type) {
            case MONTHLY -> "Karnet miesięczny";
            case TEN_ENTRIES -> "Pakiet 10 wejść";
        };
    }

    static String date(LocalDate date) {
        return DATE_FORMAT.format(date);
    }
}
