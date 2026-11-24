package pl.gymclub.ui;

import static java.lang.String.format;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.DomainException;
import pl.gymclub.domain.EnrollmentResult;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

public class EnrollAction implements IMenuAction {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final EnrollmentService enrollmentService;
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;

    public EnrollAction(
            EnrollmentService enrollmentService,
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions) {
        this.enrollmentService = enrollmentService;
        this.members = members;
        this.sessions = sessions;
    }

    @Override
    public String title() {
        return "Zapisz członka na zajęcia";
    }

    @Override
    public void run(ConsoleIO io) {
        List<Member> memberList = members.findAll();
        List<ClassSession> sessionList = sessions.findAll();
        if (memberList.isEmpty() || sessionList.isEmpty()) {
            io.println("Brak członków lub zajęć w systemie.");
            return;
        }
        Optional<Member> member = io.pick("Wybierz członka:", memberList, Member::fullName);
        if (member.isEmpty()) {
            return;
        }
        Optional<ClassSession> session = io.pick("Wybierz zajęcia:", sessionList, this::describe);
        if (session.isEmpty()) {
            return;
        }
        try {
            EnrollmentResult result =
                    enrollmentService.enroll(member.get().id(), session.get().id());
            io.println(
                    result == EnrollmentResult.ENROLLED
                            ? "Zapisano na zajęcia."
                            : "Zajęcia są pełne. Dodano na listę oczekujących.");
        } catch (DomainException e) {
            io.println(format("Nie udało się zapisać: %s", e.getMessage()));
        }
    }

    private String describe(ClassSession session) {
        String start = FORMAT.format(session.time().start());
        return format("%s, %s (wolnych miejsc: %d)", session.name(), start, session.freeSpots());
    }
}
