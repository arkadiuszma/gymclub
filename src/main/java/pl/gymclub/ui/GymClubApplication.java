package pl.gymclub.ui;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import pl.gymclub.application.EnrollmentChecks;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.infrastructure.InMemoryRepository;

public final class GymClubApplication {

    private GymClubApplication() {}

    public static void main(String[] args) {
        Clock clock = Clock.systemDefaultZone();
        InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
        InMemoryRepository<ClassSession, ClassSessionId> sessions = new InMemoryRepository<>();
        InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
        DemoData.load(members, sessions, passes, clock);

        EnrollmentService enrollmentService =
                new EnrollmentService(
                        members,
                        sessions,
                        passes,
                        EnrollmentChecks.standard(passes, sessions, clock),
                        clock);

        BufferedReader in =
                new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        ConsoleIO io = new ConsoleIO(in, out);
        List<IMenuAction> actions = List.of(new EnrollAction(enrollmentService, members, sessions));
        new ConsoleMenu(io, actions).run();
    }
}
