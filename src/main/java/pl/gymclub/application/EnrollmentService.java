package pl.gymclub.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.EnrollmentResult;
import pl.gymclub.domain.EntityNotFoundException;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassInactiveException;
import pl.gymclub.domain.TimeCollisionException;

/**
 * Przypadek użycia: zapis członka na zajęcia. Wejście z karnetu pakietowego jest zużywane przy
 * zgłoszeniu, także gdy członek trafia na listę oczekujących.
 */
public class EnrollmentService {
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;
    private final IRepository<Pass, PassId> passes;
    private final Clock clock;

    public EnrollmentService(
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions,
            IRepository<Pass, PassId> passes,
            Clock clock) {
        this.members = members;
        this.sessions = sessions;
        this.passes = passes;
        this.clock = clock;
    }

    public EnrollmentResult enroll(MemberId memberId, ClassSessionId sessionId) {
        Member member =
                members.findById(memberId)
                        .orElseThrow(() -> new EntityNotFoundException("Członek"));
        ClassSession session =
                sessions.findById(sessionId)
                        .orElseThrow(() -> new EntityNotFoundException("Zajęcia"));
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate classDate = session.time().start().toLocalDate();

        Pass activePass =
                passes.findAll().stream()
                        .filter(pass ->
                                pass.memberId().equals(member.id()) && pass.isActiveOn(classDate))
                        .findFirst()
                        .orElse(null);

        if (activePass == null) {
            throw new PassInactiveException(classDate);
        }

        sessions.findAll().stream()
                .filter(other ->
                        !other.equals(session)
                                && other.isEnrolled(member.id())
                                && other.time().overlapsWith(session.time()))
                .forEach(other -> {
                    throw new TimeCollisionException(other.name());
                });

        EnrollmentResult result = session.enroll(member.id(), now);
        if (activePass instanceof EntryPackPass entryPack) {
            entryPack.useEntryOn(classDate);
        }
        sessions.save(session);
        passes.save(activePass);
        return result;
    }
}
