package pl.gymclub.application;

import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;

public final class EnrollmentChecks {

    private EnrollmentChecks() {}

    public static EnrollmentCheck standard(
            IRepository<Pass, PassId> passes, IRepository<ClassSession, ClassSessionId> sessions) {
        EnrollmentCheck first = new ActivePassCheck(passes);
        first.linkWith(new TimeCollisionCheck(sessions));
        return first;
    }
}
