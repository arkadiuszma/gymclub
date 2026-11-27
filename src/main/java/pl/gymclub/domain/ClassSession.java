package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Zajęcia grupowe mają ograniczoną liczbę miejsc. Agregat pilnuje limitu miejsc i tego, że członek
 * nie zapisze się dwa razy. Po przekraczaniu liczby wolnych miejsc członek zostaje zapisany na
 * listę oczekującą. Porównanie zajęć grupowych opiera się wyłącznie na identyfikatorze
 * dziedziczącym z {@link Entity}. Pola z danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public class ClassSession extends Entity<ClassSessionId> {
    private static final Duration CANCELLATION_WINDOW = Duration.ofHours(2);
    private final String name;
    private final ClassTime time;
    private final int capacity;
    private final Set<MemberId> enrolled = new LinkedHashSet<>();
    private final Set<MemberId> waiting = new LinkedHashSet<>();
    private final Set<MemberId> absent = new LinkedHashSet<>();
    private final List<IDomainEvent> events = new ArrayList<>();

    public ClassSession(ClassSessionId id, String name, ClassTime time, int capacity) {
        super(id);
        Objects.requireNonNull(name, "Nazwa zajęć nie może być pusta");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Nazwa zajęć musi być wypełniona");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    format("Limit miejsc musi być dodatni: %s", capacity));
        }
        this.name = name.strip();
        this.time = Objects.requireNonNull(time, "Termin zajęć nie może być pusty");
        this.capacity = capacity;
    }

    public String name() {
        return name;
    }

    public ClassTime time() {
        return time;
    }

    public int capacity() {
        return capacity;
    }

    public int freeSpots() {
        return capacity - enrolled.size();
    }

    public boolean isEnrolled(MemberId memberId) {
        return enrolled.contains(memberId);
    }

    public List<MemberId> enrolledMembers() {
        return List.copyOf(enrolled);
    }

    public List<MemberId> waitingList() {
        return List.copyOf(waiting);
    }

    public EnrollmentResult enroll(MemberId memberId, LocalDateTime now) {
        Objects.requireNonNull(memberId, "Członek nie może być pusty");
        if (time.hasStartedBy(now)) {
            throw new ClassAlreadyStartedException(time.start());
        }
        if (enrolled.contains(memberId)) {
            throw new AlreadyEnrolledException();
        }
        if (waiting.contains(memberId)) {
            throw new AlreadyOnWaitingListException();
        }
        if (freeSpots() == 0) {
            waiting.add(memberId);
            return EnrollmentResult.WAITING_LIST;
        }
        enrolled.add(memberId);
        return EnrollmentResult.ENROLLED;
    }

    public CancellationOutcome cancel(MemberId memberId, LocalDateTime now) {
        if (time.hasStartedBy(now)) {
            throw new ClassAlreadyStartedException(time.start());
        }
        if (!enrolled.remove(memberId)) {
            throw new NotEnrolledException();
        }
        promoteFirstWaitingMember();
        LocalDateTime deadline = time.start().minus(CANCELLATION_WINDOW);
        return now.isAfter(deadline) ? CancellationOutcome.LATE : CancellationOutcome.ON_TIME;
    }

    public boolean isAbsent(MemberId memberId) {
        return absent.contains(memberId);
    }

    public void markAbsent(MemberId memberId, LocalDateTime now) {
        if (!time.hasStartedBy(now)) {
            throw new ClassNotStartedYetException(time.start());
        }
        if (!enrolled.contains(memberId)) {
            throw new NotEnrolledException();
        }
        if (!absent.add(memberId)) {
            throw new AlreadyMarkedAbsentException();
        }
    }

    public List<IDomainEvent> pullEvents() {
        List<IDomainEvent> pulled = List.copyOf(events);
        events.clear();
        return pulled;
    }

    private void promoteFirstWaitingMember() {
        waiting.stream()
                .findFirst()
                .ifPresent(promoted -> {
                    enrolled.add(promoted);
                    waiting.remove(promoted);
                    events.add(
                            new MemberPromotedFromWaitingList(id(), name, promoted, time.start()));
                });
    }
}
