package pl.gymclub.ui;

import static java.lang.String.format;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import pl.gymclub.application.AbsenceService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.DomainException;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

public class MarkAbsenceAction implements IMenuAction {
    private final AbsenceService absenceService;
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;
    private final Clock clock;

    public MarkAbsenceAction(
            AbsenceService absenceService,
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions,
            Clock clock) {
        this.absenceService = absenceService;
        this.members = members;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Override
    public String title() {
        return "Oznacz nieobecność na zajęciach";
    }

    @Override
    public void run(ConsoleIO io) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<ClassSession> started =
                sessions.findAll().stream()
                        .filter(session -> session.time().hasStartedBy(now))
                        .filter(session -> !session.enrolledMembers().isEmpty())
                        .toList();
        if (started.isEmpty()) {
            io.println("Brak rozpoczętych zajęć z zapisanymi osobami.");
            return;
        }
        Optional<ClassSession> session = io.pick("Wybierz zajęcia:", started, Labels::session);
        if (session.isEmpty()) {
            return;
        }
        ClassSession chosen = session.get();
        List<Member> toMark =
                chosen.enrolledMembers().stream()
                        .filter(memberId -> !chosen.isAbsent(memberId))
                        .map(members::findById)
                        .flatMap(Optional::stream)
                        .toList();
        if (toMark.isEmpty()) {
            io.println("Wszyscy zapisani mają już oznaczoną nieobecność.");
            return;
        }
        Optional<Member> member =
                io.pick("Kto nie przyszedł na zajęcia:", toMark, Member::fullName);
        if (member.isEmpty()) {
            return;
        }
        try {
            Optional<LocalDate> unblockDate =
                    absenceService.markAbsent(member.get().id(), chosen.id());
            io.println("Zapisano nieobecność.");
            unblockDate.ifPresent(date ->
                    io.println(
                            format(
                                    "Uwaga: członek ma blokadę zapisów, można zapisywać się od dnia: %s.",
                                    Labels.date(date))));
        } catch (DomainException e) {
            io.println(format("Nie udało się oznaczyć nieobecności: %s", e.getMessage()));
        }
    }
}
