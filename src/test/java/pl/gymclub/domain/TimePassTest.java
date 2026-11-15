package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TimePassTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate END = LocalDate.of(2026, 1, 31);
    private static final MemberId MEMBER_ID = MemberId.generate();
    private static final ValidityPeriod PERIOD = new ValidityPeriod(START, END);

    private static TimePass newPass() {
        return new TimePass(PassId.generate(), MEMBER_ID, PERIOD);
    }

    private static TimePass extendedPass() {
        TimePass extendedTimePass = newPass();
        extendedTimePass.extendByDays(30);
        return extendedTimePass;
    }

    @Test
    @DisplayName("Karnet zachowuje właściciela i okres ważności")
    void passKeepsOwnerAndValidity() {
        TimePass pass = newPass();

        assertThat(pass.memberId()).isEqualTo(MEMBER_ID);
        assertThat(pass.validity()).isEqualTo(PERIOD);
    }

    @Test
    @DisplayName("Karnet jest aktywny w każdym dniu okresu ważności")
    void passIsActiveThroughoutValidityPeriod() {
        TimePass pass = newPass();

        assertThat(pass.isActiveOn(START)).isTrue();
        assertThat(pass.isActiveOn(LocalDate.of(2026, 1, 15))).isTrue();
        assertThat(pass.isActiveOn(END)).isTrue();
    }

    @Test
    @DisplayName("Karnet nie jest aktywny przed początkiem ważności")
    void passIsNotActiveBeforeStart() {
        assertThat(newPass().isActiveOn(START.minusDays(1))).isFalse();
    }

    @Test
    @DisplayName("Karnet nie jest aktywny po końcu ważności")
    void passIsNotActiveAfterEnd() {
        assertThat(newPass().isActiveOn(END.plusDays(1))).isFalse();
    }

    @Test
    @DisplayName("Przedłużenie liczy się od końca dotychczasowego okresu")
    void extensionCountsFromEndOfCurrentValidity() {
        assertThat(extendedPass().validity())
                .isEqualTo(new ValidityPeriod(START, END.plusDays(30)));
    }

    @Test
    @DisplayName("Po przedłużeniu karnet jest aktywny w dniach z nowej części okresu")
    void passIsActiveInExtendedPartAfterExtension() {
        assertThat(extendedPass().isActiveOn(END.plusDays(15))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @DisplayName("Przedłużenie o zero lub ujemną liczbę dni zwraca błąd")
    void extensionByNonPositiveNumberOfDaysIsRejected(long i) {
        TimePass pass = newPass();

        assertThatThrownBy(() -> pass.extendByDays(i)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Brak wypełnienia identyfikatora karnetu zwraca błąd")
    void nullIdIsRejected() {
        assertThatThrownBy(() -> new TimePass(null, MEMBER_ID, PERIOD))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Brak wypełnienia właściciela karnetu zwraca błąd")
    void nullMemberIsRejected() {
        PassId id = PassId.generate();

        assertThatThrownBy(() -> new TimePass(id, null, PERIOD))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Brak wypełnienia okresu ważności zwraca błąd")
    void nullValidityIsRejected() {
        PassId id = PassId.generate();

        assertThatThrownBy(() -> new TimePass(id, MEMBER_ID, null))
                .isInstanceOf(NullPointerException.class);
    }
}
