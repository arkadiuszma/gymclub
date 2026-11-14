package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClassTimeTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 10, 18, 0);
    private static final Duration ONE_HOUR = Duration.ofHours(1);

    @Test
    @DisplayName("Brak podania początku zajęć zwraca błąd")
    void nullStartIsRejected() {
        assertThatThrownBy(() -> new ClassTime(null, ONE_HOUR))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Brak podania czasu trwania zajęć jest odrzucany")
    void nullDurationIsRejected() {
        assertThatThrownBy(() -> new ClassTime(START, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Zerowy czas trwania zajęć zwraca błąd")
    void zeroDurationIsRejected() {
        assertThatThrownBy(() -> new ClassTime(START, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Ujemny czas trwania zwraca błąd")
    void negativeDurationIsRejected() {
        Duration negative = Duration.ofMinutes(-30);

        assertThatThrownBy(() -> new ClassTime(START, negative))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Koniec zajęć to początek plus czas trwania")
    void endIsStartPlusDuration() {
        ClassTime classTime = new ClassTime(START, ONE_HOUR);

        assertThat(classTime.end()).isEqualTo(START.plusHours(1));
    }

    @Test
    @DisplayName("Przed początkiem zajęcia nie mogą być rozpoczęte")
    void classHasNotStartedBeforeStart() {
        ClassTime classTime = new ClassTime(START, ONE_HOUR);

        assertThat(classTime.hasStartedBy(START.minusMinutes(1))).isFalse();
    }

    @Test
    @DisplayName("W chwili rozpoczęcia i później zajęcia są rozpoczęte")
    void classHasStartedAtStartAndLater() {
        ClassTime classTime = new ClassTime(START, ONE_HOUR);

        assertThat(classTime.hasStartedBy(START)).isTrue();
        assertThat(classTime.hasStartedBy(START.plusMinutes(1))).isTrue();
        assertThat(classTime.hasStartedBy(START.plusMinutes(60))).isTrue();
    }

    @Test
    @DisplayName("Zajęcia częściowo nakładające się na siebie tworzą kolizję")
    void partiallyOverlappingClassesCollide() {
        ClassTime first = new ClassTime(START, ONE_HOUR);
        ClassTime second = new ClassTime(START.plusMinutes(30), ONE_HOUR);

        assertThat(first.overlapsWith(second)).isTrue();
        assertThat(second.overlapsWith(first)).isTrue();
    }

    @Test
    @DisplayName("Zajęcia całkowicie zawarte w innych kolidują")
    void classContainedInAnotherCollides() {
        ClassTime longer = new ClassTime(START, Duration.ofHours(2));
        ClassTime shorter = new ClassTime(START.plusMinutes(30), Duration.ofMinutes(30));

        assertThat(longer.overlapsWith(shorter)).isTrue();
    }

    @Test
    @DisplayName("Zajęcia występujące jedne po drugich nie kolidują ze sobą")
    void backToBackClassesDoNotCollide() {
        ClassTime first = new ClassTime(START, ONE_HOUR);
        ClassTime second = new ClassTime(START.plusHours(1), ONE_HOUR);

        assertThat(first.overlapsWith(second)).isFalse();
        assertThat(second.overlapsWith(first)).isFalse();
    }
}
