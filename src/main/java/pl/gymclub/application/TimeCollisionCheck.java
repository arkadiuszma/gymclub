package pl.gymclub.application;

import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.TimeCollisionException;

public class TimeCollisionCheck extends EnrollmentCheck {
    private final IRepository<ClassSession, ClassSessionId> sessions;

    public TimeCollisionCheck(IRepository<ClassSession, ClassSessionId> sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void check(EnrollmentContext context) {
        sessions.findAll().stream()
                .filter(other -> !other.equals(context.session()))
                .filter(other -> other.isEnrolled(context.member().id()))
                .filter(other -> other.time().overlapsWith(context.session().time()))
                .findFirst()
                .ifPresent(other -> {
                    throw new TimeCollisionException(other.name());
                });
    }
}
