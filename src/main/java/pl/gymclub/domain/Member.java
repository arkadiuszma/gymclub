package pl.gymclub.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Porównanie członków klubu opiera się wyłącznie na identyfikatorze dziedziczącym z {@link Entity}.
 * Pola z danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public class Member extends Entity<MemberId> {
    private static final int ABSENCE_LIMIT_PER_MONTH = 3;
    private static final int BLOCK_DAYS = 7;
    private final String fullName;
    private final boolean student;
    private final List<LocalDate> absences = new ArrayList<>();
    private LocalDate blockedUntil;

    public Member(MemberId id, String fullName, boolean student) {
        super(id);
        Objects.requireNonNull(fullName, "Imię i nazwisko nie może być puste");
        if (fullName.isBlank()) {
            throw new IllegalArgumentException("Imię i nazwisko musi być wypełnione");
        }
        this.fullName = fullName.strip();
        this.student = student;
    }

    public String fullName() {
        return fullName;
    }

    public boolean isStudent() {
        return student;
    }

    public List<LocalDate> absences() {
        return List.copyOf(absences);
    }

    public void recordAbsence(LocalDate date) {
        Objects.requireNonNull(date, "Data nieobecności nie może być pusta");
        absences.add(date);
        YearMonth month = YearMonth.from(date);
        long absencesInMonth =
                absences.stream().filter(absence -> YearMonth.from(absence).equals(month)).count();
        if (absencesInMonth >= ABSENCE_LIMIT_PER_MONTH) {
            LocalDate newEnd = date.plusDays(BLOCK_DAYS);
            if (blockedUntil == null || newEnd.isAfter(blockedUntil)) {
                blockedUntil = newEnd;
            }
        }
    }

    public boolean isBlockedOn(LocalDate date) {
        return blockedUntil != null && date.isBefore(blockedUntil);
    }

    public Optional<LocalDate> blockedUntil() {
        return Optional.ofNullable(blockedUntil);
    }
}
