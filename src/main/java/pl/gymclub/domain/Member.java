package pl.gymclub.domain;

import java.util.Objects;

/**
 * Porównanie członków klubu opiera się wyłącznie na identyfikatorze dziedziczącym z {@link Entity}.
 * Pola z danymi celowo nie biorą udziału w equals.
 */
@SuppressWarnings("java:S2160")
public class Member extends Entity<MemberId> {
    private final String fullName;
    private final boolean student;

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
}
