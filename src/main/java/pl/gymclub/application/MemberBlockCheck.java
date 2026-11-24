package pl.gymclub.application;

import java.time.Clock;
import java.time.LocalDate;
import pl.gymclub.domain.EnrollmentBlockedException;
import pl.gymclub.domain.Member;

public class MemberBlockCheck extends EnrollmentCheck {
    private final Clock clock;

    public MemberBlockCheck(Clock clock) {
        this.clock = clock;
    }

    @Override
    protected void check(EnrollmentContext context) {
        Member member = context.member();
        if (member.isBlockedOn(LocalDate.now(clock))) {
            throw new EnrollmentBlockedException(member.blockedUntil().orElseThrow());
        }
    }
}
