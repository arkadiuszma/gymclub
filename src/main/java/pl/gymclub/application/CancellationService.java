package pl.gymclub.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import pl.gymclub.domain.CancellationOutcome;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.EntityNotFoundException;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;

/**
 * Przypadek użycia: anulowanie zapisu na zajęcia. Anulowanie w terminie zwraca wejście do karnetu
 * pakietowego, a zdarzenia z zajęć np. awans z listy oczekujących - trafiają do obserwatorów.
 */
public class CancellationService {
    private final IRepository<Member, MemberId> members;
    private final IRepository<ClassSession, ClassSessionId> sessions;
    private final IRepository<Pass, PassId> passes;
    private final DomainEventPublisher publisher;
    private final Clock clock;

    public CancellationService(
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions,
            IRepository<Pass, PassId> passes,
            DomainEventPublisher publisher,
            Clock clock) {
        this.members = members;
        this.sessions = sessions;
        this.passes = passes;
        this.publisher = publisher;
        this.clock = clock;
    }

    public CancellationOutcome cancel(MemberId memberId, ClassSessionId sessionId) {
        members.findById(memberId).orElseThrow(() -> new EntityNotFoundException("Członek"));
        ClassSession session =
                sessions.findById(sessionId)
                        .orElseThrow(() -> new EntityNotFoundException("Zajęcia"));

        CancellationOutcome outcome = session.cancel(memberId, LocalDateTime.now(clock));

        if (outcome == CancellationOutcome.ON_TIME) {
            restoreEntry(memberId, session.time().start().toLocalDate());
        }
        sessions.save(session);
        publisher.publishAll(session.pullEvents());
        return outcome;
    }

    private void restoreEntry(MemberId memberId, LocalDate classDate) {
        passes.findAll().stream()
                .filter(pass -> pass.memberId().equals(memberId))
                .filter(pass -> pass.validity().contains(classDate))
                .filter(EntryPackPass.class::isInstance)
                .map(EntryPackPass.class::cast)
                .filter(pass -> pass.remainingEntries() < pass.totalEntries())
                .findFirst()
                .ifPresent(pass -> {
                    pass.restoreEntry();
                    passes.save(pass);
                });
    }
}
