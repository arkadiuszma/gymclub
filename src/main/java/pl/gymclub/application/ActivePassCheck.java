package pl.gymclub.application;

import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassInactiveException;

public class ActivePassCheck extends EnrollmentCheck {
    private final IRepository<Pass, PassId> passes;

    public ActivePassCheck(IRepository<Pass, PassId> passes) {
        this.passes = passes;
    }

    @Override
    protected void check(EnrollmentContext context) {
        Pass activePass =
                passes.findAll().stream()
                        .filter(pass -> pass.memberId().equals(context.member().id()))
                        .filter(pass -> pass.isActiveOn(context.classDate()))
                        .findFirst()
                        .orElseThrow(() -> new PassInactiveException(context.classDate()));
        context.assignActivePass(activePass);
    }
}
