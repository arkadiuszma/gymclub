package pl.gymclub.ui;

import static java.lang.String.format;

import java.time.format.DateTimeFormatter;
import pl.gymclub.domain.ClassSession;

final class Labels {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private Labels() {}

    static String session(ClassSession session) {
        String start = FORMAT.format(session.time().start());
        return format("%s, %s (wolnych miejsc: %d)", session.name(), start, session.freeSpots());
    }
}
