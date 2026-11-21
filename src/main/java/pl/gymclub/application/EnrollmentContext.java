package pl.gymclub.application;

import java.time.LocalDate;
import java.util.Objects;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.Pass;

public final class EnrollmentContext {
    private final Member member;
    private final ClassSession session;
    private Pass activePass;

    public EnrollmentContext(Member member, ClassSession session) {
        this.member = Objects.requireNonNull(member, "Członek nie może być pusty");
        this.session = Objects.requireNonNull(session, "Zajęcia nie mogą być puste");
    }

    public Member member() {
        return member;
    }

    public ClassSession session() {
        return session;
    }

    public LocalDate classDate() {
        return session.time().start().toLocalDate();
    }

    public Pass activePass() {
        return activePass;
    }

    public void assignActivePass(Pass pass) {
        this.activePass = pass;
    }
}
