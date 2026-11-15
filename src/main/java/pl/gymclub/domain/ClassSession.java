package pl.gymclub.domain;

import static java.lang.String.format;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Zajęcia grupowe mają ograniczoną liczbą miejsc. Agregat pilnuje limitu miejsc i tego, że członek
 * nie zapisze się dwa razy. Porównanie zajęć grupowych opiera się wyłącznie na identyfikatorze
 * dziedziczącym z {@link Entity}. Pola z danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public class ClassSession extends Entity<ClassSessionId> {
    private final String name;
    private final ClassTime time;
    private final int capacity;
    private final Set<MemberId> enrolled = new LinkedHashSet<>();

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

    public void enroll(MemberId memberId, LocalDateTime now) {
        Objects.requireNonNull(memberId, "Członek nie może być pusty");
        if (time.hasStartedBy(now)) {
            throw new ClassAlreadyStartedException(time.start());
        }
        if (enrolled.contains(memberId)) {
            throw new AlreadyEnrolledException();
        }
        if (freeSpots() == 0) {
            throw new NoFreeSpotsException(name);
        }
        enrolled.add(memberId);
    }
}
