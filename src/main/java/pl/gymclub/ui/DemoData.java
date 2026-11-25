package pl.gymclub.ui;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassFactory;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassType;

public final class DemoData {

    private DemoData() {}

    public static void load(
            IRepository<Member, MemberId> members,
            IRepository<ClassSession, ClassSessionId> sessions,
            IRepository<Pass, PassId> passes,
            Clock clock) {
        LocalDate today = LocalDate.now(clock);
        PassFactory passFactory = new PassFactory();

        Member jan = new Member(MemberId.generate(), "Jan Kowalski", false);
        Member anna = new Member(MemberId.generate(), "Anna Nowak", true);
        Member piotr = new Member(MemberId.generate(), "Piotr Zieliński", false);
        members.save(jan);
        members.save(anna);
        members.save(piotr);

        passes.save(passFactory.create(PassType.MONTHLY, jan.id(), today));
        passes.save(passFactory.create(PassType.TEN_ENTRIES, anna.id(), today));

        LocalDateTime tomorrowEvening = today.plusDays(1).atTime(18, 0);
        sessions.save(newSession("Joga", tomorrowEvening, 1));
        sessions.save(newSession("Pilates", today.plusDays(2).atTime(10, 0), 10));
        sessions.save(newSession("Crossfit", tomorrowEvening.plusMinutes(30), 10));

        ClassSession spinning = newSession("Spinning", today.minusDays(1).atTime(18, 0), 10);
        LocalDateTime enrollmentTime = spinning.time().start().minusDays(2);
        spinning.enroll(jan.id(), enrollmentTime);
        spinning.enroll(anna.id(), enrollmentTime);
        sessions.save(spinning);
    }

    private static ClassSession newSession(String name, LocalDateTime start, int capacity) {
        ClassTime time = new ClassTime(start, Duration.ofHours(1));
        return new ClassSession(ClassSessionId.generate(), name, time, capacity);
    }
}
