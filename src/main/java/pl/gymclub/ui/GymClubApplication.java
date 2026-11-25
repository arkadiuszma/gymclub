package pl.gymclub.ui;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import pl.gymclub.application.CancellationService;
import pl.gymclub.application.DomainEventPublisher;
import pl.gymclub.application.EnrollmentChecks;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.infrastructure.InMemoryRepository;
import pl.gymclub.infrastructure.PromotionNotifier;

public final class GymClubApplication {

    private GymClubApplication() {}

    public static void main(String[] args) {
        Clock clock = Clock.systemDefaultZone();
        InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
        InMemoryRepository<ClassSession, ClassSessionId> sessions = new InMemoryRepository<>();
        InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
        DemoData.load(members, sessions, passes, clock);

        BufferedReader in =
                new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);

        DomainEventPublisher publisher = new DomainEventPublisher();
        publisher.subscribe(new PromotionNotifier(members, out));

        EnrollmentService enrollmentService =
                new EnrollmentService(
                        members,
                        sessions,
                        passes,
                        EnrollmentChecks.standard(passes, sessions, clock),
                        clock);
        CancellationService cancellationService =
                new CancellationService(members, sessions, passes, publisher, clock);

        List<IMenuAction> actions =
                List.of(
                        new EnrollAction(enrollmentService, members, sessions),
                        new CancelAction(cancellationService, members, sessions));
        new ConsoleMenu(new ConsoleIO(in, out), actions).run();
    }
}
