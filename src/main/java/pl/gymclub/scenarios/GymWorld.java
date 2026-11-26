package pl.gymclub.scenarios;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import pl.gymclub.application.AbsenceService;
import pl.gymclub.application.CancellationService;
import pl.gymclub.application.DomainEventPublisher;
import pl.gymclub.application.EnrollmentCheck;
import pl.gymclub.application.EnrollmentChecks;
import pl.gymclub.application.EnrollmentService;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.TimePass;
import pl.gymclub.domain.ValidityPeriod;
import pl.gymclub.infrastructure.InMemoryRepository;
import pl.gymclub.infrastructure.PromotionNotifier;

final class GymWorld {

    private static final ValidityPeriod MARCH =
            new ValidityPeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));

    final MutableClock clock = new MutableClock("2026-03-08T12:00:00Z");
    final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    final InMemoryRepository<ClassSession, ClassSessionId> sessions = new InMemoryRepository<>();
    final InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
    final EnrollmentService enrollment;
    final CancellationService cancellation;
    final AbsenceService absences;
    private final ByteArrayOutputStream console = new ByteArrayOutputStream();

    GymWorld() {
        PrintStream out = new PrintStream(console, true, StandardCharsets.UTF_8);
        DomainEventPublisher publisher = new DomainEventPublisher();
        publisher.subscribe(new PromotionNotifier(members, out));
        EnrollmentCheck checks = EnrollmentChecks.standard(passes, sessions, clock);
        enrollment = new EnrollmentService(members, sessions, passes, checks, clock);
        cancellation = new CancellationService(members, sessions, passes, publisher, clock);
        absences = new AbsenceService(members, sessions, clock);
    }

    MemberId member(String name) {
        Member member = new Member(MemberId.generate(), name, false);
        members.save(member);
        return member.id();
    }

    MemberId memberWithTimePass(String name, ValidityPeriod validity) {
        MemberId memberId = member(name);
        passes.save(new TimePass(PassId.generate(), memberId, validity));
        return memberId;
    }

    MemberId memberWithMonthlyPass(String name) {
        return memberWithTimePass(name, MARCH);
    }

    EntryPackPass tenEntryPackOf(MemberId memberId) {
        EntryPackPass pass = new EntryPackPass(PassId.generate(), memberId, MARCH, 10);
        passes.save(pass);
        return pass;
    }

    ClassSession classOn(int day, int capacity) {
        LocalDateTime start = LocalDateTime.of(2026, 3, day, 18, 0);
        ClassTime time = new ClassTime(start, Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, capacity);
        sessions.save(session);
        return session;
    }

    void alreadyEnrolled(ClassSession session, MemberId memberId) {
        session.enroll(memberId, session.time().start().minusDays(2));
    }

    void timeIs(String instant) {
        clock.set(instant);
    }

    String notifications() {
        return console.toString(StandardCharsets.UTF_8);
    }
}
