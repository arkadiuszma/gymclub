package pl.gymclub.application;

import java.time.Clock;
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

/**
 * Przypadek użycia: zapis członka na zajęcia. Wejście z karnetu pakietowego jest zużywane przy
 * zgłoszeniu, także gdy członek trafia na listę oczekujących.
 */
public class EnrollmentService {
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;
    private final IRepository<Pass, PassId> passes;
    private final EnrollmentCheck checks;
    private final Clock clock;

    public EnrollmentService(
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions,
            IRepository<Pass, PassId> passes,
            EnrollmentCheck checks,
            Clock clock) {
        this.members = members;
        this.sessions = sessions;
        this.passes = passes;
        this.checks = checks;
        this.clock = clock;
    }

    public EnrollmentResult enroll(MemberId memberId, ClassSessionId sessionId) {
        Member member =
                members.findById(memberId)
                        .orElseThrow(() -> new EntityNotFoundException("Członek"));
        ClassSession session =
                sessions.findById(sessionId)
                        .orElseThrow(() -> new EntityNotFoundException("Zajęcia"));
        EnrollmentContext context = new EnrollmentContext(member, session);

        checks.handle(context);

        Pass activePass = context.activePass();
        EnrollmentResult result = session.enroll(member.id(), LocalDateTime.now(clock));
        if (activePass instanceof EntryPackPass entryPack) {
            entryPack.useEntryOn(context.classDate());
        }
        sessions.save(session);
        passes.save(activePass);
        return result;
    }
}
