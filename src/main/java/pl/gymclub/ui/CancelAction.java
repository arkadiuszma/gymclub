package pl.gymclub.ui;

import static java.lang.String.format;

import java.util.List;
import java.util.Optional;
import pl.gymclub.application.CancellationService;
import pl.gymclub.domain.CancellationOutcome;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.DomainException;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

public class CancelAction implements IMenuAction {
    private final CancellationService cancellationService;
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;

    public CancelAction(
            CancellationService cancellationService,
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions) {
        this.cancellationService = cancellationService;
        this.members = members;
        this.sessions = sessions;
    }

    @Override
    public String title() {
        return "Anuluj zapis na zajęcia";
    }

    @Override
    public void run(ConsoleIO io) {
        List<Member> memberList = members.findAll();
        if (memberList.isEmpty()) {
            io.println("Brak członków w systemie.");
            return;
        }
        Optional<Member> member = io.pick("Wybierz członka:", memberList, Member::fullName);
        if (member.isEmpty()) {
            return;
        }
        MemberId memberId = member.get().id();
        List<ClassSession> enrolledIn =
                sessions.findAll().stream()
                        .filter(session -> session.isEnrolled(memberId))
                        .toList();
        if (enrolledIn.isEmpty()) {
            io.println("Członek nie jest zapisany na żadne zajęcia.");
            return;
        }
        Optional<ClassSession> session =
                io.pick("Wybierz zajęcia do anulowania:", enrolledIn, Labels::session);
        if (session.isEmpty()) {
            return;
        }
        try {
            CancellationOutcome outcome = cancellationService.cancel(memberId, session.get().id());
            io.println(
                    outcome == CancellationOutcome.ON_TIME
                            ? "Zapis anulowany w terminie."
                            : "Zapis anulowany zbyt późno (mniej niż 2 godziny przed zajęciami), wejście nie wraca.");
        } catch (DomainException e) {
            io.println(format("Nie udało się anulować: %s", e.getMessage()));
        }
    }
}
