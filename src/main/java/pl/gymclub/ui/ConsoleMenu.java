package pl.gymclub.ui;

import static java.lang.String.format;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.DomainException;
import pl.gymclub.domain.EnrollmentResult;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

public class ConsoleMenu {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final BufferedReader in;
    private final PrintStream out;
    private final EnrollmentService enrollmentService;
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;

    public ConsoleMenu(
            BufferedReader in,
            PrintStream out,
            EnrollmentService enrollmentService,
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions) {
        this.in = in;
        this.out = out;
        this.enrollmentService = enrollmentService;
        this.members = members;
        this.sessions = sessions;
    }

    public void run() {
        out.println("=== GymClub ===");
        boolean running = true;
        while (running) {
            out.println();
            out.println("1. Zapisz członka na zajęcia");
            out.println("0. Wyjście");
            OptionalInt choice = readNumber(1);
            if (choice.isEmpty() || choice.getAsInt() == 0) {
                running = false;
            } else {
                enrollMember();
            }
        }
        out.println("Do widzenia!");
    }

    private void enrollMember() {
        List<Member> memberList = members.findAll();
        List<ClassSession> sessionList = sessions.findAll();
        if (memberList.isEmpty() || sessionList.isEmpty()) {
            out.println("Brak członków lub zajęć w systemie.");
            return;
        }
        Optional<Member> member = pick("Wybierz członka:", memberList, Member::fullName);
        if (member.isEmpty()) {
            return;
        }
        Optional<ClassSession> session = pick("Wybierz zajęcia:", sessionList, this::describe);
        if (session.isEmpty()) {
            return;
        }
        try {
            EnrollmentResult result =
                    enrollmentService.enroll(member.get().id(), session.get().id());
            out.println(
                    result == EnrollmentResult.ENROLLED
                            ? "Zapisano na zajęcia."
                            : "Zajęcia są pełne. Dodano na listę oczekujących.");
        } catch (DomainException e) {
            out.printf("Nie udało się zapisać: %s%n", e.getMessage());
        }
    }

    private String describe(ClassSession session) {
        String start = FORMAT.format(session.time().start());
        return format("%s, %s (wolnych miejsc: %d)", session.name(), start, session.freeSpots());
    }

    private <T> Optional<T> pick(String title, List<T> items, Function<T, String> label) {
        out.println(title);
        for (int i = 0; i < items.size(); i++) {
            out.println((i + 1) + ". " + label.apply(items.get(i)));
        }
        out.println("0. Wróć");
        OptionalInt choice = readNumber(items.size());
        if (choice.isEmpty() || choice.getAsInt() == 0) {
            return Optional.empty();
        }
        return Optional.of(items.get(choice.getAsInt() - 1));
    }

    private OptionalInt readNumber(int max) {
        while (true) {
            out.print("> ");
            out.flush();
            String line = readLine();
            if (line == null) {
                return OptionalInt.empty();
            }
            OptionalInt number = parse(line);
            if (number.isPresent() && number.getAsInt() >= 0 && number.getAsInt() <= max) {
                return number;
            }
            out.printf("Niepoprawny wybór. Wpisz liczbę od 0 do %s.%n", max);
        }
    }

    private static OptionalInt parse(String text) {
        try {
            return OptionalInt.of(Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
