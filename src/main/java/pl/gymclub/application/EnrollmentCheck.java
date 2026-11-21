package pl.gymclub.application;

/**
 * Ogniwo łańcucha zobowiązań: jedna kontrola przed zapisem na zajęcia. Kontrola, która się nie
 * powiedzie, rzuca wyjątek i przerywa cały łańcuch.
 */
public abstract class EnrollmentCheck {
    private EnrollmentCheck next;

    public EnrollmentCheck linkWith(EnrollmentCheck nextCheck) {
        this.next = nextCheck;
        return nextCheck;
    }

    public final void handle(EnrollmentContext context) {
        check(context);
        if (next != null) {
            next.handle(context);
        }
    }

    protected abstract void check(EnrollmentContext context);
}
