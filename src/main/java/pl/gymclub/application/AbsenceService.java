package pl.gymclub.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.EntityNotFoundException;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

/**
 * Przypadek użycia: rozliczenie zajęć, czyli oznaczenie zapisanego członka jako nieobecnego.
 * Nieobecność trafia do historii członka, a trzecia w miesiącu blokuje mu zapisy.
 */
public class AbsenceService {

    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;
    private final Clock clock;

    public AbsenceService(
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions,
            Clock clock) {
        this.members = members;
        this.sessions = sessions;
        this.clock = clock;
    }

    public Optional<LocalDate> markAbsent(MemberId memberId, ClassSessionId sessionId) {
        Member member =
                members.findById(memberId)
                        .orElseThrow(() -> new EntityNotFoundException("Członek"));
        ClassSession session =
                sessions.findById(sessionId)
                        .orElseThrow(() -> new EntityNotFoundException("Zajęcia"));
        LocalDate classDate = session.time().start().toLocalDate();

        session.markAbsent(memberId, LocalDateTime.now(clock));
        member.recordAbsence(classDate);

        sessions.save(session);
        members.save(member);
        return member.isBlockedOn(classDate) ? member.blockedUntil() : Optional.empty();
    }
}
